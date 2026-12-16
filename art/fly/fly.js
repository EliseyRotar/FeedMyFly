// Generates art/fly/fly.svg: a friendly Drosophila melanogaster in a 1024x1024 "fly space",
// front view slightly from above, every animatable part in its own <g id="p_<name>">.
// The fly's own right side ("r") is on the viewer's LEFT.
'use strict';
const L = require('../lib');
const { shadedTube, bristle, tubePath, pt, r2, rng, blurKey, LIGHT } = L;

const MX = (p) => [1024 - p[0], p[1]];

// ---------- palette ----------
const C = {
  cut: { base: '#C17A3C', light: '#EDB878', dark: '#6F3F1C', spec: '#FFE9C4', edge: '#5A3014' },
  leg: { base: '#B8763D', light: '#E6B170', dark: '#5F3518', spec: '#FFEACC', edge: '#4A2810' },
  tars: { base: '#8E5528', light: '#C98C4E', dark: '#4A2810', spec: '#F5D5A8', edge: '#3A1E0A' },
  bristle: '#2B170B',
};

// ---------- geometry (right side; left is mirrored) ----------
const G = {
  shadow: { cx: 512, cy: 838, rx: 360, ry: 74 },
  thorax: { cx: 512, cy: 425, rx: 184, ry: 160 },
  abdomen: { cx: 512, cy: 282, rx: 136, ry: 162 },
  head: { cx: 512, cy: 598, rx: 200, ry: 150 },
  neck: [512, 520],
  eye: { cx: 386, cy: 596, rx: 99, ry: 122, rot: -11 },
  wingHinge: [410, 338], wingAngle: -133, wingLen: 1.0,
  antennaBase: [498, 596],
  proboscisBase: [512, 706], proboscisTip: [512, 800],
  legs: {
    1: { coxa: [474, 726], knee: [396, 764], ankle: [366, 846], toe: [330, 894], w: [36, 31, 28, 20] },
    2: { coxa: [416, 552], knee: [228, 572], ankle: [176, 778], toe: [128, 836], w: [36, 31, 28, 19] },
    3: { coxa: [432, 452], knee: [262, 392], ankle: [134, 640], toe: [84, 694], w: [36, 31, 28, 19] },
  },
};

function sideP(p, side) { return side === 'r' ? p : MX(p); }

// ---------- parts ----------
function shadow() {
  // neutral warm-grey, very soft: no hue, no rim (tinted only by the room behind it)
  const s = G.shadow;
  return `<ellipse cx="${s.cx}" cy="${s.cy}" rx="${s.rx * 0.9}" ry="${s.ry * 0.8}" fill="#2E2B28" opacity="0.22" filter="url(#b${blurKey(30)})"/>
<ellipse cx="${s.cx}" cy="${s.cy - 6}" rx="${s.rx * 0.5}" ry="${s.ry * 0.42}" fill="#2E2B28" opacity="0.20" filter="url(#b${blurKey(18)})"/>`;
}

function wing(side) {
  const h = G.wingHinge;
  // local coords: hinge at 0,0, wing along +x, costa (leading edge) at -y
  const outline = 'M0,-5 C40,-24 118,-52 210,-60 C292,-66 342,-44 346,-8 C350,30 312,58 242,62 C170,66 92,46 42,24 C22,15 8,9 0,5 Z';
  const veins = [
    ['M2,-6 C40,-25 120,-53 210,-61 C280,-66 326,-52 340,-30', 3.2],
    ['M8,-7 C46,-22 78,-33 112,-42', 2.0],
    ['M26,-9 C110,-30 200,-44 300,-58', 2.0],
    ['M26,-3 C130,-12 250,-17 345,-10', 2.0],
    ['M26,3 C128,11 238,25 320,44', 1.9],
    ['M24,9 C98,26 168,44 228,62', 1.8],
    ['M140,-10 L143,11', 1.6],
    ['M206,21 L199,49', 1.6],
  ];
  const id = L.uid('wg');
  const tr = `translate(${h[0]},${h[1]}) rotate(${G.wingAngle}) scale(1.02,0.84)`;
  const g = `<g transform="${tr}">
  <defs>
    <linearGradient id="${id}m" x1="0" y1="0" x2="1" y2="0.25">
      <stop offset="0" stop-color="#e9cfa8" stop-opacity="0.6"/>
      <stop offset="0.18" stop-color="#eef6ff" stop-opacity="0.16"/>
      <stop offset="0.45" stop-color="#d9eeff" stop-opacity="0.12"/>
      <stop offset="0.65" stop-color="#f8e0f4" stop-opacity="0.14"/>
      <stop offset="0.85" stop-color="#e4f8e6" stop-opacity="0.14"/>
      <stop offset="1" stop-color="#fff3d6" stop-opacity="0.2"/>
    </linearGradient>
    <clipPath id="${id}c"><path d="${outline}"/></clipPath>
    <linearGradient id="${id}r" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#ffd27a"/><stop offset="0.3" stop-color="#ff8fd8"/><stop offset="0.55" stop-color="#8fd8ff"/><stop offset="0.8" stop-color="#a6ffb8"/><stop offset="1" stop-color="#ffd27a"/>
    </linearGradient>
  </defs>
  <path d="${outline}" fill="url(#${id}m)"/>
  <g clip-path="url(#${id}c)">
    <path d="M30,-40 C120,-50 220,-56 330,-40 L330,-18 C220,-30 120,-26 30,-18 Z" fill="#ffffff" opacity="0.30" filter="url(#b${blurKey(7)})"/>
    <path d="M60,30 C150,46 230,52 300,40" stroke="#ff9fe0" stroke-width="16" fill="none" opacity="0.22" filter="url(#b${blurKey(6)})"/>
    <path d="M90,6 C170,16 250,20 330,14" stroke="#8fe0ff" stroke-width="14" fill="none" opacity="0.22" filter="url(#b${blurKey(6)})"/>
    ${veins.map(([d, w]) => `<path d="${d}" stroke="#7a5334" stroke-width="${w}" fill="none" stroke-linecap="round" opacity="0.72"/>`).join('')}
    ${veins.map(([d, w]) => `<path d="${d}" stroke="#fff7e8" stroke-width="${w * 0.4}" fill="none" stroke-linecap="round" opacity="0.35" transform="translate(-0.8,-0.8)"/>`).join('')}
    <path d="${outline}" fill="none" stroke="url(#${id}r)" stroke-width="16" opacity="0.45" filter="url(#b${blurKey(4)})"/>
    <ellipse cx="14" cy="0" rx="34" ry="14" fill="#a8723f" opacity="0.55" filter="url(#b${blurKey(4)})"/>
  </g>
  <path d="${outline}" fill="none" stroke="#6a4a30" stroke-width="1.6" opacity="0.45"/>
  <path d="${outline}" fill="none" stroke="#ffffff" stroke-width="0.8" opacity="0.5" transform="translate(-0.6,-0.8)"/>
</g>`;
  return side === 'r' ? g : `<g transform="translate(1024,0) scale(-1,1)">${g}</g>`;
}

function abdomen() {
  const a = G.abdomen;
  const id = L.uid('ab');
  const bands = [];
  for (let i = 0; i < 6; i++) {
    const y = a.cy + 150 - i * 50; // segment boundaries, posterior is up/away
    const bow = 58 - i * 4;
    const arc = (dy) => `M${a.cx - a.rx * 1.1},${y + dy + bow} Q${a.cx},${y + dy - bow} ${a.cx + a.rx * 1.1},${y + dy + bow}`;
    // dark pigment band just behind each boundary, thinning toward the midline
    bands.push(`<path d="${arc(16)}" stroke="#2f170a" stroke-width="${20 + i * 2}" fill="none" opacity="${0.5 + i * 0.07}" filter="url(#b${blurKey(4.5)})"/>`);
    bands.push(`<ellipse cx="${a.cx}" cy="${y + 4}" rx="16" ry="12" fill="#C98A4B" opacity="0.45" filter="url(#b${blurKey(5)})"/>`);
    // light rim where the next tergite overlaps
    bands.push(`<path d="${arc(-1)}" stroke="#F2C489" stroke-width="3" fill="none" opacity="0.55" filter="url(#b${blurKey(1.2)})"/>`);
  }
  return `<defs>
  <radialGradient id="${id}g" cx="0.38" cy="0.32" r="0.75">
    <stop offset="0" stop-color="#EDBB7A"/><stop offset="0.55" stop-color="#C07D41"/><stop offset="1" stop-color="#6a3a18"/>
  </radialGradient>
  <clipPath id="${id}c"><ellipse cx="${a.cx}" cy="${a.cy}" rx="${a.rx}" ry="${a.ry}"/></clipPath>
</defs>
<ellipse cx="${a.cx}" cy="${a.cy}" rx="${a.rx}" ry="${a.ry}" fill="url(#${id}g)"/>
<g clip-path="url(#${id}c)">
  ${bands.join('\n')}
  <ellipse cx="${a.cx - 50}" cy="${a.cy - 70}" rx="50" ry="70" fill="#ffdca8" opacity="0.30" filter="url(#b${blurKey(16)})"/>
  <ellipse cx="${a.cx + 80}" cy="${a.cy + 40}" rx="90" ry="140" fill="#2a1408" opacity="0.35" filter="url(#b${blurKey(22)})"/>
  <ellipse cx="${a.cx}" cy="${a.cy}" rx="${a.rx}" ry="${a.ry}" fill="none" stroke="#2a1408" stroke-width="22" opacity="0.4" filter="url(#b${blurKey(10)})"/>
  ${fineHairs(rng(7), a.cx, a.cy, a.rx * 0.9, a.ry * 0.9, 90, -90, 7, 0.5)}
</g>`;
}

// many tiny microchaetae inside an ellipse, pointing roughly in angleDeg
function fineHairs(R, cx, cy, rx, ry, count, angleDeg, len, opacity, exclude) {
  const out = [];
  let tries = 0;
  while (out.length < count && tries < count * 20) {
    tries++;
    const u = R() * 2 - 1, v = R() * 2 - 1;
    if (u * u + v * v > 1) continue;
    const p = [cx + u * rx, cy + v * ry];
    if (exclude && exclude(p)) continue;
    const ang = angleDeg + (R() - 0.5) * 30 + u * 25;
    out.push(bristle(p, len * (0.75 + R() * 0.5), ang, 0.12, 1.3, C.bristle, opacity * (0.6 + R() * 0.4)));
  }
  return out.join('');
}

function thorax() {
  const t = G.thorax;
  const id = L.uid('th');
  // shield-like scutum: slightly wider shoulders
  const d = `M${t.cx},${t.cy - t.ry} C${t.cx + 120},${t.cy - t.ry} ${t.cx + t.rx + 4},${t.cy - 92} ${t.cx + t.rx},${t.cy + 8} C${t.cx + t.rx - 4},${t.cy + 104} ${t.cx + 104},${t.cy + t.ry} ${t.cx},${t.cy + t.ry} C${t.cx - 104},${t.cy + t.ry} ${t.cx - t.rx + 4},${t.cy + 104} ${t.cx - t.rx},${t.cy + 8} C${t.cx - t.rx - 4},${t.cy - 92} ${t.cx - 120},${t.cy - t.ry} ${t.cx},${t.cy - t.ry} Z`;
  const sc = { cx: t.cx, cy: t.cy - t.ry + 6, rx: 78, ry: 46 };
  const big = [];
  // dorsocentral bristles: two pairs per side, pointing back (up)
  for (const s of [-1, 1]) {
    big.push(bristle([t.cx + s * 58, t.cy + 30], 78, -90 - s * 6, s * -0.10, 4.2));
    big.push(bristle([t.cx + s * 62, t.cy - 50], 84, -90 - s * 8, s * -0.10, 4.4));
    big.push(bristle([t.cx + s * 140, t.cy - 10], 64, -90 - s * 38, s * -0.12, 3.8)); // supra-alar
    big.push(bristle([t.cx + s * 150, t.cy + 70], 52, -90 - s * 55, s * -0.1, 3.4)); // notopleural
    big.push(bristle([t.cx + s * 34, sc.cy - 10], 96, -90 + s * 14, s * 0.12, 4.0)); // scutellar
    big.push(bristle([t.cx + s * 64, sc.cy + 4], 70, -90 - s * 30, s * -0.08, 3.6));
  }
  const excl = (p) => false;
  return `<defs>
  <radialGradient id="${id}g" gradientUnits="userSpaceOnUse" cx="${t.cx - 70}" cy="${t.cy - 70}" r="${t.rx * 1.25}">
    <stop offset="0" stop-color="#F0BD7C"/><stop offset="0.45" stop-color="#C98543"/><stop offset="0.85" stop-color="#8A5227"/><stop offset="1" stop-color="#633515"/>
  </radialGradient>
  <radialGradient id="${id}s" gradientUnits="userSpaceOnUse" cx="${sc.cx - 20}" cy="${sc.cy - 20}" r="${sc.rx}">
    <stop offset="0" stop-color="#E5AE6E"/><stop offset="1" stop-color="#8a5227"/>
  </radialGradient>
  <clipPath id="${id}c"><path d="${d}"/></clipPath>
</defs>
<ellipse cx="${sc.cx}" cy="${sc.cy}" rx="${sc.rx}" ry="${sc.ry}" fill="url(#${id}s)"/>
<ellipse cx="${sc.cx}" cy="${sc.cy + 30}" rx="${sc.rx}" ry="20" fill="#3b1f0e" opacity="0.4" filter="url(#b${blurKey(8)})"/>
<path d="${d}" fill="url(#${id}g)"/>
<g clip-path="url(#${id}c)">
  <!-- faint longitudinal stripes converging to the front -->
  ${[-1, 1].map((s) => `<path d="M${t.cx + s * 30},${t.cy - t.ry} C${t.cx + s * 40},${t.cy - 40} ${t.cx + s * 34},${t.cy + 60} ${t.cx + s * 22},${t.cy + t.ry}" stroke="#6b3a18" stroke-width="26" fill="none" opacity="0.26" filter="url(#b${blurKey(9)})"/>
  <path d="M${t.cx + s * 105},${t.cy - t.ry + 20} C${t.cx + s * 118},${t.cy - 40} ${t.cx + s * 108},${t.cy + 50} ${t.cx + s * 80},${t.cy + t.ry - 10}" stroke="#6b3a18" stroke-width="30" fill="none" opacity="0.22" filter="url(#b${blurKey(10)})"/>`).join('')}
  <rect x="${t.cx - 240}" y="${t.cy - 240}" width="480" height="480" fill="#3a1e0c" opacity="0.10" filter="url(#grain)"/>
  <ellipse cx="${t.cx + 90}" cy="${t.cy + 80}" rx="150" ry="120" fill="#2e160a" opacity="0.30" filter="url(#b${blurKey(28)})"/>
  <ellipse cx="${t.cx - 62}" cy="${t.cy - 78}" rx="70" ry="48" fill="#fff1d6" opacity="0.38" filter="url(#b${blurKey(16)})"/>
  <ellipse cx="${t.cx - 74}" cy="${t.cy - 92}" rx="22" ry="12" fill="#fffaf0" opacity="0.55" filter="url(#b${blurKey(5)})"/>
  <path d="${d}" fill="none" stroke="#3a1c0a" stroke-width="24" opacity="0.32" filter="url(#b${blurKey(10)})"/>
  <path d="M${t.cx - t.rx + 10},${t.cy + 20} C${t.cx - t.rx + 6},${t.cy - 90} ${t.cx - 110},${t.cy - t.ry + 6} ${t.cx + 10},${t.cy - t.ry + 4}" fill="none" stroke="#FFE2B0" stroke-width="8" opacity="0.45" filter="url(#b${blurKey(4)})"/>
  ${fineHairs(rng(11), t.cx, t.cy - 10, t.rx * 0.86, t.ry * 0.86, 150, -90, 11, 0.75, excl)}
</g>
${big.join('\n')}`;
}

function head() {
  const h = G.head, e = G.eye;
  const id = L.uid('hd');
  const d = `M${h.cx},${h.cy - h.ry} C${h.cx + 120},${h.cy - h.ry} ${h.cx + h.rx},${h.cy - 70} ${h.cx + h.rx},${h.cy + 4} C${h.cx + h.rx},${h.cy + 84} ${h.cx + 110},${h.cy + h.ry} ${h.cx},${h.cy + h.ry} C${h.cx - 110},${h.cy + h.ry} ${h.cx - h.rx},${h.cy + 84} ${h.cx - h.rx},${h.cy + 4} C${h.cx - h.rx},${h.cy - 70} ${h.cx - 120},${h.cy - h.ry} ${h.cx},${h.cy - h.ry} Z`;
  const eyes = ['r', 'l'].map((s) => {
    const c = sideP([e.cx, e.cy], s); const rot = s === 'r' ? e.rot : -e.rot;
    return `<ellipse cx="${c[0] + 6}" cy="${c[1] + 8}" rx="${e.rx + 10}" ry="${e.ry + 10}" transform="rotate(${rot} ${c[0]} ${c[1]})" fill="#3a1a08" opacity="0.55" filter="url(#b${blurKey(9)})"/>`;
  }).join('');
  const oc = [512, h.cy - h.ry + 36];
  const bristles = [];
  for (const s of [-1, 1]) {
    bristles.push(bristle([512 + s * 20, oc[1] + 10], 62, -90 + s * 32, s * 0.12, 3.6)); // ocellar
    bristles.push(bristle([512 + s * 78, oc[1] + 4], 70, -90 + s * 12, s * -0.15, 3.8)); // inner vertical
    bristles.push(bristle([512 + s * 112, oc[1] + 18], 66, -90 + s * 44, s * 0.1, 3.6)); // outer vertical
    bristles.push(bristle([512 + s * 62, oc[1] + 44], 46, -90 + s * 52, s * 0.1, 3.0)); // orbital
    bristles.push(bristle([512 + s * 58, h.cy + 108], 40, 90 - s * 48, s * 0.18, 3.0)); // vibrissa
    bristles.push(bristle([512 + s * 70, h.cy + 100], 30, 90 - s * 62, s * 0.18, 2.4));
  }
  return `<defs>
  <radialGradient id="${id}g" gradientUnits="userSpaceOnUse" cx="${h.cx - 50}" cy="${h.cy - 60}" r="${h.rx * 1.1}">
    <stop offset="0" stop-color="#F2C489"/><stop offset="0.5" stop-color="#D19352"/><stop offset="1" stop-color="#7a4620"/>
  </radialGradient>
  <radialGradient id="${id}f" gradientUnits="userSpaceOnUse" cx="${h.cx - 14}" cy="${h.cy - 40}" r="110">
    <stop offset="0" stop-color="#F7CF94"/><stop offset="1" stop-color="#E0A262" stop-opacity="0"/>
  </radialGradient>
  <clipPath id="${id}c"><path d="${d}"/></clipPath>
</defs>
<path d="${d}" fill="url(#${id}g)"/>
<g clip-path="url(#${id}c)">
  <ellipse cx="${h.cx}" cy="${h.cy - 20}" rx="70" ry="120" fill="url(#${id}f)"/>
  <!-- frontal vitta: a softer orange band on the frons -->
  <path d="M${h.cx - 40},${h.cy - h.ry + 40} C${h.cx - 30},${h.cy - 60} ${h.cx - 24},${h.cy - 30} ${h.cx - 22},${h.cy - 14} L${h.cx + 22},${h.cy - 14} C${h.cx + 24},${h.cy - 30} ${h.cx + 30},${h.cy - 60} ${h.cx + 40},${h.cy - h.ry + 40} Z" fill="#d57f3a" opacity="0.35" filter="url(#b${blurKey(6)})"/>
  <!-- face below antennae with central ridge -->
  <ellipse cx="${h.cx}" cy="${h.cy + 70}" rx="58" ry="56" fill="#F3D19F" opacity="0.55" filter="url(#b${blurKey(10)})"/>
  <path d="M${h.cx},${h.cy + 30} L${h.cx},${h.cy + 110}" stroke="#fff0d4" stroke-width="7" opacity="0.6" stroke-linecap="round" filter="url(#b${blurKey(2.5)})"/>
  <path d="M${h.cx + 6},${h.cy + 34} L${h.cx + 6},${h.cy + 110}" stroke="#8a5227" stroke-width="5" opacity="0.35" stroke-linecap="round" filter="url(#b${blurKey(2.5)})"/>
  <!-- mouth opening shadow -->
  <ellipse cx="${h.cx}" cy="${h.cy + h.ry - 18}" rx="48" ry="18" fill="#3a1a08" opacity="0.55" filter="url(#b${blurKey(6)})"/>
  ${eyes}
  <rect x="${h.cx - 220}" y="${h.cy - 160}" width="440" height="320" fill="#3a1e0c" opacity="0.08" filter="url(#grain)"/>
  <path d="${d}" fill="none" stroke="#3a1c0a" stroke-width="18" opacity="0.30" filter="url(#b${blurKey(8)})"/>
  <ellipse cx="${h.cx + 60}" cy="${h.cy + 90}" rx="120" ry="60" fill="#2e160a" opacity="0.18" filter="url(#b${blurKey(20)})"/>
</g>
<!-- ocellar triangle with three glossy ocelli -->
<path d="M${oc[0]},${oc[1] - 22} L${oc[0] + 26},${oc[1] + 18} L${oc[0] - 26},${oc[1] + 18} Z" fill="#4a2410" opacity="0.75" stroke="#4a2410" stroke-width="10" stroke-linejoin="round" filter="url(#b${blurKey(1.5)})"/>
${[[0, -10], [-12, 10], [12, 10]].map(([dx, dy]) => `<circle cx="${oc[0] + dx}" cy="${oc[1] + dy}" r="6.5" fill="#B5472A"/><circle cx="${oc[0] + dx}" cy="${oc[1] + dy}" r="6.5" fill="none" stroke="#2a1208" stroke-width="1.2" opacity="0.6"/><circle cx="${oc[0] + dx - 2}" cy="${oc[1] + dy - 2.4}" r="2.2" fill="#fff4e0" opacity="0.9"/>`).join('')}
${fineHairs(rng(23), h.cx, h.cy - 70, 80, 40, 26, -90, 9, 0.6)}
${bristles.join('\n')}`;
}

// --- compound eye: spherical hex facets ---
function eye(side) {
  const e = G.eye;
  const c = sideP([e.cx, e.cy], side);
  const rot = side === 'r' ? e.rot : -e.rot;
  const id = L.uid('ey');
  const spacing = 0.072;
  const hexR = spacing / Math.sqrt(3) * 1.0;
  const facets = [], lenses = [];
  const proj = (q) => {
    const r = Math.hypot(q[0], q[1]);
    if (r < 1e-6) return [0, 0];
    const k = Math.sin(Math.min(r, 1) * Math.PI / 2) / r;
    return [q[0] * k, q[1] * k];
  };
  const toWorld = (p) => [p[0] * e.rx, p[1] * e.ry];
  for (let row = -16; row <= 16; row++) {
    for (let col = -16; col <= 16; col++) {
      const qx = (col + (row & 1 ? 0.5 : 0)) * spacing;
      const qy = row * spacing * Math.sqrt(3) / 2;
      if (Math.hypot(qx, qy) > 0.985) continue;
      const vs = [];
      for (let k = 0; k < 6; k++) {
        const a = Math.PI / 6 + k * Math.PI / 3;
        vs.push(toWorld(proj([qx + Math.cos(a) * hexR, qy + Math.sin(a) * hexR])));
      }
      facets.push('M' + vs.map(pt).join('L') + 'Z');
      const cc = toWorld(proj([qx, qy]));
      const cl = toWorld(proj([qx - hexR * 0.25, qy - hexR * 0.3]));
      const rr = Math.max(0.5, (1 - Math.hypot(qx, qy) ** 2) * 2.2);
      lenses.push(`M${r2(cl[0] - rr)},${r2(cl[1])}a${r2(rr)},${r2(rr)} 0 1,0 ${r2(rr * 2)},0a${r2(rr)},${r2(rr)} 0 1,0 ${r2(-rr * 2)},0`);
      void cc;
    }
  }
  // light direction in eye-local (unrotated) coords
  const a = -rot * Math.PI / 180;
  const lx = LIGHT[0] * Math.cos(a) - LIGHT[1] * Math.sin(a);
  const ly = LIGHT[0] * Math.sin(a) + LIGHT[1] * Math.cos(a);
  const hx = lx * e.rx * 0.42, hy = ly * e.ry * 0.42;
  return `<defs>
  <radialGradient id="${id}g" gradientUnits="userSpaceOnUse" cx="${r2(hx * 0.9)}" cy="${r2(hy * 0.9)}" r="${e.ry * 1.25}">
    <stop offset="0" stop-color="#FF6B4E"/>
    <stop offset="0.32" stop-color="#E0352C"/>
    <stop offset="0.62" stop-color="#B21C1E"/>
    <stop offset="0.86" stop-color="#7A0E14"/>
    <stop offset="1" stop-color="#4E070C"/>
  </radialGradient>
  <radialGradient id="${id}m" gradientUnits="userSpaceOnUse" cx="${r2(hx)}" cy="${r2(hy)}" r="${e.ry * 1.1}">
    <stop offset="0" stop-color="#fff" stop-opacity="1"/><stop offset="0.6" stop-color="#fff" stop-opacity="0.35"/><stop offset="1" stop-color="#fff" stop-opacity="0.08"/>
  </radialGradient>
  <mask id="${id}k" maskUnits="userSpaceOnUse" x="${-e.rx - 10}" y="${-e.ry - 10}" width="${e.rx * 2 + 20}" height="${e.ry * 2 + 20}"><ellipse cx="0" cy="0" rx="${e.rx}" ry="${e.ry}" fill="url(#${id}m)"/></mask>
  <clipPath id="${id}c"><ellipse cx="0" cy="0" rx="${e.rx}" ry="${e.ry}"/></clipPath>
</defs>
<g transform="translate(${c[0]},${c[1]}) rotate(${rot})">
  <ellipse cx="0" cy="0" rx="${e.rx}" ry="${e.ry}" fill="url(#${id}g)"/>
  <g clip-path="url(#${id}c)">
    <path d="${facets.join('')}" fill="none" stroke="#4a050a" stroke-width="0.9" opacity="0.42"/>
    <path d="${lenses.join('')}" fill="#ffd2b8" opacity="0.30" mask="url(#${id}k)"/>
    <!-- deep red pigment glow (pseudo-depth) -->
    <ellipse cx="${r2(-hx * 0.2)}" cy="${r2(-hy * 0.2)}" rx="${e.rx * 0.55}" ry="${e.ry * 0.55}" fill="#ff3a26" opacity="0.18" filter="url(#b${blurKey(14)})"/>
    <!-- terminator shadow toward bottom-right -->
    <ellipse cx="${r2(-hx * 1.2)}" cy="${r2(-hy * 1.2)}" rx="${e.rx * 0.95}" ry="${e.ry * 0.9}" fill="#2a0206" opacity="0.40" filter="url(#b${blurKey(18)})"/>
    <!-- warm bounce light on the lower rim -->
    <ellipse cx="${r2(-hx * 1.9)}" cy="${r2(-hy * 1.9)}" rx="${e.rx * 0.6}" ry="${e.ry * 0.3}" fill="#ff9a6a" opacity="0.22" filter="url(#b${blurKey(10)})"/>
    <ellipse cx="0" cy="0" rx="${e.rx}" ry="${e.ry}" fill="none" stroke="#2a0206" stroke-width="10" opacity="0.5" filter="url(#b${blurKey(5)})"/>
    <!-- soft specular sheen + window highlight -->
    <ellipse cx="${r2(hx)}" cy="${r2(hy)}" rx="${e.rx * 0.36}" ry="${e.ry * 0.26}" fill="#fff" opacity="0.30" filter="url(#b${blurKey(9)})"/>
    <ellipse cx="${r2(hx * 1.08)}" cy="${r2(hy * 1.05)}" rx="${e.rx * 0.13}" ry="${e.ry * 0.075}" fill="#fff" opacity="0.80" filter="url(#b${blurKey(2)})" transform="rotate(-30 ${r2(hx * 1.08)} ${r2(hy * 1.05)})"/>
    <circle cx="${r2(hx * 0.55)}" cy="${r2(hy * 1.25)}" r="${e.rx * 0.035}" fill="#fff" opacity="0.7" filter="url(#b${blurKey(0.8)})"/>
  </g>
</g>`;
}

function antenna(side) {
  const b = sideP(G.antennaBase, side);
  const s = side === 'r' ? 1 : -1; // outward direction is -x for r
  const ox = (dx) => b[0] - s * dx;
  const scape = [b, [ox(4), b[1] + 10]];
  const ped = [ox(5), b[1] + 16];
  const fun = [ox(9), b[1] + 46];
  const aristaBase = [ox(18), b[1] + 34];
  const ar = [aristaBase, [ox(44), b[1] + 20], [ox(74), b[1] + 0], [ox(98), b[1] - 26]];
  const id = L.uid('an');
  // feathery arista branches
  const branches = [];
  const { C: AC } = L.sampleLine(ar, [1, 1, 1, 1], 8);
  for (let i = 3; i < AC.length - 2; i += 2) {
    const p = AC[i], q = AC[i + 1];
    const t = L.norm([q[0] - p[0], q[1] - p[1]]);
    const n = [-t[1], t[0]];
    const len = 9 + 5 * Math.sin(i / AC.length * Math.PI);
    for (const sg of [1, -1]) {
      const tip = [p[0] + (n[0] * sg * 0.85 + t[0] * 0.55) * len, p[1] + (n[1] * sg * 0.85 + t[1] * 0.55) * len];
      branches.push(`M${pt(p)}Q${pt([(p[0] + tip[0]) / 2 + t[0] * 2, (p[1] + tip[1]) / 2 + t[1] * 2])} ${pt(tip)}`);
    }
  }
  return `<defs>
  <radialGradient id="${id}g" gradientUnits="userSpaceOnUse" cx="${fun[0] + s * 6}" cy="${fun[1] - 10}" r="30">
    <stop offset="0" stop-color="#F2C489"/><stop offset="0.6" stop-color="#C98543"/><stop offset="1" stop-color="#7a4620"/>
  </radialGradient>
</defs>
<ellipse cx="${b[0] + 3}" cy="${b[1] + 34}" rx="16" ry="32" fill="#3a1a08" opacity="0.35" filter="url(#b${blurKey(5)})"/>
${shadedTube(scape, [15, 13], C.cut)}
<circle cx="${ped[0]}" cy="${ped[1]}" r="11.5" fill="#B87535"/>
<circle cx="${ped[0] + s * 3}" cy="${ped[1] - 3}" r="6" fill="#ECBC7C" opacity="0.8" filter="url(#b${blurKey(2)})"/>
${bristle([ped[0] - s * 6, ped[1] - 6], 16, side === 'r' ? -150 : -30, 0.1, 1.6)}
<ellipse cx="${fun[0]}" cy="${fun[1]}" rx="15" ry="25" transform="rotate(${s * 8} ${fun[0]} ${fun[1]})" fill="url(#${id}g)"/>
<ellipse cx="${fun[0] + s * 4}" cy="${fun[1] - 9}" rx="5" ry="9" fill="#FFE6BE" opacity="0.65" filter="url(#b${blurKey(2.4)})"/>
<ellipse cx="${fun[0]}" cy="${fun[1]}" rx="15" ry="25" transform="rotate(${s * 8} ${fun[0]} ${fun[1]})" fill="none" stroke="#5a3014" stroke-width="3" opacity="0.4" filter="url(#b${blurKey(1.5)})"/>
<path d="${branches.join('')}" stroke="#3a2412" stroke-width="1.05" fill="none" stroke-linecap="round" opacity="0.85"/>
<path d="${tubePath(ar, [3.4, 2.6, 1.8, 0.9], { segs: 10 })}" fill="#3a2010"/>
<path d="${tubePath([aristaBase, [ox(26), b[1] + 30]], [6.5, 4.2])}" fill="#6a3c18"/>`;
}

function proboscis() {
  const b = G.proboscisBase, t = G.proboscisTip;
  const mid = [b[0], (b[1] + t[1]) / 2 + 10];
  const lab = [t[0], t[1] - 14];
  const col = { base: '#C89A62', light: '#F1D3A2', dark: '#7a5230', spec: '#FFF6E6', edge: '#5e3c20' };
  const grooves = [];
  for (const s of [-1, 1]) {
    for (let i = 0; i < 5; i++) {
      const y0 = lab[1] - 6 + i * 4;
      grooves.push(`M${b[0] + s * 4},${y0} Q${b[0] + s * 18},${y0 + 3} ${b[0] + s * (26 - i * 0.6)},${y0 + 10 + i * 1.5}`);
    }
  }
  return `${shadedTube([b, mid, [lab[0], lab[1] - 6]], [38, 32, 26], col)}
<ellipse cx="${b[0]}" cy="${b[1] + 40}" rx="10" ry="30" fill="#5e3c20" opacity="0.2" filter="url(#b${blurKey(4)})"/>
<g>
  <ellipse cx="${lab[0] - 15}" cy="${lab[1]}" rx="21" ry="16" fill="#D4A46A"/>
  <ellipse cx="${lab[0] + 15}" cy="${lab[1]}" rx="21" ry="16" fill="#C69256"/>
  <ellipse cx="${lab[0] - 19}" cy="${lab[1] - 5}" rx="10" ry="6" fill="#FFEACB" opacity="0.7" filter="url(#b${blurKey(2.5)})"/>
  <ellipse cx="${lab[0] + 8}" cy="${lab[1] + 8}" rx="22" ry="8" fill="#6a4020" opacity="0.35" filter="url(#b${blurKey(3)})"/>
  <path d="M${lab[0]},${lab[1] - 13} L${lab[0]},${lab[1] + 14}" stroke="#6a4020" stroke-width="2.2" opacity="0.6" stroke-linecap="round"/>
  <path d="${grooves.join('')}" stroke="#7a4c26" stroke-width="1.1" fill="none" opacity="0.45"/>
</g>`;
}

function legUpper(side, n) {
  const g = G.legs[n];
  const P = (p) => sideP(p, side);
  const coxa = P(g.coxa), knee = P(g.knee);
  const dx = knee[0] - coxa[0], dy = knee[1] - coxa[1];
  const p1 = [coxa[0] + dx * 0.14, coxa[1] + dy * 0.14];
  const p2 = [coxa[0] + dx * 0.58, coxa[1] + dy * 0.58 - 13];
  const s = [];
  // femur bristles along the top edge
  const R = rng(n * 31 + (side === 'r' ? 1 : 2));
  const ang = Math.atan2(dy, dx) * 180 / Math.PI;
  for (let i = 0; i < 6; i++) {
    const t = 0.3 + i * 0.11;
    const p = [coxa[0] + dx * t, coxa[1] + dy * t - 9];
    s.push(bristle(p, 12 + R() * 6, ang - (side === 'r' ? 30 : -30) * (dx < 0 ? -1 : 1) * 0 - 20 * Math.sign(dx || 1) * -1, 0.1, 1.8, C.bristle, 0.85));
  }
  return `${shadedTube([coxa, p1, p2, knee], g.w, C.leg)}
<circle cx="${knee[0]}" cy="${knee[1]}" r="${g.w[3] * 0.5}" fill="#6a3a18" opacity="0.5" filter="url(#b${blurKey(1.5)})"/>
${s.join('')}`;
}

function legLower(side, n) {
  const g = G.legs[n];
  const P = (p) => sideP(p, side);
  const knee = P(g.knee), ankle = P(g.ankle), toe = P(g.toe);
  const tw = g.w[3] * 1.0;
  const out = side === 'r' ? -1 : 1;
  const tib = shadedTube([knee, [(knee[0] * 0.5 + ankle[0] * 0.5) + out * 7, (knee[1] * 0.5 + ankle[1] * 0.5) - 4], ankle], [tw, tw * 0.86, tw * 0.74], C.leg);
  // tarsus: 5 little segments
  const seg = [];
  const tars = [];
  for (let i = 0; i <= 5; i++) {
    const t = i / 5;
    const e = t * t * 0.15 + t * 0.85;
    tars.push([ankle[0] + (toe[0] - ankle[0]) * e, ankle[1] + (toe[1] - ankle[1]) * e + Math.sin(t * Math.PI) * -4]);
  }
  for (let i = 0; i < 5; i++) {
    const w0 = tw * 0.62 * (1 - i * 0.08);
    seg.push(shadedTube([tars[i], tars[i + 1]], [w0, w0 * 0.82], C.tars, { specOpacity: 0.4 }));
  }
  // tibia bristles pointing toward the foot
  const R = rng(n * 17 + (side === 'r' ? 3 : 4));
  const ang = Math.atan2(ankle[1] - knee[1], ankle[0] - knee[0]) * 180 / Math.PI;
  const br = [];
  for (let i = 0; i < 7; i++) {
    const t = 0.15 + i * 0.12;
    const sideOff = (i % 2 ? 1 : -1) * tw * 0.36;
    const nx = -(ankle[1] - knee[1]), ny = ankle[0] - knee[0];
    const nl = Math.hypot(nx, ny);
    const p = [knee[0] + (ankle[0] - knee[0]) * t + nx / nl * sideOff, knee[1] + (ankle[1] - knee[1]) * t + ny / nl * sideOff];
    br.push(bristle(p, 9 + R() * 4, ang + (i % 2 ? 14 : -14), 0.04, 1.4, C.bristle, 0.8));
  }
  // claws
  const dir = L.norm([toe[0] - tars[4][0], toe[1] - tars[4][1]]);
  const claws = [-1, 1].map((sg) => {
    const n2 = [-dir[1] * sg, dir[0] * sg];
    const a = [toe[0] + dir[0] * 2, toe[1] + dir[1] * 2];
    const c1 = [toe[0] + dir[0] * 9 + n2[0] * 5, toe[1] + dir[1] * 9 + n2[1] * 5];
    const c2 = [toe[0] + dir[0] * 9 + n2[0] * 9, toe[1] + dir[1] * 9 + n2[1] * 9 + 4];
    return `<path d="M${pt(a)}Q${pt(c1)} ${pt(c2)}" stroke="#2a1408" stroke-width="2" fill="none" stroke-linecap="round"/>`;
  }).join('');
  return `${tib}${br.join('')}${seg.join('')}
<ellipse cx="${toe[0]}" cy="${toe[1] + 1}" rx="7" ry="4.5" fill="#E8C9A0" opacity="0.8"/>${claws}`;
}

// ---------- assemble ----------
const PARTS = [];
function part(name, z, body, pivot) { PARTS.push({ name, z, body, pivot }); }

function build() {
  L.resetDefs();
  PARTS.length = 0;
  part('shadow', 0, shadow(), [G.shadow.cx, G.shadow.cy]);
  for (const s of ['r', 'l']) part(`leg_${s}3_lower`, 1, legLower(s, 3), sideP(G.legs[3].knee, s));
  for (const s of ['r', 'l']) part(`leg_${s}3_upper`, 2, legUpper(s, 3), sideP(G.legs[3].coxa, s));
  part('abdomen', 3, abdomen(), [G.abdomen.cx, G.abdomen.cy + G.abdomen.ry * 0.7]);
  for (const s of ['r', 'l']) part(`wing_${s}`, 4, wing(s), sideP(G.wingHinge, s));
  for (const s of ['r', 'l']) part(`leg_${s}2_lower`, 5, legLower(s, 2), sideP(G.legs[2].knee, s));
  for (const s of ['r', 'l']) part(`leg_${s}2_upper`, 6, legUpper(s, 2), sideP(G.legs[2].coxa, s));
  part('thorax', 7, thorax(), [G.thorax.cx, G.thorax.cy]);
  part('proboscis', 8, proboscis(), G.proboscisBase);
  part('head', 9, head(), G.neck);
  for (const s of ['r', 'l']) part(`eye_${s}`, 10, eye(s), sideP([G.eye.cx, G.eye.cy], s));
  for (const s of ['r', 'l']) part(`antenna_${s}`, 11, antenna(s), sideP(G.antennaBase, s));
  for (const s of ['r', 'l']) part(`leg_${s}1_upper`, 12, legUpper(s, 1), sideP(G.legs[1].coxa, s));
  for (const s of ['r', 'l']) part(`leg_${s}1_lower`, 13, legLower(s, 1), sideP(G.legs[1].knee, s));

  const defs = `<defs>
<filter id="grain" filterUnits="userSpaceOnUse" x="0" y="0" width="1024" height="1024">
  <feTurbulence type="fractalNoise" baseFrequency="0.55" numOctaves="2" seed="4" result="n"/>
  <feColorMatrix in="n" type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 -2.2 1.35"/>
  <feComposite in2="SourceGraphic" operator="in"/>
</filter>
${L.blurDefs()}
</defs>`;
  const body = PARTS.map((p) => `<g id="p_${p.name}" class="part">\n${p.body}\n</g>`).join('\n');
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">\n${defs}\n${body}\n</svg>`;
  const eyes = {};
  for (const s of ['l', 'r']) {
    const c = sideP([G.eye.cx, G.eye.cy], s);
    eyes[`eye_${s}`] = { cx: c[0], cy: c[1], rx: G.eye.rx, ry: G.eye.ry, rotationDeg: s === 'r' ? G.eye.rot : -G.eye.rot };
  }
  return { svg, parts: PARTS.map(({ name, z, pivot }) => ({ name, z, pivot })), eyes, geometry: G };
}

module.exports = { build, G };
if (require.main === module) process.stdout.write(build().svg);
