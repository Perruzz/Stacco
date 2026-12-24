#!/bin/zsh
# Records the clips of the store video in one language: record.sh it|en [scene…]
# The emulator renders this app at about 20 fps, so the clips are filmed in slow motion: Android's
# animation scale goes to $SLOW, every gesture and pause lasts $SLOW times longer and the clock of
# the phone runs $SLOW times slower. The decoder then samples the clip at 30/$SLOW fps, which plays
# it back at normal speed and smooth.
set -e
L=${1:-it}; shift || true
if (( $# )); then SCENES=($@); else SCENES=(morning countdown exit calbank shifts outside dark); fi
source ${0:A:h}/emu.sh
SLOW=2.5
OUT=$STORE/work/rec_$L
CLIPS=$STORE/work/clips_$L
VIDTOOL=$STORE/work/vidtool
mkdir -p $OUT $CLIPS
[[ $VIDTOOL -nt $STORE/tools/vidtool.swift ]] || swiftc -O -o $VIDTOOL $STORE/tools/vidtool.swift
stage

# The video is filmed on a 720x1600 screen (same layout in dp as 1080x2400 at 420 dpi).
$ADB shell wm size 720x1600; $ADB shell wm density 280
$ADB shell settings put system show_touches 1
speed() { for k in animator_duration_scale transition_animation_scale window_animation_scale; do $ADB shell settings put global $k $1; done; }
tidy() { slowclock off; speed 1; $ADB shell settings put system show_touches 0; $ADB shell wm size reset; $ADB shell wm density reset; }
trap tidy EXIT

w() { sleep $(( $1 * SLOW )); }                       # wait, in seconds of the final video
ms() { echo $(( int($1 * SLOW * 1000) )); }
rec() {                                                # rec [iso time to start from]
  speed $SLOW
  [[ -n $1 ]] && clock $1
  slowclock $SLOW; sleep 0.8
  $ADB shell "screenrecord --bit-rate 16000000 --time-limit 170 /sdcard/clip.mp4" >/dev/null 2>&1 &
  sleep 1.2
}
stop() {
  $ADB shell pkill -INT screenrecord || true
  while $ADB shell pidof screenrecord >/dev/null 2>&1; do sleep 0.3; done
  sleep 0.5; slowclock off; speed 1
  $ADB pull /sdcard/clip.mp4 $OUT/$1.mp4 >/dev/null
  rm -rf $CLIPS/$1
  echo "$1: $($VIDTOOL decode $OUT/$1.mp4 $CLIPS/$1 $(( 30 / SLOW )) 720 | tail -1)"
}
xy() { $ADB shell input tap $1 $2; }
# A finger that goes from a place to another on the same height, setting off and arriving gently, and
# rests there before it lifts: glide <x> <to x> <y> <seconds> <seconds of rest>, in the final video.
# The clock is /proc/uptime, in hundredths: the shell of Android counts in 32 bits, too few for nanoseconds.
glide() {
  $ADB shell "now() { read up rest < /proc/uptime; now=\${up%.*}\${up#*.}; }
    input motionevent DOWN $1 $3; now; from=\$now; p=0
    while [ \$p -lt 1000 ]; do
      now; p=\$(( (now - from) * 10000 / $(ms $4) )); [ \$p -gt 1000 ] && p=1000
      input motionevent MOVE \$(( $1 + ($2 - $1) * (p * p / 1000 * (3000 - 2 * p) / 1000) / 1000 )) $3
    done
    sleep $(( $5 * SLOW )); input motionevent UP $2 $3"
}

for scene in $SCENES; do case $scene in

morning)  # Cold start (the mark of the splash lands on the ring), the dial back four minutes, the stamp.
  load fixed_morning 2026-12-16T08:41:00; demo 0841; launch
  b=($(at "$DIAL" bounds)); cx=$(( (b[1]+b[3])/2 )); cy=$(( (b[2]+b[4])/2 )); arc=($(bezel $b -4))
  $ADB shell am force-stop $PKG; $ADB shell input keyevent KEYCODE_HOME; sleep 1.5
  rec 2026-12-16T08:41:00; w 0.4
  $ADB shell am start -n $PKG/.MainActivity >/dev/null; w 3.6
  $ADB shell input swipe $arc $(ms 1.1); w 1.5
  xy $cx $cy; w 3.4
  stop morning ;;

countdown)  # The afternoon countdown, then the exit with the hour bank.
  load fixed_working 2026-12-16T15:37:00; demo 1537; launch
  c=($(at "$WITHBANK"))
  rec 2026-12-16T15:37:02; w 1.8
  xy $c[1] $c[2]; w 3.2
  stop countdown ;;

exit)  # Five past the exit: the dial turns golden, one tap closes the ring and the leaf sprouts.
  load fixed_working 2026-12-16T17:12:00; demo 1712; launch
  b=($(at "$DIAL" bounds)); cx=$(( (b[1]+b[3])/2 )); cy=$(( (b[2]+b[4])/2 ))
  rec 2026-12-16T17:12:01; w 1.6
  xy $cx $cy; w 5.0
  stop exit ;;

calbank)  # Book 28-31 December as vacation by press-and-drag, then the hour bank: a finger along the quarter, the deadlines.
  load fixed_book 2026-12-16T10:30:00; demo 1030; launch 0.5; tap "$CAL" --last; sleep 2.5
  a=($(day 28)); z=($(day 31)); bk=($(at "$BANK" --last))
  # A dry run finds the "Vacation" button of the selection panel, then goes back. The bank has been
  # opened once too: its first time is slower.
  tap "$BANK" --last; sleep 2.5; tap "$CAL" --last; sleep 1.5
  $ADB shell input draganddrop $a[1] $a[2] $z[1] $z[2] 1200; sleep 2
  v=($(at "$VAC" --last)); $ADB shell input keyevent KEYCODE_BACK; sleep 2
  rec 2026-12-16T10:30:00; w 0.6
  $ADB shell input draganddrop $a[1] $a[2] $z[1] $z[2] $(ms 1.3); w 0.9
  xy $v[1] $v[2]; w 1.5
  xy $bk[1] $bk[2]; w 1.55
  # From the end of October to 4 December, and a rest there: the big number is that day's, +2h 35m.
  glide 290 584 640 1.1 0.65; w 0.2
  $ADB shell input swipe 360 1150 360 700 $(ms 0.65); w 1.6
  stop calbank ;;

shifts)  # Plan the end of the month: pick a shift, tap the days.
  load shifts_plan 2026-12-16T16:20:00; demo 1620; launch 0.5; tap "$CAL" --last; sleep 2.5
  pm=($(at "$M")); pp=($(at "$P")); pn=($(at "$N"))
  for d in 21 22 23 24 25 26 27; do typeset -g "d$d=$(day $d)"; done
  rec 2026-12-16T16:20:00; w 0.7
  xy $pm; w 0.45; xy ${=d21}; w 0.3; xy ${=d22}; w 0.4
  xy $pp; w 0.45; xy ${=d23}; w 0.3; xy ${=d24}; w 0.4
  xy $pn; w 0.45; xy ${=d25}; w 0.3; xy ${=d26}; w 0.3; xy ${=d27}; w 1.6
  stop shifts ;;

outside)  # Pull down the shade over Today: the live notification and the Stacco tile.
  load fixed_working 2026-12-16T15:37:00; demo 1537; launch 1
  # Opened once before filming: the first time the tiles light up late.
  $ADB shell cmd statusbar expand-notifications; sleep 2.5; $ADB shell cmd statusbar collapse; sleep 1
  rec 2026-12-16T15:37:08; w 0.8
  $ADB shell input swipe 420 6 420 1050 $(ms 0.5); w 3.4
  $ADB shell cmd statusbar collapse
  stop outside ;;

dark)  # Settings: switch to the dark theme (circular reveal), then the night shift on Today.
  load shifts_night_light 2026-12-16T02:30:00; demo 0230; launch 0.5
  tap "$SETTINGS" --last; sleep 1.5
  for i in 1 2 3 4 5 6; do at "$LOOK" >/dev/null 2>&1 && break; $ADB shell input swipe 360 1200 360 700 400; sleep 1; done
  tap "$LOOK"; sleep 2
  dk=($(at "$DARK")); td=($(at "$TODAY" --last))
  rec 2026-12-16T02:30:00; w 0.7
  xy $dk; w 1.7
  xy $td; w 2.8
  stop dark ;;

*) echo "unknown scene $scene" >&2; exit 1 ;;
esac; done
