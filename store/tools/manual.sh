#!/bin/zsh
# The screenshots of the manuals, docs/screenshots/<language>: manual.sh it|en [scene…]
# Needs the same emulator as capture.sh. The raw screens go to work/manual_<language>; then
# `python3 tools/manual_webp.py it en` cuts them to the size and the corners of the manuals.
set -e
L=${1:-it}; shift || true
if (( $# )); then SCENES=($@); else SCENES=(today dial done calendar day select bank bank2 plan night oncall); fi
source ${0:A:h}/emu.sh
SHOTS=$STORE/work/manual_$L
stage
python3 $STORE/tools/manual_data.py $DATA

month() { load $1 2026-12-16T15:37:00; demo 1537; launch 0.5; tap "$CAL" --last; sleep 2.5; }

for scene in $SCENES; do case $scene in

today)  # The countdown to the exit
  load fixed_working 2026-12-16T15:37:00; demo 1537; launch 1.5
  clock 2026-12-16T15:37:01; sleep 2.5; shot today ;;

dial)  # The dial a quarter of an hour ahead: what leaving then would cost
  load fixed_working 2026-12-16T15:37:00; demo 1537; launch 1.5
  p=($(at '^\+1 min$')); $ADB shell "for i in \$(seq 15); do input tap $p[1] $p[2]; done"; sleep 1.2; shot dial ;;

done)  # The day over, twenty-three minutes to the good
  load manual_done 2026-12-16T17:40:00; demo 1740; launch 3; shot done ;;

calendar)  month fixed_working; shot calendar ;;

day)  # Monday 14, its stamps
  month fixed_working; p=($(day 14)); $ADB shell input tap $p[1] $p[2]; sleep 2; shot day ;;

select)  # 28-31 December picked, about to be marked
  month fixed_novac; a=($(day 28)); z=($(day 31))
  $ADB shell input draganddrop $a[1] $a[2] $z[1] $z[2] 1500; sleep 1.5; shot select ;;

bank)  load fixed_working 2026-12-16T15:37:00; demo 1537; launch 0.5; tap "$BANK" --last; sleep 3; shot bank ;;

bank2)  # Further down: vacation and movements
  load fixed_working 2026-12-16T15:37:00; demo 1537; launch 0.5; tap "$BANK" --last; sleep 3
  drag() { $ADB shell "input motionevent DOWN 540 $1; for y in $2; do input motionevent MOVE 540 \$y; done; sleep 0.4; input motionevent UP 540 ${2##* }"; }
  drag 1800 "1700 1500 1300 1100 950 838"; sleep 0.5; drag 1700 "1600 1400 1200 1000 860"; sleep 1; shot bank2 ;;

plan)  # A shift picked and given to some days
  load shifts_plan 2026-12-16T10:12:00; demo 1012; launch 0.5; tap "$CAL" --last; sleep 2.5
  tap "$N"; sleep 0.5; for d in 21 22 25; do p=($(day $d)); $ADB shell input tap $p[1] $p[2]; sleep 0.5; done
  sleep 1.2; shot plan ;;

night)  load shifts_night 2026-12-16T02:30:00; demo 0230; launch 1.5
  clock 2026-12-16T02:30:01; sleep 2.5; shot night ;;

oncall)  # A Saturday on call, an intervention running for 27 minutes
  load manual_oncall 2026-12-19T21:29:05; demo 2129; launch 1.5
  clock 2026-12-19T21:29:12; sleep 2.5; shot oncall ;;

*) echo "unknown scene $scene" >&2; exit 1 ;;
esac; echo "captured $L $scene"; done
