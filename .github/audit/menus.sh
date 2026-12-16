#!/bin/bash
# Temporary (ci/audit-menus): one walk of AuditMenus. label locale size density font
pkg=io.github.bezeza.kilonova.debug
adb shell pm clear $pkg > /dev/null 2>&1
adb shell wm size reset; adb shell wm density reset
[ "$3" != - ] && adb shell wm size "$3"
[ "$4" != - ] && adb shell wm density "$4"
adb shell settings put system font_scale "$5"
adb shell cmd locale set-app-locales $pkg --locales "$2" || true
runner=$(adb shell pm list instrumentation | grep kilonova | head -1 | sed 's/instrumentation://; s/ .*//' | tr -d '\r')
adb shell am instrument -w -e supernovaDisposable true -e label "$1" -e class com.supernova.launcher.fork.AuditMenus "$runner" > "shots/instrument-$1.txt" 2>&1 || true
adb shell wm size reset; adb shell wm density reset
adb shell settings put system font_scale 1.0
