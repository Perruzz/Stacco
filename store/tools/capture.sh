#!/bin/zsh
# Captures the raw screens for the store screenshots in one language: capture.sh it|en [scene…]
# Needs the stacco_store emulator running (rooted), the Play build installed, the widget on the
# home screen and the Stacco tile first in Quick Settings.
#
# The hours go through one day, from the morning to the night: the sky of the app changes with
# them, and slides.html puts every screen in front of the same sky.
set -e
L=${1:-it}; shift || true
if (( $# )); then SCENES=($@); else SCENES=(countdown dial calendar bank vacation shifts outside night); fi
source ${0:A:h}/emu.sh
SHOTS=$STORE/work/raw_$L
stage

for scene in $SCENES; do case $scene in

countdown)  # 1. The countdown to the exit
  load fixed_working 2026-12-16T15:37:00; demo 1537; launch 1.5
  clock 2026-12-16T15:37:01; sleep 2.5; shot 01_countdown ;;

dial)  # 2. The dial turned back four minutes: the big number is the exit that would follow
  load fixed_morning 2026-12-16T08:41:00; demo 0841; launch
  turn -4 700; sleep 0.9; shot 02_dial ;;

calendar)  # 3. The month
  load fixed_entered 2026-12-16T10:30:00; demo 1030; launch 0.5
  tap "$CAL" --last; sleep 2.5; shot 03_calendar ;;

bank)  # 4. The hour bank
  load fixed_entered 2026-12-16T12:15:00; demo 1215; launch 0.5
  tap "$BANK" --last; sleep 3; shot 04_bank ;;

vacation)  # 5. Several days at once: 28-31 December as vacation
  load fixed_novac 2026-12-16T14:20:00; demo 1420; launch 0.5
  tap "$CAL" --last; sleep 2.5
  a=($(day 28)); z=($(day 31))
  $ADB shell input draganddrop $a[1] $a[2] $z[1] $z[2] 1500; sleep 1.5; shot 05_vacation ;;

shifts)  # 6. Shift planning
  load shifts_plan 2026-12-16T16:20:00; demo 1620; launch 0.5
  tap "$CAL" --last; sleep 2.5
  for spec in "$M 21 22" "$P 23 24" "$N 25 26"; do
    parts=(${(s: :)spec}); tap "$parts[1]"; sleep 0.5
    for d in $parts[2,-1]; do p=($(day $d)); $ADB shell input tap $p[1] $p[2]; sleep 0.5; done
  done
  sleep 1.2; shot 06_shifts ;;

outside)  # 7. Live notification, Quick Settings tile and widget, cut out of the two screens
  load fixed_working 2026-12-16T15:37:00; demo 1537; launch 1
  $ADB shell input keyevent KEYCODE_HOME; sleep 2; quiet; shot 07_home
  at '^Stacco$' bounds > $SHOTS/07_widget.txt
  $ADB shell cmd statusbar expand-notifications; sleep 2.5; shot 07_shade
  $ADB shell cmd statusbar collapse
  python3 $STORE/tools/crop_outside.py $SHOTS ;;

night)  # 8. A night shift, dark theme
  load shifts_night 2026-12-16T02:30:00; demo 0230; launch 1.5
  clock 2026-12-16T02:30:01; sleep 2.5; shot 08_night ;;

*) echo "unknown scene $scene" >&2; exit 1 ;;
esac; echo "captured $L $scene"; done
