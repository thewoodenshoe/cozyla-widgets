#!/usr/bin/env bash
set -euo pipefail

# Large Android runtime downloads can be throttled on shared CI runners.
# These are test-only files. Never consume an unverified mirror response.
dest="${1:?Specify the test runtime directory}"
mkdir -p "$dest"
fetch() {
  local module="$1" version="$2" sha="$3"
  local jar="$module-$version.jar"
  local path="org/robolectric/$module/$version/$jar"
  local repo
  for repo in https://maven-central.storage-download.googleapis.com/maven2 https://repo.maven.apache.org/maven2; do
    if curl --fail --silent --show-error --max-time 180 "$repo/$path" -o "$dest/$jar.part"; then
      printf '%s  %s\n' "$sha" "$dest/$jar.part" | shasum -a 256 -c -
      mv "$dest/$jar.part" "$dest/$jar"
      return
    fi
  done
  echo "Failed to download $jar" >&2
  exit 1
}

fetch nativeruntime-dist-compat 1.0.18 a6c34d92c990754e5aee076032a36f8e38fcacb5eb878ebe0a324509f3864eef
fetch android-all-instrumented 9-robolectric-4913185-2-i7 dbb1c88987b54cef3132695a1b4d2f4851ba06286a6fa7d15772f98fd1f0cdf7
fetch android-all-instrumented 15-robolectric-13954326-i7 06c4c8602d6db7486266a982bc55834ed6dfebd62a0b88daca204139ecf142cb
fetch android-all-instrumented 14-robolectric-10818077-i7 3fdac2d463f431c6b8d83b9d0ca739e795de75fffedee648c6761bd4bd864701
