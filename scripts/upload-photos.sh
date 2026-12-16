#!/usr/bin/env bash
# Sourced by the Mac shortcut and the mock transfer tests.
photo_target() {
  [[ -n "${COZYLA_ADB_TARGET:-}" || -n "${COZYLA_DEVICE_IP:-}" ]] || return 1
  resolve_target
}

upload_photos() {
  local target="$1" folder=/sdcard/Pictures/CozylaFrame
  local photo hash file stage remote_hash added=0 skipped=0
  shift
  [[ -n "$target" && "$#" -gt 0 ]] || return 1
  # Use a dedicated folder, outside the camera roll and Android's media index.
  adb -s "$target" shell "mkdir -p $folder && touch $folder/.nomedia" >/dev/null 2>&1 || {
    echo "Cannot create the slideshow folder. Check the tablet connection."
    return 1
  }
  for photo in "$@"; do
    hash="$(shasum -a 256 < "$photo")" || return 1
    hash="${hash%% *}"
    [[ "$hash" =~ ^[a-f0-9]{64}$ ]] || return 1
    file="$folder/$hash.jpg"
    if adb -s "$target" shell "test -e $file" >/dev/null 2>&1; then
      skipped=$((skipped + 1))
      continue
    fi
    # Never let the widget see a partial JPEG. A retry replaces only the staging file.
    stage="$folder/.$hash.part"
    if ! adb -s "$target" push "$photo" "$stage" >/dev/null 2>&1; then
      echo "Upload interrupted after $added new photos. Reconnect and send the same selection again."
      return 1
    fi
    remote_hash="$(adb -s "$target" shell "sha256sum $stage" 2>/dev/null)" || return 1
    if [[ "${remote_hash%% *}" != "$hash" ]] ||
        ! adb -s "$target" shell "mv -n $stage $file && test ! -e $stage" >/dev/null 2>&1; then
      echo "Could not verify the copy. No existing photo was overwritten."
      return 1
    fi
    added=$((added + 1))
  done
  echo "Added: $added. Already present: $skipped."
}
