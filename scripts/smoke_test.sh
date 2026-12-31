#!/usr/bin/env bash
# Installs the released APK on the running emulator, opens it in Vietnamese and in English, and fails on a crash (run by CI).
# EXTRA_APK: another APK that must stay installed beside it (the original CarLink).
set -euo pipefail
APK="$1"; PKG="$(sed -n 's/^carlink.applicationId=//p' gradle.properties)"; mkdir -p smoke
if [ -n "${EXTRA_APK:-}" ]; then adb install "$EXTRA_APK"; fi
adb install "$APK"
for lang in vi-VN en-US; do
  adb shell am force-stop "$PKG"
  adb shell cmd locale set-app-locales "$PKG" --user 0 --locales "$lang" || true # Android 13+
  adb logcat -c
  adb shell am start -W -n "$PKG/com.carlink.app.ui.HomeActivity"
  sleep 12 # also the work CarLink puts off until after start-up
  adb exec-out screencap -p > "smoke/$lang.png"
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null && adb pull -q /sdcard/ui.xml "smoke/$lang.xml" || true
  adb logcat -d > "smoke/$lang.log"
  if grep -E "FATAL EXCEPTION|Fatal signal|ANR in" -A12 "smoke/$lang.log" | grep -F "$PKG"; then echo "::error::CarLink crashed ($lang)"; exit 1; fi
  adb shell pidof "$PKG" || { echo "::error::CarLink is not running ($lang)"; exit 1; }
done
adb shell pm list packages | grep -i carlink
