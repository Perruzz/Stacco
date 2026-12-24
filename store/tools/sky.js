// The sky of the app, for the store images and the video.
//
// Same colours and same clock as the app (ui/theme/Sky.kt): nine lights from the night before to the
// night after, mixed in Oklab like Compose does, on the day of the demo data (16 December, Rome).
// Drawn like ui/components/Backgrounds.kt, with two liberties for a poster: the colours are a little
// richer, so that the phone in front of them stands out, and the sun is a disc you can see.
//
//   const sky = Sky.mount(canvas);
//   sky.paint({ columns: [{ sky: Sky.at(15.6) }], … });
const Sky = (() => {
  // --- Colours ---------------------------------------------------------------------------------
  const hex = (s) => [1, 3, 5].map((i) => parseInt(s.slice(i, i + 2), 16) / 255);
  const lin = (v) => (v <= 0.04045 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4);
  const gam = (v) => (v <= 0.0031308 ? 12.92 * v : 1.055 * v ** (1 / 2.4) - 0.055);
  const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
  function lab(c) {
    const [r, g, b] = c.map(lin);
    const l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
    const m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
    const s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
    return [0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s, 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s, 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s];
  }
  function rgb([L, a, b]) {
    const l = (L + 0.3963377774 * a + 0.2158037573 * b) ** 3;
    const m = (L - 0.1055613458 * a - 0.0638541728 * b) ** 3;
    const s = (L - 0.0894841775 * a - 1.291485548 * b) ** 3;
    return [4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s, -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s, -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s]
      .map((v) => clamp(gam(clamp(v))));
  }
  const mixLab = (a, b, t) => a.map((v, i) => v + (b[i] - v) * t);
  /** Like Compose's lerp of two colours. */
  const lerp = (a, b, t) => rgb(mixLab(lab(a), lab(b), t));
  /** The same lightness and hue, more or less colour. */
  const richer = (c, k) => { const [L, a, b] = lab(c); return rgb([L, a * k, b * k]); };
  const css = (c, alpha = 1) => `rgba(${c.map((v) => Math.round(v * 255)).join(',')},${alpha})`;

  // --- The lights of a day (Sky.kt) -------------------------------------------------------------
  const light = (top, middle, horizon, glow, stars) => ({ top: hex(top), middle: hex(middle), horizon: hex(horizon), glow: hex(glow), stars });
  const LIGHTS = {
    night: light('#C6D2EC', '#DDE3F3', '#EEF1F6', '#F7F5FF', 0.55),
    blueHour: light('#BCCDEC', '#DAD9F1', '#F4E3E9', '#FFE6E0', 0.2),
    dawn: light('#C3DAF1', '#F7D8D6', '#FFE9CF', '#FFE2B0', 0),
    morning: light('#B4E0EC', '#D5F1E8', '#F3F8EA', '#FFF5D2', 0),
    noon: light('#A9E3D3', '#CFF2E0', '#F0F8EE', '#FFFBE3', 0),
    afternoon: light('#B3E4D2', '#DFF2D2', '#FAF4DA', '#FFF2C2', 0),
    golden: light('#C6E2D2', '#FBE4AE', '#FFE9CA', '#FFDE94', 0),
    sunset: light('#CECCEC', '#FBC9B4', '#FFE0BD', '#FFCF9B', 0),
    dusk: light('#BFC7EC', '#DBCDEB', '#F4DDE1', '#FFDDE0', 0.25),
  };
  const DARK = {
    night: light('#050B16', '#0A1723', '#0D1D1F', '#6E83C8', 1),
    blueHour: light('#081327', '#172148', '#2A2748', '#B07FA8', 0.55),
    dawn: light('#101E37', '#37284A', '#42262D', '#F0A36B', 0.12),
    morning: light('#08252E', '#08302F', '#0B3028', '#BFE3B0', 0),
    noon: light('#06292B', '#063028', '#093020', '#CDEBA8', 0),
    afternoon: light('#082B2A', '#102E22', '#222B15', '#E9DB8A', 0),
    golden: light('#13282D', '#332917', '#392711', '#FFC35E', 0),
    sunset: light('#161733', '#42243A', '#46241E', '#FF9C5C', 0.1),
    dusk: light('#0B112B', '#211F49', '#38284B', '#B583B8', 0.55),
  };
  const mix = (a, b, t) => ({
    top: lerp(a.top, b.top, t), middle: lerp(a.middle, b.middle, t), horizon: lerp(a.horizon, b.horizon, t), glow: lerp(a.glow, b.glow, t),
    stars: a.stars + (b.stars - a.stars) * t,
  });
  const SUNRISE = 7.643, SUNSET = 16.657, NOON = 12.15;   // sunTimes(16 December, Europe/Rome)

  /** The sky at [hour], from 0 to 24 and beyond. */
  function at(hour, dark = false) {
    const h = ((hour % 24) + 24) % 24, l = dark ? DARK : LIGHTS;
    const keys = [[SUNRISE - 1.6, l.night], [SUNRISE - 0.7, l.blueHour], [SUNRISE + 0.1, l.dawn], [SUNRISE + 1.6, l.morning], [NOON, l.noon],
      [SUNSET - 2.3, l.afternoon], [SUNSET - 0.7, l.golden], [SUNSET + 0.2, l.sunset], [SUNSET + 0.9, l.dusk], [SUNSET + 1.9, l.night]];
    const next = keys.findIndex(([k]) => h < k);
    if (next <= 0) return l.night;
    const [from, a] = keys[next - 1], [to, b] = keys[next];
    return mix(a, b, clamp((h - from) / (to - from)));
  }
  const rich = (s, k) => ({ ...s, top: richer(s.top, k), middle: richer(s.middle, k), horizon: richer(s.horizon, k), glow: richer(s.glow, k) });

  // --- The painter ------------------------------------------------------------------------------
  const COLUMNS = 64;
  const VERT = `#version 300 es
in vec2 p; void main() { gl_Position = vec4(p, 0., 1.); }`;
  const FRAG = `#version 300 es
precision highp float;
out vec4 o;
uniform vec2 size;            // the picture, in pixels
uniform sampler2D pal;        // columns of sky: top, middle, horizon, glow, meadow
uniform float reach;          // where the sky ends, as a share of the height
uniform float dark;
uniform float world;          // pixels to the left of the picture: hills and stars slide by it
uniform vec4 sun;             // x, y, radius of the disc, how much of it shows
uniform vec3 sunColor;
uniform vec3 halo;            // radius of its glow, strength, strength of the wide light
uniform vec4 beside[2];       // the light of the suns next door: x, y, radius, strength
uniform float moon;           // the disc is a crescent
uniform float hills;          // height of the hills, 0 for none
uniform float base;           // the line they stand on, as a share of the height
uniform float stars;
uniform float time;

const int N = ${COLUMNS};
vec3 lin(vec3 c) { return mix(c / 12.92, pow((c + .055) / 1.055, vec3(2.4)), step(.04045, c)); }
vec3 pick(int row, float x) {
  float at = clamp(x / size.x, 0., 1.) * float(N - 1);
  int i = int(floor(at)); int j = min(i + 1, N - 1);
  return mix(texelFetch(pal, ivec2(i, row), 0).rgb, texelFetch(pal, ivec2(j, row), 0).rgb, at - float(i));
}
float hash(vec2 v) { vec3 q = fract(vec3(v.xyx) * .1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
// A calm line of hills: three slow waves, never the same twice along the strip.
float ridge(float x, float seed) {
  return .55 * sin(x * .0052 + seed) + .30 * sin(x * .0093 + seed * 2.3) + .15 * sin(x * .0171 + seed * 4.1);
}
void main() {
  vec2 p = vec2(gl_FragCoord.x, size.y - gl_FragCoord.y);
  float y = p.y / (size.y * reach);
  vec3 top = pick(0, p.x), mid = pick(1, p.x), hor = pick(2, p.x), glow = pick(3, p.x), meadow = pick(4, p.x), paper = pick(5, p.x);
  vec3 c = y < .44 ? mix(top, mid, y / .44) : y < .74 ? mix(mid, hor, (y - .44) / .30) : mix(hor, paper, clamp((y - .74) / .26, 0., 1.));

  // Stars, more of them high up.
  if (stars > .01) {
    vec2 w = vec2(p.x + world * .35, p.y);
    for (int k = 0; k < 2; k++) {
      float cell = k == 0 ? 92. : 61.;
      vec2 id = floor(w / cell); vec2 f = w - id * cell;
      float h = hash(id + float(k) * 17.);
      float high = 1. - clamp(p.y / (size.y * .74), 0., 1.);
      if (h < .55 * pow(high, .8)) {
        vec2 at = (vec2(hash(id + 3.1), hash(id + 7.7)) * .8 + .1) * cell;
        float r = mix(1.1, 2.5, pow(hash(id + 11.), 3.)) * size.x / 1080.;
        float tw = .62 + .38 * sin(time * (.5 + .4 * hash(id + 5.)) * 2. + h * 60.);
        float a = smoothstep(r + .8, r - .5, distance(f, at)) * tw * stars;
        c = mix(c, dark > .5 ? vec3(1.) : vec3(1., .985, 1.), a * (dark > .5 ? .9 : .95));
      }
    }
  }

  // The light around the sun or the moon, then the disc.
  float d = distance(p, sun.xy);
  float far = clamp(d / halo.x, 0., 1.);
  float g = far < .32 ? mix(1., .5, far / .32) : mix(.5, 0., (far - .32) / .68);
  c = mix(c, glow, g * g * (3. - 2. * g) * halo.z);
  for (int k = 0; k < 2; k++) {
    if (beside[k].w <= 0.) continue;
    float e = 1. - clamp(distance(p, beside[k].xy) / beside[k].z, 0., 1.);
    c = mix(c, glow, e * e * (3. - 2. * e) * beside[k].w);
  }
  if (sun.w > 0.) {
    float near = clamp(d / (sun.z * 3.1), 0., 1.);
    c = mix(c, sunColor, pow(1. - near, 2.2) * halo.y * sun.w);
    float disc = smoothstep(sun.z + .9, sun.z - .9, d);
    if (moon > .5) disc *= smoothstep(sun.z * .84 - .9, sun.z * .84 + .9, distance(p, sun.xy + vec2(.44, -.26) * sun.z));
    vec3 face = moon > .5 ? sunColor : mix(mix(sunColor, vec3(1., .97, .86), .72), sunColor, smoothstep(.15, 1.05, distance(p, sun.xy + vec2(-.10, -.12) * sun.z) / sun.z));
    c = mix(c, face, disc * sun.w);
  }

  // Two banks of mist.
  vec3 veil = dark > .5 ? mix(hor, glow, .25) : mix(hor, vec3(1.), .7);
  float drift = time * 6.2832 / 46.;
  float r = size.x * .62;
  vec2 m1 = vec2(size.x * (.10 + .14 * cos(drift)), size.y * reach * (.33 + .04 * sin(drift * 2.)));
  vec2 m2 = vec2(size.x * (.92 + .12 * sin(drift)), size.y * reach * (.62 + .04 * cos(drift)));
  float mist = dark > .5 ? .18 : .42;
  c = mix(c, veil, mist * pow(max(0., 1. - distance(p, m1) / r), 1.4));
  c = mix(c, veil, mist * pow(max(0., 1. - distance(p, m2) / r), 1.4));

  // Three lines of hills: the further, the closer to the colour of the air.
  if (hills > 0.) {
    float wx = (p.x + world) * 1080. / size.x;
    for (int k = 0; k < 3; k++) {
      float fk = float(k);
      float line = size.y * base + hills * (fk * .62 - .30) - hills * (.52 - .06 * fk) * ridge(wx * (1. - .12 * fk) + world * .06 * fk, 1.3 + 2.1 * fk);
      float a = smoothstep(-.8, .8, p.y - line);
      float depth = clamp((p.y - line) / (hills * 3.2), 0., 1.);
      float amount = dark > .5 ? mix(.10 + .07 * fk, .05 + .05 * fk, depth) : mix(.24 + .15 * fk, .16 + .16 * fk, depth);
      vec3 air = mix(hor, glow, .15);
      c = mix(c, mix(air, meadow, amount), a);
    }
  }

  // A grain finer than a step of colour: no bands in the wide gradients.
  float n = hash(p + fract(time) * 61.) + hash(p.yx + 91.7 + fract(time) * 37.) - 1.;
  o = vec4(c + n / 255., 1.);
}`;

  function mount(canvas) {
    const gl = canvas.getContext('webgl2', { preserveDrawingBuffer: true, antialias: false, alpha: false });
    if (!gl) throw new Error('WebGL2 is needed');
    const shader = (type, src) => {
      const s = gl.createShader(type);
      gl.shaderSource(s, src); gl.compileShader(s);
      if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s));
      return s;
    };
    const prog = gl.createProgram();
    gl.attachShader(prog, shader(gl.VERTEX_SHADER, VERT));
    gl.attachShader(prog, shader(gl.FRAGMENT_SHADER, FRAG));
    gl.linkProgram(prog);
    if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(prog));
    gl.useProgram(prog);
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);
    gl.enableVertexAttribArray(gl.getAttribLocation(prog, 'p'));
    gl.vertexAttribPointer(gl.getAttribLocation(prog, 'p'), 2, gl.FLOAT, false, 0, 0);
    gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.NEAREST);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.NEAREST);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    const u = (name) => gl.getUniformLocation(prog, name);

    /**
     * Paints one picture.
     *   sky     a function of x (0 to 1 across the picture) giving a sky, or one sky for all of it
     *   dark    whether it is a sky of the dark theme
     *   sun     { x, y, r, color, show, moon, halo, light, wide } in pixels of the picture, or null
     *   beside  up to two more suns out of the picture, of which only the light comes in
     *   hills   height of the hills in pixels; base: the line they stand on (share of the height)
     *   world   how far along the strip the picture starts, in pixels
     */
    function paint({ sky, dark = false, sun = null, beside = [], hills = 0, base = 0.8, reach = 0.98, world = 0, time = 0, meadow = '#1C8A63', paper = null, stars = null }) {
      const w = canvas.width, h = canvas.height;
      gl.viewport(0, 0, w, h);
      const of = typeof sky === 'function' ? sky : () => sky;
      const data = new Float32Array(COLUMNS * 6 * 4);
      const field = hex(meadow);
      let shine = 0;
      for (let i = 0; i < COLUMNS; i++) {
        const s = of(i / (COLUMNS - 1));
        shine = Math.max(shine, s.stars);
        const rows = [s.top, s.middle, s.horizon, s.glow, field, paper ? hex(paper) : lerp(s.horizon, dark ? hex('#0A110E') : hex('#F6F9F4'), 0.5)];
        rows.forEach((c, row) => data.set([...c, 1], (row * COLUMNS + i) * 4));
      }
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA32F, COLUMNS, 6, 0, gl.RGBA, gl.FLOAT, data);
      const s = sun || { x: 0, y: 0, r: 1, show: 0 };
      gl.uniform2f(u('size'), w, h);
      gl.uniform1i(u('pal'), 0);
      gl.uniform1f(u('reach'), reach);
      gl.uniform1f(u('dark'), dark ? 1 : 0);
      gl.uniform1f(u('world'), world);
      gl.uniform4f(u('sun'), s.x, s.y, s.r, s.show ?? 1);
      gl.uniform3f(u('sunColor'), ...hex(s.color || (dark ? '#E3E9FF' : '#FFC443')));
      gl.uniform3f(u('halo'), s.halo || w * 0.85, s.light ?? 0.55, sun ? (s.wide ?? (dark ? 0.16 : 0.9)) : 0);
      const near = [0, 1].flatMap((i) => { const b = beside[i]; return b ? [b.x, b.y, b.halo || w * 0.85, b.wide ?? (dark ? 0.16 : 0.9)] : [0, 0, 1, 0]; });
      gl.uniform4fv(u('beside'), new Float32Array(near));
      gl.uniform1f(u('moon'), s.moon ? 1 : 0);
      gl.uniform1f(u('hills'), hills);
      gl.uniform1f(u('base'), base);
      gl.uniform1f(u('stars'), stars ?? shine);
      gl.uniform1f(u('time'), time);
      gl.drawArrays(gl.TRIANGLES, 0, 3);
      const err = gl.getError();
      if (err) throw new Error('gl error ' + err);
    }
    return { paint };
  }

  return { at, mix, rich, lerp, richer, hex, css, clamp, mount, SUNRISE, SUNSET, NOON };
})();
