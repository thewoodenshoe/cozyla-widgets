#!/bin/bash
set -euo pipefail
umask 077
ROOT="$(cd "$(dirname "$0")" && pwd)"
export PATH="$PATH:/opt/homebrew/bin:/usr/local/bin:$HOME/Library/Android/sdk/platform-tools"
source "$ROOT/scripts/adb-target.sh"
source "$ROOT/scripts/upload-photos.sh"

if ! command -v adb >/dev/null || ! xcrun --find swift >/dev/null 2>&1; then
  echo "Install Android platform tools and the Mac Command Line Tools first."
  exit 1
fi

# Require a configured destination for personal photos, even with one connected device.
target="$(
  cd "$ROOT"
  read_adb_config
  photo_target
)" || {
  echo "No authorized Cozyla found. Check the saved tablet address and turn on Wireless debugging."
  exit 1
}

work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
echo "Choose photos for Pictures/CozylaFrame. Existing photos will stay on the tablet."
swift "$ROOT/scripts/prepare-photos.swift" "$work" "$@"
shopt -s nullglob
photos=("$work"/*.jpg)
if [[ ! -f "$work/0.jpg" ]]; then
  echo "Canceled. Nothing sent."
  exit 0
fi
upload_photos "$target" "${photos[@]}"
echo "In Material Photo Widget, choose My Widgets, the slideshow, then Sync with folder photos."
echo "Turn off Wireless debugging when finished."
