#!/usr/bin/env bash
# rollback.sh: bring back apps and Google's home screen on the TV.
#
# Dry run by default: it prints what it would do and changes nothing.
# Add --apply to actually run the commands.
#
# Usage:
#   ./scripts/rollback.sh [options] <TV-IP> [package ...]
#
# Options:
#   --apply                 Run the commands. Without this, it's a dry run.
#   --home                  Make Google TV's home screen the home launcher again:
#                           turns Google TV setup (setupwraith) and home (launcherx)
#                           back on, turns off TV Makeover's Home button helper,
#                           puts TV Makeover's auto-start permission back to the
#                           TV's default (if it was changed for the helper),
#                           sets Google TV as home and presses Home.
#   --home-component C      Use this launcher component (package/activity) for --home,
#                           for example the "Current home launcher" line of a scan file.
#                           Without it, the script asks the TV for Google TV's home activity.
#   --from-file F           Also restore every package listed in F (one per line,
#                           "package:" prefixes and # comments allowed).
#   --port N                ADB port (default 5555).
#
# For each package it re-installs it for the TV's user if it was removed
# (cmd package install-existing) and then re-enables it (pm enable --user 0).
#
# Works with the bash 3.2 that ships with macOS.

set -u

GOOGLE_HOME_PKG="com.google.android.apps.tv.launcherx"
# Google TV's setup app. It also holds a fallback home screen; if it was turned
# off, Google TV can boot to a blank screen, so --home always turns it back on.
GOOGLE_SETUP_PKG="com.google.android.tungsten.setupwraith"
# TV Makeover's Home button helper (an accessibility service). --home turns it off,
# so Home goes to Google TV again. Other accessibility services are left as they are.
HELPER="com.sampraneeth.tvmakeover/com.sampraneeth.tvmakeover.system.HomeButtonService"
HELPER_SHORT="com.sampraneeth.tvmakeover/.system.HomeButtonService"
TV_MAKEOVER_PKG="com.sampraneeth.tvmakeover"

usage() {
  sed -n '2,26p' "$0" | sed 's/^# \{0,1\}//' >&2
  exit 2
}

APPLY=0
HOME_RESTORE=0
HOME_COMPONENT=""
FROM_FILE=""
PORT=5555
IP=""
PACKAGES=""

valid_pkg() {
  printf '%s' "$1" | grep -Eq '^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$'
}

add_pkg() {
  if ! valid_pkg "$1"; then
    echo "Not a valid package name, skipped: $1" >&2
    return
  fi
  case " $PACKAGES " in
    *" $1 "*) ;;
    *) PACKAGES="$PACKAGES $1" ;;
  esac
}

while [ $# -gt 0 ]; do
  case "$1" in
    --apply) APPLY=1 ;;
    --home) HOME_RESTORE=1 ;;
    --home-component)
      [ $# -ge 2 ] || usage
      HOME_COMPONENT="$2"
      shift
      ;;
    --from-file)
      [ $# -ge 2 ] || usage
      FROM_FILE="$2"
      shift
      ;;
    --port)
      [ $# -ge 2 ] || usage
      PORT="$2"
      shift
      ;;
    -h | --help) usage ;;
    -*)
      echo "Unknown option: $1" >&2
      usage
      ;;
    *)
      if [ -z "$IP" ]; then
        IP="$1"
      else
        add_pkg "$1"
      fi
      ;;
  esac
  shift
done

[ -n "$IP" ] || usage
if ! printf '%s' "$IP" | grep -Eq '^([0-9]{1,3}\.){3}[0-9]{1,3}$'; then
  echo "That doesn't look like an IPv4 address: $IP" >&2
  usage
fi
if ! printf '%s' "$PORT" | grep -Eq '^[0-9]{1,5}$'; then
  echo "That doesn't look like a port number: $PORT" >&2
  usage
fi
if [ -n "$HOME_COMPONENT" ]; then
  if ! printf '%s' "$HOME_COMPONENT" | grep -Eq '^[A-Za-z][A-Za-z0-9_.]*/[A-Za-z0-9_.$]+$'; then
    echo "That doesn't look like a component (package/activity): $HOME_COMPONENT" >&2
    exit 2
  fi
fi

if [ -n "$FROM_FILE" ]; then
  if [ ! -r "$FROM_FILE" ]; then
    echo "Can't read $FROM_FILE" >&2
    exit 1
  fi
  while IFS= read -r line || [ -n "$line" ]; do
    line="$(printf '%s' "$line" | tr -d '\r' | sed -e 's/#.*//' -e 's/^package://' -e 's/^[[:space:]]*//' -e 's/[[:space:]]*$//')"
    # pm list packages -f lines look like package:/path/base.apk=name; keep the name.
    case "$line" in
      */*=*) line="${line##*=}" ;;
    esac
    [ -n "$line" ] && add_pkg "$line"
  done <"$FROM_FILE"
fi

if [ -z "$PACKAGES" ] && [ "$HOME_RESTORE" -eq 0 ]; then
  echo "Nothing to do: give package names, --from-file, or --home." >&2
  usage
fi

SERIAL="$IP:$PORT"
CONNECTED=0
if command -v adb >/dev/null 2>&1; then
  adb connect "$SERIAL" >/dev/null 2>&1
  STATE="$(adb devices | tr -d '\r' | awk -v s="$SERIAL" '$1 == s { print $2 }')"
  [ "$STATE" = "device" ] && CONNECTED=1
fi

if [ "$APPLY" -eq 1 ] && [ "$CONNECTED" -ne 1 ]; then
  echo "The TV isn't connected, so nothing was run." >&2
  echo "Run ./scripts/connect-check.sh $IP $PORT first." >&2
  exit 1
fi

if [ "$APPLY" -eq 1 ]; then
  echo "APPLY mode: these commands will run on the TV."
else
  echo "DRY RUN: nothing will change. Add --apply to run these commands."
  [ "$CONNECTED" -eq 1 ] || echo "(The TV isn't connected, so this shows the plan without checking the TV.)"
fi
echo

tv() {
  adb -s "$SERIAL" shell "$@" 2>&1 | tr -d '\r'
}

FAILED=0

# Run (or print) one command on the TV.
step() {
  echo "  adb shell $*"
  if [ "$APPLY" -eq 1 ]; then
    result="$(tv "$@")"
    [ -n "$result" ] && printf '    %s\n' "$result"
    case "$result" in
      *Exception* | *Error* | *rror:* | *"Unknown package"* | *"not found"*)
        echo "    ^ this step failed"
        FAILED=1
        ;;
    esac
  fi
}

# True if the package is installed for user 0 (pm path prints a path).
installed_for_user() {
  tv pm path --user 0 "$1" | grep -q '^package:'
}

restore_pkg() {
  pkg="$1"
  echo "$pkg"
  if [ "$CONNECTED" -eq 1 ]; then
    if installed_for_user "$pkg"; then
      echo "  (installed for this user)"
    elif tv pm list packages -u | grep -qx "package:$pkg"; then
      echo "  (removed for this user, so it gets re-installed from the system image)"
      step cmd package install-existing --user 0 "$pkg"
    else
      echo "  (not on this TV at all, so it can't be restored; skipped)"
      return
    fi
  else
    echo "  (if it was removed for this user:)"
    step cmd package install-existing --user 0 "$pkg"
  fi
  step pm enable --user 0 "$pkg"
}

for pkg in $PACKAGES; do
  restore_pkg "$pkg"
  echo
done

# Remove TV Makeover's helper from the enabled accessibility services, keeping any others.
helper_off() {
  echo "TV Makeover Home button helper"
  if [ "$CONNECTED" -ne 1 ]; then
    echo "  (if it's on: removed from the TV's enabled accessibility services, others kept)"
    return
  fi
  current="$(tv settings get secure enabled_accessibility_services)"
  case "$current" in
    *tvmakeover*) ;;
    *)
      echo "  (already off)"
      return
      ;;
  esac
  kept="$(printf '%s' "$current" | tr ':' '\n' | grep -v -x -e "$HELPER" -e "$HELPER_SHORT" | grep -v '^$' | paste -s -d ':' -)"
  if [ -z "$kept" ]; then
    step settings delete secure enabled_accessibility_services
  else
    step settings put secure enabled_accessibility_services "$kept"
  fi
}

# Some TVs (TCL) stop the helper from starting unless TV Makeover may auto start
# (app op APP_AUTO_START). If it was set to allow for the helper, put it back to
# the TV's default. TVs without that setting are left alone.
auto_start_default() {
  echo "TV Makeover auto start (TCL)"
  if [ "$CONNECTED" -ne 1 ]; then
    echo "  (if it was changed: adb shell cmd appops set $TV_MAKEOVER_PKG APP_AUTO_START default)"
    return
  fi
  current="$(tv cmd appops get "$TV_MAKEOVER_PKG" APP_AUTO_START 2>&1)"
  case "$current" in
    *"APP_AUTO_START: allow"*) step cmd appops set "$TV_MAKEOVER_PKG" APP_AUTO_START default ;;
    *APP_AUTO_START*) echo "  (already the TV's default)" ;;
    *) echo "  (this TV doesn't have that setting, or TV Makeover isn't installed)" ;;
  esac
}

if [ "$HOME_RESTORE" -eq 1 ]; then
  echo "Google TV setup"
  restore_pkg "$GOOGLE_SETUP_PKG"
  echo
  helper_off
  echo
  auto_start_default
  echo
  echo "Google TV home screen"
  restore_pkg "$GOOGLE_HOME_PKG"
  if [ -z "$HOME_COMPONENT" ] && [ "$CONNECTED" -eq 1 ]; then
    HOME_COMPONENT="$(tv cmd package resolve-activity --brief --user 0 \
      -a android.intent.action.MAIN -c android.intent.category.HOME "$GOOGLE_HOME_PKG" |
      grep '/' | tail -n 1)"
  fi
  if [ -z "$HOME_COMPONENT" ]; then
    if [ "$CONNECTED" -eq 1 ]; then
      echo "  Couldn't find Google TV's home activity. Run again with" >&2
      echo "  --home-component, using the 'Current home launcher' line from your first scan." >&2
      FAILED=1
    else
      echo "  adb shell cmd package set-home-activity --user 0 <Google TV home activity, looked up on the TV>"
      echo "  adb shell input keyevent KEYCODE_HOME"
    fi
  else
    step cmd package set-home-activity --user 0 "$HOME_COMPONENT"
    step input keyevent KEYCODE_HOME
  fi
  echo
fi

if [ "$APPLY" -eq 1 ]; then
  if [ "$FAILED" -eq 0 ]; then
    echo "Done. Check the TV: press Home on the remote and open any restored app."
  else
    echo "Some steps failed (marked above). Nothing else was changed."
    exit 1
  fi
else
  echo "Dry run finished. Nothing changed."
fi
