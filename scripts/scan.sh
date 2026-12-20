#!/usr/bin/env bash
# scan.sh: read-only scan of the TV over Wi-Fi ADB, saved to a text file on the Mac.
#
# It only reads: package lists, the current home launcher, a memory summary
# and a few build properties. It never disables, uninstalls or changes a setting.
# It does not record the TV's serial number or IP address in the file.
#
# Usage: ./scripts/scan.sh <TV-IP> [port] [output-dir]
#   port defaults to 5555; output-dir defaults to scan-output/ in the repo
#   (that folder is git-ignored, so scans stay on the Mac).
#
# Works with the bash 3.2 that ships with macOS.

set -u

usage() {
  echo "Usage: $0 <TV-IP> [port] [output-dir]" >&2
  echo "Example: $0 192.168.1.50" >&2
  exit 2
}

[ $# -ge 1 ] && [ $# -le 3 ] || usage
IP="$1"
PORT="${2:-5555}"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
OUT_DIR="${3:-$SCRIPT_DIR/../scan-output}"

if ! printf '%s' "$IP" | grep -Eq '^([0-9]{1,3}\.){3}[0-9]{1,3}$'; then
  echo "That doesn't look like an IPv4 address: $IP" >&2
  usage
fi
if ! printf '%s' "$PORT" | grep -Eq '^[0-9]{1,5}$'; then
  echo "That doesn't look like a port number: $PORT" >&2
  usage
fi
if ! command -v adb >/dev/null 2>&1; then
  echo "adb was not found. Follow the Mac setup steps in docs/phase-1.md first." >&2
  exit 1
fi

SERIAL="$IP:$PORT"
adb connect "$SERIAL" >/dev/null 2>&1
STATE="$(adb devices | tr -d '\r' | awk -v s="$SERIAL" '$1 == s { print $2 }')"
if [ "$STATE" != "device" ]; then
  echo "The TV isn't ready (state: ${STATE:-not connected})." >&2
  echo "Run ./scripts/connect-check.sh $IP $PORT first." >&2
  exit 1
fi

mkdir -p "$OUT_DIR"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$OUT_DIR/scan-$STAMP.txt"

# Run a read-only shell command on the TV, with carriage returns removed.
tv() {
  adb -s "$SERIAL" shell "$@" 2>&1 | tr -d '\r'
}

# Write a titled section to the output file.
section() {
  title="$1"
  shift
  {
    echo
    echo "===== $title ====="
    echo "\$ $*"
    tv "$@"
  } >>"$OUT"
}

echo "Scanning the TV. This is read only and takes about a minute ..."

{
  echo "Android TV makeover: phase 1 read-only scan"
  echo "Saved: $(date '+%Y-%m-%d %H:%M:%S %Z')"
  echo "Nothing on the TV was changed to make this file."
} >"$OUT"

# Build properties. ro.serialno is left out on purpose.
{
  echo
  echo "===== Build properties ====="
} >>"$OUT"
for prop in ro.product.manufacturer ro.product.brand ro.product.model \
  ro.product.device ro.build.version.release ro.build.version.sdk \
  ro.build.id ro.build.display.id ro.build.version.security_patch \
  ro.build.fingerprint; do
  printf '%s=%s\n' "$prop" "$(tv getprop "$prop")" >>"$OUT"
done

# Counts first, so the summary is easy to read.
ALL_COUNT="$(tv pm list packages | grep -c '^package:')"
SYS_COUNT="$(tv pm list packages -s | grep -c '^package:')"
THIRD_COUNT="$(tv pm list packages -3 | grep -c '^package:')"
DIS_COUNT="$(tv pm list packages -d | grep -c '^package:')"
{
  echo
  echo "===== Summary ====="
  echo "Installed packages: $ALL_COUNT"
  echo "System packages: $SYS_COUNT"
  echo "Third-party packages: $THIRD_COUNT"
  echo "Disabled packages: $DIS_COUNT"
} >>"$OUT"

section "Current home launcher" \
  cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
section "All home launchers installed" \
  cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME

section "All packages with APK paths (pm list packages -f)" pm list packages -f
section "System packages (pm list packages -s)" pm list packages -s
section "Third-party packages (pm list packages -3)" pm list packages -3
section "Disabled packages (pm list packages -d)" pm list packages -d
section "Packages including ones removed for this user (pm list packages -u)" pm list packages -u

# Memory: overall RAM lines plus the top of the per-process list.
{
  echo
  echo "===== Memory summary (from dumpsys meminfo) ====="
  tv dumpsys meminfo | awk '
    /^Total [PR]SS by process/ { inproc = 1; n = 0; print; next }
    inproc && /^[[:space:]]*$/ { inproc = 0 }
    inproc && n < 30 { print; n++ }
    /Total RAM:|Free RAM:|Used RAM:|Lost RAM:|ZRAM:/ { print }
  '
} >>"$OUT"

echo "Done. Saved to: $OUT"
echo "Installed: $ALL_COUNT packages ($SYS_COUNT system, $THIRD_COUNT third-party, $DIS_COUNT disabled)."
echo "This file stays on your Mac. Don't commit it to the public repo."
