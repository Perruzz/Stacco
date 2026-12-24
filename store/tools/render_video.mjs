// Renders the store video of one language: its frames, several at a time, then the MP4.
//   node render_video.mjs it|en [--test t1,t2,…]      with --test only those seconds, to work/vtest_<lang>/
//   node render_video.mjs it|en --scenes vacation,bank   only the frames of those scenes, over the ones of the last render
// The scenes are in storyboard.json: clip, second it is entered at, how long it lasts, the hours of
// the sky (past 24 for the days after, so that they always go forward) and, for "outside", when the
// pieces come out of the phone. The moments to be in step with come from events.py.
import { launch } from './cdp.mjs';
import { writeFileSync, mkdirSync, readdirSync, readFileSync, rmSync } from 'node:fs';
import { execFileSync } from 'node:child_process';

const lang = process.argv[2] || 'it';
const testIdx = process.argv.indexOf('--test');
const tests = testIdx > 0 ? process.argv[testIdx + 1].split(',').map(Number) : null;
const onlyIdx = process.argv.indexOf('--scenes');
const only = onlyIdx > 0 ? process.argv[onlyIdx + 1].split(',') : null;
const WORKERS = tests ? 1 : 4;
const root = new URL('..', import.meta.url).pathname;
const clips = `${root}work/clips_${lang}`;
const board = JSON.parse(readFileSync(`${root}tools/storyboard.json`, 'utf8'))[lang];
const events = JSON.parse(readFileSync(`${root}work/events_${lang}.json`, 'utf8'));
let t = 0;
const scenes = board.map((s) => {
  const frames = readdirSync(`${clips}/${s.clip}`).filter((f) => f.endsWith('.jpg')).length;
  const sc = { ...s, start: t, end: t + s.dur, frames };
  const from = (e) => ({ ...e, at: e.at - s.in });
  if (s.key === 'stamp') sc.pulse = { ...from(events.morning), color: '255,196,67' };
  if (s.key === 'exit') { sc.leaves = from(events.exit); sc.pulse = { ...from(events.exit), color: '237,181,58' }; }
  if (s.key === 'dark') sc.dark = { ...from(events.dark), radius: events.dark.radius.map(([at, r]) => [at - s.in, r]) };
  t += s.dur;
  return sc;
});
const url = `file://${root}tools/video.html?lang=${lang}&clips=${encodeURIComponent('file://' + clips)}`
  + `&raw=${encodeURIComponent('file://' + root + 'work/raw_' + lang)}&icon=${encodeURIComponent('file://' + root + 'work/misc/icon.png')}`
  + `&scenes=${encodeURIComponent(JSON.stringify(scenes))}`;

const out = tests ? `${root}work/vtest_${lang}` : `${root}work/frames_${lang}`;
if (!only) rmSync(out, { recursive: true, force: true });
mkdirSync(out, { recursive: true });
const t0 = Date.now();
let times = tests, next = 0, total = 0;
if (only) {
  // The scene after fades in over the last pictures of the one before: half a second of it too.
  const spans = scenes.filter((s) => only.includes(s.key)).map((s) => [s.start, s.end + 0.5]);
  if (spans.length !== only.length) throw new Error(`unknown scene in ${only}`);
  times = Array.from({ length: Math.ceil(t * 30) }, (_, k) => k / 30).filter((at) => spans.some(([a, b]) => at >= a - 0.001 && at <= b));
}
async function worker(n) {
  const b = await launch(`${root}work/brave-profile-video-${lang}-${n}`);
  const page = await b.newPage(1080, 1920);
  page.console((m) => console.log('[page]', m));
  await page.goto(url);
  total = await page.eval('TOTAL');
  times ??= Array.from({ length: Math.round(total * 30) }, (_, k) => k / 30);
  while (next < times.length) {
    const k = next++;
    await page.eval(`render(${times[k]})`);
    writeFileSync(`${out}/${tests ? `t${times[k].toFixed(2).padStart(5, '0')}` : String(Math.round(times[k] * 30)).padStart(6, '0')}.jpg`, await page.shot('jpeg', 95));
    if (!tests && k % 200 === 0) console.log(`${lang}: frame ${k}/${times.length} ${((Date.now() - t0) / 1000).toFixed(0)}s`);
  }
  await b.close();
}
await Promise.all(Array.from({ length: WORKERS }, (_, n) => worker(n)));
console.log(`${lang}: ${times.length} frames in ${((Date.now() - t0) / 1000).toFixed(0)}s, the video lasts ${total.toFixed(2)}s`);
if (!tests) {
  const mp4 = `${root}work/stacco_${lang}_portrait.mp4`;
  console.log(execFileSync(`${root}work/vidtool`, ['encode', out, '30', mp4]).toString().trim());
}
