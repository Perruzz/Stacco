#!/usr/bin/env python3
"""The raw screens of manual.sh as the manuals show them: half size, round corners, WebP.

    manual_webp.py it en             writes docs/screenshots/<language>/<scene>.webp
    manual_webp.py it --to <folder>  writes them somewhere else, to be looked at first
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw

STORE = Path(__file__).resolve().parent.parent
SIZE, RADIUS = (540, 1200), 43


def rounded(raw):
    im = Image.open(raw).convert('RGB').resize(SIZE, Image.LANCZOS)
    big = Image.new('L', (SIZE[0] * 4, SIZE[1] * 4), 0)
    ImageDraw.Draw(big).rounded_rectangle((0, 0, big.width - 1, big.height - 1), RADIUS * 4, fill=255)
    im.putalpha(big.resize(SIZE, Image.LANCZOS))
    return im


args = sys.argv[1:]
to = Path(args[args.index('--to') + 1]) if '--to' in args else None
for lang in [a for a in args if a in ('it', 'en')]:
    out = (to or STORE.parent / 'docs' / 'screenshots') / lang
    out.mkdir(parents=True, exist_ok=True)
    for raw in sorted((STORE / 'work' / f'manual_{lang}').glob('*.png')):
        rounded(raw).save(out / f'{raw.stem}.webp', quality=86, method=6)
        print(lang, raw.stem, (out / f'{raw.stem}.webp').stat().st_size)
