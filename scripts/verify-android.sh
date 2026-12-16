#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."
scripts/check-repo-privacy.sh
bash scripts/test-repo-privacy.sh
bash scripts/test-adb-target.sh
bash scripts/test-upload-photos.sh
./gradlew checkWidgetCatalog testDebugUnitTest lintDebug assembleDebug "$@"
