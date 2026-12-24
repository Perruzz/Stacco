#!/bin/zsh
# Starts two read-only copies of the stacco_store emulator, one per language: emulators.sh
# What they change is lost when they are closed: the AVD keeps the app, the widget and the tile.
# (To change those, start it alone without -read-only and close it with `adb shell reboot -p`.)
EMU=~/Library/Android/sdk/emulator/emulator
ADB=~/Library/Android/sdk/platform-tools/adb
for port in 5554 5556; do
  $EMU -avd stacco_store -read-only -no-snapshot -no-window -no-audio -no-boot-anim -gpu host -memory 3072 -port $port >/dev/null 2>&1 &!
  sleep 3
done
for s in emulator-5554 emulator-5556; do
  until [[ "$($ADB -s $s shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]]; do sleep 1; done
  echo "$s ready"
done
