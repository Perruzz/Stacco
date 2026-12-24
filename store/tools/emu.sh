#!/bin/zsh
# Helpers to stage the store-assets emulator (stacco_store, rooted google_apis image).
# Usage: L=it; source emu.sh, then e.g. `load fixed_working 2026-12-16T15:37:00`.
zmodload zsh/mathfunc
ADB=~/Library/Android/sdk/platform-tools/adb
PKG=io.github.perruzz.stacco
STORE=${${(%):-%x}:A:h:h}   # from where this file is, whoever reads it in
L=${L:-it}
DATA=$STORE/work/data_$L

# Two read-only copies of the emulator can run at once (see emulators.sh): the second speaks English.
if [[ -z $ANDROID_SERIAL ]]; then
  if [[ $L == en ]] && $ADB -s emulator-5556 get-state >/dev/null 2>&1; then ANDROID_SERIAL=emulator-5556; else ANDROID_SERIAL=emulator-5554; fi
fi
export ANDROID_SERIAL
# Never a real phone: these scripts replace the data of the app and move the clock.
[[ $ANDROID_SERIAL == emulator-* ]] || { echo "emu.sh: $ANDROID_SERIAL is not an emulator" >&2; exit 1; }

# The words of the app the scripts look for, in the two languages.
if [[ $L == it ]]; then
  LOC=it-IT; NAME=Giulia
  TODAY='^Oggi$'; CAL='^Calendario$'; BANK='^Banca ore$'; SETTINGS='^Impostazioni$'; LOOK='^Aspetto$'; DARK='^Scuro$'
  DIAL='^Orario da timbrare$'; WITHBANK='^Con banca ore · '; VAC='^Ferie$'
  M='^Mattina$'; P='^Pomeriggio$'; N='^Notte$'; DAY='%d dicembre'
else
  LOC=en-GB; NAME=Emma
  TODAY='^Today$'; CAL='^Calendar$'; BANK='^Hour bank$'; SETTINGS='^Settings$'; LOOK='^Appearance$'; DARK='^Dark$'
  DIAL='^Time to stamp$'; WITHBANK='^With hour bank · '; VAC='^Vacation$'
  M='^Morning$'; P='^Afternoon$'; N='^Night$'; DAY='%d December'
fi

# Set the device clock (Europe/Rome local time, e.g. 2026-12-16T15:37:00).
clock() {
  local ms=$(python3 -c "import datetime,zoneinfo,sys; print(int(datetime.datetime.fromisoformat(sys.argv[1]).replace(tzinfo=zoneinfo.ZoneInfo('Europe/Rome')).timestamp()*1000))" "$1")
  $ADB shell cmd alarm set-time $ms
}

# Clean status bar: full wifi and battery, no notification icons, clock as given (hhmm).
demo() {
  $ADB shell settings put global sysui_demo_allowed 1
  $ADB shell am broadcast -a com.android.systemui.demo -e command exit >/dev/null
  sleep 0.6   # or the icons of the last time stay beside the new ones
  $ADB shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null
  $ADB shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm "$1" >/dev/null
  $ADB shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false -e powersave false >/dev/null
  $ADB shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e fully true >/dev/null
  $ADB shell am broadcast -a com.android.systemui.demo -e command network -e mobile hide >/dev/null
  $ADB shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null
  $ADB shell am broadcast -a com.android.systemui.demo -e command status -e volume hide -e bluetooth hide -e location hide -e alarm hide -e sync hide -e tty hide -e eri hide -e mute hide -e speakerphone hide -e managed_profile hide >/dev/null
}
nodemo() { $ADB shell am broadcast -a com.android.systemui.demo -e command exit >/dev/null; }

# Replace the app data with a scenario and set the clock: load <scenario> <iso local time>
load() {
  local f="$DATA/$1.json"
  $ADB shell am force-stop $PKG
  clock "$2"
  local uid=$($ADB shell stat -c %u /data/data/$PKG)
  for attempt in 1 2 3; do
    $ADB shell am force-stop $PKG
    $ADB push "$f" /data/data/$PKG/files/datastore/stacco.json >/dev/null
    $ADB shell "rm -f /data/data/$PKG/files/datastore/stacco-damaged.json; chown $uid:$uid /data/data/$PKG/files/datastore/stacco.json; chmod 600 /data/data/$PKG/files/datastore/stacco.json; restorecon /data/data/$PKG/files/datastore/stacco.json" 2>/dev/null
    $ADB shell am force-stop $PKG
    [[ "$($ADB shell md5sum /data/data/$PKG/files/datastore/stacco.json | cut -d' ' -f1)" == "$(md5 -q $f)" ]] && return 0
  done
  echo "load $1 failed" >&2; return 1
}

# System and app language: lang it-IT | en-GB (restarts the Android framework).
lang() {
  $ADB shell setprop persist.sys.locale $1
  $ADB shell cmd locale set-app-locales $PKG --locales $1
  $ADB shell "stop; setprop sys.boot_completed 0; sleep 1; start"
  local i; for i in {1..60}; do [[ "$($ADB shell getprop sys.boot_completed | tr -d '\r')" == 1 ]] && break; sleep 1; done
  sleep 4
}

# Demo data and language of this run, once.
stage() {
  python3 $STORE/tools/demo_data.py $DATA $NAME >/dev/null
  $ADB root >/dev/null; $ADB wait-for-device
  # After a cold boot the status bar is too short (it cuts the clock) until the framework restarts; a
  # second restart, to change language, may cut it again.
  local bar try; for try in 1 2 3; do
    bar=($($ADB shell dumpsys window StatusBar | sed -n 's/.*Requested w=\([0-9]*\) h=\([0-9]*\).*/\1 \2/p' | head -1))
    [[ "$($ADB shell getprop persist.sys.locale | tr -d '\r')" == $LOC ]] && (( bar[2] * 10 >= bar[1] )) && break
    lang $LOC
  done
  # Set before the restart it may not have been saved yet, and the app would keep the other language.
  $ADB shell cmd locale set-app-locales $PKG --locales $LOC
  $ADB shell input keyevent KEYCODE_WAKEUP; $ADB shell wm dismiss-keyguard
  if [[ "$($ADB shell settings get secure theme_customization_overlay_packages)" != *0E6E50* ]]; then dress; demo 1200; sleep 1; nodemo; fi
  quiet
}

# Tap / centre of the element whose text or description matches a regex.
at() { python3 $STORE/tools/ui.py "$@"; }
tap() { local p=($(at "$@")); $ADB shell input tap $p[1] $p[2]; }

# Opens the app and waits until its first screen is there and has settled: launch [seconds more]
launch() {
  $ADB shell am start -n $PKG/.MainActivity >/dev/null
  at "$TODAY" >/dev/null; sleep ${1:-2}
}

# The clock of the phone at 1/<factor> of its speed from now on, for slow motion: the seconds of the
# countdown then tick at the right pace once the clip is played back. slowclock 2.5 … slowclock off
slowclock() {
  $ADB shell "rm -f /data/local/tmp/slowclock"; sleep 0.2
  [[ $1 == off ]] && return
  $ADB push $STORE/tools/slowclock.sh /data/local/tmp/slowclock.sh >/dev/null
  $ADB shell "touch /data/local/tmp/slowclock; nohup sh /data/local/tmp/slowclock.sh $(( int(1000 / $1) )) >/dev/null 2>&1 &"
}

# The look of the phone around the app: the sky as wallpaper, the green of Stacco as system colour.
dress() {
  local sdk=~/Library/Android/sdk java=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home tmp=$STORE/work/wallpaper
  mkdir -p $tmp
  if [[ ! -f $tmp/setwallpaper.dex ]]; then
    $java/bin/javac -source 17 -target 17 -nowarn -cp $sdk/platforms/android-36/android.jar -d $tmp $STORE/tools/SetWallpaper.java 2>/dev/null
    JAVA_HOME=$java $sdk/build-tools/37.0.0/d8 --min-api 26 --output $tmp $tmp/SetWallpaper.class && mv $tmp/classes.dex $tmp/setwallpaper.dex
  fi
  [[ -f $tmp/wall.png ]] || node $STORE/tools/render_misc.mjs wallpaper
  $ADB push $tmp/setwallpaper.dex $tmp/wall.png /data/local/tmp/ >/dev/null
  $ADB shell "chmod 644 /data/local/tmp/wall.png /data/local/tmp/setwallpaper.dex; CLASSPATH=/data/local/tmp/setwallpaper.dex su 1000 app_process / SetWallpaper /data/local/tmp/wall.png" >/dev/null 2>&1
  $ADB shell "settings put secure theme_customization_overlay_packages '{\"android.theme.customization.system_palette\":\"0E6E50\",\"android.theme.customization.accent_color\":\"0E6E50\",\"android.theme.customization.color_source\":\"preset\"}'"
  sleep 2
}

# Centre of a day of the month on the calendar.
day() { at "(^|\\s)$(printf "$DAY" $1)(,|$)"; }

# Turns the dial by some minutes, negative for back in time, with a finger that goes over its top:
# turn <minutes> <ms>. A minute is 12 degrees, and a little more makes up for the last step of the
# finger, which may get lost; past 5 minutes or so the straight swipe leaves the bezel.
bezel() { python3 -c "
import math, sys
x0, y0, x1, y1, minutes = map(int, sys.argv[1:])
cx, cy, r = (x0 + x1) / 2, (y0 + y1) / 2, (x1 - x0) * 0.3646   # the middle of the bezel
for a in (-90 - minutes * 6.4, -90 + minutes * 6.4):
    print(round(cx + r * math.cos(math.radians(a))), round(cy + r * math.sin(math.radians(a))), end=' ')" "$@"; }
turn() { local b=($(at "$DIAL" bounds)); $ADB shell input swipe $(bezel $b $1) $2; }

# Screenshot to work/raw/<name>.png
SHOTS=${SHOTS:-$STORE/work/raw}
shot() { mkdir -p $SHOTS; $ADB exec-out screencap -p > $SHOTS/$1.png; }

# Dump the UI tree to work/ui.xml
ui() { $ADB exec-out uiautomator dump /dev/tty 2>/dev/null | sed 's|</hierarchy>.*|</hierarchy>|' > $STORE/work/ui.xml; }

# Snooze every notification that is not Stacco's (emulator warnings, setup suggestions…).
quiet() {
  $ADB shell dumpsys notification --noredact | python3 -c '
import re, sys
for m in re.finditer(r"NotificationRecord\(0x[0-9a-f]+: pkg=(\S+) .*?key=(\S+): Notification", sys.stdin.read()):
    if m.group(1) != "io.github.perruzz.stacco":
        print(m.group(2))' | while read k; do $ADB shell "cmd notification snooze --for 86400000 '$k'" >/dev/null 2>&1; done
}
