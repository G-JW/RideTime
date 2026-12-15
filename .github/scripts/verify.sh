#!/usr/bin/env bash
set -euo pipefail
shopt -s nullglob
files=(app/build/outputs/apk/release/*.apk)
[[ ${#files[@]} == 1 ]] || { echo "Check failed at line $LINENO" >&2; exit 1; }
file=${files[0]}
tools="$ANDROID_HOME/build-tools/35.0.0"
cert=$("$tools/apksigner" verify --verbose --print-certs "$file")
normalize() { tr -d '[:space:]:' | tr '[:upper:]' '[:lower:]'; }
signer=$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' <<< "$cert" | normalize)
expected=$(printf '%s' "$ANDROID_SIGNER_SHA256" | normalize)
[[ $expected =~ ^[a-f0-9]{64}$ && $signer == "$expected" ]] || { echo "Check failed at line $LINENO" >&2; exit 1; }
[[ $cert != *"Signer #2 certificate"* && $cert != *"CN=Android Debug"* ]] || { echo "Check failed at line $LINENO" >&2; exit 1; }
code=$(sed -n 's/^versionCode=//p' app/version.properties)
badging=$("$tools/aapt" dump badging "$file")
[[ $badging == "package: name='com.gjw.ridetime' versionCode='$code' versionName='${TAG#v}' "* ]] || { echo "Check failed at line $LINENO" >&2; exit 1; }
[[ $badging != *application-debuggable* ]] || { echo "Check failed at line $LINENO" >&2; exit 1; }
apk="RideTime-$TAG.apk"
cp "$file" "$apk"
sha256sum "$apk" > "$apk.sha256"
sha256sum -c "$apk.sha256"
echo "Verified com.gjw.ridetime $TAG ($code), signer SHA-256 $signer" >> "$GITHUB_STEP_SUMMARY"
cat "$apk.sha256" >> "$GITHUB_STEP_SUMMARY"
