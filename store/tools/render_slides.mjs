// Renders the 8 Play Store screenshots for one language: node render_slides.mjs it|en
import { launch } from './cdp.mjs';
import { writeFileSync, mkdirSync } from 'node:fs';

const lang = process.argv[2] || 'it';
const only = process.argv[3] ? process.argv[3].split(',').map(Number) : null;
const root = new URL('..', import.meta.url).pathname;
const raw = `file://${root}work/raw_${lang}`;
const out = `${root}work/slides_${lang}`;
mkdirSync(out, { recursive: true });

const b = await launch(`${root}work/brave-profile-slides-${lang}`);
const page = await b.newPage(1080, 1920);
page.console((m) => console.log('[page]', m));
for (let i = 0; i < 8; i++) {
  if (only && !only.includes(i + 1)) continue;
  await page.goto(`file://${root}tools/slides.html?i=${i}&lang=${lang}&raw=${encodeURIComponent(raw)}`);
  writeFileSync(`${out}/${String(i + 1).padStart(2, '0')}.png`, await page.shot('png'));
  console.log('slide', i + 1);
}
await b.close();
