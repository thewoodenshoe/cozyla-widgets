#!/usr/bin/env bash
set -euo pipefail
source scripts/adb-target.sh

# Never consult the real adb server or local configuration during a test.
adb() {
  case "$1" in
    devices) printf 'List of devices attached\n%s\n' "$devices" ;;
    mdns) printf 'demo _adb-tls-connect._tcp 203.0.113.5:4321\n' ;;
    connect) return 0 ;;
    *) return 1 ;;
  esac
}

COZYLA_DEVICE_IP=
COZYLA_ADB_TARGET=
devices='demo device'
[[ "$(resolve_target)" == demo ]]
devices='emulator-demo device'
if resolve_target; then exit 1; fi
devices=$'demo device\nemulator-demo device'
if resolve_target; then exit 1; fi
COZYLA_ADB_TARGET=emulator-demo
[[ "$(resolve_target)" == emulator-demo ]]
devices=$'demo device\nemulator-demo offline'
if resolve_target; then exit 1; fi
COZYLA_DEVICE_IP=203.0.113.5
devices='203.0.113.5:4321 device'
COZYLA_ADB_TARGET=203.0.113.6:1234
if resolve_target; then exit 1; fi
COZYLA_ADB_TARGET=203.0.113.5:1234
[[ "$(resolve_target)" == 203.0.113.5:4321 ]]
echo "ADB routing checks passed."
