#!/bin/bash
# Temporary (ci/audit-menus): the light APK's first start in one language, a shot at every screen, pressing on.
loc=$1
pkg=io.github.bezeza.kilonova.stack
out=shots/first-$loc
mkdir -p "$out"
adb shell pm clear $pkg > /dev/null 2>&1
adb shell cmd locale set-app-locales $pkg --locales "$loc" || true
home=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME $pkg | tail -1 | tr -d '\r')
adb shell am start -W -n "$home" > /dev/null 2>&1
for i in $(seq -w 1 18); do
  sleep 5
  adb shell screencap -p /data/local/tmp/fr.png
  adb pull /data/local/tmp/fr.png "$out/$i.png" > /dev/null
  adb shell uiautomator dump /data/local/tmp/ui.xml > /dev/null 2>&1
  adb pull /data/local/tmp/ui.xml "$out/$i.xml" > /dev/null 2>&1 || break
  pick=$(python3 .github/audit/pick.py "$out/$i.xml")
  echo "$i: ${pick:-none}" >> "$out/steps.txt"
  [ -z "$pick" ] && break
  set -- $pick
  adb shell input tap "$1" "$2"
done
