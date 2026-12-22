#!/usr/bin/env bash
# home-logcat.sh: record what the TV does when Home is pressed or when it starts,
# so a home screen problem can be seen. Read only: it changes nothing on the TV.
#
# Usage:
#   ./scripts/home-logcat.sh live <TV-IP> [port]
#       Clears the TV's log, then records until you press Ctrl+C. Press Home
#       (and open TV Makeover, an app, Home again) while it records.
#   ./scripts/home-logcat.sh boot <TV-IP> [port]
#       Run right after the TV restarts. It reconnects (for up to 3 minutes)
#       and saves everything the TV logged since it started.
#
# Files go to scan-output/ in this folder (git ignores it, so they stay on
# the Mac): the full log and a short "filtered" copy with only the lines
# about home screens, TV Makeover and crashes. Share the filtered copy, after
# a look: logs can hold names of apps and accounts. Port defaults to 5555.
#
# Works with the bash 3.2 that ships with macOS.

set -u

usage() {
  sed -n '2,19p' "$0" | sed 's/^# \{0,1\}//' >&2
  exit 2
}

[ $# -ge 2 ] || usage
MODE="$1"
IP="$2"
PORT="${3:-5555}"
case "$MODE" in live | boot) ;; *) usage ;; esac
printf '%s' "$IP" | grep -Eq '^([0-9]{1,3}\.){3}[0-9]{1,3}$' || { echo "That doesn't look like an IPv4 address: $IP" >&2; exit 2; }
printf '%s' "$PORT" | grep -Eq '^[0-9]{1,5}$' || { echo "That doesn't look like a port number: $PORT" >&2; exit 2; }
command -v adb >/dev/null 2>&1 || { echo "adb isn't installed (see docs/phase-1.md)." >&2; exit 1; }

SERIAL="$IP:$PORT"
OUT_DIR="$(cd "$(dirname "$0")/.." && pwd)/scan-output"
mkdir -p "$OUT_DIR"
STAMP="$(date +%Y%m%d-%H%M%S)"
RAW="$OUT_DIR/home-logcat-$MODE-$STAMP.txt"
FILTERED="$OUT_DIR/home-logcat-$MODE-$STAMP-filtered.txt"
PATTERN='tvmakeover|HomeButtonService|AndroidRuntime|FATAL|am_crash|am_anr|ActivityTaskManager|ActivityManager|am_proc_start|am_proc_died|wm_on_resume|setupwraith|FallbackHome|launcherx|CATEGORY_HOME|AccessibilityManager|BOOT_COMPLETED|user_unlocked|UserController'

connected() {
  [ "$(adb devices | tr -d '\r' | awk -v s="$SERIAL" '$1 == s { print $2 }')" = "device" ]
}

filter() {
  grep -E -i "$PATTERN" "$RAW" >"$FILTERED" || true
  echo
  echo "Saved:"
  echo "  full log:     $RAW"
  echo "  filtered log: $FILTERED ($(wc -l <"$FILTERED" | tr -d ' ') lines)"
}

if [ "$MODE" = "boot" ]; then
  echo "Waiting for the TV to come back (up to 3 minutes)..."
  tries=0
  until connected; do
    adb connect "$SERIAL" >/dev/null 2>&1
    tries=$((tries + 1))
    if [ "$tries" -ge 36 ]; then
      echo "The TV didn't reconnect. Check that USB debugging is still on in Developer options, then run this again." >&2
      exit 1
    fi
    sleep 5
  done
  echo "Connected. Saving the log since the TV started..."
  adb -s "$SERIAL" logcat -d -v threadtime -b main,system,crash,events >"$RAW" 2>&1
  filter
  exit 0
fi

adb connect "$SERIAL" >/dev/null 2>&1
connected || { echo "The TV isn't connected. Run ./scripts/connect-check.sh $IP $PORT first." >&2; exit 1; }
adb -s "$SERIAL" logcat -c
echo "Recording. Press Home on the remote now. Press Ctrl+C here to stop."
trap 'filter; exit 0' INT
adb -s "$SERIAL" logcat -v threadtime -b main,system,crash,events >"$RAW" 2>&1
filter
