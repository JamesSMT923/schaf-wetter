// 3D Weather Sheep: the complete 3D scene, generated procedurally (no third-party models or textures).
// Every scene repeats after LOOPS[sheep behaviour] seconds so the rendered widget animations loop seamlessly.
import * as T from './three.module.min.js';

export const LOOPS = { eat: 14, sleep: 59 / 3, walk: 35 / 3, slip: 10, hut: 6 };
// Scenes in which the sheep sits in its hut in the second scenario
export const HUT = ['rain', 'heavyrain', 'thunder', 'sleet', 'glaze'];
export const WEATHER = {
  sunny:     { de: 'Sonnig',          sky: 'full', clouds: 'none',  wind: .25, sheep: 'eat' },
  partly:    { de: 'Heiter',          sky: 'full', clouds: 'few',   wind: .3,  sheep: 'eat' },
  windy:     { de: 'Windig',          sky: 'full', clouds: 'few',   wind: .9,  sheep: 'sleep', leaves: 10 },
  storm:     { de: 'Sturm',           sky: 'part', clouds: 'many',  wind: 1.8, sheep: 'walk', leaves: 26 },
  cloudy:    { de: 'Wolkig',          sky: 'part', clouds: 'many',  wind: .4,  sheep: 'eat' },
  overcast:  { de: 'Bedeckt',         sky: 'none', clouds: 'rain',  wind: .4,  sheep: 'eat' },
  rain:      { de: 'Regen',           sky: 'none', clouds: 'rain',  wind: .6,  sheep: 'sleep', rain: 130 },
  heavyrain: { de: 'Starkregen',      sky: 'none', clouds: 'dark',  wind: 1.2, sheep: 'walk', rain: 330 },
  thunder:   { de: 'Gewitter',        sky: 'none', clouds: 'dark',  wind: 1.2, sheep: 'eat', rain: 220, bolt: true },
  snow:      { de: 'Schnee',          sky: 'part', clouds: 'many',  wind: .25, sheep: 'sleep', snow: 90, cover: .75 },
  heavysnow: { de: 'Starker Schneefall', sky: 'none', clouds: 'rain', wind: .7, sheep: 'walk', snow: 260, cover: 1 },
  sleet:     { de: 'Schneeregen',     sky: 'none', clouds: 'rain',  wind: .6,  sheep: 'eat', rain: 90, snow: 70, cover: .4 },
  fog:       { de: 'Nebel',           sky: 'part', clouds: 'none',  wind: .12, sheep: 'sleep', fog: true },
  sand:      { de: 'Sandsturm',       sky: 'part', clouds: 'sand',  wind: 1.5, sheep: 'walk', sand: true },
  frost:     { de: 'Bodenfrost',      sky: 'full', clouds: 'none',  wind: .12, sheep: 'eat', frost: 1 },
  glaze:     { de: 'Glatteis',        sky: 'none', clouds: 'rain',  wind: .5,  sheep: 'slip', rain: 110, frost: .75, ice: true },
  dew:       { de: 'Tau',             sky: 'full', clouds: 'none',  wind: .1,  sheep: 'eat', dew: true },
};

const TAU = Math.PI * 2;
function rng(seed) { let a = seed >>> 0; return () => { a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; }
const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
const smooth = (a, b, x) => { x = clamp((x - a) / (b - a)); return x * x * (3 - 2 * x); };
const fract = x => x - Math.floor(x);

function canvasTex(w, h, draw, rep) {
  const c = document.createElement('canvas'); c.width = w; c.height = h; draw(c.getContext('2d'), w, h);
  const t = new T.CanvasTexture(c); t.colorSpace = T.SRGBColorSpace; t.anisotropy = 4;
  if (rep) { t.wrapS = t.wrapT = T.RepeatWrapping; t.repeat.set(...rep); }
  return t;
}
function speckle(base, cols, n, len, seed) {
  return (g, w, h) => { const r = rng(seed); g.fillStyle = base; g.fillRect(0, 0, w, h);
    for (let i = 0; i < n; i++) { g.strokeStyle = cols[r() * cols.length | 0]; g.globalAlpha = .25 + r() * .45; g.lineWidth = 1 + r() * 2;
      const x = r() * w, y = r() * h, dx = (r() - .5) * len, dy = -r() * len;
      for (const ox of [0, w, -w]) for (const oy of [0, h, -h]) { g.beginPath(); g.moveTo(x + ox, y + oy); g.lineTo(x + ox + dx, y + oy + dy); g.stroke(); } } };
}
const softDot = () => canvasTex(64, 64, (g) => { const a = g.createRadialGradient(32, 32, 0, 32, 32, 32); a.addColorStop(0, '#fff'); a.addColorStop(.45, 'rgba(255,255,255,.75)'); a.addColorStop(1, 'rgba(255,255,255,0)'); g.fillStyle = a; g.fillRect(0, 0, 64, 64); });

// Lumpy sphere: wool, leaves and clouds
function puff(detail, n, rad, amp, seed) {
  const g = new T.IcosahedronGeometry(1, detail), p = g.attributes.position, r = rng(seed), pts = [];
  for (let i = 0; i < n; i++) { const y = 1 - 2 * (i + .5) / n, a = i * 2.39996 + r() * .5, s = Math.sqrt(1 - y * y); pts.push(new T.Vector3(Math.cos(a) * s, y, Math.sin(a) * s)); }
  const v = new T.Vector3();
  for (let i = 0; i < p.count; i++) { v.fromBufferAttribute(p, i).normalize(); let m = 0;
    for (const q of pts) { const d = v.distanceTo(q) / rad; if (d < 1) m = Math.max(m, Math.sqrt(1 - d * d)); }
    v.multiplyScalar(1 - amp + amp * m); p.setXYZ(i, v.x, v.y, v.z); }
  // the icosahedron is not indexed: average the normals of identical corners
  g.computeVertexNormals(); const N = g.attributes.normal, map = new Map();
  for (let i = 0; i < p.count; i++) { const k = [p.getX(i), p.getY(i), p.getZ(i)].map(c => c.toFixed(4)).join(); const e = map.get(k) || [0, 0, 0]; e[0] += N.getX(i); e[1] += N.getY(i); e[2] += N.getZ(i); map.set(k, e); }
  for (let i = 0; i < p.count; i++) { const e = map.get([p.getX(i), p.getY(i), p.getZ(i)].map(c => c.toFixed(4)).join()); v.set(...e).normalize(); N.setXYZ(i, v.x, v.y, v.z); }
  return g;
}

const W = 5, D = 3.6, BASE = -1.25;
const POND = { x: -3.15, z: -1.35, rx: 1.55, rz: 1.0, y: -.1 };
const HUTP = { x: -.35, z: -1.25, w: 1.75, d: 2.5, h: 1.25 };
const inHut = (x, z) => Math.abs(x - HUTP.x) < HUTP.w / 2 + .25 && Math.abs(z - HUTP.z) < HUTP.d / 2 + .2;
const pondD = (x, z) => Math.hypot((x - POND.x) / POND.rx, (z - POND.z) / POND.rz);
function ground(x, z) {
  const hill = (cx, cz, h, w) => h * Math.exp(-Math.pow(Math.hypot((x - cx) / w, (z - cz) / (w * .8)), 1.5));
  let y = hill(-.75, -2.45, 1.2, .85) + hill(1.0, -2.5, 1.65, .9) + hill(.2, -3.4, .7, 1.3) + hill(3.4, -3.3, .5, 1.2);
  y += .05 * Math.sin(x * 1.7 + 1) * Math.cos(z * 2.1) + .025 * Math.sin(x * 4.1 + z * 3.3);
  const p = pondD(x, z); y = y * smooth(.95, 1.5, p) - .38 * (1 - smooth(.55, 1.12, p));
  return y;
}

// Shortest turn between two headings
const turn = (a, b, k) => a + Math.atan2(Math.sin(b - a), Math.cos(b - a)) * k;
const way = (a, b, hops, pts, face, o = {}) => ({ a, b, hops, face, ...o, curve: new T.CatmullRomCurve3(pts.map(p => new T.Vector3(p[0], p[1], 0))) });
// Times in seconds, positions in metres on the island. Front right is +x/+z.
const CHOREO = {
  // grazes at four spots and hops on in between
  eat: { at: [.16, .5], face: 0, go: [way(2.45, 4.0, 5, [[.16, .5], [1.2, 1.15]]), way(6.95, 8.05, 4, [[1.2, 1.15], [.7, 1.75]]), way(10.1, 11.5, 5, [[.7, 1.75], [-1.4, .75]]), way(12.95, 13.95, 4, [[-1.4, .75], [.16, .5]], 0)],
    head: [[.05, 2.4, 'graze'], [4.1, 6.7, 'graze'], [8.2, 10.05, 'graze'], [11.6, 12.9, 'graze']] },
  // hops under the tree, lies down, snores, wakes with a start, shakes itself and walks back around the tree
  sleep: { at: [.16, .5], face: 0, go: [way(.85, 2.55, 6, [[.16, .5], [2.75, .55]]), way(14.2, 19.2, 16, [[2.75, .55], [3.85, .2], [4.15, -.9], [3.6, -2.1], [2.2, -2.05], [1.35, -1.1], [.45, -.35], [.16, .5]], 0)],
    head: [[.15, .95, 'back'], [12.6, 13.75, 'shake']], lie: [3.05, 11.2] },
  // does a lap: looks around, walks to the front, then drinks at the pond
  walk: { at: [.16, .5], face: 0, go: [way(.05, 1.3, 4, [[.16, .5], [1.3, 1.05]]), way(2.05, 3.35, 4, [[1.3, 1.05], [1.35, 2.35]]), way(4.35, 7.4, 10, [[1.35, 2.35], [.2, 1.75], [-1.05, -.55]], 2.75), way(9.05, 11.6, 8, [[-1.05, -.55], [-.7, .25], [.16, .5]], 0)],
    head: [[1.4, 2.1, 'look'], [3.4, 4.4, 'back'], [7.55, 8.95, 'drink']] },
  // freezing rain: hops off, slides away with splayed legs, shakes itself and tiptoes back carefully
  slip: { at: [.16, .5], face: 0, go: [way(.3, 1.4, 4, [[.16, .5], [1.45, 1.0]]), way(1.4, 3.3, 0, [[1.45, 1.0], [.4, 1.55], [-.9, 1.75]], undefined, { slide: 1.4 }), way(5.6, 9.6, 14, [[-.9, 1.75], [-.6, 1.0], [.16, .5]], 0, { small: true })],
    head: [[3.5, 4.4, 'shake'], [4.6, 5.4, 'look']] },
  // second scenario: lies dry in the hut, looks out and blinks
  hut: { at: [HUTP.x, HUTP.z + .15], face: -Math.PI / 2, go: [], head: [[.6, 1.9, 'look'], [2.8, 4.1, 'back']], rest: true },
};

export class SheepScene {
  constructor(canvas, { width = 640, height = 540, pixelRatio = 1 } = {}) {
    this.r = new T.WebGLRenderer({ canvas, alpha: true, antialias: true, preserveDrawingBuffer: true });
    this.r.setPixelRatio(pixelRatio); this.r.setClearColor(0, 0); this.r.shadowMap.enabled = true; this.r.shadowMap.type = T.PCFSoftShadowMap;
    this.r.toneMapping = T.NoToneMapping;
    this.scene = new T.Scene(); this.cam = new T.PerspectiveCamera(24, 1, .1, 100);
    this.cam.position.set(0, 7.4, 25.4); this.cam.lookAt(0, 1.62, 0);
    this.world = new T.Group(); this.world.rotation.set(0, -.33, -.045); this.scene.add(this.world);
    this.pivot = new T.Group(); this.world.add(this.pivot);
    this.snowU = { value: 0 }; this.sandU = { value: 0 }; this.frostU = { value: 0 }; this.dot = softDot();
    this.lights(); this.island(); this.tree(); this.hut(); this.sheep(); this.sky(); this.particles();
    this.size(width, height); this.set('sunny', false);
  }
  size(w, h) { this.r.setSize(w, h, false); const a = w / h; this.cam.aspect = a; this.cam.fov = a >= 1.17 ? 24 : 2 * Math.atan(Math.tan(12 * Math.PI / 180) * 1.17 / a) * 180 / Math.PI; this.cam.updateProjectionMatrix(); }

  mat(o, snow = 0) { // Lambert with optional snow and sand cover on upward-facing surfaces
    const m = new T.MeshLambertMaterial(o); if (!snow) return m; m.customProgramCacheKey = () => 'cover' + snow;
    m.onBeforeCompile = s => { s.uniforms.uSnow = this.snowU; s.uniforms.uSand = this.sandU; s.uniforms.uFrost = this.frostU;
      s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nvarying float vUp; varying vec3 vP;')
        .replace('#include <beginnormal_vertex>', '#include <beginnormal_vertex>\nvUp = normalize(mat3(modelMatrix) * objectNormal).y;')
        .replace('#include <begin_vertex>', '#include <begin_vertex>\nvP = (modelMatrix * vec4(position,1.)).xyz;');
      s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>\nvarying float vUp; varying vec3 vP; uniform float uSnow; uniform float uSand; uniform float uFrost;')
        .replace('#include <color_fragment>', `#include <color_fragment>
          float n = .5 + .25*sin(vP.x*3.1+sin(vP.z*2.7)) + .25*sin(vP.z*4.3+vP.x*1.3);
          float th = mix(1.15, ${snow.toFixed(2)}, uSnow);
          float c = smoothstep(th-.12, th+.12, vUp + (n-.5)*.35) * step(.01, uSnow);
          diffuseColor.rgb = mix(diffuseColor.rgb, vec3(.93,.96,1.), c);
          diffuseColor.rgb = mix(diffuseColor.rgb, vec3(.72,.55,.30), uSand*(.35+.4*clamp(vUp,0.,1.)));
          float gl = fract(sin(dot(floor(vP.xz*38.), vec2(12.9898,78.233)))*43758.5453);
          float fr = uFrost * smoothstep(.15, .85, vUp + (n-.5)*.3) * (.6 + .4*gl);
          diffuseColor.rgb = mix(diffuseColor.rgb, vec3(.86,.92,.98), fr*.78);`); };
    return m;
  }
  lights() {
    this.hemi = new T.HemisphereLight(0xffffff, 0x8a8068, 1.5); this.sun = new T.DirectionalLight(0xfff4dc, 2.4);
    this.sun.position.set(-5, 11, 7); this.sun.castShadow = true; this.sun.shadow.mapSize.set(1024, 1024); this.sun.shadow.radius = 5; this.sun.shadow.normalBias = .04;
    Object.assign(this.sun.shadow.camera, { left: -7, right: 7, top: 7, bottom: -7, near: 1, far: 30 });
    this.flash = new T.DirectionalLight(0xcfdcff, 0); this.flash.position.set(-2, 6, 6); this.scene.add(this.hemi, this.sun, this.flash);
  }
  island() {
    const nx = 90, nz = 66, g = new T.PlaneGeometry(2 * W, 2 * D, nx, nz); g.rotateX(-Math.PI / 2); const p = g.attributes.position, col = [], c = new T.Color();
    const lo = new T.Color('#5d9e1f'), hi = new T.Color('#9ccb3a'), mud = new T.Color('#8a7444');
    for (let i = 0; i < p.count; i++) { const x = p.getX(i), z = p.getZ(i), y = ground(x, z); p.setY(i, y);
      c.copy(lo).lerp(hi, clamp(.35 + y * .45 + .25 * Math.sin(x * 1.3 + z) * Math.cos(z * 1.9 - x * .6))); c.lerp(mud, 1 - smooth(.95, 1.12, pondD(x, z))); col.push(c.r, c.g, c.b); }
    g.setAttribute('color', new T.Float32BufferAttribute(col, 3)); g.computeVertexNormals();
    const grass = canvasTex(512, 512, speckle('#d9d9d9', ['#fff', '#fff', '#a8b890', '#8fa070'], 5200, 14, 7), [2.2, 1.6]);
    const top = new T.Mesh(g, this.mat({ vertexColors: true, map: grass }, .55)); top.receiveShadow = true; this.pivot.add(top);
    // the earth edge follows the terrain
    const earth = canvasTex(512, 128, (q, w, h) => { const r = rng(3), a = q.createLinearGradient(0, 0, 0, h); a.addColorStop(0, '#8d6a3e'); a.addColorStop(.3, '#755430'); a.addColorStop(1, '#4c351f'); q.fillStyle = a; q.fillRect(0, 0, w, h);
      for (let i = 0; i < 520; i++) { const x = r() * w; q.globalAlpha = .1 + r() * .25; q.fillStyle = r() < .5 ? '#3b2814' : '#a98452'; q.fillRect(x, r() * h, 1 + r() * 3, 10 + r() * 60); }
      for (let i = 0; i < 60; i++) { q.globalAlpha = .5; q.fillStyle = r() < .5 ? '#b39a78' : '#5b4630'; q.beginPath(); q.ellipse(r() * w, 24 + r() * (h - 34), 3 + r() * 6, 2 + r() * 3.5, r() * 3, 0, 7); q.fill(); } });
    earth.wrapS = T.RepeatWrapping; const em = this.mat({ map: earth, side: T.DoubleSide });
    const wall = (ax, az, bx, bz) => { const n = 80, P = [], U = [], I = [], len = Math.hypot(bx - ax, bz - az);
      for (let i = 0; i <= n; i++) { const t = i / n, x = ax + (bx - ax) * t, z = az + (bz - az) * t, y = ground(x, z), jag = .1 * Math.sin(t * 37) + .07 * Math.sin(t * 71 + 2); P.push(x, y, z, x * .985, BASE + jag, z * .985); U.push(t * len / 5, 1, t * len / 5, 0); if (i < n) { const k = i * 2; I.push(k, k + 1, k + 2, k + 2, k + 1, k + 3); } }
      const q = new T.BufferGeometry(); q.setAttribute('position', new T.Float32BufferAttribute(P, 3)); q.setAttribute('uv', new T.Float32BufferAttribute(U, 2)); q.setIndex(I); q.computeVertexNormals(); this.pivot.add(new T.Mesh(q, em)); };
    wall(-W, D, W, D); wall(W, D, W, -D); wall(W, -D, -W, -D); wall(-W, -D, -W, D);
    const bot = new T.Mesh(new T.PlaneGeometry(2 * W * .985, 2 * D * .985), new T.MeshLambertMaterial({ color: 0x4c351f, side: T.DoubleSide })); bot.rotation.x = Math.PI / 2; bot.position.y = BASE + .02; this.pivot.add(bot);
    // grass blades along the edge and the pond
    const blade = new T.ConeGeometry(.022, .26, 3); blade.translate(0, .13, 0); const r = rng(11), spots = [];
    for (let i = 0; i < 520; i++) { let x, z; const k = i % 4; if (k === 0) { x = -W + r() * 2 * W; z = D - r() * .15; } else if (k === 1) { x = W - r() * .15; z = -D + r() * 2 * D; } else if (k === 2) { const a = r() * TAU, q = 1.1 + r() * .16; x = POND.x + Math.cos(a) * POND.rx * q; z = POND.z + Math.sin(a) * POND.rz * q; if (Math.abs(x) > W || Math.abs(z) > D) continue; } else { x = -W + r() * 2 * W; z = -D + r() * 2 * D; if (pondD(x, z) < 1.1) continue; } spots.push([x, z, .5 + r() * .8]); }
    const inst = new T.InstancedMesh(blade, this.mat({ color: 0x5c9a24 }, .9), spots.length), m = new T.Object3D(); spots.forEach(([x, z, s], i) => { m.position.set(x, ground(x, z) - .02, z); m.rotation.set((r() - .5) * .6, r() * 6, (r() - .5) * .6); m.scale.setScalar(s); m.updateMatrix(); inst.setMatrixAt(i, m.matrix); }); this.pivot.add(inst);
    this.flowers = new T.Group(); [[-1.6, 2.6, '#fff'], [-.9, 3, '#ffd23e'], [-3.6, 1.6, '#fff'], [-4.2, 2.7, '#ff8fb4'], [.6, 2.9, '#fff'], [-2.4, .7, '#ffd23e'], [3.9, 2.9, '#ff8fb4'], [4.4, 1.6, '#fff'], [-.2, -.6, '#ffd23e'], [2.2, 3.1, '#ffd23e']].forEach(([x, z, k]) => { const f = new T.Group(); for (let i = 0; i < 5; i++) { const q = new T.Mesh(new T.SphereGeometry(.055, 8, 6), new T.MeshLambertMaterial({ color: k })); q.position.set(Math.cos(i / 5 * TAU) * .065, .16, Math.sin(i / 5 * TAU) * .065); q.scale.y = .5; f.add(q); } const mid = new T.Mesh(new T.SphereGeometry(.045, 8, 6), new T.MeshLambertMaterial({ color: k === '#ffd23e' ? '#c97a12' : '#ffc21a' })); mid.position.y = .18; f.add(mid); f.position.set(x, ground(x, z), z); this.flowers.add(f); }); this.pivot.add(this.flowers);
    // pond
    const wt = canvasTex(256, 256, (q, w, h) => { const a = q.createRadialGradient(w / 2, h / 2, 10, w / 2, h / 2, w / 2); a.addColorStop(0, '#1c6fd6'); a.addColorStop(1, '#4fb2f2'); q.fillStyle = a; q.fillRect(0, 0, w, h); const r = rng(5); q.strokeStyle = '#cdeaff'; for (let i = 0; i < 26; i++) { q.globalAlpha = .15 + r() * .35; q.lineWidth = 2; q.beginPath(); const x = r() * w, y = r() * h; q.moveTo(x, y); q.quadraticCurveTo(x + 14, y - 5, x + 30, y); q.stroke(); } });
    this.water = new T.Mesh(new T.CircleGeometry(1.06, 48), new T.MeshPhongMaterial({ map: wt, shininess: 90, specular: 0x99bbdd })); this.water.rotation.x = -Math.PI / 2; this.water.scale.set(POND.rx, POND.rz, 1); this.water.position.set(POND.x, POND.y, POND.z); this.water.receiveShadow = true; this.pivot.add(this.water);
    const it = canvasTex(256, 256, (q, w, h) => { const a = q.createRadialGradient(w / 2, h / 2, 20, w / 2, h / 2, w / 2); a.addColorStop(0, 'rgba(214,236,250,.92)'); a.addColorStop(1, 'rgba(240,250,255,.97)'); q.fillStyle = a; q.beginPath(); q.arc(w / 2, h / 2, w / 2, 0, 7); q.fill(); const r = rng(13); q.strokeStyle = 'rgba(255,255,255,.95)'; q.lineWidth = 1.6; for (let i = 0; i < 14; i++) { let x = w / 2 + (r() - .5) * 120, y = h / 2 + (r() - .5) * 120; q.beginPath(); q.moveTo(x, y); for (let k = 0; k < 4; k++) { x += (r() - .5) * 70; y += (r() - .5) * 70; q.lineTo(x, y); } q.stroke(); } });
    this.ice = new T.Mesh(new T.CircleGeometry(1.08, 48), new T.MeshPhongMaterial({ map: it, transparent: true, shininess: 140, specular: 0xffffff })); this.ice.rotation.x = -Math.PI / 2; this.ice.scale.set(POND.rx, POND.rz, 1); this.ice.position.set(POND.x, POND.y + .02, POND.z); this.ice.receiveShadow = true; this.pivot.add(this.ice);
    this.rings = []; for (let i = 0; i < 9; i++) { const q = new T.Mesh(new T.RingGeometry(.9, 1, 28), new T.MeshBasicMaterial({ color: 0xe8f6ff, transparent: true, depthWrite: false })); q.rotation.x = -Math.PI / 2; const a = r() * TAU, d = Math.sqrt(r()) * .72; q.position.set(POND.x + Math.cos(a) * d * POND.rx, POND.y + .015, POND.z + Math.sin(a) * d * POND.rz); q.userData.o = r(); this.pivot.add(q); this.rings.push(q); }
    // shadow under the floating island
    const st = canvasTex(256, 256, (q) => { const a = q.createRadialGradient(128, 128, 20, 128, 128, 126); a.addColorStop(0, 'rgba(0,0,0,.5)'); a.addColorStop(.55, 'rgba(0,0,0,.3)'); a.addColorStop(1, 'rgba(0,0,0,0)'); q.fillStyle = a; q.fillRect(0, 0, 256, 256); });
    this.under = new T.Mesh(new T.PlaneGeometry(11.4, 6.4), new T.MeshBasicMaterial({ map: st, transparent: true, depthWrite: false })); this.under.rotation.x = -Math.PI / 2; this.under.position.set(-.15, -2.0, .1); this.world.add(this.under);
  }
  tree() {
    const t = this.treeG = new T.Group(); t.position.set(2.75, ground(2.75, -1.1) - .05, -1.1); this.pivot.add(t);
    const bark = canvasTex(64, 128, speckle('#7a5533', ['#4f351d', '#94704a', '#3f2a16'], 260, 40, 21), [2, 1]), bm = this.mat({ map: bark }, 1.05);
    const limb = (pts, r0, r1) => { const c = new T.CatmullRomCurve3(pts.map(a => new T.Vector3(...a))), n = 14, g = new T.TubeGeometry(c, n, 1, 9), p = g.attributes.position, v = new T.Vector3();
      for (let i = 0; i <= n; i++) { const o = c.getPointAt(i / n), r = r0 + (r1 - r0) * Math.pow(i / n, .7); for (let j = 0; j <= 9; j++) { const k = i * 10 + j; v.fromBufferAttribute(p, k).sub(o).multiplyScalar(r).add(o); p.setXYZ(k, v.x, v.y, v.z); } } g.computeVertexNormals(); const m = new T.Mesh(g, bm); m.castShadow = true; t.add(m); this.limbs.push(m); };
    this.limbs = []; limb([[0, 0, 0], [.05, .7, 0], [-.05, 1.5, 0], [0, 2.4, 0]], .34, .14); limb([[0, 1.1, 0], [-.5, 1.5, .1], [-1, 1.75, .2]], .13, .06); limb([[0, 1.25, 0], [.5, 1.75, .1], [.95, 2.05, .15]], .14, .06); limb([[.04, .15, 0], [.35, .02, .25], [.6, -.06, .4]], .16, .05); limb([[0, .15, 0], [-.35, .03, .2], [-.6, -.05, .3]], .16, .05);
    const leaf = canvasTex(256, 256, speckle('#cfcfcf', ['#fff', '#8fa58a', '#e8f5d8', '#7d9478'], 1500, 9, 31), [3, 2]);
    this.leafMat = this.mat({ color: 0x3f9a2c, map: leaf }, .45); this.leafMat2 = this.mat({ color: 0x57b035, map: leaf }, .45);
    const gs = [puff(14, 60, .42, .2, 1), puff(14, 60, .42, .2, 2)]; this.crown = [];
    [[-.05, 3.35, -.1, 1.12], [-.85, 2.85, .15, .78], [.82, 3.0, .1, .82], [.2, 2.75, .65, .72], [-.35, 3.95, .1, .72], [.55, 3.8, -.1, .68], [-1.2, 1.95, .25, .4], [1.12, 2.2, .2, .5]].forEach(([x, y, z, s], i) => { const m = new T.Mesh(gs[i % 2], i % 3 ? this.leafMat : this.leafMat2); m.position.set(x, y, z); m.scale.setScalar(s); m.rotation.y = i * 1.3; m.castShadow = m.receiveShadow = true; m.userData = { p: m.position.clone(), o: i * .17 }; t.add(m); this.crown.push(m); });
  }
  // Small wooden hut for the second scenario, open at the front
  hut() {
    const h = this.hutG = new T.Group(), X = HUTP.x, Z = HUTP.z; h.position.set(X, ground(X, Z) - .04, Z); h.visible = false; this.pivot.add(h);
    const wood = canvasTex(128, 128, (q, w, hh) => { const r = rng(9); q.fillStyle = '#a0683a'; q.fillRect(0, 0, w, hh); for (let i = 0; i < 8; i++) { q.fillStyle = i % 2 ? '#8e5a30' : '#a9733f'; q.fillRect(0, i * 16, w, 15); q.fillStyle = '#5e3a1c'; q.fillRect(0, i * 16 + 15, w, 1.5); } for (let i = 0; i < 140; i++) { q.globalAlpha = .25; q.fillStyle = r() < .5 ? '#5e3a1c' : '#c08a52'; q.fillRect(r() * w, r() * hh, 6 + r() * 22, 1); } }, [1, 1]);
    const wm = this.mat({ map: wood }, 1.05), roof = this.mat({ color: 0xc0392b }, .5), straw = this.mat({ color: 0xe2c26a }, 1.1), wd = HUTP.w, dp = HUTP.d, ht = HUTP.h;
    const box = (m, w, hh, d, x, y, z, rz = 0) => { const b = new T.Mesh(new T.BoxGeometry(w, hh, d), m); b.position.set(x, y, z); b.rotation.z = rz; b.castShadow = b.receiveShadow = true; h.add(b); return b; };
    box(wm, wd, ht, .12, 0, ht / 2, -dp / 2); box(wm, .12, ht, dp, -wd / 2, ht / 2, 0); box(wm, .12, ht, dp, wd / 2, ht / 2, 0); box(straw, wd - .1, .06, dp - .1, 0, .03, 0);
    const gable = new T.Shape([[-wd / 2, 0], [wd / 2, 0], [0, .62]].map(a => new T.Vector2(...a))), gg = new T.ExtrudeGeometry(gable, { depth: .1, bevelEnabled: false });
    const g1 = new T.Mesh(gg, wm); g1.position.set(0, ht, -dp / 2 - .05); h.add(g1); const g2 = new T.Mesh(gg, wm); g2.position.set(0, ht, dp / 2 - .05); h.add(g2);
    const sl = Math.hypot(wd / 2 + .18, .7); for (const k of [-1, 1]) box(roof, sl, .1, dp + .36, k * (wd / 4 + .05), ht + .36, 0, -k * Math.atan2(.7, wd / 2 + .18));
    const sign = box(this.mat({ color: 0xf3e3c0 }), .5, .2, .04, 0, ht + .3, dp / 2 + .02); sign.castShadow = false;
    this.icicles = new T.Group(); this.pivot.add(this.icicles); const ic = new T.ConeGeometry(.035, .32, 5); ic.rotateX(Math.PI); const im = new T.MeshPhongMaterial({ color: 0xdff3ff, shininess: 120, specular: 0xffffff, transparent: true, opacity: .85 });
    for (let i = 0; i < 9; i++) { const m = new T.Mesh(ic, im); m.position.set(X - wd / 2 - .1 + i * (wd + .2) / 8, ground(X, Z) + ht + .08, Z + dp / 2 + .18); m.scale.y = .6 + (i * 37 % 10) / 14; m.userData.hut = true; this.icicles.add(m); }
    [[-.75, 2.55, .5], [.65, 2.62, .55], [.1, 2.35, .85], [-1.15, 1.75, .45], [1.0, 1.98, .4], [-.4, 2.9, .9], [.4, 2.45, -.45]].forEach(([x, y, z]) => { const m = new T.Mesh(ic, im); m.position.set(2.75 + x, ground(2.75, -1.1) + y, -1.1 + z); this.icicles.add(m); });
  }
  sheep() {
    const s = this.sh = new T.Group(); this.pivot.add(s); this.body = new T.Group(); s.add(this.body);
    const wool = this.mat({ color: 0xf6f1e6 }, .8), skin = this.mat({ color: 0x86684a }), dark = this.mat({ color: 0x4d3a28 });
    const B = new T.Mesh(puff(20, 190, .24, .1, 5), wool); B.scale.set(.96, .6, .6); this.body.add(B); this.B = B;
    const rump = new T.Mesh(puff(8, 24, .5, .2, 8), wool); rump.scale.setScalar(.17); rump.position.set(-.95, .1, 0); this.body.add(rump); this.tail = rump;
    this.neck = new T.Group(); this.neck.position.set(.74, .16, 0); this.body.add(this.neck);
    const nk = new T.Mesh(puff(8, 40, .42, .18, 6), wool); nk.scale.set(.34, .32, .32); nk.position.set(.1, .06, 0); this.neck.add(nk);
    const head = this.head = new T.Group(); head.position.set(.3, .14, 0); this.neck.add(head);
    const ball = (m, x, y, z, a, b, c, p = head) => { const q = new T.Mesh(new T.SphereGeometry(1, 20, 14), m); q.position.set(x, y, z); q.scale.set(a, b, c); q.castShadow = true; p.add(q); return q; };
    ball(skin, .08, .01, 0, .25, .21, .185); ball(skin, .29, -.06, 0, .23, .14, .135); this.nose = ball(dark, .5, -.05, 0, .035, .045, .07); this.noseM = [dark, new T.MeshLambertMaterial({ color: 0xd8343a, emissive: 0x9a1010, emissiveIntensity: .5 })];
    const cap = new T.Mesh(puff(7, 26, .5, .22, 9), wool); cap.scale.set(.15, .1, .15); cap.position.set(-.08, .17, 0); head.add(cap);
    this.lids = []; for (const z of [-1, 1]) { const e = ball(skin, -.03, .05, z * .25, .065, .045, .14); e.rotation.x = z * .45; ball(new T.MeshLambertMaterial({ color: 0xffffff }), .2, .065, z * .135, .05, .055, .035); ball(new T.MeshBasicMaterial({ color: 0x140d08 }), .222, .065, z * .158, .028, .033, .02); const l = ball(skin, .2, .068, z * .138, .056, .06, .045); this.lids.push(l); }
    this.legs = []; [[.48, .24], [.48, -.24], [-.5, .24], [-.5, -.24]].forEach(([x, z], i) => { const g = new T.Group(); g.position.set(x, -.34, z); const a = new T.Mesh(new T.CylinderGeometry(.085, .065, .5, 10), skin); a.position.y = -.24; const h = new T.Mesh(new T.CylinderGeometry(.075, .09, .1, 10), dark); h.position.y = -.5; g.add(a, h); this.body.add(g); this.legs.push(g); g.userData.o = [0, .5, .5, 0][i]; });
    s.traverse(m => { if (m.isMesh) { m.castShadow = true; m.receiveShadow = false; } });
    const zt = canvasTex(64, 64, g => { g.font = '900 54px sans-serif'; g.textAlign = 'center'; g.textBaseline = 'middle'; g.lineWidth = 9; g.strokeStyle = '#33506e'; g.strokeText('Z', 32, 34); g.fillStyle = '#fff'; g.fillText('Z', 32, 34); });
    this.zs = [0, 1, 2, 3, 4].map(i => { const q = new T.Sprite(new T.SpriteMaterial({ map: zt, transparent: true, depthWrite: false })); this.pivot.add(q); return q; });
    this.wear(); this.ach = new T.Sprite(new T.SpriteMaterial({ map: canvasTex(256, 72, g => { this.achG = g; }), transparent: true, depthWrite: false })); this.ach.visible = false; this.pivot.add(this.ach);
  }
  // Outfits (app only): beanie, scarf, sunglasses, rain hat, party hat. Head axes: +x forward, +y up, z sideways.
  wear() { this.v3 = new T.Vector3();
    const L = c => new T.MeshLambertMaterial({ color: c }), G = (p, ...m) => { const g = new T.Group(); m.forEach(x => g.add(x)); g.visible = false; p.add(g); return g; }, M = (geo, mat, x, y, z) => { const m = new T.Mesh(geo, mat); m.position.set(x, y, z); m.castShadow = true; return m; };
    const red = L(0xd9322e), wh = L(0xf8f4ec), yel = L(0xf5c518), blk = new T.MeshPhongMaterial({ color: 0x15171c, shininess: 90, specular: 0x8899aa });
    const cap = M(new T.SphereGeometry(1, 24, 12, 0, TAU, 0, Math.PI / 2), red, -.03, .12, 0); cap.scale.set(.215, .2, .215);
    const rim = M(new T.TorusGeometry(.2, .04, 10, 28), wh, -.03, .13, 0); rim.rotation.x = Math.PI / 2; const pom = M(new T.SphereGeometry(.06, 14, 10), wh, -.03, .33, 0);
    this.fit = { beanie: G(this.head, cap, rim, pom) };
    const crown = M(new T.CylinderGeometry(.13, .17, .15, 24), yel, -.03, .25, 0), brim = M(new T.CylinderGeometry(.27, .25, .025, 30), yel, -.01, .18, 0); brim.rotation.z = -.12;
    this.fit.rainhat = G(this.head, crown, brim);
    const lens = z => { const m = M(new T.CylinderGeometry(.068, .068, .02, 20), blk, .245, .072, z * .132); m.rotation.z = Math.PI / 2; return m; }, br = M(new T.BoxGeometry(.02, .016, .13), blk, .25, .08, 0);
    const arm = z => M(new T.BoxGeometry(.2, .014, .014), blk, .14, .08, z * .2);
    this.fit.glasses = G(this.head, lens(-1), lens(1), br, arm(-1), arm(1));
    const ring = M(new T.TorusGeometry(.3, .085, 12, 30), red, -.12, -.02, 0); ring.rotation.y = Math.PI / 2; ring.rotation.x = .25; ring.scale.set(1, 1.1, 1);
    const end = M(new T.BoxGeometry(.13, .34, .06), red, -.06, -.26, .27); end.rotation.z = .15; const st = M(new T.BoxGeometry(.132, .06, .062), wh, -.05, -.36, .27); st.rotation.z = .15;
    this.fit.scarf = G(this.neck, ring, end, st);
    const cone = M(new T.ConeGeometry(.16, .44, 20), L(0x3a7bd5), -.03, .34, 0), ball2 = M(new T.SphereGeometry(.055, 12, 8), yel, -.03, .57, 0);
    this.fit.party = G(this.head, cone, ball2);
  }
  outfit(list = []) { for (const k in this.fit) this.fit[k].visible = list.includes(k); }
  // Pollen: red nose and a sneeze every few seconds (app only). word = text of the sneeze bubble.
  pollen(on, word = 'Achoo!') { this.pol = !!on; this.nose.material = this.noseM[on ? 1 : 0]; this.nose.scale.set(on ? .05 : .035, on ? .055 : .045, on ? .08 : .07);
    if (on && this.achW !== word) { this.achW = word; const g = this.achG, c = g.canvas; g.clearRect(0, 0, c.width, c.height); g.font = '900 46px sans-serif'; g.textAlign = 'center'; g.textBaseline = 'middle'; g.lineWidth = 9; g.strokeStyle = '#7a2030'; g.strokeText(word, 128, 38, 240); g.fillStyle = '#fff'; g.fillText(word, 128, 38, 240); this.ach.material.map.needsUpdate = true; }
    if (!on) this.ach.visible = false; }
  // Real moon phase for the live scene: p 0 = new, .25 first quarter, .5 full, .75 last quarter. null = the classic crescent.
  phase(p) { if (!this.moonDef) this.moonDef = this.moon.geometry; if (p == null) { this.moon.geometry = this.moonDef; this.moon.visible = true; this.moon.rotation.z = -.35; return; }
    const lit = (1 - Math.cos(p * TAU)) / 2; this.moon.visible = lit > .025; if (!this.moon.visible) return;
    const q = p < .5 ? p : 1 - p, sx = p < .5 ? 1 : -1, r = .85, a = r * Math.cos(q * TAU), sh = new T.Shape(), N = 36;
    for (let i = 0; i <= N; i++) { const th = -Math.PI / 2 + Math.PI * i / N; sh[i ? 'lineTo' : 'moveTo'](sx * r * Math.cos(th), r * Math.sin(th)); }
    for (let i = N - 1; i > 0; i--) { const th = -Math.PI / 2 + Math.PI * i / N; sh.lineTo(sx * a * Math.cos(th), r * Math.sin(th)); }
    const g = new T.ExtrudeGeometry(sh, { depth: .14, bevelEnabled: true, bevelSize: Math.min(.09, .04 + lit * .1), bevelThickness: .1, bevelSegments: 4 }); g.translate(0, 0, -.07);
    if (this.moon.geometry !== this.moonDef) this.moon.geometry.dispose(); this.moon.geometry = g; this.moon.rotation.z = -.35 * sx * 0 - .2; }
  sky() {
    this.sunG = new T.Group(); this.sunG.position.set(-2.9, 5.0, -.6); this.pivot.add(this.sunG);
    const y = new T.MeshLambertMaterial({ color: 0xffc21a, emissive: 0xd98200, emissiveIntensity: .55 }), y2 = new T.MeshLambertMaterial({ color: 0xffa312, emissive: 0xd97800, emissiveIntensity: .5 });
    this.sunG.add(new T.Mesh(new T.SphereGeometry(.72, 40, 30), y)); this.rays = new T.Group(); for (let i = 0; i < 12; i++) { const c = new T.Mesh(new T.ConeGeometry(.17, .42, 4), i % 2 ? y : y2), a = i / 12 * TAU; c.position.set(Math.cos(a) * .98, Math.sin(a) * .98, 0); c.rotation.z = a - Math.PI / 2; this.rays.add(c); } this.sunG.add(this.rays);
    this.moonG = new T.Group(); this.moonG.position.copy(this.sunG.position); const sh = new T.Shape(); sh.absarc(0, 0, .85, Math.PI * .28, Math.PI * 1.72, false); const cx = .85 * Math.cos(Math.PI * .28), cy = .85 * Math.sin(Math.PI * .28); sh.absarc(cx + .02, 0, cy, Math.PI * 1.5, Math.PI * .5, true);
    const mg = new T.ExtrudeGeometry(sh, { depth: .14, bevelEnabled: true, bevelSize: .09, bevelThickness: .12, bevelSegments: 5, curveSegments: 40 }); mg.translate(0, 0, -.07); this.moon = new T.Mesh(mg, new T.MeshLambertMaterial({ color: 0xffeaa6, emissive: 0xe8b850, emissiveIntensity: .95 })); this.moon.rotation.z = -.35; this.moonG.add(this.moon); this.pivot.add(this.moonG);
    const ss = new T.Shape(); for (let i = 0; i < 10; i++) { const a = i / 10 * TAU + Math.PI / 2, r = i % 2 ? .45 : 1; ss[i ? 'lineTo' : 'moveTo'](Math.cos(a) * r, Math.sin(a) * r); } const sg = new T.ExtrudeGeometry(ss, { depth: .25, bevelEnabled: true, bevelSize: .08, bevelThickness: .1, bevelSegments: 2 });
    this.stars = new T.Group(); [[-4.6, 5.9, .13], [-4.3, 4.0, .1], [-1.2, 6.1, .14], [-.4, 4.9, .1], [.6, 5.7, .12], [-1.7, 4.0, .08], [1.4, 4.6, .08]].forEach(([x, yy, s], i) => { const m = new T.Mesh(sg, new T.MeshBasicMaterial({ color: 0xffe27a })); m.position.set(x, yy, -1); m.userData = { s, o: i * .37 }; this.stars.add(m); }); this.pivot.add(this.stars);
    const cg = [puff(10, 30, .62, .16, 41), puff(10, 26, .66, .14, 42)]; this.cloudM = new T.MeshLambertMaterial({ color: 0xffffff, emissive: 0x334455, emissiveIntensity: .25 }); this.clouds = [];
    [[-3.7, 4.55, .5, .95, 1], [-.9, 5.3, -.8, .7, 1], [-1.5, 4.75, .3, 1.15, 0], [.7, 5.0, -.2, 1.1, 0], [-3.2, 5.45, -.8, 1.0, 0], [2.0, 5.4, .2, .85, 0]].forEach(([x, yy, z, s], i) => { const c = new T.Group();[[0, 0, 0, .62], [-.62, -.12, .05, .46], [.62, -.1, 0, .5], [-.25, .24, -.1, .45], [.3, .2, .1, .42], [1.02, -.2, 0, .3], [-1.0, -.22, 0, .3]].forEach(([a, b, d, q], j) => { const m = new T.Mesh(cg[j % 2], this.cloudM); m.position.set(a, b, d); m.scale.set(q * 1.05, q * .92, q); c.add(m); }); c.scale.setScalar(s); c.position.set(x, yy, z); c.userData = { x, y: yy, o: i * .21, d: i % 2 ? 1 : -1 }; this.pivot.add(c); this.clouds.push(c); });
    const bs = new T.Shape([[0, 0], [.42, 1.25], [.08, 1.2], [.5, 2.3], [-.18, 2.3], [-.45, .95], [-.1, 1.0]].map(a => new T.Vector2(...a))); this.bolts = [[-1.9, 1.85, .9, 1], [.75, 1.7, .5, 1.05]].map(([x, yy, z, s], i) => { const m = new T.Mesh(new T.ExtrudeGeometry(bs, { depth: .12, bevelEnabled: false }), new T.MeshBasicMaterial({ color: 0xffe14a })); m.position.set(x, yy, z); m.scale.set(s, s * 1.12, s); m.userData.o = i ? .56 : .14; this.pivot.add(m); return m; });
  }
  particles() {
    const r = rng(77), O = this.O = new T.Object3D(), mk = (g, m, n) => { const i = new T.InstancedMesh(g, m, n); i.frustumCulled = false; this.pivot.add(i); return i; };
    const seeds = n => Array.from({ length: n }, () => ({ x: (r() * 2 - 1) * (W - .15), z: (r() * 2 - 1) * (D - .15), o: r(), k: r(), a: r() * TAU, s: .7 + r() * .6 }));
    const dg = new T.CylinderGeometry(.014, .02, .42, 5); this.rainI = mk(dg, new T.MeshBasicMaterial({ color: 0x5aa9ea, transparent: true, opacity: .8 }), 330); this.rainS = seeds(330);
    this.splI = mk(new T.RingGeometry(.6, 1, 10).rotateX(-Math.PI / 2), new T.MeshBasicMaterial({ color: 0xd8efff, transparent: true, opacity: .55, depthWrite: false }), 330);
    this.snowI = mk(new T.IcosahedronGeometry(.055, 1), new T.MeshLambertMaterial({ color: 0xffffff, emissive: 0x8fa6c0, emissiveIntensity: .35 }), 260); this.snowS = seeds(260);
    const lf = new T.CircleGeometry(.1, 6); lf.scale(1, .55, 1); this.leafI = mk(lf, new T.MeshLambertMaterial({ color: 0x6fb532, side: T.DoubleSide }), 26); this.leafS = seeds(26);
    this.sandI = mk(new T.IcosahedronGeometry(.03, 0), new T.MeshBasicMaterial({ color: 0xb98a45 }), 300); this.sandS = seeds(300);
    const star = canvasTex(64, 64, g => { const a = g.createRadialGradient(32, 32, 0, 32, 32, 30); a.addColorStop(0, '#fff'); a.addColorStop(.18, 'rgba(255,255,255,.9)'); a.addColorStop(1, 'rgba(255,255,255,0)'); g.fillStyle = a; g.beginPath(); g.ellipse(32, 32, 30, 3.5, 0, 0, 7); g.ellipse(32, 32, 3.5, 30, 0, 0, 7); g.fill(); g.beginPath(); g.arc(32, 32, 7, 0, 7); g.fill(); });
    this.dewS = Array.from({ length: 70 }, () => { let x, z; do { x = (r() * 2 - 1) * (W - .3); z = (r() * 2 - 1) * (D - .3); } while (pondD(x, z) < 1.15); const q = new T.Sprite(new T.SpriteMaterial({ map: star, transparent: true, depthWrite: false, color: 0xeaf6ff })); q.position.set(x, ground(x, z) + .07, z); q.userData = { o: r(), k: 1 + (r() * 3 | 0), s: .14 + r() * .14 }; this.pivot.add(q); return q; });
    this.breath = [0, 1].map(() => { const q = new T.Sprite(new T.SpriteMaterial({ map: this.dot, transparent: true, depthWrite: false })); this.pivot.add(q); return q; });
    this.fogS = Array.from({ length: 22 }, (_, i) => { const q = new T.Sprite(new T.SpriteMaterial({ map: this.dot, transparent: true, depthWrite: false })); q.userData = { x: (r() * 2 - 1) * 3.1, y: .3 + r() * 1.9, z: (r() * 2 - 1) * 3, s: 2.4 + r() * 2, o: r() }; this.pivot.add(q); return q; });
  }

  set(name, night, hut = false) {
    const w = this.w = WEATHER[name] || WEATHER.sunny; this.name = name; this.night = !!night; const wet = w.sky === 'none';
    this.inHut = !!hut && HUT.includes(name); this.hutG.visible = this.inHut; this.icicles.visible = !!w.ice; this.icicles.children.forEach(m => { if (m.userData.hut) m.visible = this.inHut; });
    this.snowU.value = w.cover || 0; this.sandU.value = w.sand ? 1 : 0; this.frostU.value = w.frost || 0;
    this.hemi.color.set(night ? 0x8fa8e6 : wet ? 0xdfe6ee : 0xffffff); this.hemi.groundColor.set(night ? 0x2c3350 : 0x8a8068); this.hemi.intensity = night ? 1.35 : wet ? 1.45 : 1.6;
    this.sun.color.set(night ? 0xa9c0ff : w.sand ? 0xffd79a : 0xfff4dc); this.sun.intensity = night ? 1.25 : wet ? 1.2 : w.sky === 'part' ? 1.9 : 2.3;
    this.sunG.visible = !wet && !night; this.moonG.visible = !wet && night; this.stars.visible = !wet && night && !w.fog && !w.sand; this.flowers.visible = !w.cover;
    const vis = { none: [], few: [0, 1], many: [0, 1, 3], rain: [2, 3, 4, 5, 0], dark: [2, 3, 4, 5, 0], sand: [0, 1, 3] }[w.clouds]; this.clouds.forEach((c, i) => c.visible = vis.includes(i));
    this.cloudM.color.set({ rain: 0xc3ccd8, dark: 0x6d7686, sand: 0xd9b479 }[w.clouds] || 0xffffff); this.cloudM.emissiveIntensity = night ? .55 : w.clouds === 'dark' ? .1 : .3;
    this.water.material.color.set(w.cover || w.frost ? 0xd8ecfa : w.sand ? 0xc9b389 : 0xffffff); this.dewS.forEach(q => q.visible = !!w.dew); this.ice.visible = !!(w.frost || w.cover >= .7); this.flowers.visible = !w.cover && !w.frost; this.cold = !!(w.frost || w.cover); this.under.material.opacity = night ? .8 : 1;
    this.rainN = w.rain || 0; this.snowN = w.snow || 0; this.leafN = w.leaves || 0;
    this.rainI.count = this.rainN; this.splI.count = this.rainN; this.snowI.count = this.snowN; this.leafI.count = this.leafN; this.sandI.count = w.sand ? 300 : 0;
    for (const m of [this.rainI, this.splI, this.snowI, this.leafI, this.sandI]) m.visible = m.count > 0;
    this.fogS.forEach((q, i) => { q.visible = !!w.fog || (!!w.sand && i < 14) || (!!w.dew && i < 6); q.material.color.set(w.sand ? 0xd2a55e : night ? 0x9fb0d0 : 0xf4f7fa); });
    this.bolts.forEach(b => b.visible = false);
  }
  update(sec) { this.tsec = sec;
    const w = this.w, L = LOOPS[this.inHut ? 'hut' : w.sheep], T0 = fract(sec / L) * L, t = fract(sec / (L / 2)), S = (k, o = 0) => Math.sin(TAU * (k * t + o)), put = (I, i, x, y, z, rx, ry, rz, sx, sy = sx, sz = sx) => { const O = this.O; O.position.set(x, y, z); O.rotation.set(rx, ry, rz); O.scale.set(sx, sy, sz); O.updateMatrix(); I.setMatrixAt(i, O.matrix); };
    // sky
    this.rays.rotation.z = t * TAU / 6; this.sunG.position.y = 5 + .06 * S(1); this.moon.rotation.y = .28 * S(1); this.moonG.position.y = 5 + .06 * S(1);
    this.stars.children.forEach(m => { const q = m.userData; m.scale.setScalar(q.s * (.8 + .35 * S(3, q.o))); m.rotation.z = .25 * S(1, q.o); });
    this.clouds.forEach(c => { const q = c.userData; c.position.set(q.x + .28 * (1 + w.wind * .5) * q.d * S(1, q.o), q.y + .06 * S(2, q.o), c.position.z); });
    // tree
    const lean = w.wind * .055, sway = w.wind * .05; this.treeG.rotation.z = -(lean + sway * (S(3) + .4 * S(7, .2)) * .6);
    this.crown.forEach(m => { const q = m.userData, k = w.wind * .07; m.position.set(q.p.x + k * S(4, q.o), q.p.y + k * .5 * S(5, q.o), q.p.z + k * .4 * S(3, q.o)); m.rotation.z = .5 * k * S(4, q.o); });
    this.animSheep(T0);
    // precipitation
    const slant = w.wind * .28;
    for (let i = 0; i < this.rainN; i++) { const q = this.rainS[i], f = fract(q.o + t * (9 + (q.k * 3 | 0))), g0 = this.inHut && inHut(q.x, q.z) ? ground(HUTP.x, HUTP.z) + HUTP.h + .75 - .8 * Math.abs(q.x - HUTP.x) : Math.max(ground(q.x, q.z), pondD(q.x, q.z) < 1 ? POND.y : -9), y = 4.7 + (g0 - 4.7) * f; put(this.rainI, i, q.x - (y - g0) * slant * .5, y + .2, q.z, 0, 0, slant * .5, 1, .8 + q.s * .3, 1); const a = f < .18 ? f / .18 : 1; put(this.splI, i, q.x, g0 + .025, q.z, 0, 0, 0, a < 1 ? .03 + .09 * a : .0001); }
    for (let i = 0; i < this.snowN; i++) { const q = this.snowS[i], f = fract(q.o + t * (this.snowN > 150 ? 3 : 2)), g0 = ground(q.x, q.z), y = 5 + (g0 - 5) * f; put(this.snowI, i, clamp(q.x + .25 * S(3, q.k) - (y - g0) * w.wind * .15, -W - .6, W), y, q.z + .2 * S(2, q.a), 0, 0, 0, q.s * (f > .96 ? (1 - f) / .04 : 1)); }
    for (let i = 0; i < this.leafN; i++) { const q = this.leafS[i], f = fract(q.o + t * (1 + (i % 2))), y0 = 2.2 + q.k * 2.2, x = 2.7 + q.x * .2 + f * 2.7 * w.wind * .8 + .2 * S(4, q.o); put(this.leafI, i, x, y0 - f * f * 3.2 + .25 * Math.sin(f * 14 + q.a), -1 + q.z * .5 + f * 1.4, f * 13 + q.a, f * 9, f * 7, q.s * smooth(0, .08, f) * (1 - smooth(.85, 1, f))); }
    if (w.sand) for (let i = 0; i < 300; i++) { const q = this.sandS[i], f = fract(q.o + t * (3 + (i % 3))); put(this.sandI, i, -W + f * 2 * W, .1 + q.k * 2.6 + .25 * S(2 + i % 3, q.o), q.z, 0, 0, 0, q.s * 2.2 * Math.sin(f * Math.PI), q.s * .8 * Math.sin(f * Math.PI), q.s); }
    for (const m of [this.rainI, this.splI, this.snowI, this.leafI, this.sandI]) m.instanceMatrix.needsUpdate = true;
    this.fogS.forEach(q => { if (!q.visible) return; const u = q.userData; q.position.set(u.x + (w.sand ? 1.2 : .7) * S(1, u.o), u.y + .12 * S(1, u.o + .3), u.z); q.scale.set(u.s * 1.35, u.s * .72, 1); q.material.opacity = (w.sand ? .3 : .42) * (.75 + .25 * S(1, u.o * 2)); });
    this.rings.forEach(q => { q.visible = this.rainN > 0 && !w.cover && !w.frost; const f = fract(q.userData.o + t * 6); q.scale.setScalar(.04 + f * .3); q.material.opacity = (1 - f) * .8; });
    if (w.dew) this.dewS.forEach(q => { const u = q.userData, k = Math.max(0, S(u.k, u.o)); q.scale.setScalar(u.s * (.25 + 1.1 * k * k)); q.material.opacity = .25 + .75 * k; });
    // breath puffs when it is cold
    this.breath.forEach((q, i) => { const f = fract(t * 2 + i * .5); q.visible = this.cold && f < .7; if (!q.visible) return; this.head.updateWorldMatrix(true, false); const p = new T.Vector3(.62, -.06, 0).applyMatrix4(this.head.matrixWorld); this.pivot.worldToLocal(p); const dir = new T.Vector3(Math.cos(this.sh.rotation.y), 0, -Math.sin(this.sh.rotation.y)); q.position.copy(p).addScaledVector(dir, f * .45).add(new T.Vector3(0, f * .3, 0)); q.scale.setScalar(.12 + f * .4); q.material.opacity = .55 * (1 - f / .7); });
    let fl = 0; if (w.bolt) this.bolts.forEach(b => { const d = t - b.userData.o, on = d >= 0 && d < .045 || d > .065 && d < .1; b.visible = on; if (on) fl = 1; }); this.flash.intensity = fl * 2.6;
  }
  // Sequence and timing follow the original: the sheep always hops, legs stay stiff
  animSheep(T) {
    const C = CHOREO[this.inHut ? 'hut' : this.w.sheep], s = this.sh, b = this.body; let x = C.at[0], z = C.at[1], ry = C.face, hop = 0, neck = 0, yaw = 0, h = C.face, splay = 0;
    for (const g of C.go) {
      const u = clamp((T - g.a) / (g.b - g.a)); if (T < g.a) break;
      const e = u * u * (3 - 2 * u), p = g.curve.getPoint(e), q = g.curve.getTangent(clamp(e, .001, .999)), dir = Math.atan2(-q.y, q.x), end = g.face ?? dir;
      x = p.x; z = p.y; ry = turn(h, dir, smooth(0, .35, T - g.a)); if (g.face !== undefined) ry = turn(ry, g.face, smooth(g.b - .35, g.b + .1, T)); if (u < 1) hop = Math.abs(Math.sin(Math.PI * u * g.hops)) * (g.small ? .06 : .15);
      if (g.slide) { ry = h + g.slide * e; if (u < 1) splay = Math.sin(Math.PI * Math.min(1, u * 1.6)); } h = u >= 1 ? (g.slide ? h + g.slide : end) : h;
    }
    for (const [a, c, kind] of C.head) { const m = smooth(a, a + .22, T) * (1 - smooth(c - .22, c, T)); if (m <= 0) continue;
      if (kind === 'graze') neck -= m * (1.0 + .06 * Math.sin((T - a) * 19)); if (kind === 'drink') neck -= m * (1.08 + .025 * Math.sin((T - a) * 9));
      if (kind === 'look') yaw -= m * 1.0; if (kind === 'back') yaw += m * .7; if (kind === 'shake') yaw += m * .75 * Math.sin((T - a) * 17); }
    let back = 0, front = 0, jump = 0, lid = 0; if (C.rest) { back = front = 1; neck += .12; }
    if (C.lie) { const [l0, l1] = C.lie; back = smooth(l0, l0 + .35, T) * (1 - smooth(l1, l1 + .1, T)); front = smooth(l0 + .5, l0 + .8, T) * (1 - smooth(l1, l1 + .1, T)); const j = (T - l1) / .62; if (j > 0 && j < 1) jump = 4 * j * (1 - j);
      const doze = smooth(l0 + 1, l0 + 2.6, T) * (1 - smooth(l1 - .05, l1 + .05, T)); neck -= .5 * doze + .03 * doze * Math.sin(T * 2.2); lid = doze; }
    const bl = (c, w) => Math.abs(T - c) < w ? 1 : 0; if (lid < .5) lid = bl(1.1, .07) || bl(5.2, .07) || bl(9.4, .07) || bl(13.2, .07);
    s.scale.setScalar(1.14); s.position.set(x, ground(x, z), z); s.rotation.y = ry;
    b.position.y = .9 - .2 * back - .2 * front + hop + jump * .55 - .16 * splay; b.rotation.x = splay * .28 * Math.sin(T * 9); b.rotation.z = .3 * (back - front) + (hop ? .05 : 0) + jump * .12;
    const br = 1 + .018 * Math.sin(T * TAU * .3 * (lid && back ? 1 : 0)); this.B.scale.set(.96, .6 * br, .6 * br);
    this.neck.rotation.z = neck; this.neck.rotation.y = yaw * .45; this.head.rotation.y = yaw * .55; this.head.rotation.z = .1 * Math.max(0, -neck);
    if (this.pol) { const c = (this.tsec || 0) % 7, wind = smooth(5.1, 5.9, c) * (1 - smooth(5.9, 5.95, c)), jerk = smooth(5.9, 5.98, c) * (1 - smooth(6.05, 6.6, c));
      this.head.rotation.z += .3 * wind - .5 * jerk; this.neck.rotation.z += .12 * wind - .2 * jerk; const v = this.v3; this.nose.getWorldPosition(v); this.pivot.worldToLocal(v);
      this.ach.visible = c > 5.92 && c < 6.9; if (this.ach.visible) { const k = smooth(5.92, 6.2, c); this.ach.position.set(v.x + .2, v.y + .55 + .3 * k, v.z + .45); this.ach.scale.set(1.6 * k + .1, .45 * k + .03, 1); this.ach.material.opacity = 1 - smooth(6.5, 6.9, c); } }
    this.tail.rotation.y = .5 * Math.sin(T * 9) * (hop ? 1 : .35);
    this.legs.forEach((g, i) => { const f = i < 2, k = f ? front : back; g.rotation.z = (f ? 1.4 : 1.45) * k + jump * (f ? .75 : -.75) + hop * (f ? .9 : -.9); g.position.y = -.34 - .06 * k; g.rotation.x = splay * (i % 2 ? -1 : 1); });
    this.lids.forEach(l => { l.visible = lid > .5; });
    this.zs.forEach((q, i) => { const f = C.lie ? (T - C.lie[0] - 2.4 - i * .93) / 2.1 : -1; q.visible = f > 0 && f < 1; if (!q.visible) return; q.position.set(x + 1.15 + f * .55 + .1 * Math.sin(f * 7 + i), .95 + f * 1.75, z + .2); q.scale.setScalar(.12 + .46 * Math.min(1, f * 1.5)); q.material.opacity = smooth(0, .12, f) * (1 - smooth(.78, 1, f)); });
  }
  render(sec) { if (this.fl) { const f = (performance.now() - this.fl.t0) / 960, e = clamp(f); if (e > .5 && this.fl.cb) { this.fl.cb(); this.fl.cb = null; } this.pivot.rotation.x = this.fl.d * TAU * (e * e * (3 - 2 * e)); this.under.visible = true; if (f >= 1) { this.pivot.rotation.x = 0; this.fl = null; } }
    this.update(sec); this.r.render(this.scene, this.cam); }
  // the island somersaults when the place changes, like in the original
  flip(dir, cb) { if (this.fl && this.fl.cb) this.fl.cb(); this.fl = { d: dir, cb, t0: performance.now() }; }
}

// Single weather icons for the forecast tiles, built from the same 3D parts
export function icon(s, name, night = false) {
  const w = WEATHER[name]; s.set(name, false); s.update(1.2);
  const show = new Set([s.sunG, ...s.clouds]); s.pivot.children.forEach(o => { if (!show.has(o)) o.visible = false; }); s.under.visible = false;
  s.world.rotation.set(0, 0, 0); s.cam.fov = 24; s.cam.position.set(0, 0, 9); s.cam.lookAt(0, 0, 0); s.cam.updateProjectionMatrix();
  const wet = w.sky === 'none' || w.snow; const sunOnly = name === 'sunny' || name === 'frost' || name === 'dew';
  s.sunG.visible = !wet && name !== 'cloudy' && name !== 'fog' || name === 'snow' || name === 'cloudy'; const lowSun = name === 'frost' || name === 'dew'; s.sunG.position.set(sunOnly ? (lowSun ? -.3 : 0) : -.45, sunOnly ? (lowSun ? .35 : 0) : .5, -.6); s.sunG.scale.setScalar(sunOnly ? (lowSun ? .9 : 1.05) : .85);
  // night variant: the moon takes the place of the sun; scenes without a sun have none
  if (night) { if (!s.sunG.visible) return null; s.moonG.visible = true; s.moonG.position.copy(s.sunG.position); s.moonG.scale.copy(s.sunG.scale).multiplyScalar(name === "cloudy" || name === "snow" ? 1.15 : 1); s.moon.rotation.set(0, 0, -.35); s.sunG.visible = false; }
  s.clouds.forEach((c, i) => { c.visible = i === 0 && !sunOnly || i === 1 && (name === 'cloudy' || name === 'overcast'); if (i === 0) { const sm = name === 'partly'; c.position.set(sm ? .45 : .15, wet ? .45 : sm ? -.45 : -.25, .3); c.scale.setScalar(sm ? .8 : 1.15); } if (i === 1) { c.position.set(-.5, .55, -.8); c.scale.setScalar(.85); } });
  s.cloudM.color.set(w.clouds === 'dark' ? 0x7f8898 : w.sand ? 0xd9b479 : wet ? 0xcfd9e6 : 0xf4f8fc);
  const g = new T.Group(); s.scene.add(g); const add = (geo, col, x, y, k = 1, rz = 0) => { const m = new T.Mesh(geo, new T.MeshLambertMaterial({ color: col, emissive: col, emissiveIntensity: .35 })); m.position.set(x, y, .5); m.scale.setScalar(k); m.rotation.z = rz; g.add(m); };
  const drop = new T.CapsuleGeometry(.055, .3, 4, 8), flake = new T.IcosahedronGeometry(.12, 1), bar = new T.CapsuleGeometry(.06, 1.5, 4, 8), R = 0x2f8fe0, S = 0x9fc6ea;
  const xs = [-.7, -.25, .2, .65]; if (name === 'rain') xs.slice(0, 3).forEach((x, i) => add(drop, R, x + .1, -.65 - (i % 2) * .3, 1, -.25));
  if (name === 'heavyrain') xs.forEach((x, i) => { add(drop, R, x, -.55 - (i % 2) * .15, 1, -.25); add(drop, R, x - .12, -1.12 - (i % 2) * .15, 1, -.25); });
  if (name === 'thunder') { const b = s.bolts[0].clone(); b.visible = true; b.material = new T.MeshBasicMaterial({ color: 0xffb800 }); b.position.set(0, -1.45, .6); b.scale.set(.75, .6, .5); g.add(b); add(drop, R, -.65, -.7, 1, -.25); add(drop, R, .75, -.7, 1, -.25); }
  if (name === 'snow') xs.slice(0, 3).forEach((x, i) => add(flake, S, x + .15, -.65 - (i % 2) * .32)); if (name === 'heavysnow') xs.forEach((x, i) => { add(flake, S, x, -.55 - (i % 2) * .15); add(flake, S, x + .18, -1.1 - (i % 2) * .15); });
  if (name === 'sleet') xs.forEach((x, i) => i % 2 ? add(flake, S, x, -.8) : add(drop, R, x, -.7, 1, -.25));
  if (name === 'glaze') { xs.slice(0, 3).forEach((x, i) => add(drop, R, x + .1, -.6 - (i % 2) * .2, 1, -.25)); add(bar, 0xbfe6ff, .05, -1.28, .9, Math.PI / 2); }
  if (name === 'frost') { const f = new T.Group(); for (let i = 0; i < 3; i++) { const m = new T.Mesh(new T.CapsuleGeometry(.05, .62, 4, 8), new T.MeshLambertMaterial({ color: 0x7fc4f0, emissive: 0x7fc4f0, emissiveIntensity: .4 })); m.rotation.z = i * Math.PI / 3; f.add(m); } f.position.set(.55, -.55, .6); g.add(f); }
  if (name === 'dew') { const d = new T.Mesh(new T.SphereGeometry(.26, 24, 16), new T.MeshPhongMaterial({ color: 0x4fb0f0, emissive: 0x2a7fd0, emissiveIntensity: .35, shininess: 120, specular: 0xffffff })); d.scale.set(1, 1.15, 1); d.position.set(.5, -.6, .6); g.add(d); const tip = new T.Mesh(new T.ConeGeometry(.2, .3, 24), d.material); tip.position.set(.5, -.28, .6); g.add(tip); }
  if (name === 'fog') { [[0, -.85], [.2, -1.12]].forEach(([x, y]) => add(bar, 0x9fb0bf, x, y, 1, Math.PI / 2)); } if (name === 'sand') [[0, -.85], [.2, -1.12]].forEach(([x, y]) => add(bar, 0xc08f45, x, y, 1, Math.PI / 2));
  if (name === 'windy' || name === 'storm') (name === 'storm' ? [[-.1, -.78], [.25, -1.05], [-.05, -1.32]] : [[0, -.85], [.25, -1.12]]).forEach(([x, y]) => add(bar, 0x7f9db8, x, y, .8, Math.PI / 2));
  s.r.render(s.scene, s.cam); const url = s.r.domElement.toDataURL('image/png'); s.scene.remove(g); return url;
}
