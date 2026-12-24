// Extracts constant-rate JPEG frames from a WebM (the emulator's own screen recorder) with headless Brave.
//   node webm_frames.mjs <in.webm> <outDir> <fps> <width>
import { launch } from './cdp.mjs';
import { writeFileSync, mkdirSync } from 'node:fs';
import { resolve } from 'node:path';

const [, , input, outDir, fpsArg, widthArg] = process.argv;
const fps = +fpsArg, width = +widthArg;
mkdirSync(outDir, { recursive: true });
const root = new URL('..', import.meta.url).pathname;
const b = await launch(`${root}work/brave-profile-dec`);
const page = await b.newPage(800, 600);
await page.goto(`file://${root}tools/blank.html`);
const meta = await page.eval(`new Promise((ok, ko) => {
  const v = document.createElement('video');
  v.muted = true; v.preload = 'auto'; v.src = ${JSON.stringify('file://' + resolve(input))};
  v.onloadeddata = () => { window.v = v; ok({ w: v.videoWidth, h: v.videoHeight, d: v.duration }); };
  v.onerror = () => ko('cannot load ' + v.error?.message);
  document.body.appendChild(v);
})`);
// WebM from the recorder may report Infinity as duration until the end is seen.
let duration = meta.d;
if (!isFinite(duration)) {
  duration = await page.eval(`new Promise(ok => { v.currentTime = 1e9; v.onseeked = () => { const d = v.duration; v.onseeked = null; ok(isFinite(d) ? d : v.currentTime); }; })`);
}
const height = Math.round(meta.h * width / meta.w);
await page.eval(`(() => { const c = document.createElement('canvas'); c.width = ${width}; c.height = ${height}; window.cx = c.getContext('2d'); window.cv = c; })()`);
const n = Math.floor(duration * fps);
for (let k = 0; k < n; k++) {
  const t = Math.min(k / fps + 0.0005, duration - 0.001);
  const data = await page.eval(`new Promise(ok => {
    const done = () => { cx.imageSmoothingQuality = 'high'; cx.drawImage(v, 0, 0, ${width}, ${height}); ok(cv.toDataURL('image/jpeg', 0.93).slice(23)); };
    if (Math.abs(v.currentTime - ${t}) < 1e-4) return done();
    v.onseeked = () => { v.onseeked = null; done(); };
    v.currentTime = ${t};
  })`);
  writeFileSync(`${outDir}/${String(k).padStart(6, '0')}.jpg`, Buffer.from(data, 'base64'));
}
console.log(`webm ${meta.w}x${meta.h} ${duration.toFixed(2)}s -> ${n} frames at ${fps} fps, ${width}x${height}`);
await b.close();
