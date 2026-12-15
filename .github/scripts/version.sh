#!/usr/bin/env bash
set -euo pipefail
pattern='^v[0-9]+\.[0-9]+\.[0-9]+$'
[[ $TAG =~ $pattern ]] || { echo "Check failed at line $LINENO" >&2; exit 1; }
version=$(sed -n 's/^versionName=//p' app/version.properties)
code=$(sed -n 's/^versionCode=//p' app/version.properties)
[[ $TAG == "v$version" && $code =~ ^[1-9][0-9]*$ ]] || { echo "Check failed at line $LINENO" >&2; exit 1; }
git merge-base --is-ancestor HEAD origin/main
[[ $(git rev-parse "refs/tags/$TAG^{commit}") == "$(git rev-parse HEAD)" ]] || { echo "Check failed at line $LINENO" >&2; exit 1; }
# A failed API call must never be interpreted as an empty release list.
releases=$(gh api --paginate "repos/$GITHUB_REPOSITORY/releases?per_page=100" --jq '.[].tag_name')
while IFS= read -r prior; do
  [[ $prior != "$TAG" ]] || { echo 'Release already exists'; exit 1; }
  [[ $prior =~ $pattern ]] || continue
  git merge-base --is-ancestor "refs/tags/$prior" origin/main
  old=$(git show "refs/tags/$prior:app/version.properties" | sed -n 's/^versionCode=//p')
  [[ $old =~ ^[1-9][0-9]*$ && $code -gt $old ]] || { echo "Check failed at line $LINENO" >&2; exit 1; }
done <<< "$releases"
echo "Validated $TAG ($code)"
