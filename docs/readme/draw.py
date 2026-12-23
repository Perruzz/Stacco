"""The pencil of build.py: text, colours and the small drawings the README's pictures are made of.

Every picture is one SVG that holds both languages. A browser set to Italian shows the Italian
text, any other browser the English one (`<switch>` with `systemLanguage`), and the colours follow
the light or dark theme of the system. No scripts, no images, no fonts to download.
"""
import math
from functools import lru_cache
from pathlib import Path

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from PIL import ImageFont

ROOT = Path(__file__).resolve().parents[2]
OUTFIT = ROOT / "app/src/main/res/font/outfit.ttf"

LIGHT = dict(
    bg="#F6F9F4", card="#FFFFFF", line="#DBE5DD", ink="#15201A", soft="#424E47", pri="#0E6E50", mint="#B4F1D3", onmint="#002117",
    sand="#D0954A", sandink="#8F5A14", gold="#EDB53A", sun="#FFC443", groove="#DCE4DD", pos="#0F7C52", neg="#BF3F36", office="#1C8A63",
    smart="#33709F", smartc="#D5E7F8", travel="#647E10", travelc="#E6F1C0", vac="#A8691A", vacc="#FBE4C1", hol="#6E5BAA", holc="#E7E1F9",
    sky1="#B3E4D2", sky2="#E6F0C9", sky3="#FFE9C6", hill1="#D3E6CC", hill2="#BBDCC4", bez1="#FFFFFF", bez2="#E3ECE6", face1="#1C8562", face2="#0A5640",
    arc1="#0E6E50", arc2="#4CC595", glass="#FFFFFF", wall1="#7FB6C9", wall2="#3E7C83", note="#FFFFFF", frame="#15201A",
)
DARK = dict(
    bg="#0C1411", card="#15201B", line="#25342D", ink="#E4EBE6", soft="#B9C5BE", pri="#7FDDB2", mint="#0B5540", onmint="#B4F1D3",
    sand="#E7BE83", sandink="#E7BE83", gold="#F5C957", sun="#FFD36B", groove="#2A3832", pos="#7FDDA9", neg="#FF9A8F", office="#74D3A4",
    smart="#9CC9F0", smartc="#1D3B56", travel="#C6DD7A", travelc="#3B4A10", vac="#F5C27A", vacc="#523A12", hol="#C6BAF5", holc="#393062",
    sky1="#0A2A2C", sky2="#22301E", sky3="#3A2A14", hill1="#1D2E20", hill2="#143024", bez1="#26332D", bez2="#141D18", face1="#17835F", face2="#094E39",
    arc1="#1E8F69", arc2="#8FEDC4", glass="#1D2925", wall1="#1B3A46", wall2="#0E2027", note="#1E2A25", frame="#3D4F46",
)
SANS = '-apple-system,BlinkMacSystemFont,"Segoe UI","Noto Sans","Liberation Sans",Helvetica,Arial,sans-serif'


def css(extra=""):
    names = lambda d: ";".join(f"--{k}:{v}" for k, v in d.items())
    fills = "".join(f".{k}{{fill:var(--{k})}}" for k in LIGHT)
    lines = "".join(f".s-{k}{{stroke:var(--{k});fill:none}}" for k in LIGHT)
    return (
        f"<style>:root{{{names(LIGHT)}}}@media(prefers-color-scheme:dark){{:root{{{names(DARK)}}}}}"
        f"text{{font-family:{SANS}}}{fills}{lines}.b{{font-weight:700}}.m{{font-weight:600}}.w{{fill:#fff}}{extra}</style>"
    )


def esc(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


# --- Text ---------------------------------------------------------------------------------------

@lru_cache(None)
def _outfit(weight):
    font = instantiateVariableFont(TTFont(OUTFIT), {"wght": weight})
    return font, font.getGlyphSet(), font.getBestCmap(), font["head"].unitsPerEm


def outline_width(text, size, weight=600, tracking=-0.01):
    _, glyphs, cmap, em = _outfit(weight)
    return sum(glyphs[cmap[ord(c)]].width / em * size + tracking * size for c in text) - tracking * size


def outline(text, x, y, size, cls="ink", weight=600, anchor="start", tracking=-0.01, attrs=""):
    """[text] in the typeface of the app, as a drawing: titles look the same everywhere."""
    _, glyphs, cmap, em = _outfit(weight)
    x -= {"start": 0, "middle": 0.5, "end": 1}[anchor] * outline_width(text, size, weight, tracking)
    pen = SVGPathPen(glyphs, ntos=lambda v: f"{v:.1f}".rstrip("0").rstrip("."))
    k = size / em
    for c in text:
        glyph = glyphs[cmap[ord(c)]]
        glyph.draw(TransformPen(pen, (k, 0, 0, -k, x, y)))
        x += glyph.width * k + tracking * size
    return f'<path class="{cls}" {attrs} d="{pen.getCommands()}"/>'


@lru_cache(None)
def _ruler(bold):
    for path in (f"/System/Library/Fonts/Supplemental/Arial{' Bold' if bold else ''}.ttf", f"/usr/share/fonts/truetype/liberation/LiberationSans-{'Bold' if bold else 'Regular'}.ttf"):
        if Path(path).exists():
            return ImageFont.truetype(path, 1000)
    raise SystemExit("Arial or Liberation Sans is needed to measure the text")


def width_of(text, size, bold=False):
    # The widest of the system fonts a visitor may have is about 6% wider than Arial.
    return _ruler(bold).getlength(text) / 1000 * size * 1.06


def text(s, x, y, size=16, cls="ink", anchor="start", attrs=""):
    a = "" if anchor == "start" else f' text-anchor="{anchor}"'
    return f'<text x="{x:g}" y="{y:g}" font-size="{size:g}" class="{cls}"{a}{" " + attrs if attrs else ""}>{esc(s)}</text>'


def paragraph(s, x, y, width, size=16, cls="soft", leading=1.5, anchor="start"):
    """Wrapped text; **words** in bold and in full ink. Returns the drawing and the y under its last line."""
    words, bold, glued = [], False, set()
    for part in s.split("**"):
        # A piece that follows the last one with no space in between stays attached to it.
        if words and part and not part.startswith(" ") and not open_end:
            glued.add(len(words))
        words += [(w, bold) for w in part.split(" ") if w]
        open_end = part.endswith(" ") if part else True
        bold = not bold
    lines, line, used = [], [], 0.0
    space = width_of(" ", size)
    for n, (w, b) in enumerate(words):
        stuck = n in glued
        need = width_of(w, size, b) + (0 if stuck or not line else space)
        if line and used + need > width and not stuck:
            lines.append(line)
            line, used, need = [], 0.0, width_of(w, size, b)
        line.append((w, b, stuck))
        used += need
    if line:
        lines.append(line)
    out = []
    for i, ln in enumerate(lines):
        runs, last = "", None
        for j, (w, b, stuck) in enumerate(ln):
            pre = "" if j == 0 or stuck else " "
            if b != last:
                runs += ("</tspan>" if last is not None else "") + f'<tspan class="{"b ink" if b else cls}">'
                last = b
            runs += pre + esc(w)
        a = "" if anchor == "start" else f' text-anchor="{anchor}"'
        out.append(f'<text x="{x:g}" y="{y + size + i * size * leading:g}" font-size="{size:g}"{a} xml:space="preserve">{runs}</tspan></text>')
    return "".join(out), y + size * 1.2 + (len(lines) - 1) * size * leading


# --- Two languages ------------------------------------------------------------------------------

def switch(it, en):
    return f'<switch><g systemLanguage="it">{it}</g><g>{en}</g></switch>'


def both(draw):
    """[draw] returns a drawing and its height for a language: as tall as the longer of the two."""
    (it, h1), (en, h2) = draw("it"), draw("en")
    return switch(it, en), max(h1, h2)


def say(pair, *args, **kw):
    """The same line in the two languages."""
    it, en = pair if isinstance(pair, tuple) else (pair, pair)
    return text(it, *args, **kw) if it == en else switch(text(it, *args, **kw), text(en, *args, **kw))


def title(pair, *args, **kw):
    it, en = pair if isinstance(pair, tuple) else (pair, pair)
    return outline(it, *args, **kw) if it == en else switch(outline(it, *args, **kw), outline(en, *args, **kw))


# --- Shapes -------------------------------------------------------------------------------------

def rect(x, y, w, h, r=0, cls="card", attrs=""):
    return f'<rect x="{x:g}" y="{y:g}" width="{w:g}" height="{h:g}" rx="{r:g}" class="{cls}" {attrs}/>'


def circle(x, y, r, cls="ink", attrs=""):
    return f'<circle cx="{x:g}" cy="{y:g}" r="{r:g}" class="{cls}" {attrs}/>'


def on(cx, cy, r, turn):
    a = 2 * math.pi * turn - math.pi / 2
    return cx + r * math.cos(a), cy + r * math.sin(a)


def arc(cx, cy, r, a, b, stroke, cls="s-pri", attrs=""):
    """From the share [a] to the share [b] of the turn, clockwise from 12 o'clock."""
    if b - a >= 0.999:
        return f'<circle cx="{cx:g}" cy="{cy:g}" r="{r:g}" class="{cls}" stroke-width="{stroke:g}" {attrs}/>'
    (x1, y1), (x2, y2) = on(cx, cy, r, a), on(cx, cy, r, b)
    return f'<path d="M{x1:.1f} {y1:.1f}A{r:g} {r:g} 0 {int(b - a > 0.5)} 1 {x2:.1f} {y2:.1f}" class="{cls}" stroke-width="{stroke:g}" stroke-linecap="round" {attrs}/>'


def leaf(x, y, length, degrees, cls="pos", attrs=""):
    a = math.radians(degrees)
    p = lambda u, v: f"{x + (u * math.cos(a) - v * math.sin(a)) * length:.1f} {y + (u * math.sin(a) + v * math.cos(a)) * length:.1f}"
    return f'<path class="{cls}" {attrs} d="M{p(0, 0)}Q{p(-.62, -.42)} {p(0, -1)}Q{p(.62, -.42)} {p(0, 0)}Z"/>'


def sun(x, y, r, cls="sun"):
    rays = "".join(
        f'<path d="M{x + r * 1.3 * math.cos(i * math.pi / 4):.1f} {y + r * 1.3 * math.sin(i * math.pi / 4):.1f}L{x + r * 1.62 * math.cos(i * math.pi / 4):.1f} {y + r * 1.62 * math.sin(i * math.pi / 4):.1f}" class="s-{cls}" stroke-width="{r * .24:.1f}" stroke-linecap="round"/>'
        for i in range(8)
    )
    return circle(x, y, r * 2.5, cls, 'opacity=".22"') + rays + circle(x, y, r, cls) + circle(x - r * .1, y - r * .12, r * .6, "w", 'opacity=".55"')


ICONS = {  # Material Symbols, 24 units (Apache License 2.0)
    "exit": "M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z",
    "home": "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z",
    "download": "M19 9h-4V3H9v6H5l7 7zM5 18v2h14v-2z",
    "cup": "M18.5 3H6c-1.1 0-2 .9-2 2v5.71c0 3.83 2.95 7.18 6.78 7.29 3.96.12 7.22-3.06 7.22-7v-1h.5c1.93 0 3.5-1.57 3.5-3.5S20.43 3 18.5 3zM16 5v3H6V5zm2.5 3H18V5h.5c.83 0 1.5.67 1.5 1.5S19.33 8 18.5 8zM4 19h16v2H4z",
    "person": "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z",
    "phone": "M17 1.01L7 1c-1.1 0-2 .9-2 2v18c0 1.1.9 2 2 2h10c1.1 0 2-.9 2-2V3c0-1.1-.9-1.99-2-1.99zM17 19H7V5h10v14z",
    "cloudoff": "M19.35 10.04C18.67 6.59 15.64 4 12 4c-1.48 0-2.85.43-4.01 1.17l1.46 1.46C10.21 6.23 11.08 6 12 6c3.04 0 5.5 2.46 5.5 5.5v.5H19c1.66 0 3 1.34 3 3 0 1.13-.64 2.11-1.56 2.62l1.45 1.45C23.16 18.16 24 16.68 24 15c0-2.64-2.05-4.78-4.65-4.96zM3 5.27l2.75 2.74C2.56 8.15 0 10.77 0 14c0 3.31 2.69 6 6 6h11.73l2 2L21 20.73 4.27 4 3 5.27zM7.73 10l8 8H6c-2.21 0-4-1.79-4-4s1.79-4 4-4h1.73z",
}


def icon(name, x, y, size=24, cls="ink"):
    return f'<path class="{cls}" transform="translate({x:g} {y:g}) scale({size / 24:g})" d="{ICONS[name]}"/>'


def callout(n, x, y, r=13):
    """The number of a part, as in a manual."""
    return circle(x, y, r, "ink") + text(str(n), x, y + r * .38, r * 1.12, "bg b", "middle")


def leader(n, x, y, to, r=13):
    """A callout beside the drawing, with its line to the part at [to]."""
    start = x + r if to > x else x - r
    return (
        f'<path d="M{start:.1f} {y:.1f}H{to:.1f}" class="s-bg" stroke-width="4.6" stroke-linecap="round"/>' + circle(to, y, 5, "bg")
        + f'<path d="M{start:.1f} {y:.1f}H{to:.1f}" class="s-ink" stroke-width="1.6"/>' + circle(to, y, 3.2, "ink") + callout(n, x, y, r)
    )


def mark(cx, cy, k, cls="s-pri", solid="pri", leaf_cls="pos"):
    """The Stacco mark, [k] pixels a unit."""
    hx, hy = on(cx, cy, 11 * k, 300 / 360)
    lx, ly = on(cx, cy, 19 * k, 0.915)
    return (
        arc(cx, cy, 21 * k, 0, 300 / 360, 7 * k, cls)
        + f'<path d="M{cx:g} {cy:g}L{hx:.1f} {hy:.1f}" class="{cls}" stroke-width="{5 * k:g}" stroke-linecap="round"/>'
        + circle(cx, cy, 3.6 * k, solid)
        + leaf(lx, ly, 11.5 * k, -30, leaf_cls)
    )


def gradient(name, colors, horizontal=False, extra=""):
    stops = "".join(f'<stop offset="{i / (len(colors) - 1):g}" style="stop-color:var(--{c})"/>' for i, c in enumerate(colors))
    return f'<linearGradient id="{name}" x1="0" y1="0" x2="{int(horizontal)}" y2="{int(not horizontal)}" {extra}>{stops}</linearGradient>'


def save(name, w, h, body, defs="", extra_css="", label=("", ""), gap=16):
    """Writes a picture; [label] is what a screen reader says if it opens it by itself.

    [gap] is empty room under the drawing: GitHub puts the pictures one right under the other.
    """
    h += gap
    out = ROOT / "docs/readme" / f"{name}.svg"
    svg = (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{w:g}" height="{h:g}" viewBox="0 0 {w:g} {h:g}" role="img">'
        f"<title>{esc(label[1] or name)}</title>{css(extra_css)}<defs>{defs}</defs>{body}</svg>\n"
    )
    out.write_text(svg, encoding="utf-8")
    return out, len(svg)
