#!/usr/bin/env bash
# Checks the signed release APKs and copies them to dist/ under their release names (run by CI).
set -euo pipefail
die() { echo "::error::$*" >&2; exit 1; }
VERSION="$1"; OUT=app/build/outputs/apk/release
prop() { sed -n "s/^$1=//p" gradle.properties; }
norm() { tr -d ': \n' | tr 'A-F' 'a-f'; }
PIN="$(prop carlink.releaseCertSha256 | norm)"
TOOLS="$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1)"
rm -rf dist; mkdir dist
for abi in universal arm64-v8a armeabi-v7a x86; do
  apk="$OUT/app-$abi-release.apk"; [ -f "$apk" ] || die "no APK at $apk"
  signer="$("${TOOLS}apksigner" verify --print-certs "$apk" | sed -n 's/.*certificate SHA-256 digest: //p' | sort -u | norm)"
  [ "$signer" = "$PIN" ] || die "$abi: signed with '$signer', not the key in gradle.properties"
  badging="$("${TOOLS}aapt2" dump badging "$apk")"
  grep -q "^package: name='$(prop carlink.applicationId)' .*versionName='$VERSION'" <<<"$badging" || die "$abi: wrong package or version"
  if grep -q '^application-debuggable' <<<"$badging"; then die "$abi: debuggable"; fi
  # Upstream's 1.0.0-1.0.7 carried the signing key inside the APK. Never here.
  if unzip -l "$apk" | grep -iE '\.(jks|keystore|p12)$|signing\.env$|assets/release/'; then die "$abi: signing material inside the APK"; fi
  name="CarLink-$VERSION$([ $abi = universal ] || echo "-$abi").apk"
  cp "$apk" "dist/$name"
done
(cd dist && sha256sum "CarLink-$VERSION.apk" > "CarLink-$VERSION.apk.sha256" && ls -l)
