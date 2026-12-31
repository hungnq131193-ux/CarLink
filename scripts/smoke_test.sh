#!/usr/bin/env bash
# Installs the released APK on the running emulator, opens it with the system in English and in Vietnamese, and
# fails on a crash or when CarLink does not follow the system's language (run by CI).
# EXTRA_APK: another APK that must stay installed beside it (the original CarLink).
set -euo pipefail
APK="$1"; PKG="$(sed -n 's/^carlink.applicationId=//p' gradle.properties)"; mkdir -p smoke
die() { echo "::error::$*"; exit 1; }
language() { # restarts Android's system with this language
  adb root; adb wait-for-device
  adb shell "setprop persist.sys.locale $1; setprop sys.boot_completed 0; stop; sleep 2; start"
  for _ in $(seq 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && sleep 8 && return; sleep 2; done
  die "Android did not come back with $1"
}
if [ -n "${EXTRA_APK:-}" ]; then adb install "$EXTRA_APK"; fi
adb install "$APK"
for lang in en-US vi-VN; do
  [ "$lang" = en-US ] || language "$lang"
  adb logcat -c
  adb shell am start -W -n "$PKG/com.carlink.app.ui.HomeActivity"
  sleep 12 # also the work CarLink puts off until after start-up
  adb exec-out screencap -p > "smoke/$lang.png"
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null; adb pull /sdcard/ui.xml "smoke/$lang.xml"
  adb logcat -d > "smoke/$lang.log"
  if grep -E "FATAL EXCEPTION|Fatal signal|ANR in" -A12 "smoke/$lang.log" | grep -F "$PKG"; then die "CarLink crashed ($lang)"; fi
  [ -n "$(adb shell pidof "$PKG")" ] || die "CarLink is not running ($lang)"
done
start() { sed -n 's/.*name="carlink_setup_welcome_start">\([^<]*\)<.*/\1/p' "app/src/main/res/$1/carlink_strings_setup.xml"; }
grep -qF "$(start values)" smoke/en-US.xml || die "the first screen is not in English"
grep -qF "$(start values-vi)" smoke/vi-VN.xml || die "the first screen is not in Vietnamese"
adb shell pm list packages | grep -i carlink
