#!/usr/bin/env bash
set -euo pipefail

# Exercise real Git metadata without touching the checkout or the user's identity.
checker="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/check-repo-privacy.sh"
fixture="$(mktemp -d)"
trap 'rm -rf -- "$fixture"' EXIT
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE
export GIT_CONFIG_GLOBAL=/dev/null
export GIT_AUTHOR_NAME=Test GIT_COMMITTER_NAME=Test
export GIT_AUTHOR_EMAIL=demo@example.invalid GIT_COMMITTER_EMAIL=demo@example.invalid
unsafe="demo@invalid.test"

for role in author committer; do
  repo="$fixture/$role"
  git init -q "$repo"
  mkdir "$repo/scripts"
  cp "$checker" "$repo/scripts/"
  cd "$repo"
  git add scripts/check-repo-privacy.sh
  git commit -qm "Safe identity"
  bash scripts/check-repo-privacy.sh --history >/dev/null
  if [[ "$role" == author ]]; then
    GIT_AUTHOR_EMAIL="$unsafe" git commit -q --allow-empty -m "Invalid author"
  else
    GIT_COMMITTER_EMAIL="$unsafe" git commit -q --allow-empty -m "Invalid committer"
  fi
  if report="$(bash scripts/check-repo-privacy.sh --history)"; then
    echo "Unexpectedly accepted invalid $role"
    exit 1
  fi
  [[ "$report" == *"Non-noreply $role email:"* && "$report" != *"$unsafe"* ]]
done
echo "Privacy identity checks passed."
