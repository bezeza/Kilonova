#!/bin/sh
# Helpers for looking at the launcher on the Android emulator by hand.
# Not a test and not part of CI. Use:  . tools/emu.sh   (then the functions below)
#
#   emu_boot            start the AVD named $AVD (default: tiles) in the background
#   emu_install APK     install a debug APK over the previous one
#   emu_shot NAME       save a screenshot to $OUT/NAME.png ($OUT defaults to the current directory)
#   emu_texts           list the texts on screen with their bounds (uiautomator)
#   emu_tap X Y         tap at pixels
#   emu_drag X1 Y1 X2 Y2 [MS]   drag, slowly by default (700 ms)
#   emu_stop            shut the emulator down
#
# Always talks to emulator-5554, never to a real phone. Do not run it at the same
# time as a gradle build on a small PC.
SDK="${ANDROID_SDK_ROOT:-$HOME/dev-tools/android-sdk}"
ADB="$SDK/platform-tools/adb"
E="$ADB -s emulator-5554"
AVD="${AVD:-tiles}"
OUT="${OUT:-.}"

emu_boot() {
    "$SDK/emulator/emulator" -avd "$AVD" -no-window -no-audio -no-boot-anim -no-snapshot-save -memory 3072 >"$OUT/emu.log" 2>&1 &
    $ADB wait-for-device
    until [ "$($E shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do sleep 2; done
}
emu_install() { $E install -r "$1"; }
emu_shot() { $E exec-out screencap -p >"$OUT/$1.png"; }
emu_texts() {
    $E shell 'uiautomator dump /sdcard/u.xml >/dev/null; cat /sdcard/u.xml' |
        grep -o 'text="[^"]\+"[^>]*bounds="[^"]*"' | sed 's/ resource-id.*bounds=/ /'
}
emu_tap() { $E shell input tap "$1" "$2"; }
emu_drag() { $E shell input swipe "$1" "$2" "$3" "$4" "${5:-700}"; }
emu_stop() { timeout 40 $E emu kill; }
