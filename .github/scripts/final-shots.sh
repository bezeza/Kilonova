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

# stap "$1": scroll the page down until the text shows, then tap it
stap() {
  for n in 1 2 3 4 5 6 7 8 9 10; do
    if tap "$1" | grep -q '^tap'; then return 0; fi
    adb shell input swipe 360 1300 360 500 400; sleep 1
  done
  echo "NOT FOUND after scrolling: $1"
}
# back to the top of a scrolled page
totop() { for n in 1 2 3 4 5 6 7 8; do adb shell input swipe 360 400 360 1400 200; done; sleep 1; }

# 1. a new user, in English (the wizard's texts are unknown, so log every screen)
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS >/dev/null 2>&1
adb shell input keyevent KEYCODE_HOME; sleep 4
shot 01-language
tap "Next"; sleep 1; shot 02-welcome
tap "Design my home screen"; sleep 2; shot 03-look
for i in 1 2 3 4 5 6 7; do
  texts | python3 -I -c "import re,sys; print(' | '.join(re.findall(r'text=\"([^\"]+)\"', sys.stdin.read())))" >> "$OUT/wizard.txt"
  for w in "Set as my home screen" "Next"; do tap "$w" | grep -q '^tap' && break; done
  sleep 2; shot "04-wizard-$i"
done
sleep 3; shot 05-home
for w in "Close" "Got it" "OK"; do tap "$w" >/dev/null; done; sleep 1; shot 06-home-after-news

# 2. the drawer, a tile, the two menus
adb shell input swipe 360 1500 360 300 700; sleep 3
shot 07-drawer
hold "Drive"; shot 08-app-menu-on-icon
adb shell input keyevent KEYCODE_BACK; sleep 1
adb shell input keyevent KEYCODE_HOME

# 3. settings
adb shell am start -n $PKG/com.supernova.launcher.SettingsActivity >/dev/null; sleep 3
shot 10-settings-root
stap "System and animations"; sleep 1; shot 11-system-section
adb shell input keyevent KEYCODE_BACK; sleep 1; totop
stap "Icons and labels"; sleep 1; stap "menu"; sleep 1; shot 12-popup-menu-page
adb shell input keyevent KEYCODE_BACK; sleep 1; adb shell input keyevent KEYCODE_BACK; sleep 1; totop
stap "About"; sleep 1; shot 13-about
stap "What's new"; sleep 1; shot 14-whats-new
adb shell input swipe 360 1200 360 400 300; sleep 1; shot 14b-whats-new-scrolled

# 4. large font, the home screen and the drawer
adb shell settings put system font_scale 1.6
adb shell input keyevent KEYCODE_HOME; sleep 3; shot 15-large-font-home
adb shell input swipe 360 1500 360 300 700; sleep 3; shot 16-large-font-drawer
adb shell input keyevent KEYCODE_HOME; sleep 2
adb shell input swipe 360 1500 360 300 700; sleep 3; adb shell input swipe 360 1000 360 400 300; sleep 1; shot 17-large-font-drawer-scrolled
adb shell settings put system font_scale 1.0
exit 0
