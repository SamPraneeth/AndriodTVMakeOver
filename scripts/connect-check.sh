#!/usr/bin/env bash
# connect-check.sh: connect to the TV over Wi-Fi ADB and report the connection state.
# Read only. It changes nothing on the TV.
#
# Usage: ./scripts/connect-check.sh <TV-IP> [port]
#   port defaults to 5555. If you paired with Wireless debugging, use the
#   port shown on the TV's Wireless debugging screen instead.
#
# Works with the bash 3.2 that ships with macOS.

set -u

usage() {
  echo "Usage: $0 <TV-IP> [port]" >&2
  echo "Example: $0 192.168.1.50" >&2
  exit 2
}

[ $# -ge 1 ] && [ $# -le 2 ] || usage
IP="$1"
PORT="${2:-5555}"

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
echo "Connecting to $SERIAL ..."
adb connect "$SERIAL"

# Give the TV a moment to show its "Allow USB debugging?" prompt.
sleep 2

STATE="$(adb devices | tr -d '\r' | awk -v s="$SERIAL" '$1 == s { print $2 }')"
echo
case "$STATE" in
  device)
    MODEL="$(adb -s "$SERIAL" shell getprop ro.product.model | tr -d '\r')"
    RELEASE="$(adb -s "$SERIAL" shell getprop ro.build.version.release | tr -d '\r')"
    echo "Connected. TV model: $MODEL, Android $RELEASE."
    echo "Next: ./scripts/scan.sh $IP $PORT"
    ;;
  unauthorized)
    echo "The TV sees the Mac but hasn't allowed it yet."
    echo "On the TV, choose Allow on the \"Allow USB debugging?\" prompt"
    echo "(tick \"Always allow from this computer\" if you want), then run this again."
    exit 1
    ;;
  offline)
    echo "The TV answered but shows as offline. Run: adb disconnect $SERIAL"
    echo "then run this script again. If it stays offline, restart the TV."
    exit 1
    ;;
  *)
    echo "Couldn't connect to $SERIAL."
    if command -v nc >/dev/null 2>&1; then
      if nc -z -w 3 "$IP" "$PORT" >/dev/null 2>&1; then
        echo "The TV's port $PORT is open, so the network is fine."
        echo "Look at the TV for an \"Allow USB debugging?\" prompt, then run this again."
      else
        echo "The TV isn't accepting connections on port $PORT."
      fi
    fi
    echo "Check that the Mac and the TV are on the same Wi-Fi (not a guest network),"
    echo "the IP is right, and USB debugging is on in Developer options."
    echo "See \"If the connection is refused\" in docs/phase-1.md for what to try next."
    exit 1
    ;;
esac
