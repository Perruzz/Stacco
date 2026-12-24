#!/usr/bin/env python3
"""Finds an element on the emulator screen and prints its centre (or bounds).

  ui.py 'regex'            -> "x y" of the first node whose text or content-desc matches
  ui.py 'regex' bounds     -> "x0 y0 x1 y1"
  … --last                 -> the last match instead of the first (e.g. the bottom navigation)
  ui.py --dump             -> every labelled node
"""
import os
import re
import subprocess
import sys
import time

ADB = os.path.expanduser('~/Library/Android/sdk/platform-tools/adb')


def nodes():
    xml = subprocess.run([ADB, 'exec-out', 'uiautomator', 'dump', '/dev/tty'], capture_output=True, text=True).stdout
    xml = xml.split('</hierarchy>')[0]
    for m in re.finditer(r'<node ([^>]*?)/?>', xml):
        attrs = dict(re.findall(r'([\w-]+)="([^"]*)"', m.group(1)))
        b = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', attrs.get('bounds', ''))
        if b:
            yield attrs.get('text', ''), attrs.get('content-desc', ''), tuple(map(int, b.groups()))


def main():
    if sys.argv[1] == '--dump':
        for t, c, b in nodes():
            if t or c:
                print(repr(t), repr(c), b)
        return
    rx = re.compile(sys.argv[1])
    flags = sys.argv[2:]
    for attempt in range(6):  # the screen may still be settling: look again for a few seconds
        hits = [b for t, c, b in nodes() if (t and rx.search(t)) or (c and rx.search(c))]
        if hits:
            break
        time.sleep(1.2)
    else:
        sys.exit(f'not found: {sys.argv[1]}')
    b = hits[-1] if '--last' in flags else hits[0]
    if 'bounds' in flags:
        print(*b)
    else:
        print((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)


if __name__ == '__main__':
    main()
