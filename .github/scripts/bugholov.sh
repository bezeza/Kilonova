#!/usr/bin/env bash
# «Баголов», the pre-release bug hunt, on a throwaway emulator (docs/testing/bugholov.md).
#   bugholov.sh OUT RELEASE_APK BASELINE_APK DEBUG_APK TEST_APK
# RELEASE_APK and BASELINE_APK are R8 release builds signed with one throwaway key, so the
# new one installs over the old one (the last release) like an update. It changes the
# emulator's settings and wipes the app: never point it at a phone in use.
# OUT/summary.md gets the verdict; a line "VERDICT: FAIL" means something needs a look.
set -u
# adb shell reads stdin, which would eat the loops' here-documents.
adb() { command adb "$@" </dev/null; }
OUT=$1 NEW=$2 OLD=$3 DBG=$4 TST=$5
PKG=io.github.bezeza.kilonova
DPKG=$PKG.debug
HOME_ACT=com.supernova.launcher.LauncherActivity
SDK_INT=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
mkdir -p "$OUT"
log() { echo "== $*"; echo "$(date +%T) $*" >>"$OUT/steps.txt"; adb shell log -t BUGHOLOV "\"$*\"" >/dev/null 2>&1; }
shot() { adb exec-out screencap -p >"$OUT/$1.png" 2>/dev/null; }
alive() { adb shell pidof "$1" >/dev/null 2>&1; }
HERE=$(cd "$(dirname "$0")" && pwd)
dump() { adb shell 'uiautomator dump /sdcard/u.xml >/dev/null 2>&1; cat /sdcard/u.xml' 2>/dev/null; }
texts() { dump | grep -o 'text="[^"]\+"' | sed 's/^text="//; s/"$//' >"$OUT/$1.txt"; }
# Tap the first of the wanted nodes on screen (text:Label or id:viewId); false if none is.
tap() {
  local at; at=$(dump | python3 "$HERE/bugholov_tap.py" "$@")
  [ -n "$at" ] || return 1
  adb shell input tap $at; sleep 2
}
on_home() { dump | grep -q ":id/workspacePager"; }
# Home with the drawer closed: on the home screen the Home key can open the drawer.
settle_home() {
  local i
  for i in 1 2 3; do
    dump | grep -q ":id/drawerSheet" || return 0
    adb shell input keyevent KEYCODE_BACK; sleep 2
  done
}
# Tap the first wanted node in an earlier dump ($1), without dumping again.
tap_in() {
  local xml=$1 at; shift
  at=$(printf '%s' "$xml" | python3 "$HERE/bugholov_tap.py" "$@")
  [ -n "$at" ] || return 1
  adb shell input tap $at; sleep 2
}
# The first run a person goes through: the language, then the wizard skipped, then the
# "what's new" card closed. Ends on the home screen, or says it didn't get there.
first_run() {
  local i xml
  for i in $(seq 1 15); do
    xml=$(dump)
    if grep -q 'text="Choose a language"' <<<"$xml"; then
      tap_in "$xml" text:English; tap text:Next || tap id:onboardingNext
    elif grep -q ':id/workspacePager' <<<"$xml"; then
      tap_in "$xml" text:Close || return 0
    else
      # The welcome page lies over the wizard, whose Skip is in the tree behind it: its own button first.
      tap_in "$xml" id:welcomeGetStarted id:onboardingSkip text:Skip text:Done text:Close id:onboardingNext text:Next ||
        adb shell input keyevent KEYCODE_BACK
    fi
    sleep 2
  done
  on_home
}
PROBLEMS=()
problem() { PROBLEMS+=("$*"); log "PROBLEM: $*"; }
home_is() {
  adb shell cmd package set-home-activity "$1/$HOME_ACT" >/dev/null 2>&1
  adb shell input keyevent KEYCODE_HOME; sleep 3
}
crashes() { # count of crash/ANR lines for a package so far
  adb logcat -d -b crash 2>/dev/null | grep -c "Process: $1" || true
}
screen_default() {
  adb shell wm size reset; adb shell wm density reset
  adb shell settings put system font_scale 1.0
  adb shell settings put system accelerometer_rotation 0
  adb shell settings put system user_rotation 0
  adb shell cmd uimode night no >/dev/null 2>&1
  adb shell settings put global always_finish_activities 0
}
# name size density font night rotation
screen() {
  screen_default
  [ "$2" != - ] && adb shell wm size "$2"
  [ "$3" != - ] && adb shell wm density "$3"
  adb shell settings put system font_scale "$4"
  [ "$5" = dark ] && adb shell cmd uimode night yes >/dev/null 2>&1
  adb shell settings put system user_rotation "$6"
  sleep 2
}
monkey() { # pkg seed events name
  log "monkey $4 seed $2"
  adb shell monkey -p "$1" -s "$2" --throttle 70 --pct-syskeys 4 --pct-appswitch 3 \
    --ignore-crashes --ignore-timeouts --ignore-security-exceptions --monitor-native-crashes \
    -v "$3" >"$OUT/monkey-$4.txt" 2>&1
  grep -E "CRASH|NOT RESPONDING|Monkey aborted|Events injected" "$OUT/monkey-$4.txt" | head -20 >>"$OUT/steps.txt"
  adb shell cmd statusbar collapse >/dev/null 2>&1
}

adb shell settings put global hide_error_dialogs 1
adb shell settings put secure show_first_crash_dialog_dev_option 0 2>/dev/null
adb logcat -c; adb logcat -b crash -c 2>/dev/null
adb logcat -v threadtime >"$OUT/logcat.txt" 2>&1 &
LOGCAT=$!
log "sdk $SDK_INT"

# 1. The update a user gets: 1.5 in use, then the new build over it.
log "install 1.5"
adb install -r "$OLD" >"$OUT/install-old.txt" 2>&1
home_is $PKG
shot 01-old-first-start; texts 01-old-first-start
first_run || problem "the last release's first run didn't reach the home screen"
monkey $PKG 15 800 old-1.5
adb shell input keyevent KEYCODE_HOME; sleep 2; settle_home
shot 02-old-home; texts 02-old-home
log "update to new"
adb install -r "$NEW" >"$OUT/install-new.txt" 2>&1; cat "$OUT/install-new.txt" >>"$OUT/steps.txt"
grep -q Success "$OUT/install-new.txt" || problem "the new build didn't install over the last release"
home_is $PKG; sleep 3
tap text:Close >/dev/null 2>&1 # the "what's new" card
settle_home
shot 03-after-update; texts 03-after-update
alive $PKG || problem "not running after the update"
grep -qx "Choose a language" "$OUT/03-after-update.txt" && problem "after the update the first run started again"
on_home || problem "after the update the home screen didn't come back"
# The icons' labels on the home screen before and after (a monkey may have moved some).
comm -3 <(sort -u "$OUT/02-old-home.txt") <(sort -u "$OUT/03-after-update.txt") >"$OUT/update-label-diff.txt"

# 2. A new user: data cleared, first start with the language screen and the wizard.
log "fresh start"
adb shell pm clear $PKG >/dev/null
home_is $PKG
shot 04-fresh-first-screen; texts 04-fresh-first-screen
adb shell input keyevent KEYCODE_BACK; sleep 2; shot 05-fresh-after-back

# 3. The release build under a monkey in several screens. Notification access is on and a few
#    notifications sit in the shade, so badges and the notification menu get work too.
adb shell cmd notification allow_listener $PKG/com.supernova.launcher.notification.SupernovaNotificationListener 2>/dev/null
for i in 1 2 3; do adb shell cmd notification post -S bigtext -t "Тест $i" "bh$i" "Повідомлення номер $i для значків" >/dev/null 2>&1; done
[ "$SDK_INT" -ge 33 ] && adb shell cmd locale set-app-locales $PKG --locales uk >/dev/null 2>&1
SEED=100
while read -r name size dens font night rot events; do
  [ -z "$name" ] && continue
  screen "$name" "$size" "$dens" "$font" "$night" "$rot"
  home_is $PKG
  shot "10-$name-start"
  SEED=$((SEED + 1)); monkey $PKG $SEED "$events" "$name"
  home_is $PKG; shot "11-$name-end"
  alive $PKG || problem "not running after the monkey run $name"
done <<'EOF'
phone-light - - 1.0 light 0 2500
phone-dark - - 1.0 dark 0 2000
old-eyes - 500 1.3 light 0 2000
small 720x1280 320 1.0 light 0 2000
tablet-land 1600x2560 320 1.0 dark 1 2000
EOF
# Don't keep activities: every screen is rebuilt from its saved state.
screen_default; adb shell settings put global always_finish_activities 1
home_is $PKG; monkey $PKG 200 1500 dont-keep-activities
adb shell settings put global always_finish_activities 0

# 4. Process death: Settings open, the process killed in the background, then back.
log "process death in Settings"
adb shell am start -n $PKG/com.supernova.launcher.SettingsLauncherAlias >/dev/null; sleep 3
shot 20-settings-before-kill
adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 2
adb shell am kill $PKG; sleep 1
alive $PKG && log "note: still running after am kill"
adb shell input keyevent KEYCODE_BACK; sleep 4
shot 21-settings-after-kill
log "low memory"
adb shell am send-trim-memory $PKG RUNNING_CRITICAL >/dev/null 2>&1
home_is $PKG; shot 22-after-trim
adb shell dumpsys meminfo $PKG >"$OUT/meminfo.txt" 2>&1
adb shell dumpsys gfxinfo $PKG >"$OUT/gfxinfo.txt" 2>&1

# 5. The debug build's tour, one run per screen, then a power user's settings.
log "tour"
adb install -r -t "$DBG" >/dev/null 2>&1
adb install -r -t "$TST" >/dev/null 2>&1
RUNNER=$(adb shell pm list instrumentation | grep "$DPKG" | head -1 | sed 's/instrumentation://; s/ .*//' | tr -d '\r')
tour() { # label locale [profile]
  log "tour $1"
  # From Android 13 the system holds the app's language.
  [ "$SDK_INT" -ge 33 ] && adb shell cmd locale set-app-locales $DPKG --locales "$2" >/dev/null 2>&1
  adb shell am instrument -w -e bugholov true -e supernovaDisposable true -e label "$1" -e locale "$2" \
    ${3:+-e profile $3} -e class com.supernova.launcher.fork.BugholovTour "$RUNNER" >"$OUT/tour-$1.txt" 2>&1
  tail -5 "$OUT/tour-$1.txt" >>"$OUT/steps.txt"
  grep -q "^OK (" "$OUT/tour-$1.txt" || problem "tour $1: $(grep -m1 -A3 'problems in\|Exception\|Error' "$OUT/tour-$1.txt" | tr '\n' ' ' | cut -c1-300)"
}
while read -r name size dens font night rot loc prof; do
  [ -z "$name" ] && continue
  screen "$name" "$size" "$dens" "$font" "$night" "$rot"
  tour "$name" "$loc" "${prof#-}"
done <<'EOF'
uk-light - - 1.0 light 0 uk -
ru-dark - - 1.0 dark 0 ru -
en-old-eyes - 500 1.3 light 0 en -
uk-small 720x1280 320 1.0 light 0 uk -
uk-tablet-land 1600x2560 320 1.0 dark 1 uk -
pseudo-rtl - - 1.0 light 0 ar-XB -
power-uk - - 1.0 light 0 uk power
power-small-dark 720x1280 320 1.0 dark 0 uk power
power-tablet-land 1600x2560 320 1.0 light 1 ru power
EOF
screen_default
adb pull /data/local/tmp/bugholov "$OUT/tour" >/dev/null 2>&1

# 6. On the oldest Android the app supports, the whole instrumented suite too.
if [ "$SDK_INT" -le 29 ]; then
  log "instrumented suite"
  # The tours leave their language and settings behind; the suite starts from a clean app.
  adb shell pm clear $DPKG >/dev/null 2>&1
  adb shell am instrument -w -e supernovaDisposable true -e notClass com.supernova.launcher.fork.BugholovTour \
    "$RUNNER" >"$OUT/suite.txt" 2>&1
  tail -15 "$OUT/suite.txt" >>"$OUT/steps.txt"
  grep -q "^OK (" "$OUT/suite.txt" || problem "instrumented suite on API $SDK_INT: $(grep -E '^[0-9]+\) ' "$OUT/suite.txt" | tr '\n' ' ' | cut -c1-400)"
fi

kill $LOGCAT 2>/dev/null
adb logcat -d -b crash >"$OUT/crash.txt" 2>&1
grep -nE "FATAL EXCEPTION|ANR in|Process: io.github|StrictMode|E AndroidRuntime" "$OUT/logcat.txt" | head -300 >"$OUT/errors.txt"
adb root >/dev/null 2>&1 && sleep 2 && adb pull /data/anr "$OUT/anr" >/dev/null 2>&1
CRASHES=$(grep -c "Process: io.github.bezeza" "$OUT/crash.txt" || true)
ANRS=$(grep -c "ANR in io.github.bezeza" "$OUT/logcat.txt" || true)
[ "$CRASHES" -gt 0 ] && problem "$CRASHES crash(es) in the crash log (crash.txt)"
[ "$ANRS" -gt 0 ] && problem "$ANRS ANR(s) in the log"
{
  echo "## Bugholov, API $SDK_INT"
  echo
  echo "- crashes: $CRASHES, ANRs: $ANRS"
  echo "- monkey events: $(grep -h 'Events injected' "$OUT"/monkey-*.txt | awk -F: '{s+=$2} END {print s+0}')"
  echo "- home labels that differ across the update: $(wc -l <"$OUT/update-label-diff.txt")"
  # "TOTAL PSS:" from Android 10 on, a bare "TOTAL:" before it.
  echo "- memory after the run: $(grep -m1 -E 'TOTAL PSS:|^ *TOTAL:' "$OUT/meminfo.txt" | awk -F: '{split($2, a, " "); print a[1]}') KB PSS"
  if [ ${#PROBLEMS[@]} -eq 0 ]; then
    echo; echo "VERDICT: OK"
  else
    echo; printf -- '- %s\n' "${PROBLEMS[@]}"; echo; echo "VERDICT: FAIL"
  fi
} >"$OUT/summary.md"
log "done"
exit 0
