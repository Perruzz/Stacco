// The day's ring and the mark of Stacco, drawn like the app draws them
// (ui/components/DayRing.kt, Mark.kt, Effects.kt) on a 2D canvas.
const Ring = (() => {
  const TAU = Math.PI * 2;
  const on = (cx, cy, r, turn) => [cx + r * Math.cos(turn * TAU - TAU / 4), cy + r * Math.sin(turn * TAU - TAU / 4)];
  const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));

  /** The leaf of the mark, [length] long from its base, turned by [degrees] from straight up. */
  function leaf(g, x, y, length, degrees, color) {
    if (length <= 0) return;
    const a = degrees * Math.PI / 180, c = Math.cos(a) * length, s = Math.sin(a) * length;
    const p = (u, v) => [x + u * c - v * s, y + u * s + v * c];
    g.beginPath();
    g.moveTo(x, y);
    g.quadraticCurveTo(...p(-0.62, -0.42), ...p(0, -1));
    g.quadraticCurveTo(...p(0.62, -0.42), x, y);
    g.closePath();
    g.fillStyle = color;
    g.fill();
  }

  function sun(g, x, y, t, time = 0, color = '#FFC443', show = 1) {
    if (show <= 0) return;
    g.save();
    g.globalAlpha = show;
    const halo = g.createRadialGradient(x, y, 0, x, y, t * 2.9);
    halo.addColorStop(0, color + 'BF'); halo.addColorStop(0.45, color + '56'); halo.addColorStop(1, color + '00');
    g.fillStyle = halo;
    g.beginPath(); g.arc(x, y, t * 2.9, 0, TAU); g.fill();
    const disc = t * 0.86;
    g.strokeStyle = color; g.lineWidth = t * 0.20; g.lineCap = 'round';
    for (let i = 0; i < 8; i++) {
      const a = i / 8 * TAU + time * 0.35, long = i % 2 ? 1.46 : 1.62;
      g.beginPath();
      g.moveTo(x + disc * 1.26 * Math.cos(a), y + disc * 1.26 * Math.sin(a));
      g.lineTo(x + disc * long * Math.cos(a), y + disc * long * Math.sin(a));
      g.stroke();
    }
    g.fillStyle = color; g.beginPath(); g.arc(x, y, disc, 0, TAU); g.fill();
    g.fillStyle = 'rgba(255,255,255,0.55)'; g.beginPath(); g.arc(x - disc * 0.10, y - disc * 0.12, disc * 0.62, 0, TAU); g.fill();
    g.restore();
  }

  /** The working day: the trail up to [progress], the break in sand, the other exit as a golden dot, the sun at its head. */
  function day(g, { cx, cy, r, t, progress, pause = null, marker = null, time = 0, head = 1, grown = 0, track = 'rgba(43,74,60,0.13)', from = '#0E6E50', to = '#4CC595', sand = '#D0954A', gold = '#EDB53A', leafColor = '#0F7C52' }) {
    const arc = (a, b, style) => {
      if (b - a < 0.0005) return;
      g.beginPath(); g.arc(cx, cy, r, a * TAU - TAU / 4, b * TAU - TAU / 4);
      g.strokeStyle = style; g.lineWidth = t; g.lineCap = 'round'; g.stroke();
    };
    g.beginPath(); g.arc(cx, cy, r, 0, TAU); g.strokeStyle = track; g.lineWidth = t; g.stroke();
    if (marker !== null) {
      const [x, y] = on(cx, cy, r, marker);
      g.fillStyle = gold; g.beginPath(); g.arc(x, y, t * 0.30, 0, TAU); g.fill();
      g.save(); g.globalAlpha = 0.45; g.strokeStyle = gold; g.lineWidth = t * 0.14; g.beginPath(); g.arc(x, y, t * 0.62, 0, TAU); g.stroke(); g.restore();
    }
    const cap = Math.asin(Math.min(1, (t / 2 + 1) / r)) / TAU, step = cap * 1.2;
    // From the first colour to the last one at the head, and back before 12 o'clock so a closed ring has no seam.
    const sweep = g.createConicGradient(-TAU / 4, cx, cy), fade = 1 - cap - 0.035;
    sweep.addColorStop(0, from); sweep.addColorStop(clamp(progress, 0.05, fade), to);
    sweep.addColorStop(fade, to); sweep.addColorStop(1 - cap, from); sweep.addColorStop(1, from);
    if (pause && progress > pause[0]) {
      arc(0, pause[0] - step, sweep);
      arc(pause[0] + step, Math.min(progress, pause[1] - step), sand);
      if (progress > pause[1] + step) arc(pause[1] + step, progress, sweep);
    } else {
      arc(0, progress, sweep);
    }
    if (grown > 0) leaf(g, ...on(cx, cy, r, 0.915), t * 3.6 * grown, -30 + 14 * (1 - grown), leafColor);
    if (head > 0) sun(g, ...on(cx, cy, r, progress), t, time, '#FFC443', head);
  }

  /** The mark: a ring with a gap where a leaf sprouts and the hand pointing at it. [unit] is 1/54 of its square. */
  function mark(g, { cx, cy, unit, drawn = 1, grown = 1, sway = 0, color = '#FFFFFF', leafColor = '#C9F2DD' }) {
    const r = 21 * unit, sweep = 300 / 360 * clamp(drawn);
    g.save();
    g.strokeStyle = color; g.fillStyle = color; g.lineCap = 'round';
    if (drawn > 0.002) { g.lineWidth = 7 * unit; g.beginPath(); g.arc(cx, cy, r, -TAU / 4, sweep * TAU - TAU / 4); g.stroke(); }
    const [hx, hy] = on(cx, cy, 11 * unit, sweep);
    g.lineWidth = 5 * unit; g.beginPath(); g.moveTo(cx, cy); g.lineTo(hx, hy); g.stroke();
    g.beginPath(); g.arc(cx, cy, 3.6 * unit, 0, TAU); g.fill();
    g.restore();
    if (grown > 0) leaf(g, ...on(cx, cy, 19 * unit, 0.915), 11.5 * unit * grown, -30 + sway, leafColor);
  }

  return { day, mark, leaf, sun, on };
})();
