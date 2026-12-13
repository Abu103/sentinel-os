#!/usr/bin/env bash
# Prints the notes for a release: `beta` for a build of a branch, `tag` for a v* release.
# A tagged release uses docs/releases/<tag>.md when it exists, otherwise the list of changes.
set -euo pipefail
repo="https://github.com/$GITHUB_REPOSITORY" sha=${GITHUB_SHA::7} tag=${TAG:-$GITHUB_REF_NAME}
# a version lists changes since the last version; a beta, since the last build of any kind
if [ "$1" = tag ]; then prev=$(git describe --tags --match 'v*' --exclude '*-preview*' --exclude '*-beta*' --abbrev=0 HEAD^ 2>/dev/null || true)
# (a beta being updated in place looks past its own tag)
else prev=$(git describe --tags --match 'v*' --exclude "${INTO:-none}" --abbrev=0 HEAD^ 2>/dev/null || true); fi

changes() {
  # user-facing commits only: ci, docs, build and test commits are left out
  local list n
  list=$(git log --no-merges --format='- %s (%h)' "${prev:+$prev..}HEAD" | grep -Ev '^- ((ci|docs|build|test):|Update |Merge )' || true)
  n=$(grep -c . <<<"$list" || true)
  head -n 20 <<<"$list"
  if [ "$n" -gt 20 ]; then echo "- …and $((n - 20)) more"; fi
}
link() { if [ -n "$prev" ]; then echo; echo "[Every change since $prev]($repo/compare/$prev...$sha)"; fi; }

if [ "$1" = tag ]; then
  if [ -f "docs/releases/$tag.md" ]; then cat "docs/releases/$tag.md"
  else echo "### Changes${prev:+ since $prev}"; echo; changes; fi
else
  echo "**Beta build** · \`$GITHUB_REF_NAME\` at $sha"
  echo
  echo "Every change lands here first, before it ships in a Saturday release. Expect rough edges."
  echo
  if [ -n "$prev" ]; then echo "### New since $prev"; else echo "### Recent changes"; fi
  echo
  changes
fi
link
cat <<'TXT'

### Install
Download the APK below and open it on your phone. It installs over an older copy as an update and keeps your settings.

Or get it on [Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=sentinel-os).

If a permission switch is greyed out in Android settings, open **App info → ⋮ → Allow restricted settings**, then try again.
TXT
