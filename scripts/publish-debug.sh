#!/usr/bin/env bash
# Run from the trusted signing machine after committing the iteration on main.
set -euo pipefail
fail() { echo "$*" >&2; exit 1; }
cd "$(git rev-parse --show-toplevel)"
repo=G-JW/RideTime
case "$(git remote get-url --push origin)" in
  "https://github.com/$repo.git"|"git@github.com:$repo.git") ;;
  *) fail "Unexpected push destination" ;;
esac
[[ $(git branch --show-current) == main ]] || fail "Expected main"
git diff --quiet HEAD -- || fail "Commit tracked changes before publishing"
[[ -z $(git ls-files -o --exclude-standard -- app gradle scripts .github) ]] || fail "Untracked build inputs"
sha=$(git rev-parse HEAD)
version=$(sed -n 's/^versionName=//p' app/version.properties)
code=$(sed -n 's/^versionCode=//p' app/version.properties)
[[ $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ && $code =~ ^[1-9][0-9]*$ ]] || fail "Invalid version"
tag="debug-$version-$code"
apk="RideTime-$version-debug.$code.apk"
tools="${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/35.0.0"
# Public certificate fingerprint shared by the first four test builds.
expected=18a96bbc91ccabfc269882cfd47bb9ee04b5d44b71d49af8aa3d2bac89a181e3
verify_apk() {
  local cert metadata
  cert=$("$tools/apksigner" verify --print-certs "$1")
  [[ $(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' <<< "$cert") == "$expected" &&
     $cert != *"Signer #2 certificate"* ]] || fail "Unexpected debug signer"
  metadata=$("$tools/aapt" dump badging "$1")
  [[ $metadata == "package: name='com.gjw.ridetime.debug' versionCode='$code' versionName='$version' "* &&
     $metadata == *application-debuggable* ]] || fail "Unexpected APK metadata"
}

releases=$(gh api --paginate "repos/$repo/releases?per_page=100" --jq '.[].tag_name')
while IFS= read -r prior; do
  if [[ $prior =~ ^debug-[0-9]+\.[0-9]+\.[0-9]+-([1-9][0-9]*)$ ]]; then
    (( code > BASH_REMATCH[1] )) || fail "Already published or stale versionCode ($prior)"
  fi
done <<< "$releases"
refs=$(gh api "repos/$repo/git/matching-refs/tags/$tag" --jq '.[].ref')
if grep -Fxq "refs/tags/$tag" <<< "$refs"; then fail "Tag exists"; fi

./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest
stage=$(mktemp -d)
cp app/build/outputs/apk/debug/app-debug.apk "$stage/$apk"
verify_apk "$stage/$apk"
(cd "$stage" && shasum -a 256 "$apk" > "$apk.sha256")
notes=(--generate-notes)
if [[ $# -gt 0 ]]; then
  [[ -s $1 ]] || fail "Empty release notes"
  notes=(--notes-file "$1")
fi

git diff --quiet "$sha" -- || fail "Sources changed during build"
git -c credential.helper= -c 'credential.helper=!gh auth git-credential' push origin "$sha:refs/heads/main"
run=""
for attempt in {1..20}; do
  run=$(gh run list -R "$repo" --workflow ci.yml --event push --branch main --commit "$sha" \
    --limit 1 --json databaseId --jq '.[0].databaseId // empty')
  [[ -z $run ]] || break
  sleep 5
done
[[ $run =~ ^[0-9]+$ ]] || fail "No CI run found for $sha"
gh run watch "$run" -R "$repo" --interval 15 --exit-status
[[ $(gh api "repos/$repo/commits/main" --jq .sha) == "$sha" ]] || fail "main advanced"
gh release create "$tag" -R "$repo" --target "$sha" --prerelease --latest=false \
  --title "Ride Time $version · 真机验收 ${code}（Debug）" "${notes[@]}" "$stage/$apk" "$stage/$apk.sha256"

mkdir "$stage/verify"
cd "$stage/verify"
for file in "$apk" "$apk.sha256"; do
  curl -fsSL --retry 3 "https://github.com/$repo/releases/download/$tag/$file" -o "$file"
  cmp "$file" "../$file"
done
shasum -a 256 -c "$apk.sha256"
verify_apk "$apk"
echo "Verified https://github.com/$repo/releases/tag/$tag"
