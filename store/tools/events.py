#!/usr/bin/env python3
"""Finds in the decoded clips the moments the video has to be in step with: events.py it|en

  exit      when the leaves are thrown and from where (the same leaves the app throws are looked for)
  morning   when the light of the stamp starts
  dark      when the dark theme starts to open, and from which point

Writes them to work/events_<lang>.json, in seconds of the clip and pixels of its 720x1600 screen:
render_video.mjs reads them there. Run it again after record.sh.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / 'work'
DP = 1.75


def frames(lang, clip):
    return sorted((ROOT / f'clips_{lang}' / clip).glob('*.jpg'))


def load(f):
    return np.asarray(Image.open(f).convert('RGB')).astype(float)


def i32(v):
    v &= 0xFFFFFFFF
    return v - (1 << 32) if v & 0x80000000 else v


class KotlinRandom:
    """kotlin.random.Random(seed), a XorWow generator."""

    def __init__(self, seed):
        self.s = [i32(seed), i32(seed) >> 31, 0, 0, i32(~seed)]
        self.addend = i32((seed << 10) ^ ((self.s[1] & 0xFFFFFFFF) >> 4))
        for _ in range(64):
            self.next()

    def next(self):
        x, y, z, w, v = self.s
        t = x ^ ((x & 0xFFFFFFFF) >> 2)
        t = i32(t)
        n = i32(i32(t ^ i32(t << 1)) ^ v ^ i32(v << 4))
        self.s = [y, z, w, v, n]
        self.addend = i32(self.addend + 362437)
        return i32(n + self.addend)

    def float(self):
        return ((self.next() & 0xFFFFFFFF) >> 8) / 16777216

    def int(self, n):
        while True:
            bits = (self.next() & 0xFFFFFFFF) >> 1
            v = bits % n
            if bits - v + (n - 1) < 1 << 31:
                return v


def leaves():
    r = KotlinRandom(1)
    palette = [(0x0F, 0x7C, 0x52), (0x0E, 0x6E, 0x50), (0x1C, 0x8A, 0x63), (0xED, 0xB5, 0x3A), (0x64, 0x7E, 0x10), (0xFF, 0xC4, 0x43)]
    out = []
    for _ in range(84):
        a, speed = r.float() * 2 * math.pi, 260 + r.float() * 620
        leaf = [math.cos(a) * speed * 0.9, math.sin(a) * speed * 0.7 - 620, 150 + r.float() * 130, 14 + r.float() * 26, 1.6 + r.float() * 1.8, r.float() * 360]
        spin, flutter, length = (r.float() - 0.5) * 240, 2 + r.float() * 4, 11 + r.float() * 13
        out.append((*leaf, spin, flutter, length, palette[r.int(6)], r.int(6) == 0))
    return out


def exit_(lang):
    fs = frames(lang, 'exit')
    ls = leaves()
    # Only where nothing else is of a leaf's colour: the sky above and beside the ring.
    pics = {k: load(fs[k]) for k in range(70, 110, 4)}

    def score(t0, y0):
        hit = n = 0
        for k, a in pics.items():
            t = k / 30 - t0
            if not 0.25 < t < 1.6:
                continue
            thrown = (1 - math.exp(-3.2 * t)) / 3.2
            for vx, vy, fall, sway, pace, turn, spin, flutter, length, colour, dot in ls:
                swing = math.sin(pace * t + turn) * sway * (1 - math.exp(-1.4 * t))
                x, y = 360 + (vx * thrown + swing) * DP, y0 + (vy * thrown + fall * (t - thrown)) * DP
                if not dot:  # the middle of the leaf
                    d = math.radians(turn + spin * t + swing)
                    x, y = x + math.sin(d) * length * DP * 0.45, y - math.cos(d) * length * DP * 0.45
                if 4 < x < 716 and 130 < y < 1000 and math.hypot(x - 360, y - y0) > 60:
                    n += 1
                    hit += np.abs(a[int(y) - 1:int(y) + 2, int(x) - 1:int(x) + 2].mean(axis=(0, 1)) - colour).max() < 40
        return hit / max(1, n)

    best = max(((score(t0 / 60, y0), t0 / 60, y0) for t0 in range(110, 150, 2) for y0 in range(770, 850, 8)))
    best = max(((score(best[1] + dt / 120, best[2] + dy), best[1] + dt / 120, best[2] + dy) for dt in range(-4, 5) for dy in range(-6, 7, 2)))
    print(f'{lang} exit: leaves at {best[1]:.3f}s from (360, {best[2]}), {best[0] * 100:.0f}% of them found')
    assert best[0] > 0.6, 'the leaves of the clip are not where the formula puts them'
    return {'at': round(best[1], 3), 'x': 360, 'y': best[2]}


def morning(lang):
    fs = frames(lang, 'morning')
    # The ring of light comes out from under the dial: the sky just around it turns golden.
    at = [(int(360 + 318 * math.cos(math.radians(d))), int(817 + 318 * math.sin(math.radians(d)))) for d in (-150, -140, -130, -50, -40, -30)]

    def gold(k):
        a = load(fs[k])
        return np.mean([a[y - 3:y + 4, x - 3:x + 4].mean(axis=(0, 1)) @ [0.5, 0.5, -1] for x, y in at])

    for k in range(200, 250):
        if gold(k) - gold(k - 2) > 6:
            print(f'{lang} morning: the light of the stamp starts at {(k - 0.5) / 30:.3f}s (frame {k})')
            return {'at': round((k - 0.5) / 30, 3), 'x': 360, 'y': 817}
    sys.exit('morning: no light found')


def dark(lang):
    fs = frames(lang, 'dark')
    before = load(fs[34]).mean(axis=2)
    cx, cy, table = 557, 361, []   # the middle of the "Dark" tile
    for k in range(35, 75):
        changed = np.nonzero(np.abs(load(fs[k]).mean(axis=2)[cy:, cx] - before[cy:, cx]) > 30)[0]
        # As far as the change goes on without a break (the bar at the bottom changes a little earlier).
        r = 0
        for y in changed:
            if y - r > 130:
                break
            r = int(y)
        table.append((k, r))
        if r >= 1600 - cy - 2:
            break
    first = next(i for i, (k, r) in enumerate(table) if r > 0)
    table = table[max(0, first - 1):]
    print(f'{lang} dark: opens at {table[0][0] / 30:.3f}s from ({cx}, {cy}) and fills the screen in {len(table)} frames')
    return {'at': round(table[0][0] / 30, 3), 'x': cx, 'y': cy, 'radius': [[round(k / 30, 3), r] for k, r in table]}


for lang in sys.argv[1:] or ['it', 'en']:
    out = ROOT / f'events_{lang}.json'
    out.write_text(json.dumps({'exit': exit_(lang), 'morning': morning(lang), 'dark': dark(lang)}))
