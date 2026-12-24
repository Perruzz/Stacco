#!/usr/bin/env python3
"""Copies the rendered assets into store/play-listing/ in the formats Google Play asks for, and checks them.

- icon: 512x512, 32-bit PNG with alpha, at most 1 MB
- feature graphic: 1024x500, 24-bit PNG (no alpha)
- phone screenshots: 1080x1920 (9:16), 24-bit PNG (no alpha), at most 8 MB each
- video: MP4 to upload to YouTube (the Play listing takes the YouTube link)
"""
import shutil
import sys
from pathlib import Path

from PIL import Image

STORE = Path(__file__).resolve().parent.parent
WORK = STORE / 'work'
OUT = STORE / 'play-listing'

NAMES = {
    'it': ['01-conto-alla-rovescia', '02-ghiera', '03-calendario', '04-banca-ore', '05-ferie',
           '06-turni', '07-notifica-e-widget', '08-tema-scuro'],
    'en': ['01-countdown', '02-dial', '03-calendar', '04-hour-bank', '05-time-off',
           '06-shifts', '07-notification-and-widget', '08-dark-theme'],
}
FOLDER = {'it': 'it-IT', 'en': 'en'}


def rgb_png(src, dst, size):
    im = Image.open(src)
    assert im.size == size, f'{src}: {im.size} != {size}'
    im.convert('RGB').save(dst, optimize=True)
    return dst


def main(langs):
    OUT.mkdir(exist_ok=True)
    icon = Image.open(WORK / 'misc' / 'icon.png').convert('RGBA')
    assert icon.size == (512, 512)
    icon.save(OUT / 'icon-512.png', optimize=True)
    report = [('icon-512.png', icon.size, 'RGBA', (OUT / 'icon-512.png').stat().st_size)]
    for lang in langs:
        base = OUT / FOLDER[lang]
        (base / 'screenshots').mkdir(parents=True, exist_ok=True)
        fg = rgb_png(WORK / 'misc' / f'feature_{lang}.png', base / 'feature-graphic.png', (1024, 500))
        report.append((str(fg.relative_to(OUT)), (1024, 500), 'RGB', fg.stat().st_size))
        for i, name in enumerate(NAMES[lang], 1):
            dst = rgb_png(WORK / f'slides_{lang}' / f'{i:02d}.png', base / 'screenshots' / f'{name}.png', (1080, 1920))
            report.append((str(dst.relative_to(OUT)), (1080, 1920), 'RGB', dst.stat().st_size))
        video = WORK / f'stacco_{lang}_portrait.mp4'
        if video.exists():
            dst = base / f'stacco-video-{lang}.mp4'
            shutil.copyfile(video, dst)
            report.append((str(dst.relative_to(OUT)), '1080x1920', 'H.264', dst.stat().st_size))
    for name, size, mode, nbytes in report:
        print(f'{name:58s} {str(size):14s} {mode:6s} {nbytes / 1e6:6.2f} MB')
    # Google Play limits
    assert (OUT / 'icon-512.png').stat().st_size <= 1024 * 1024
    for p in OUT.rglob('screenshots/*.png'):
        assert p.stat().st_size <= 8 * 1024 * 1024 and Image.open(p).mode == 'RGB'


if __name__ == '__main__':
    main(sys.argv[1:] or ['it', 'en'])
