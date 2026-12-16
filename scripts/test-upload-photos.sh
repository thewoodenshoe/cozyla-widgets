#!/usr/bin/env bash
set -euo pipefail
source scripts/upload-photos.sh
# Synthetic input only. Do not read the user's settings or invoke real adb.
resolve_target() { echo demo; }
COZYLA_DEVICE_IP=
COZYLA_ADB_TARGET=
if photo_target; then exit 1; fi
COZYLA_ADB_TARGET=demo
[[ "$(photo_target)" == demo ]]

work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
sample="$work/test photo.jpg"
printf "demo" > "$sample"
digest="$(shasum -a 256 < "$sample")"
digest="${digest%% *}"
folder=/sdcard/Pictures/CozylaFrame
file="$folder/$digest.jpg"
stage="$folder/.$digest.part"

adb() {
  [[ "$1" == -s && "$2" == demo ]] || return 1
  case "$3 $4" in
    "shell mkdir -p $folder && touch $folder/.nomedia") return 0 ;;
    "shell test -e $file") [[ -f "$work/finished" ]] ;;
    "push $sample")
      [[ "$5" == "$stage" && "$fault" != interrupted ]] || return 1
      echo push >> "$work/pushes" ;;
    "shell sha256sum $stage")
      if [[ "$fault" == corrupt ]]; then echo mismatch; else echo "$digest  $stage"; fi ;;
    "shell mv -n $stage $file && test ! -e $stage") touch "$work/finished" ;;
    *) return 1 ;;
  esac
}
for fault in interrupted corrupt; do
  if upload_photos demo "$sample" >/dev/null; then exit 1; fi
  [[ ! -f "$work/finished" ]]
done
fault=none
result="$(upload_photos demo "$sample" "$sample")"
[[ "$result" == "Added: 1. Already present: 1." ]]
[[ "$(wc -l < "$work/pushes")" -eq 2 ]]
echo "Photo upload checks passed."
