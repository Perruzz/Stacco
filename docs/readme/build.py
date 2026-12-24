#!/usr/bin/env python3
"""Draws the pictures of the README in docs/readme/: run it again after changing a text.

    pip install fonttools pillow
    python3 docs/readme/build.py

GitHub shows the same README to everybody, and its pages run no scripts. A picture, though, may
hold several languages and let the browser choose: so the README is made of these panels, Italian
when the browser is in Italian and English in every other case. Every panel comes in two sizes, a
wide one and one for phones (`-m`), picked by the README's <picture>.

All the words are in this file. The same instructions as plain text, with real screenshots, are in
docs/manuale.md and docs/manual.md.
"""
from draw import (
    arc, both, callout, circle, gradient, icon, leader, leaf, mark, on, outline, outline_width, paragraph, rect, save, say, sun, switch, text, title, width_of,
)

WIDE, NARROW = 840, 400


def panel(w, h):
    return rect(0.75, 0.75, w - 1.5, h - 1.5, 28, "bg") + f'<rect x="0.75" y="0.75" width="{w - 1.5:g}" height="{h - 1.5:g}" rx="28" class="s-line" stroke-width="1.5"/>'


# --- The app, drawn in its own dp (a screen 411 wide) -------------------------------------------

def screen(x, y, w, height, inner, name):
    k = w / 411
    clip = f'<clipPath id="{name}"><rect width="411" height="{height}" rx="44"/></clipPath>'
    return (
        rect(x - 7, y - 7, w + 14, height * k + 14, 44 * k + 6, "frame")
        + f'<g transform="translate({x:g} {y:g}) scale({k:.4f})"><g clip-path="url(#{name})">{inner}</g></g>',
        clip,
    )


def sky(height):
    return (
        rect(0, 0, 411, height, 0, "bg")
        + f'<rect width="411" height="{height}" style="fill:url(#sky)"/>'
        + f'<path class="hill1" d="M0 {height * .78:.0f}C70 {height * .74:.0f} 110 {height * .74:.0f} 190 {height * .80:.0f}S330 {height * .76:.0f} 411 {height * .79:.0f}V{height}H0Z"/>'
        + f'<path class="hill2" d="M0 {height * .85:.0f}C90 {height * .86:.0f} 130 {height * .79:.0f} 220 {height * .80:.0f}S350 {height * .87:.0f} 411 {height * .84:.0f}V{height}H0Z"/>'
    )


SKY = gradient("sky", ["sky1", "sky2", "sky3", "bg"])
FACE = '<linearGradient id="face" x1=".15" y1="0" x2=".8" y2="1"><stop offset="0" style="stop-color:var(--face1)"/><stop offset="1" style="stop-color:var(--face2)"/></linearGradient>'
BEZEL = '<linearGradient id="bezel" x1=".25" y1="0" x2=".75" y2="1"><stop offset="0" style="stop-color:var(--bez1)"/><stop offset="1" style="stop-color:var(--bez2)"/></linearGradient>'


def status(clock="15:37"):
    return text(clock, 34, 34, 14, "soft m") + rect(352, 23, 22, 11, 3, "soft") + circle(338, 29, 5, "soft")


def bezel(cx, cy, r=137, turned=0):
    """The dial's bezel: ticks and numbers, turned by some minutes."""
    out = circle(cx, cy + 5, r + 6, "ink", 'opacity=".07"') + f'<circle cx="{cx}" cy="{cy}" r="{r}" style="fill:url(#bezel)"/>'
    for i in range(60):
        a = i / 60 + turned / 30
        long = i % 2 == 0
        (x1, y1), (x2, y2) = on(cx, cy, r - 4, a), on(cx, cy, r - (10 if long else 7.5), a)
        out += f'<path d="M{x1:.1f} {y1:.1f}L{x2:.1f} {y2:.1f}" class="s-soft" stroke-width="{1.5 if long else 1}" opacity="{.55 if long else .3}" stroke-linecap="round"/>'
    for i in range(1, 6):
        n = -5 * i + 30 * round((turned + 5 * i) / 30)
        x, y = on(cx, cy, r - 21, i / 6 + turned / 30)
        label = f"±{abs(n)}" if abs(n) == 15 and not turned else f"{'−' if n < 0 else '+'}{abs(n)}"
        out += f'<text x="{x:.1f}" y="{y:.1f}" font-size="11" class="soft b" text-anchor="middle" dominant-baseline="central" transform="rotate({(i / 6 + turned / 30) * 360:.0f} {x:.1f} {y:.1f})">{label}</text>'
    zx, zy = on(cx, cy, r - 21, turned / 30)
    return out + circle(zx, zy, 4.6, "pri" if not turned else "gold")


def button(cx, cy, r=99, second=57):
    out = f'<path d="M{cx - 9} {cy - r + 4}L{cx} {cy - r - 7}L{cx + 9} {cy - r + 4}Z" class="face1"/>'
    out += f'<circle cx="{cx}" cy="{cy}" r="{r}" style="fill:url(#face)"/>'
    out += f'<circle cx="{cx}" cy="{cy}" r="{r - 7}" fill="none" stroke="#fff" stroke-opacity=".16" stroke-width="1.5"/>'
    x, y = on(cx, cy, r - 7, second / 60)
    return out + circle(x, y, 2.8, "w")


def day_ring(cx, cy, share, r=153):
    """The working day: a morning, the break in sand, the afternoon, and the sun where it is now."""
    a, b, c = 0.459, 0.518, share
    out = f'<circle cx="{cx}" cy="{cy}" r="{r}" class="s-ink" stroke-width="10" opacity=".12"/>'
    out += arc(cx, cy, r, 0, a - .007, 10, "s-arc1") + arc(cx, cy, r, a + .007, b - .007, 10, "s-sand") + arc(cx, cy, r, b + .007, c, 10, "s-arc2")
    x, y = on(cx, cy, r, .882)
    return out + circle(x, y, 3.2, "gold") + f'<circle cx="{x:.1f}" cy="{y:.1f}" r="6.2" class="s-gold" stroke-width="1.4" opacity=".5"/>' + sun(*on(cx, cy, r, c), 8.6)


def segments(x, y, w, pairs):
    half = w / 2
    return (
        f'<rect x="{x}" y="{y}" width="{w}" height="46" rx="20" class="ink" opacity=".12"/>' + rect(x + 4, y + 4, half - 8, 38, 16, "mint")
        + say(pairs[0], x + half / 2, y + 28, 14, "onmint b", "middle") + say(pairs[1], x + half * 1.5, y + 28, 14, "soft b", "middle")
    )


def glass(x, y, w, h, r=30):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" class="glass" opacity=".86"/>'


def big(parts, cx, y, size, unit, cls="ink"):
    """A number with its units set small: [("1", "h"), ("29", "m")]."""
    total = sum(outline_width(a, size) + outline_width(b, unit, 500) + 10 for a, b in parts) - 10
    x, out = cx - total / 2, ""
    for a, b in parts:
        out += outline(a, x, y, size, cls)
        x += outline_width(a, size) + 3
        out += outline(b, x, y, unit, "soft" if cls == "ink" else cls, 500)
        x += outline_width(b, unit, 500) + 7
    return out


def today_screen(height=800):
    cx, cy = 205.5, 470
    s = sky(height) + status()
    s += say(("Mercoledì 16 dicembre", "Wednesday 16 December"), 20, 78, 14, "soft b")
    s += say(("Buon pomeriggio, Giulia", "Good afternoon, Emma"), 20, 102, 19, "ink b")
    s += say(("Stacchi tra", "You leave in"), cx, 158, 16, "soft b", "middle")
    s += big([("1", "h"), ("29", "m"), ("", "58s")], cx, 247, 84, 30)
    s += say(("alle 17:07", "at 17:07"), cx, 286, 16, "soft b", "middle")
    s += day_ring(cx, cy, .824) + bezel(cx, cy) + button(cx, cy)
    s += icon("exit", cx - 11, cy - 62, 22, "w") + say(("Timbra uscita", "Clock out"), cx, cy - 20, 14, "w b", "middle")
    s += outline("15:37", cx, cy + 20, 40, "w", anchor="middle")
    s += f'<rect x="{cx - 32}" y="{cy + 34}" width="64" height="21" rx="10.5" fill="#fff" fill-opacity=".18"/>' + say(("adesso", "now"), cx, cy + 49, 12, "w b", "middle")
    for x, sign in ((62, "−"), (349, "+")):
        s += circle(x, 614, 21, "glass") + text(sign, x, 622, 24, "ink m", "middle")
    s += segments(20, 656, 371, [("Standard · 17:07", "Standard · 17:07"), ("Con banca ore · 16:07", "With hour bank · 16:07")])
    s += glass(20, 718, 371, 200) + title(("Timbrature", "Badge stamps"), 40, 756, 19)
    return s


def calendar_screen(height=600):
    s = sky(height) + status()
    s += title(("Dicembre", "December"), 20, 106, 36) + outline("2026", 20 + max(outline_width("Dicembre", 36), outline_width("December", 36)) + 10, 106, 22, "soft")
    for x, p in ((330, "M333 84l-7 7 7 7"), (376, "M373 84l7 7-7 7")):
        s += circle(x, 91, 20, "glass") + f'<path d="{p}" class="s-ink" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/>'
    s += glass(20, 128, 371, 446)
    left, step, top, row = 55, 50.2, 190, 61
    for i, d in enumerate([("Lun", "Mon"), ("Mar", "Tue"), ("Mer", "Wed"), ("Gio", "Thu"), ("Ven", "Fri"), ("Sab", "Sat"), ("Dom", "Sun")]):
        s += say(d, left + i * step, 158, 12, "soft b", "middle")
    kind = {2: "smart", 3: "travel", 7: "hol", 8: "hol", 10: "smart", 15: "smart", 18: "smart", 22: "smart", 24: "vac", 25: "hol", 28: "vac", 29: "vac", 30: "vac", 31: "vac"}
    office = {1: 12, 4: -20, 9: 0, 11: 15, 14: 20}
    cell = lambda d: (left + d % 7 * step, top + d // 7 * row)  # 1 December 2026 is a Tuesday
    d = 1
    while d <= 31:
        if d in kind:
            end = d
            while kind.get(end + 1) == kind[d] and (end + 1) % 7 != 0:
                end += 1
            (x1, y), (x2, _) = cell(d), cell(end)
            s += rect(x1 - 23, y - 19, x2 - x1 + 46, 55, 17, kind[d] + "c")
            d = end
        d += 1
    for d in range(1, 32):
        x, y = cell(d)
        ink = "ink" if d in kind or d in office or d % 7 not in (5, 6) else "soft"
        if d in office:
            v = office[d]
            # Short of its hours a ring never looks closed: the round ends of its arc would hide the gap.
            s += f'<circle cx="{x}" cy="{y}" r="16.5" class="s-groove" stroke-width="2.6"/>' + arc(x, y, 16.5, 0, min(1 + v / 480, .955) if v < 0 else 1, 2.6, "s-office")
            # Just outside it, an hour a turn: what the day brought, in gold, or the other way round what is missing.
            if v > 0:
                s += arc(x, y, 19.25, 0, min(v / 60, 1), 1.5, "s-gold")
            elif v < 0:
                s += arc(x, y, 19.25, max(1 + v / 60, 0), 1, 1.5, "s-neg")
            s += text("±0" if v == 0 else f"{'−' if v < 0 else '+'}{abs(v)}m", x, y + 32, 11, ("soft" if v == 0 else "neg" if v < 0 else "pos") + " b", "middle")
        elif d == 16:
            s += arc(x, y, 16.5, 0, .82, 2.6, "s-office") + circle(x, y, 13, "pri")
            ink = "bg"
        elif d not in kind and d % 7 not in (5, 6):
            s += f'<circle cx="{x}" cy="{y}" r="16.5" class="s-groove" stroke-width="2.6"/>'
        s += text(str(d), x, y + 5, 14, ink + " b", "middle")
        if d in kind:
            c = kind[d]
            s += icon("home", x - 6.5, y + 15, 13, c) if c == "smart" else circle(x, y + 22, 4, c) if c != "hol" else leaf(x, y + 28, 12, 0, c)
    x = 40
    for share, c in ((102, "office"), (85, "smart"), (17, "travel"), (85, "vac"), (42, "hol")):
        s += rect(x, 500, share - 3, 10, 5, c)
        x += share

    def legend(i):
        x, out = 40, ""
        for pair, n, c in ((("Sede", "Office"), 6, "office"), (("Smart", "Remote"), 5, "smart"), (("Ferie", "Vacation"), 5, "vac"), (("Festa", "Holiday"), 3, "hol")):
            out += circle(x + 4.5, 532, 4.5, c) + text(pair[i], x + 14, 536, 11.5, "soft b")
            x += 14 + width_of(pair[i], 11.5, True) + 3
            out += text(str(n), x, 536.5, 13, "ink b")
            x += 8 + (18 if i == 0 else 9)
        return out

    s += switch(legend(0), legend(1))
    return s


def bank_screen(height=600):
    s = sky(height) + status()
    s += title(("Banca ore", "Hour bank"), 205.5, 92, 22, anchor="middle") + say(("Venerdì 4 dicembre", "Friday 4 December"), 205.5, 126, 16, "soft b", "middle")
    s += big([("+2", "h"), ("35", "m")], 205.5, 214, 84, 32, "pos") + text("−20m", 205.5, 246, 14, "soft b", "middle")
    # The balance at the end of each day since 1 October, when the hours of the quarter before expired.
    quarter = [0, 12, 12, 12, 7, 7, -8, -8, 10, 10, 10, -5, -5, -15, -30, -10, -10, -10, 8, 8, 20, 20, 25, 25, 25, 0, 0, 15, 15, 33, 33,
               33, 8, -7, 13, 13, 18, 18, 18, 8, 8, 34, 34, 34, 34, 34, 34, 34, 54, 54, 84, 84, 84, 89, 89, 106, 106, 183, 183, 183, 163,
               175, 175, 175, 155, 155, 155, 155, 155, 155, 155, 170, 170, 170, 190, 190, 190]
    zero = 430
    at = lambda day: (round(20 + 371 * day / len(quarter), 1), round(zero - [0, *quarter][day] * .73, 1))
    # A flat stretch needs only its two ends.
    flat = lambda day: 0 < day < len(quarter) and at(day - 1)[1] == at(day)[1] == at(day + 1)[1]
    pts = [at(day) for day in range(len(quarter) + 1) if not flat(day)]
    line = f"M{pts[0][0]:g} {pts[0][1]:g}" + "".join(f"C{(p[0] + q[0]) / 2:g} {p[1]:g} {(p[0] + q[0]) / 2:g} {q[1]:g} {q[0]:g} {q[1]:g}" for p, q in zip(pts, pts[1:]))
    (look, there), (end, now) = at(65), at(len(quarter))  # a finger on 4 December
    s += f'<path d="{line}V{zero}H20Z" style="fill:url(#area)"/><path d="M0 {zero}H411" class="s-soft" stroke-dasharray="3 5" opacity=".6"/>'
    s += f'<path d="{line}" class="s-pos" stroke-width="3.2" stroke-linejoin="round" opacity=".45"/>'
    s += f'<clipPath id="seen"><rect width="{look:g}" height="600"/></clipPath><path d="{line}" class="s-pos" stroke-width="3.6" stroke-linejoin="round" clip-path="url(#seen)"/>'
    s += f'<path d="M{look:g} 262V460" class="s-ink" stroke-width="1.6" opacity=".4"/>' + circle(look, there, 14, "pos", 'opacity=".22"') + circle(look, there, 7, "w") + circle(look, there, 4.6, "pos")
    s += circle(end - 3, now, 4.5, "pos", 'opacity=".5"')
    s += say(("1 ottobre", "1 October"), 20, 470, 12, "soft b") + say(("Questo trimestre", "This quarter"), 205.5, 470, 12, "ink b", "middle") + say(("Oggi", "Today"), 391, 470, 12, "soft b", "end")
    for x, pair in ((20, ("Imposta saldo", "Set balance")), (210.5, ("Rettifica", "Adjust"))):
        s += rect(x, 480, 180.5, 48, 20, "mint", 'opacity=".75"') + say(pair, x + 90, 509, 14, "onmint b", "middle")
    s += glass(20, 544, 371, 200) + title(("Scadenze", "Deadlines"), 40, 582, 19)
    return s


AREA = '<linearGradient id="area" x1="0" y1="0" x2="0" y2="1"><stop offset="0" style="stop-color:var(--pos)" stop-opacity=".34"/><stop offset="1" style="stop-color:var(--pos)" stop-opacity=".02"/></linearGradient>'


def home_screen(height=600):
    """Stacco without opening it: the live notification, the widget and the Quick Settings tile."""
    s = f'<rect width="411" height="{height}" style="fill:url(#wall)"/>' + circle(320, 420, 210, "w", 'opacity=".07"') + circle(60, 560, 170, "w", 'opacity=".06"')
    s += text("15:37", 34, 34, 14, "w m") + rect(352, 23, 22, 11, 3, "w") + circle(338, 29, 5, "w")
    # Quick Settings tile
    s += rect(20, 60, 180, 66, 33, "mint") + f'<g transform="translate(36 75) scale(1.5)">{mark(12, 12, .5, "s-onmint", "onmint", "onmint")}</g>'
    s += say(("Timbra uscita", "Clock out"), 84, 98, 15, "onmint b")
    s += rect(211, 60, 180, 66, 33, "w", 'opacity=".22"') + circle(244, 93, 11, "w", 'opacity=".7"') + rect(268, 88, 82, 10, 5, "w", 'opacity=".6"')
    # Live notification
    s += rect(20, 144, 371, 132, 28, "note") + circle(52, 178, 15, "pri") + f'<g transform="translate(43 169)">{mark(9, 9, .36, "s-bg", "bg", "bg")}</g>'
    s += text("Stacco", 78, 172, 12.5, "soft b") + say(("Stacchi alle 17:07", "You leave at 17:07"), 78, 192, 16.5, "ink b") + outline("1:29:58", 371, 190, 19, "pri", anchor="end")
    s += rect(40, 212, 132, 8, 4, "office") + rect(175, 212, 18, 8, 4, "sand") + rect(196, 212, 100, 8, 4, "office") + rect(296, 212, 75, 8, 4, "groove") + sun(296, 216, 6.4)
    s += say(("Timbra uscita", "Clock out"), 40, 255, 14, "pri b")
    # Widget
    s += rect(20, 304, 180, 226, 30, "mint") + arc(45, 334, 9, 0, 1, 3, "s-pri", 'opacity=".25"') + arc(45, 334, 9, 0, .82, 3, "s-pri") + text("Stacco", 64, 339, 14.5, "pri b")
    s += say(("Stacchi alle", "You leave at"), 38, 398, 13, "onmint") + outline("17:07", 38, 436, 38, "onmint", 700) + say(("Banca ore +3h 10m", "Hour bank +3h 10m"), 38, 459, 13, "onmint")
    s += rect(36, 472, 148, 46, 20, "pri") + say(("Timbra uscita", "Clock out"), 110, 500, 14, "bg b", "middle")
    # The icon and its shortcut
    s += rect(214, 420, 177, 52, 22, "note") + f'<g transform="translate(229 434)">{mark(12, 12, .5)}</g>' + say(("Timbra adesso", "Stamp now"), 262, 451, 13.5, "ink b")
    s += '<circle cx="300" cy="512" r="30" style="fill:url(#face)"/>' + mark(300, 512, .78, "s-w0", "w", "leafc") + text("Stacco", 300, 560, 13, "w m", "middle")
    return s


WALL = gradient("wall", ["wall1", "wall2"])
ICON_CSS = ".s-w0{stroke:#fff;fill:none}.leafc{fill:#C9F2DD}"


# --- Panels -------------------------------------------------------------------------------------

def figure(name, number, heading, lead, parts, draw, height, spots, note, defs, extra=""):
    """A screen with its parts numbered and, beside it or under it, what each of them does."""
    for narrow in (False, True):
        w = NARROW if narrow else WIDE
        pw = 268 if narrow else 292
        # On a phone the screen comes under the words that open the figure, however many lines they take.
        px, py = ((w - pw) / 2, 30 + 58 + max(paragraph(t, 0, 0, w - 52, 15)[1] for t in lead) + 24) if narrow else (68, 48)
        k = pw / 411
        body, clip = screen(px, py, pw, height, draw(height), "scr")
        r = 12 if narrow else 13
        dots = "".join(leader(i + 1, px - 7 - 22 if side == "l" else px + pw + 7 + 22, py + y * k, px + x * k, r) for i, (side, x, y) in enumerate(spots))
        tx, tw = (26, w - 52) if narrow else (436, w - 436 - 40)

        def legend(lang):
            i = 0 if lang == "it" else 1
            top = 30 if narrow else 44
            out = text(f"FIG. {number}", tx, top + 12, 12.5, "pri b", attrs='letter-spacing="1.5"')
            out += outline(heading[i], tx, top + 47, 30 if not narrow else 27)
            y = top + 58
            if narrow:
                p, _ = paragraph(lead[i], tx, y, tw, 15)
                out += p
                y = py + height * k + 34
            else:
                p, y = paragraph(lead[i], tx, y, tw, 16)
                out += p
                y += 20
            for n, (it, en) in enumerate(parts):
                p, end = paragraph((it, en)[i], tx + 38, y, tw - 38, 15)
                out += callout(n + 1, tx + 12, y + 10, 11.5) + p
                y = end + 13
            if note:
                p, end = paragraph(note[i], tx, y + 5, tw, 14)
                out += p
                y = end + 8
            return out, y

        words, bottom = both(legend)
        h = max(bottom + 24, 0 if narrow else py + height * k + 48)
        save(name + ("-m" if narrow else ""), w, round(h), panel(w, round(h)) + body + dots + words, clip + defs, extra, heading)


def card_table(name, heading, lead, columns, rows):
    """Two columns, the case on the left and what to do on the right."""
    for narrow in (False, True):
        w = NARROW if narrow else WIDE
        x, inner = (24, w - 48) if narrow else (44, w - 88)
        first = inner if narrow else inner * .47

        def table(lang):
            i = 0 if lang == "it" else 1
            out = outline(heading[i], x, 72 if not narrow else 62, 30 if not narrow else 26)
            p, y = paragraph(lead[i], x, 84 if not narrow else 74, inner, 16 if not narrow else 15)
            out += p
            y += 20
            out += text(columns[i][0], x, y + 12, 12.5, "pri b", attrs='letter-spacing=".6"')
            if not narrow:
                out += text(columns[i][1], x + first + 24, y + 12, 12.5, "pri b", attrs='letter-spacing=".6"')
            y += 24
            for it, en in rows:
                left, right = (it, en)[i]
                out += f'<path d="M{x} {y:.1f}H{x + inner}" class="s-line" stroke-width="1.5"/>'
                a, y1 = paragraph(left, x, y + 11, first, 15, "ink")
                b, y2 = paragraph(right, x, y1 + 5, inner, 15) if narrow else paragraph(right, x + first + 24, y + 11, inner - first - 24, 15)
                out += a + b
                y = max(y1, y2) + 10
            return out, y

        words, bottom = both(table)
        h = round(bottom + 24)
        save(name + ("-m" if narrow else ""), w, h, panel(w, h) + words, label=heading)


def hero():
    """A working day in twenty seconds: the light changes, the sun walks along the ring, the leaf comes out."""
    # The light of the day, four skies fading into each other over the loop.
    moments = {
        "dawn": (["#C3DAF1", "#F7D8D6", "#FFE9CF"], ["#101E37", "#37284A", "#42262D"]),
        "noon": (["#A9E3D3", "#CFF2E0", "#F0F8EE"], ["#06292B", "#063028", "#093020"]),
        "gold": (["#C6E2D2", "#FBE4AE", "#FFE9CA"], ["#13282D", "#332917", "#392711"]),
        "dusk": (["#BFC7EC", "#DBCDEB", "#F4DDE1"], ["#0B112B", "#211F49", "#38284B"]),
    }
    defs, dark, light = FACE + BEZEL, "", ""
    for n, (l, d) in moments.items():
        defs += f'<linearGradient id="{n}" x1="0" y1="0" x2="0" y2="1">' + "".join(f'<stop offset="{i / 2}" class="{n}{i}"/>' for i in range(3)) + "</linearGradient>"
        light += "".join(f".{n}{i}{{stop-color:{c}}}" for i, c in enumerate(l))
        dark += "".join(f".{n}{i}{{stop-color:{c}}}" for i, c in enumerate(d))
    ring = 153
    length = 2 * 3.14159265 * ring
    T = 20
    frames = [  # what the button says, and between which shares of the loop
        (("Timbra entrata", "Clock in"), "08:37", 0, .13),
        (("Vado in pausa", "Start lunch break"), "12:31", .13, .43),
        (("Rientro dalla pausa", "Back from break"), "13:01", .43, .50),
        (("Timbra uscita", "Clock out"), "17:07", .50, .80),
    ]
    anim = f"""
.sky{{opacity:0;animation:{T}s linear infinite}}.k-dawn{{animation-name:kdawn}}.k-noon{{animation-name:knoon}}.k-gold{{animation-name:kgold}}.k-dusk{{animation-name:kdusk}}
@keyframes kdawn{{0%,12%{{opacity:1}}30%,94%{{opacity:0}}100%{{opacity:1}}}}
@keyframes knoon{{0%,12%{{opacity:0}}30%,50%{{opacity:1}}68%,100%{{opacity:0}}}}
@keyframes kgold{{0%,50%{{opacity:0}}66%,74%{{opacity:1}}86%,100%{{opacity:0}}}}
@keyframes kdusk{{0%,74%{{opacity:0}}84%,93%{{opacity:1}}100%{{opacity:0}}}}
.trail{{stroke-dasharray:{length:.1f};stroke-dashoffset:{length:.1f};animation:trail {T}s linear infinite}}
@keyframes trail{{0%,8%{{stroke-dashoffset:{length:.1f}}}80%,96%{{stroke-dashoffset:0}}98%{{stroke-dashoffset:0;opacity:1}}99.9%{{stroke-dashoffset:0;opacity:0}}100%{{stroke-dashoffset:{length:.1f};opacity:0}}}}
.pause{{opacity:0;animation:pause {T}s linear infinite}}@keyframes pause{{0%,44%{{opacity:0}}47%,96%{{opacity:1}}99%,100%{{opacity:0}}}}
.walk{{transform-origin:0 0;animation:walk {T}s linear infinite}}@keyframes walk{{0%,8%{{transform:rotate(0)}}80%,100%{{transform:rotate(360deg)}}}}
.orb{{animation:orb {T}s linear infinite}}@keyframes orb{{0%,4%{{opacity:0}}8%,79%{{opacity:1}}82%,100%{{opacity:0}}}}
.leafup{{transform-origin:0 0;transform:scale(0);animation:leafup {T}s cubic-bezier(.3,1.7,.5,1) infinite}}@keyframes leafup{{0%,82%{{transform:scale(0)}}87%,96%{{transform:scale(1)}}99%,100%{{transform:scale(0)}}}}
.dial{{animation:dial {T}s ease-in-out infinite}}@keyframes dial{{0%,79%{{opacity:1}}83%,97%{{opacity:0}}100%{{opacity:1}}}}
.done{{opacity:0;animation:done {T}s ease-in-out infinite}}@keyframes done{{0%,81%{{opacity:0}}85%,96%{{opacity:1}}99%,100%{{opacity:0}}}}
""" + "".join(
        f".f{i}{{opacity:0;animation:f{i} {T}s linear infinite}}@keyframes f{i}{{{'0%,' if a == 0 else f'0%,{a * 100:.1f}%{{opacity:0}}'}{a * 100 + (0 if a == 0 else 1.2):.1f}%,{b * 100:.1f}%{{opacity:1}}{b * 100 + 1.2:.1f}%,{'98' if a == 0 else '100'}%{{opacity:0}}{'100%{opacity:1}' if a == 0 else ''}}}"
        for i, (_, _, a, b) in enumerate(frames)
    )
    # Without motion: the afternoon, the ring as in Fig. 1.
    still = f"@media(prefers-reduced-motion:reduce){{*{{animation:none!important}}.k-gold,.f3,.pause{{opacity:1}}.trail{{stroke-dashoffset:{length * .176:.1f}}}.walk{{transform:rotate(297deg)}}}}"
    css = light + f"@media(prefers-color-scheme:dark){{{dark}}}" + anim + still + ".star{opacity:0;animation:kdusk 20s linear infinite}"

    for narrow in (False, True):
        w, h = (NARROW, 724) if narrow else (WIDE, 460)
        cx, cy, k = (200, 506, 1.0) if narrow else (636, 226, 1.04)
        s = f'<clipPath id="frame"><rect width="{w}" height="{h}" rx="32"/></clipPath><g clip-path="url(#frame)">'
        for n in moments:
            s += f'<rect width="{w}" height="{h}" class="sky k-{n}" style="fill:url(#{n})"/>'
        # Stars at dusk, away from the words and from the instrument.
        words_box = (0, 40, w, 330) if narrow else (40, 50, 430, 350)
        for i in range(70):
            sx, sy = (i * 97 % 101) / 101 * w, (i * 41 % 53) / 53 * h * .74 + 10
            if (sx - cx) ** 2 + (sy - cy) ** 2 < (190 * k) ** 2 or words_box[0] < sx < words_box[2] and words_box[1] < sy < words_box[3]:
                continue
            s += circle(sx, sy, .9 + .5 * (i % 3), "w star", f'style="animation-delay:{-.02 * i:.2f}s" fill-opacity=".85"')
        s += f'<path class="hill1" opacity=".8" d="M0 {h - 76}C{w * .17:.0f} {h - 118} {w * .3:.0f} {h - 104} {w * .5:.0f} {h - 72}S{w * .82:.0f} {h - 112} {w} {h - 82}V{h}H0Z"/>'
        s += f'<path class="hill2" opacity=".85" d="M0 {h - 40}C{w * .2:.0f} {h - 26} {w * .36:.0f} {h - 82} {w * .58:.0f} {h - 66}S{w * .88:.0f} {h - 22} {w} {h - 44}V{h}H0Z"/>'
        # The instrument
        s += f'<g transform="translate({cx} {cy}) scale({k})">'
        s += f'<circle r="{ring}" class="s-ink" stroke-width="10" opacity=".12"/>'
        s += f'<g transform="rotate(-90)"><circle r="{ring}" class="s-arc2 trail" stroke-width="10" stroke-linecap="round"/></g>'
        s += '<g class="pause">' + arc(0, 0, ring, .466, .511, 10, "s-sand") + "</g>"
        s += '<g class="dial">' + bezel(0, 0) + button(0, 0, second=12)
        for i, (words, clock, _, _) in enumerate(frames):
            s += f'<g class="f{i}">' + icon("cup" if i in (1, 2) else "exit", -11, -62, 22, "w") + say(words, 0, -20, 14.5, "w b", "middle") + outline(clock, 0, 22, 42, "w", anchor="middle") + "</g>"
        s += "</g>"
        s += '<g class="done">' + say(("Giornata conclusa", "Day done"), 0, -42, 16, "soft b", "middle") + big([("8", "h")], 0, 28, 74, 30)
        s += say(("Buona serata.", "Have a nice evening."), 0, 64, 16, "pos b", "middle") + "</g>"
        lx, ly = on(0, 0, ring, .915)
        s += f'<g transform="translate({lx:.1f} {ly:.1f})"><g class="leafup">{leaf(0, 0, 37, -30)}</g></g>'
        s += f'<g class="walk"><g class="orb">{sun(0, -ring, 9.5)}</g></g></g>'
        # The words
        x, y = (28, 0) if narrow else (52, 0)
        s += mark(x + 25, 71 if narrow else 85, 1.12) + outline("Stacco", x + 62, 88 if narrow else 102, 50)
        size = 31 if narrow else 37
        lines = {"it": ["Sai sempre a che", "ora stacchi."], "en": ["Always know when", "you can leave."]}
        subs = {
            "it": "App Android per timbrature, pausa pranzo e banca ore. Gratuita, senza account: i dati restano sul telefono.",
            "en": "An Android app for badge stamps, lunch breaks and your hour bank. Free, no account: your data stays on the phone.",
        }

        def pitch(lang):
            top = 156 if narrow else 188
            out = "".join(outline(t, x, top + i * size * 1.16, size) for i, t in enumerate(lines[lang]))
            p, end = paragraph(subs[lang], x, top + size * 1.16 + 24, 344 if narrow else 352, 16 if narrow else 17, "ink")
            return out + p, end

        words, _ = both(pitch)
        s += words + "</g>"
        save("hero" + ("-m" if narrow else ""), w, h, s, defs, css, ("Stacco", "Stacco"))


def columns(name, heading, items, tail, numbered=True):
    """Short texts side by side on a wide page, one under the other on a phone: steps in order, or plain facts."""
    for narrow in (False, True):
        w = NARROW if narrow else WIDE

        def badge(n, x, y):
            words = text(str(n + 1), x + 17, y + 23, 17, "onmint b", "middle") if numbered else icon(items[n][2], x + 7, y + 7, 20, "onmint")
            return circle(x + 17, y + 17, 17, "mint") + words

        def draw(lang):
            i = 0 if lang == "it" else 1
            x = 24 if narrow else 44
            out = outline(heading[i], x, 62 if narrow else 72, 26 if narrow else 30)
            if narrow:
                y = 92
                for n, item in enumerate(items):
                    out += badge(n, x, y) + outline(item[0][i], x + 50, y + 23, 20)
                    p, end = paragraph(item[1][i], x + 50, y + 32, w - 48 - 50, 15)
                    out += p
                    if numbered and n < len(items) - 1:
                        out += f'<path d="M{x + 17} {y + 42}V{end + 14:.0f}" class="s-groove" stroke-width="2.5" stroke-linecap="round"/>'
                    y = end + 22
            else:
                y, gap = 0, 22 if len(items) > 3 else 30
                col = (w - 88 - (len(items) - 1) * gap) / len(items)
                for n, item in enumerate(items):
                    cx = x + n * (col + gap)
                    out += badge(n, cx, 104)
                    if numbered and n < len(items) - 1:
                        out += f'<path d="M{cx + 44} 121H{cx + col + gap - 10:.0f}" class="s-groove" stroke-width="2.5" stroke-linecap="round"/>'
                    out += outline(item[0][i], cx, 170, 20)
                    p, end = paragraph(item[1][i], cx, 180, col, 15)
                    out += p
                    y = max(y, end)
                y += 14
            if tail:
                p, y = paragraph(tail[i], x, y + 2, w - 2 * x, 14)
                out += p
            return out, y

        body, bottom = both(draw)
        h = round(bottom + (26 if tail else 14))
        save(name + ("-m" if narrow else ""), w, h, panel(w, h) + body, label=heading)


def sums():
    """How the hours are counted, written as the sums they are."""
    heading = ("Come si contano le ore", "How the hours are counted")
    rows = [
        ([("Uscita", "Exit", "ink")], [("entrata", "entry", "ink"), ("+",), ("ore dovute", "hours due", "pri"), ("+",), ("pausa", "break", "sandink")],
         ("08:37 + 8h + 30m = 17:07",) * 2),
        ([("Pausa", "Break", "sandink")], [("la più lunga tra quella fatta e la minima", "the longer of the one taken and the minimum", "ink")],
         ("20 minuti timbrati, 30 di minima: se ne contano 30. Non timbrata: si toglie la minima, tranne nelle giornate fino a 6 ore.",
          "20 minutes stamped, 30 minimum: 30 are counted. Not stamped: the minimum is taken off, except on days of up to 6 hours.")),
        ([("Saldo del giorno", "Balance of the day", "pos")], [("ore lavorate", "hours worked", "ink"), ("−",), ("ore dovute", "hours due", "pri")],
         ("Va in banca ore. Un permesso abbassa le ore dovute.", "It goes to the hour bank. Hours of leave lower the hours due.")),
        ([("Uscita con banca ore", "Exit with the bank", "pos")], [("uscita", "exit", "ink"), ("−",), ("saldo", "balance", "pos")],
         ("Mai sotto le ore minime del tuo contratto. Con un saldo negativo l'uscita si sposta in avanti.",
          "Never below the minimum hours of your contract. With a negative balance the exit moves later.")),
    ]
    for narrow in (False, True):
        w = NARROW if narrow else WIDE
        x = 24 if narrow else 44
        size = 17 if narrow else 20

        def draw(lang):
            i = 0 if lang == "it" else 1
            out = outline(heading[i], x, 62 if narrow else 72, 26 if narrow else 30)
            y = 84 if narrow else 98
            for left, right, note in rows:
                out += f'<path d="M{x} {y:.1f}H{w - x}" class="s-line" stroke-width="1.5"/>'
                words = [left[0], ("=",)] + right
                px, py = x, y + size + 16
                for word in words:
                    t = word[0] if len(word) == 1 else word[i]
                    cls = "soft" if len(word) == 1 else word[2]
                    pieces = t.split(" ") if len(word) > 1 and outline_width(t, size) > w - 2 * x - (px - x) else [t]
                    for piece in pieces:
                        ww = outline_width(piece, size)
                        if px + ww > w - x:
                            px, py = x, py + size * 1.35
                        out += outline(piece, px, py, size, cls)
                        px += ww + size * (.26 if piece is not pieces[-1] else .38)
                p, end = paragraph(note[i], x, py + 9, w - 2 * x, 15)
                out += p
                y = end + 13
            return out, y

        body, bottom = both(draw)
        h = round(bottom + 14)
        save("sums" + ("-m" if narrow else ""), w, h, panel(w, h) + body, label=heading)


def buttons():
    for name, words, sub, colors, ink, glyph in (
        ("download", ("Scarica l'APK", "Download the APK"), ("Android 8.0 o successivo", "Android 8.0 or later"), ("#1C8562", "#0A5640"), "#FFFFFF", "download"),
        ("coffee", ("Offrimi un caffè", "Buy me a coffee"), ("se Stacco ti fa uscire in orario", "if Stacco gets you out on time"), ("#FFD672", "#F2AC33"), "#3A2600", "cup"),
    ):
        w, h = 340, 78
        body = f'<rect x="1" y="1" width="{w - 2}" height="{h - 2}" rx="38" fill="url(#g)"/>'
        body += f'<circle cx="41" cy="39" r="25" fill="{ink}" fill-opacity=".15"/>' + icon(glyph, 28, 26, 26, "on")
        body += title(words, 82, 38, 22, "on") + say(sub, 82, 58, 13.5, "on m", attrs='opacity=".85"')
        save(name, w, h, body, f'<linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{colors[0]}"/><stop offset="1" stop-color="{colors[1]}"/></linearGradient>', f".on{{fill:{ink}}}", words, gap=0)


if __name__ == "__main__":
    hero()
    buttons()
    columns(
        "steps", ("Primi passi", "Getting started"),
        [
            (("Installa", "Install"), (
                "Scarica l'APK dal telefono, aprilo e consenti l'installazione da questa fonte.",
                "Download the APK on your phone, open it and allow installs from this source.")),
            (("Configura", "Set up"), (
                "Orario o turni, giorni, pausa, banca ore, ferie: una domanda per pagina. Ogni risposta ha già un valore e si cambia dopo.",
                "Hours or shifts, days, break, hour bank, vacation: one question a page. Every answer has a default and can be changed later.")),
            (("Timbra", "Stamp"), (
                "Tocca il centro della ghiera quando entri, vai in pausa, rientri ed esci. Il resto lo calcola Stacco.",
                "Tap the centre of the dial when you arrive, go on break, come back and leave. Stacco works out the rest.")),
            (("Fatti avvisare", "Get reminded"), (
                "Consenti **Sveglie e promemoria** per l'avviso al minuto esatto. Senza, arriva al massimo 2 minuti prima.",
                "Allow **Alarms & reminders** for a reminder to the minute. Without it, it comes at most 2 minutes early.")),
        ],
        ("Hai già un backup? Si ripristina dalla prima schermata.", "Already have a backup? Restore it from the first screen."),
    )
    figure(
        "today", 1, ("Oggi", "Today"),
        ("La schermata con cui timbri e da cui sai quando uscire.", "The screen you stamp from, and the one that tells you when to leave."),
        [
            ("**Quanto manca.** Conta fino all'uscita, secondo per secondo.", "**Time left.** Counts down to your exit, second by second."),
            ("**L'anello è la giornata.** Verde il lavoro, color sabbia la pausa. Il sole sei tu, adesso: quando torna in cima puoi staccare.",
             "**The ring is the day.** Green for work, sand for the break. The sun is you, now: when it is back at the top, you can leave."),
            ("**La ghiera corregge i minuti.** Girala: uno scatto, un minuto. Il numero grande mostra che cosa cambierebbe, prima di timbrare.",
             "**The bezel sets the minutes.** Turn it: one click, one minute. The big number shows what would change, before you stamp."),
            ("**Il centro timbra** all'ora che mostra. Per qualche secondo puoi annullare.", "**The centre stamps** the time it shows. You can undo it for a few seconds."),
            ("**Quale uscita.** Quella standard, o quella che ti concede la banca ore.", "**Which exit.** The standard one, or the one your hour bank allows."),
            ("**Le timbrature.** Tocca un orario per correggerlo.", "**The stamps.** Tap a time to correct it."),
        ],
        today_screen, 800, [("l", 88, 222), ("l", 56, 505), ("r", 326, 432), ("r", 290, 510), ("r", 388, 679), ("l", 32, 750)],
        ("La ghiera torna da sola all'ora attuale dopo 10 secondi.", "Left alone for 10 seconds, the bezel goes back to the current time."),
        SKY + FACE + BEZEL,
    )
    figure(
        "calendar", 2, ("Calendario", "Calendar"),
        ("Il mese a colpo d'occhio, e il posto dove si corregge il passato e si pianifica il futuro.", "The month at a glance, and the place to fix the past and plan ahead."),
        [
            ("**Un anello** è un giorno in sede: pieno se hai fatto le ore dovute. Attorno, in oro il tempo in più e in rosso quello che manca: un giro, un'ora.", "**A ring** is a day at the office: full when you worked the hours due. Around it, gold for extra time and red for what is missing: one lap, one hour."),
            ("**Un nastro** è un periodo: ferie, smart working, trasferta, malattia, feste.", "**A ribbon** is a period: vacation, remote work, trips, sick leave, holidays."),
            ("**Tocca un giorno** per timbrature, permessi, note e tipo di giornata.", "**Tap a day** for its stamps, leave, notes and kind of day."),
            ("**Tieni premuto e trascina** per segnare più giorni insieme. Weekend e festivi restano liberi.", "**Press and drag** to mark several days at once. Weekends and holidays stay free."),
        ],
        calendar_screen, 600, [("l", 86, 190), ("l", 34, 445), ("r", 277, 333), ("r", 230, 434)],
        ("Lavori a turni? Scegli un turno e tocca i giorni. In fondo alla pagina il mese si esporta in **CSV**.", "On shifts? Pick a shift and tap the days. At the bottom of the page the month exports to **CSV**."),
        SKY,
    )
    figure(
        "bank", 3, ("Banca ore", "Hour bank"),
        ("Quanto tempo hai da parte, da dove viene e quando scade.", "How much time you have put aside, where it comes from and when it expires."),
        [
            ("**Il saldo.** Ricalcolato da zero a ogni modifica, da tutte le tue giornate.", "**The balance.** Worked out from scratch at every change, from all your days."),
            ("**Il grafico** parte dall'ultima volta che le ore sono scadute. Scorrilo col dito: il numero grande diventa il saldo di quel giorno.", "**The chart** starts from the last time your hours expired. Slide a finger on it: the big number turns into the balance of that day."),
            ("**Allinea il saldo** a quello aziendale, o aggiungi uno straordinario approvato.", "**Match the balance** to your company's, or add approved overtime."),
            ("**Le scadenze.** Quante ore, quando, e quanti giorni in sede ti servono per usarle.", "**The deadlines.** How many hours, when, and how many office days it takes to use them."),
        ],
        bank_screen, 600, [("l", 86, 186), ("r", 333, 280), ("r", 388, 504), ("l", 32, 577)],
        ("Più sotto: ferie e permessi, reperibilità, tutti i movimenti.", "Further down: vacation and leave, on-call hours, every movement."),
        SKY + AREA,
    )
    figure(
        "outside", 4, ("Senza aprire l'app", "Without opening the app"),
        ("Per timbrare o sapere l'uscita basta un'occhiata.", "A glance is enough to stamp or to know your exit."),
        [
            ("**Riquadro.** Aggiungi **Timbra** alle Impostazioni rapide.", "**Tile.** Add **Stamp** to the Quick Settings."),
            ("**Notifica.** Conto alla rovescia anche a schermo bloccato, col pulsante per timbrare.", "**Notification.** The countdown on the lock screen too, with the button to stamp."),
            ("**Widget.** Uscita, saldo e timbratura sulla schermata Home.", "**Widget.** Exit, balance and stamp on the home screen."),
            ("**Icona.** Tienila premuta: **Timbra adesso**.", "**Icon.** Press and hold it: **Stamp now**."),
        ],
        home_screen, 600, [("l", 24, 93), ("r", 387, 232), ("l", 24, 417), ("r", 387, 446)],
        ("Un doppio tocco non timbra due volte. In smart working, in ferie o in trasferta questi pulsanti non fanno nulla.", "A double tap does not stamp twice. On remote, vacation and trip days these buttons do nothing."),
        WALL + FACE, ICON_CSS,
    )
    sums()
    card_table(
        "rules", ("Le regole della tua azienda", "Your company's rules"),
        ("Ogni azienda ha le sue. Si impostano tutte, in **Impostazioni**.", "Every company has its own. You can set them all, in **Settings**."),
        (("SE LA TUA AZIENDA…", "VAI IN"), ("IF YOUR COMPANY…", "GO TO")),
        [
            (("lavora su turni, anche di notte", "**Orario di lavoro** › Come lavori: Turni. Poi li pianifichi dal Calendario"), ("works on shifts, nights included", "**Working hours** › How you work: Shifts. Then plan them on the Calendar")),
            (("ha un venerdì corto, o giorni con ore diverse", "**Orario di lavoro** › Orario per giorno"), ("has short Fridays, or days with different hours", "**Working hours** › Hours per weekday")),
            (("conta almeno 30 minuti di pausa", "**Pausa e arrotondamenti** › Pausa minima"), ("counts at least 30 minutes of break", "**Break and rounding** › Minimum break")),
            (("arrotonda le timbrature al quarto d'ora", "**Pausa e arrotondamenti** › Arrotondamenti"), ("rounds stamps to the quarter hour", "**Break and rounding** › Rounding")),
            (("fa scadere le ore in più ogni trimestre", "**Banca ore** › Scadenza saldo positivo"), ("lets extra hours expire every quarter", "**Hour bank** › Positive balance expiry")),
            (("non chiude il mese in negativo", "**Banca ore** › Negativo da recuperare"), ("does not close the month below zero", "**Hour bank** › Negative must be recovered")),
            (("concede 10 giorni di smart working al mese", "**Smart working** › Giorni disponibili"), ("grants 10 remote days a month", "**Remote work** › Days allowed")),
            (("chiude nelle feste nazionali, italiane o brasiliane", "**Orario di lavoro** › Festività nazionali"), ("closes on national holidays, Italian or Brazilian", "**Working hours** › Public holidays")),
            (("chiude per il santo patrono", "**Orario di lavoro** › Santo patrono"), ("closes for the town's patron saint", "**Working hours** › Patron saint's day")),
            (("paga la reperibilità in ore di recupero", "**Reperibilità**: timer degli interventi e saldo a parte"), ("pays on-call duty in time off", "**On call**: a timer for interventions and a balance of its own")),
            (("ti ha cambiato contratto", "modifica l'orario e scegli **da quando vale**: i mesi passati restano come erano"), ("changed your contract", "edit the hours and choose **from when**: past months stay as they were")),
        ],
    )
    card_table(
        "fixes", ("Se qualcosa non torna", "If something is off"),
        ("Le domande più frequenti, con la risposta breve.", "The most common questions, with the short answer."),
        (("CHE COSA SUCCEDE", "CHE COSA FARE"), ("WHAT HAPPENS", "WHAT TO DO")),
        [
            (("Il promemoria arriva un po' prima", "Impostazioni › **Notifiche**: consenti **Sveglie e promemoria**."), ("The reminder comes a little early", "Settings › **Notifications**: allow **Alarms & reminders**.")),
            (("Una giornata non è nel saldo", "Manca un'uscita o gli orari non tornano: aprila da **Banca ore** › Giornate fuori dal saldo."), ("A day is missing from the balance", "An exit is missing or the times do not add up: open it from **Hour bank** › Days left out of the balance.")),
            (("Il saldo non è quello aziendale", "**Banca ore** › Imposta saldo: scrivi quello di oggi, Stacco riparte da lì."), ("The balance is not the company's", "**Hour bank** › Set balance: enter today's, Stacco goes on from there.")),
            (("Ho timbrato all'ora sbagliata", "Tocca l'orario in **Timbrature**, oggi o in qualsiasi giorno del Calendario."), ("I stamped the wrong time", "Tap the time under **Badge stamps**, today or on any day of the Calendar.")),
            (("Cambio telefono", "Impostazioni › **Dati** › Esporta backup, poi importalo sul nuovo."), ("I am changing phone", "Settings › **Data** › Export backup, then import it on the new one.")),
            (("Le animazioni mi danno fastidio", "Android › Accessibilità › **Rimuovi animazioni**: Stacco resta fermo."), ("Animations bother me", "Android › Accessibility › **Remove animations**: Stacco keeps still.")),
        ],
    )
    columns(
        "privacy", ("Privacy", "Privacy"),
        [
            (("Niente account", "No account"), (
                "Non ti registri, non c'è un server, nessuna statistica d'uso.", "No sign-up, no server, no usage statistics."), "person"),
            (("Resta sul telefono", "It stays on your phone"), (
                "Timbrature e regole sono solo lì. Il backup è un file che salvi tu, dove vuoi.", "Stamps and rules are only there. The backup is a file you save, wherever you want."), "phone"),
            (("Internet: quasi mai", "Internet: hardly ever"), (
                "Una volta al giorno chiede a GitHub se c'è una versione nuova. Si spegne in **Notifiche**.", "Once a day it asks GitHub for a new version. You can turn it off in **Notifications**."), "cloudoff"),
        ],
        ("La versione per Google Play non ha nemmeno il permesso di usare Internet.", "The version for Google Play does not even have the permission to use the Internet."),
        numbered=False,
    )
    card_table(
        "dev", ("Per chi sviluppa", "For developers"),
        ("Kotlin, Jetpack Compose, nessun server. Servono JDK 17 o successivo e Android SDK 37.", "Kotlin, Jetpack Compose, no server. You need JDK 17 or later and Android SDK 37."),
        (("CARTELLA", "CHE COSA CONTIENE"), ("FOLDER", "WHAT IT HOLDS")),
        [
            (("**domain**", "I calcoli: giornata, turni, banca ore, avvisi. Kotlin puro, coperto dai test."), ("**domain**", "The sums: day, shifts, hour bank, alerts. Plain Kotlin, covered by tests.")),
            (("**data**", "Il salvataggio, in un solo file JSON (DataStore)."), ("**data**", "The storage, one JSON file (DataStore).")),
            (("**ui**", "Le schermate in Compose e il cielo, la ghiera, l'anello."), ("**ui**", "The Compose screens, with the sky, the dial and the ring.")),
            (("**notify**", "Promemoria, notifica live, avvisi della banca ore."), ("**notify**", "Reminders, live notification, hour bank alerts.")),
            (("**widget** e **tile**", "Il widget della Home (Glance) e il riquadro delle Impostazioni rapide."), ("**widget** and **tile**", "The home screen widget (Glance) and the Quick Settings tile.")),
            (("assemble**Github**Release", "L'APK pubblicato qui: controlla da solo se c'è una versione nuova."), ("assemble**Github**Release", "The APK published here: it checks for new versions by itself.")),
            (("bundle**Play**Release", "Il pacchetto per Google Play: senza accesso a Internet."), ("bundle**Play**Release", "The bundle for Google Play: no Internet access.")),
        ],
    )
    print("done")
