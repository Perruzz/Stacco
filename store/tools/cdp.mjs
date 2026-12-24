// Minimal Chrome DevTools Protocol driver for a headless Brave/Chromium, with no dependencies.
// Used to render the store images (HTML -> PNG) and the video frames.
import { spawn } from 'node:child_process';
import { mkdirSync, readFileSync, existsSync, rmSync } from 'node:fs';
import { setTimeout as sleep } from 'node:timers/promises';

const BROWSER = '/Applications/Brave Browser.app/Contents/MacOS/Brave Browser';

export async function launch(profileDir) {
  rmSync(profileDir, { recursive: true, force: true });
  mkdirSync(profileDir, { recursive: true });
  const proc = spawn(BROWSER, [
    '--headless=new',
    '--remote-debugging-port=0',
    `--user-data-dir=${profileDir}`,
    '--no-first-run',
    '--no-default-browser-check',
    '--disable-extensions',
    '--disable-component-update',
    '--disable-background-networking',
    '--disable-sync',
    '--hide-scrollbars',
    '--force-color-profile=srgb',
    '--allow-file-access-from-files',
    '--font-render-hinting=none',
    'about:blank',
  ], { stdio: 'ignore' });
  const portFile = `${profileDir}/DevToolsActivePort`;
  for (let i = 0; i < 200 && !existsSync(portFile); i++) await sleep(50);
  await sleep(100);
  const [port, path] = readFileSync(portFile, 'utf8').trim().split('\n');
  const ws = new WebSocket(`ws://127.0.0.1:${port}${path}`);
  await new Promise((ok, ko) => { ws.onopen = ok; ws.onerror = ko; });
  let id = 0;
  const pending = new Map();
  const listeners = [];
  ws.onmessage = (ev) => {
    const msg = JSON.parse(ev.data);
    if (msg.id && pending.has(msg.id)) {
      const { ok, ko } = pending.get(msg.id);
      pending.delete(msg.id);
      msg.error ? ko(new Error(JSON.stringify(msg.error))) : ok(msg.result);
    } else if (msg.method) {
      for (const l of listeners) l(msg);
    }
  };
  const send = (method, params = {}, sessionId) => new Promise((ok, ko) => {
    const n = ++id;
    pending.set(n, { ok, ko });
    ws.send(JSON.stringify({ id: n, method, params, ...(sessionId ? { sessionId } : {}) }));
  });
  const waitEvent = (method, sessionId) => new Promise((ok) => {
    const l = (msg) => {
      if (msg.method === method && (!sessionId || msg.sessionId === sessionId)) {
        listeners.splice(listeners.indexOf(l), 1);
        ok(msg.params);
      }
    };
    listeners.push(l);
  });

  async function newPage(width, height) {
    const { targetId } = await send('Target.createTarget', { url: 'about:blank' });
    const { sessionId } = await send('Target.attachToTarget', { targetId, flatten: true });
    const s = (m, p) => send(m, p, sessionId);
    await s('Page.enable');
    await s('Runtime.enable');
    await s('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: false });
    await s('Emulation.setDefaultBackgroundColorOverride', { color: { r: 255, g: 255, b: 255, a: 1 } });
    return {
      async goto(url) {
        const loaded = waitEvent('Page.loadEventFired', sessionId);
        await s('Page.navigate', { url });
        await loaded;
        await this.eval('document.fonts.ready.then(() => Promise.all([...document.images].map(i => i.decode().catch(() => null))))');
      },
      async eval(expr) {
        const r = await s('Runtime.evaluate', { expression: expr, awaitPromise: true, returnByValue: true });
        if (r.exceptionDetails) throw new Error(JSON.stringify(r.exceptionDetails));
        return r.result.value;
      },
      async shot(format = 'png', quality = 92) {
        const r = await s('Page.captureScreenshot', {
          format, ...(format === 'jpeg' ? { quality } : {}),
          clip: { x: 0, y: 0, width, height, scale: 1 }, captureBeyondViewport: false, optimizeForSpeed: format === 'jpeg',
        });
        return Buffer.from(r.data, 'base64');
      },
      async resize(w, h) {
        width = w; height = h;
        await s('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: false });
      },
      console(cb) { listeners.push((m) => { if (m.sessionId === sessionId && m.method === 'Runtime.consoleAPICalled') cb(m.params.args.map(a => a.value).join(' ')); }); },
    };
  }

  async function close() {
    try { await send('Browser.close'); } catch {}
    ws.close();
    await sleep(200);
    try { proc.kill(); } catch {}
    try { rmSync(profileDir, { recursive: true, force: true, maxRetries: 3 }); } catch {}
  }
  return { newPage, close };
}
