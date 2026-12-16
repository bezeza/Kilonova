#!/usr/bin/env bash
# Temporary, on the ci/final-shots branch only: an emulator walk through the 1.7 candidate. Not for main.
set -u
PKG=io.github.bezeza.kilonova.debug
OUT=shots
mkdir -p "$OUT"
adb wait-for-device
adb root >/dev/null 2>&1; sleep 3
adb shell wm size 720x1600; adb shell wm density 320
LOG="$OUT/log.txt"
{
  ls -la app/build/outputs/apk/debug/ || true
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  adb shell pm clear $PKG
  adb shell pm list packages | grep -i kilonova
  adb shell cmd package set-home-activity $PKG/com.supernova.launcher.LauncherActivity
  adb shell am start -n $PKG/com.supernova.launcher.LauncherActivity
  sleep 5
  adb shell dumpsys window | grep mCurrentFocus
} > "$LOG" 2>&1

shot() { sleep 2; adb exec-out screencap -p > "$OUT/$1.png"; }
texts() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml; }
# tap "$1": a node whose text or content-desc contains it; prints what it did
tap() {
  texts > /tmp/u.xml
  python3 -I - "$1" <<'P'
import re, subprocess, sys
t = open('/tmp/u.xml', encoding='utf-8').read()
for m in re.finditer(r'<node[^>]*>', t):
    n = m.group(0)
    a = re.search(r'\stext="([^"]*)"', n); d = re.search(r'content-desc="([^"]*)"', n)
    b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
    if b and sys.argv[1] in ((a.group(1) if a else '') + '|' + (d.group(1) if d else '')):
        x = (int(b.group(1)) + int(b.group(3))) // 2; y = (int(b.group(2)) + int(b.group(4))) // 2
        subprocess.run(['adb', 'shell', 'input', 'tap', str(x), str(y)]); print('tap', sys.argv[1], x, y); break
else:
    print('NOT FOUND', sys.argv[1])
P
}
hold() {
  texts > /tmp/u.xml
  python3 -I - "$1" <<'P'
import re, subprocess, sys
t = open('/tmp/u.xml', encoding='utf-8').read()
for m in re.finditer(r'<node[^>]*>', t):
    n = m.group(0)
    a = re.search(r'\stext="([^"]*)"', n); d = re.search(r'content-desc="([^"]*)"', n)
    b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
    if b and sys.argv[1] in ((a.group(1) if a else '') + '|' + (d.group(1) if d else '')):
        x = (int(b.group(1)) + int(b.group(3))) // 2; y = (int(b.group(2)) + int(b.group(4))) // 2
        subprocess.run(['adb', 'shell', 'input', 'swipe', str(x), str(y), str(x), str(y), '1000']); print('hold', sys.argv[1], x, y); break
else:
    print('NOT FOUND', sys.argv[1])
P
}

# 1. a new user, in Ukrainian
adb shell input keyevent KEYCODE_HOME; sleep 4
shot 01-language
tap "Українська"; tap "Next"; shot 02-welcome
tap "Оформити"; shot 03-look
tap "Далі"; tap "Далі"; tap "Далі"; tap "Далі"; tap "Далі"; shot 04-final
tap "Зробити"; sleep 3; shot 05-home
tap "Закрити"; sleep 1; shot 06-home-after-news

# 2. the drawer, a tile, the two menus
adb shell input swipe 360 1500 360 300 700; sleep 3
shot 07-drawer
tap "Зрозуміло"; sleep 1
hold "Диск"; shot 08-app-menu-on-tile-icon
adb shell input keyevent KEYCODE_BACK; sleep 1
adb shell input swipe 330 1000 330 1000 1000; shot 09-tile-menu-on-background
adb shell input keyevent KEYCODE_BACK; sleep 1
adb shell input keyevent KEYCODE_HOME

# 3. settings
adb shell am start -n $PKG/com.supernova.launcher.SettingsActivity >/dev/null; sleep 3
shot 10-settings-root
tap "Система й анімації"; shot 11-system-section
adb shell input keyevent KEYCODE_BACK; sleep 1
tap "Іконки й підписи"; sleep 1
for i in 1 2 3 4 5; do adb shell input swipe 360 1400 360 300 300; sleep 1; done
shot 12-popup-menu-page
adb shell input keyevent KEYCODE_BACK; sleep 1
for i in 1 2 3 4; do adb shell input swipe 360 1400 360 300 300; sleep 1; done
tap "Про лаунчер"; sleep 1; shot 13-about
tap "Що нового"; shot 14-whats-new

# 4. large font, the home screen and the drawer
adb shell settings put system font_scale 1.6
adb shell input keyevent KEYCODE_HOME; sleep 3; shot 15-large-font-home
adb shell input swipe 360 1500 360 300 700; sleep 3; shot 16-large-font-drawer
adb shell settings put system font_scale 1.0
exit 0
