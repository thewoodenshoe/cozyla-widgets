#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

source scripts/adb-target.sh
read_adb_config

WIDGET_ID="${1:-clock}"

case "$WIDGET_ID" in
  clock|calendar|quote|chores|chore-wheel|countdown|timer|weather|photos|photo-frame)
    ;;
  *)
    echo "Unknown widget: $WIDGET_ID"
    echo "Available widgets: clock, calendar, quote, chores, countdown, weather, photos"
    exit 64
    ;;
esac

scripts/verify-android.sh

if ! INSTALL_TARGET="$(resolve_target)"; then
  echo "No unambiguous authorized tablet. Check adb devices -l and set COZYLA_ADB_TARGET to the current device or debug address." >&2
  exit 1
fi

adb -s "$INSTALL_TARGET" install -r app/build/outputs/apk/debug/app-debug.apk
adb -s "$INSTALL_TARGET" shell am start -W -n com.cozyla.widgets/.MainActivity >/dev/null
adb -s "$INSTALL_TARGET" shell input keyevent HOME

echo "Installed the shared Cozyla Widgets APK. Check '$WIDGET_ID' on the home screen or add it from Widgets."
