// Renders the feature graphic (it, en), the 512px store icon and the wallpaper of the demo phone.
//   node render_misc.mjs [feature] [icon] [wallpaper]     (all of them without arguments)
import { launch } from './cdp.mjs';
import { writeFileSync, mkdirSync } from 'node:fs';

const what = process.argv.slice(2);
const wants = (name) => !what.length || what.includes(name);
const root = new URL('..', import.meta.url).pathname;
mkdirSync(`${root}work/misc`, { recursive: true });
mkdirSync(`${root}work/wallpaper`, { recursive: true });
const b = await launch(`${root}work/brave-profile-misc-${process.pid}`);
if (wants('feature')) {
  const fg = await b.newPage(1024, 500);
  for (const lang of ['it', 'en']) {
    await fg.goto(`file://${root}tools/feature.html?lang=${lang}`);
    writeFileSync(`${root}work/misc/feature_${lang}.png`, await fg.shot('png'));
  }
}
if (wants('icon')) {
  const ic = await b.newPage(512, 512);
  await ic.goto(`file://${root}tools/icon.html`);
  writeFileSync(`${root}work/misc/icon.png`, await ic.shot('png'));
}
if (wants('wallpaper')) {
  const wp = await b.newPage(1080, 2400);
  await wp.goto(`file://${root}tools/wallpaper.html`);
  writeFileSync(`${root}work/wallpaper/wall.png`, await wp.shot('png'));
}
await b.close();
console.log('done');
