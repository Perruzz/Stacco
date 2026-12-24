#!/usr/bin/env python3
"""Cuts what Stacco shows outside the app out of two screenshots, each with its real rounded corners:
the home screen widget, the Quick Settings tile and the notification.

  crop_outside.py <folder>     reads 07_home.png, 07_widget.txt (its bounds) and 07_shade.png,
                               writes 07_widget.png, 07_tile.png and 07_notification.png
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw


def like(a, colour, tol=6):
    return (np.abs(a.astype(int) - np.asarray(colour, int)).max(axis=-1) <= tol)


def run(mask, start):
    """The stretch of True around [start] in a line of the picture: first and last index."""
    a = b = start
    while a > 0 and mask[a - 1]:
        a -= 1
    while b < len(mask) - 1 and mask[b + 1]:
        b += 1
    return a, b


def radius_of(inside):
    """Radius of the top left corner of a shape, from where each of its first rows starts."""
    best, r = 1e9, 0
    starts = [int(np.argmax(row)) for row in inside[:140] if row.any()]
    for guess in range(4, 140):
        rows = np.arange(min(guess, len(starts)))
        inset = guess - np.sqrt(np.maximum(0, guess ** 2 - (guess - rows - 0.5) ** 2))
        miss = np.abs(inset - np.array(starts[:len(rows)])).mean() + 0.02 * abs(starts[min(len(starts) - 1, guess + 3)])
        if miss < best:
            best, r = miss, guess
    return r


def cut(im, box, outside, out):
    """Saves [box] of [im], see-through beyond its corners; [outside] is the colour around it."""
    x0, y0, x1, y1 = box
    crop = im.crop((x0, y0, x1 + 1, y1 + 1))
    a = np.asarray(crop)
    r = radius_of(~outside(a, x0, y0))
    k, (w, h) = 4, crop.size
    m = Image.new('L', (w * k, h * k), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, w * k - 1, h * k - 1), radius=r * k, fill=255)
    # The outermost pixels are already mixed with what was behind: they take the colour of the face.
    face = Image.new('RGB', crop.size, tuple(int(v) for v in a[h // 2, 6]))
    inner = Image.new('L', (w * k, h * k), 0)
    ImageDraw.Draw(inner).rounded_rectangle((3 * k, 3 * k, (w - 3) * k - 1, (h - 3) * k - 1), radius=(r - 3) * k, fill=255)
    crop = Image.composite(crop, face, inner.resize((w, h), Image.LANCZOS)).convert('RGBA')
    crop.putalpha(m.resize((w, h), Image.LANCZOS))
    crop.save(out)
    print(f'{Path(out).name}: {box}, corner {r}px')


def main():
    folder = Path(sys.argv[1])
    home = Image.open(folder / '07_home.png').convert('RGB')
    x0, y0, x1, y1 = map(int, (folder / '07_widget.txt').read_text().split())
    face = np.asarray(home)[y0 + (y1 - y0) // 3, x0 + 12]
    cut(home, (x0, y0, x1 - 1, y1 - 1), lambda a, *_: ~like(a, face, 10), folder / '07_widget.png')

    shade = Image.open(folder / '07_shade.png').convert('RGB')
    a = np.asarray(shade)
    black = like(a, (0, 0, 0), 8)
    # The tile: the first thing on black under the status bar, at the left.
    x = 90
    top = next(y for y in range(130, 600) if not black[y, x] and not black[y + 40, x])
    mid = top + 60
    left, right = run(~black[mid], x)
    top, bottom = run(~black[:, (left + right) // 2], mid)
    cut(shade, (left, top, right, bottom), lambda c, *_: like(c, (0, 0, 0), 90), folder / '07_tile.png')
    # The notification: a card on the panel below.
    panel = next(y for y in range(bottom + 20, 1400) if a[y, 540].min() > 60 and like(a[y + 1:y + 8, 540], a[y, 540], 1).all())
    paper = a[panel, 540]
    on = ~like(a, paper, 2)
    top = next(y for y in range(panel, 1400) if on[y, 540])
    left, right = run(on[top + 90:top + 400].any(axis=0), 60)
    bottom = top + 100
    while on[bottom:bottom + 8, 540].any() or on[bottom:bottom + 8, 70].any():
        bottom += 1
    cut(shade, (left, top, right, bottom - 1), lambda c, *_: like(c, paper, 2), folder / '07_notification.png')


if __name__ == '__main__':
    main()
