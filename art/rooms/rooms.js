// Generates the four 1080x1920 room backgrounds as SVG (art/rooms/room_*.svg).
// Fly-scale scenes: everything is huge and out of focus, the surface the fly stands on
// is sharp in the lower-middle third (y ~ 1050-1500). Light always comes from the top-left.
'use strict';
const fs = require('fs');
const path = require('path');
const { rng, r2 } = require('../lib');

const W = 1080, H = 1920;
const blurIds = new Set();
const B = (sd) => { const k = String(sd).replace('.', '_'); blurIds.add(sd); return `filter="url(#rb${k})"`; };
function defsCommon(extra = '') {
  return `<defs>
${[...blurIds].map((sd) => `<filter id="rb${String(sd).replace('.', '_')}" filterUnits="userSpaceOnUse" x="-300" y="-300" width="${W + 600}" height="${H + 600}"><feGaussianBlur stdDeviation="${sd}"/></filter>`).join('\n')}
<filter id="grainR" filterUnits="userSpaceOnUse" x="0" y="0" width="${W}" height="${H}">
  <feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves="2" seed="9" result="n"/>
  <feColorMatrix in="n" type="matrix" values="0 0 0 0 0.5  0 0 0 0 0.45  0 0 0 0 0.4  0 0 0 -1.6 1.0"/>
</filter>
${extra}
</defs>`;
}
const grain = (op = 0.06) => `<rect width="${W}" height="${H}" filter="url(#grainR)" opacity="${op}"/>`;
const vignette = (id, col = '#1a0e06', op = 0.45) => `<radialGradient id="${id}" cx="0.5" cy="0.58" r="0.75"><stop offset="0.55" stop-color="${col}" stop-opacity="0"/><stop offset="1" stop-color="${col}" stop-opacity="${op}"/></radialGradient>`;

function bokeh(R, n, box, cols, rmin, rmax, opMin, opMax, blur) {
  const out = [];
  for (let i = 0; i < n; i++) {
    const x = box[0] + R() * (box[2] - box[0]);
    const y = box[1] + R() * (box[3] - box[1]);
    const r = rmin + R() * (rmax - rmin);
    const c = cols[Math.floor(R() * cols.length)];
    const op = opMin + R() * (opMax - opMin);
    out.push(`<circle cx="${r2(x)}" cy="${r2(y)}" r="${r2(r)}" fill="${c}" opacity="${r2(op)}"/>`);
    out.push(`<circle cx="${r2(x)}" cy="${r2(y)}" r="${r2(r * 0.92)}" fill="none" stroke="#fff" stroke-width="${r2(r * 0.08)}" opacity="${r2(op * 0.35)}"/>`);
  }
  return `<g ${B(blur)}>${out.join('')}</g>`;
}

// perspective wood: grain lines converging to a vanishing point
function woodSurface(R, top, vp, cols) {
  const lines = [];
  for (let i = 0; i < 110; i++) {
    const xb = -900 + i * (W + 1800) / 110 + (R() - 0.5) * 10;
    const pts = [];
    for (let k = 0; k <= 12; k++) {
      const t = k / 12;
      const y = top + (H - top) * t;
      const f = (y - vp[1]) / (H - vp[1]);
      const x = vp[0] + (xb - vp[0]) * f + Math.sin(t * 7 + i) * 6 * f;
      pts.push([x, y]);
    }
    const c = cols[Math.floor(R() * cols.length)];
    lines.push(`<path d="M${pts.map((p) => `${r2(p[0])},${r2(p[1])}`).join('L')}" stroke="${c}" stroke-width="${r2(1 + R() * 3.5)}" fill="none" opacity="${r2(0.15 + R() * 0.3)}"/>`);
  }
  return lines.join('');
}

// ---------------- KITCHEN ----------------
function kitchen() {
  blurIds.clear();
  const R = rng(101);
  const top = 1000;
  const vp = [540, 560];
  const body = `
<linearGradient id="kWall" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F6E3C4"/><stop offset="0.55" stop-color="#E9C9A0"/><stop offset="1" stop-color="#C99A6E"/></linearGradient>
<linearGradient id="kWood" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#B98252"/><stop offset="0.25" stop-color="#C58C58"/><stop offset="0.7" stop-color="#A86F40"/><stop offset="1" stop-color="#8A5A33"/></linearGradient>
<radialGradient id="kWin" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#FFFBEF"/><stop offset="0.6" stop-color="#FFF1D2"/><stop offset="1" stop-color="#FFE7BD" stop-opacity="0"/></radialGradient>
<radialGradient id="kSun" cx="0.25" cy="0.15" r="0.9"><stop offset="0" stop-color="#FFF4D8" stop-opacity="0.9"/><stop offset="0.5" stop-color="#FFE2B0" stop-opacity="0.25"/><stop offset="1" stop-color="#FFE2B0" stop-opacity="0"/></radialGradient>
<linearGradient id="kEdge" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#E8B985"/><stop offset="1" stop-color="#9E6A3E"/></linearGradient>
<radialGradient id="kPool" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#FFE9C0" stop-opacity="0.55"/><stop offset="1" stop-color="#FFE9C0" stop-opacity="0"/></radialGradient>
${vignette('kVig', '#2a1408', 0.5)}`;
  const content = `
<rect width="${W}" height="${H}" fill="url(#kWall)"/>
<!-- out-of-focus window, top-left -->
<g ${B(28)}>
  <rect x="-60" y="80" width="560" height="700" rx="30" fill="#FFF6E2"/>
  <rect x="210" y="60" width="34" height="760" fill="#D7B58C" opacity="0.8"/>
  <rect x="-60" y="410" width="580" height="30" fill="#D7B58C" opacity="0.8"/>
  <rect x="-80" y="60" width="620" height="760" rx="30" fill="none" stroke="#C9A178" stroke-width="40" opacity="0.7"/>
  <ellipse cx="90" cy="240" rx="140" ry="120" fill="#CFE6C2" opacity="0.6"/>
  <ellipse cx="380" cy="600" rx="160" ry="120" fill="#BFD9AE" opacity="0.5"/>
</g>
<rect width="${W}" height="${H}" fill="url(#kSun)"/>
<!-- tiles hint on the wall -->
<g ${B(16)} opacity="0.25">
  ${Array.from({ length: 6 }, (_, i) => `<rect x="560" y="${120 + i * 150}" width="600" height="4" fill="#B98E62"/>`).join('')}
  ${Array.from({ length: 4 }, (_, i) => `<rect x="${600 + i * 150}" y="100" width="4" height="900" fill="#B98E62"/>`).join('')}
</g>
<!-- giant fruit bowl, right, far out of focus -->
<g ${B(26)}>
  <ellipse cx="890" cy="900" rx="420" ry="120" fill="#7C4A2C" opacity="0.55"/>
  <circle cx="760" cy="700" r="190" fill="#E8742B"/>
  <circle cx="1010" cy="660" r="170" fill="#D93A2E"/>
  <circle cx="880" cy="560" r="150" fill="#F2C641"/>
  <ellipse cx="960" cy="470" rx="230" ry="70" fill="#F4D35E" transform="rotate(-25 960 470)"/>
  <circle cx="700" cy="640" r="60" fill="#FFD8A8" opacity="0.6"/>
  <circle cx="960" cy="600" r="50" fill="#FFC2A0" opacity="0.5"/>
  <path d="M440,820 Q900,1080 1300,820 L1300,960 Q900,1120 440,960 Z" fill="#E9E2D6"/>
  <path d="M460,830 Q900,1060 1290,830" stroke="#FFFFFF" stroke-width="22" fill="none" opacity="0.7"/>
  <path d="M480,900 Q900,1100 1290,900" stroke="#3E6E8E" stroke-width="20" fill="none" opacity="0.35"/>
</g>
<!-- jar, left back -->
<g ${B(22)} opacity="0.75">
  <rect x="40" y="620" width="230" height="420" rx="60" fill="#E9D6B4"/>
  <rect x="60" y="590" width="190" height="70" rx="20" fill="#B25B3A"/>
  <rect x="80" y="700" width="40" height="280" rx="20" fill="#FFFFFF" opacity="0.6"/>
</g>
${bokeh(R, 26, [0, 60, W, 950], ['#FFF4D6', '#FFE3AE', '#FFFFFF', '#FFD9A0'], 18, 60, 0.15, 0.45, 6)}
<!-- the counter -->
<rect x="-10" y="${top - 30}" width="${W + 20}" height="60" fill="url(#kEdge)" ${B(10)}/>
<rect x="0" y="${top}" width="${W}" height="${H - top}" fill="url(#kWood)"/>
<g ${B(1.2)}>${woodSurface(R, top, vp, ['#6E4123', '#8A5531', '#D9A472', '#5A3218', '#E2B07E'])}</g>
<!-- plank seams -->
${[-0.62, 0.58].map((k) => `<path d="M${vp[0] + (k * 900) * ((top - vp[1]) / (H - vp[1]))},${top} L${vp[0] + k * 900},${H}" stroke="#4A2A14" stroke-width="5" opacity="0.4" ${B(1.5)}/><path d="M${vp[0] + (k * 900) * ((top - vp[1]) / (H - vp[1])) + 4},${top} L${vp[0] + k * 900 + 6},${H}" stroke="#F0C08E" stroke-width="2" opacity="0.4"/>`).join('')}
<!-- depth of field: far counter is blurry, a warm light pool where the fly stands -->
<rect x="0" y="${top}" width="${W}" height="140" fill="#C48D5A" opacity="0.55" ${B(16)}/>
<ellipse cx="460" cy="1330" rx="520" ry="260" fill="url(#kPool)"/>
<!-- crumbs and a sugar grain, blurred, to sell the scale -->
<g ${B(3)}>
  <ellipse cx="170" cy="1210" rx="26" ry="16" fill="#E9C48C"/><ellipse cx="166" cy="1204" rx="10" ry="5" fill="#FFF0D0"/>
  <ellipse cx="900" cy="1150" rx="18" ry="11" fill="#D6A56A"/>
  <rect x="820" y="1240" width="30" height="26" rx="5" fill="#FFFDF6" opacity="0.9" transform="rotate(14 835 1253)"/>
</g>
<g ${B(9)}>
  <ellipse cx="120" cy="1760" rx="70" ry="40" fill="#E8C089" opacity="0.8"/>
  <ellipse cx="980" cy="1690" rx="60" ry="34" fill="#C98B52" opacity="0.8"/>
</g>
<!-- calm bands for UI -->
<rect x="0" y="1520" width="${W}" height="400" fill="#7A4A26" opacity="0.18" ${B(30)}/>
<rect width="${W}" height="${H}" fill="url(#kVig)"/>
${grain(0.07)}`;
  return wrap(body, content);
}

// ---------------- BATH ----------------
function bath() {
  blurIds.clear();
  const R = rng(202);
  const body = `
<linearGradient id="bWall" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#DDF0F2"/><stop offset="0.6" stop-color="#BFDDE3"/><stop offset="1" stop-color="#8FBAC6"/></linearGradient>
<radialGradient id="bLight" cx="0.2" cy="0.12" r="0.9"><stop offset="0" stop-color="#FFFFFF" stop-opacity="0.9"/><stop offset="0.6" stop-color="#FFFFFF" stop-opacity="0.1"/><stop offset="1" stop-color="#FFFFFF" stop-opacity="0"/></radialGradient>
<linearGradient id="bDish" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFFFF"/><stop offset="0.5" stop-color="#EEF3F5"/><stop offset="1" stop-color="#C8D6DC"/></linearGradient>
<linearGradient id="bWater" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#BFE6EE" stop-opacity="0.9"/><stop offset="1" stop-color="#8CCAD8" stop-opacity="0.85"/></linearGradient>
<radialGradient id="bBub" cx="0.35" cy="0.3" r="0.7"><stop offset="0" stop-color="#FFFFFF" stop-opacity="0.95"/><stop offset="0.5" stop-color="#F2FBFF" stop-opacity="0.35"/><stop offset="0.85" stop-color="#D6F0FF" stop-opacity="0.25"/><stop offset="1" stop-color="#FFFFFF" stop-opacity="0.8"/></radialGradient>
${vignette('bVig', '#0f3442', 0.4)}`;
  // big tiles, blurred
  const tiles = [];
  for (let y = -40; y < 1100; y += 210) for (let x = -60; x < W + 100; x += 210) {
    tiles.push(`<rect x="${x + 6}" y="${y + 6}" width="198" height="198" rx="18" fill="${R() < 0.15 ? '#CDE8EC' : '#E4F3F4'}"/>`);
  }
  const foam = (cx, cy, n, spread, rmin, rmax, seed) => {
    const Rr = rng(seed); const out = [];
    for (let i = 0; i < n; i++) {
      const a = Rr() * Math.PI, d = Rr() * spread;
      const x = cx + Math.cos(a) * d * 1.6 * (Rr() < 0.5 ? -1 : 1), y = cy - Math.sin(a) * d * 0.7;
      const r = rmin + Rr() * (rmax - rmin);
      out.push(bubble(x, y, r));
    }
    return out.join('');
  };
  const content = `
<rect width="${W}" height="${H}" fill="url(#bWall)"/>
<g ${B(14)}><rect width="${W}" height="1100" fill="#B6D7DD"/>${tiles.join('')}</g>
<rect width="${W}" height="${H}" fill="url(#bLight)"/>
<!-- far: blurred rubber duck & bottle -->
<g ${B(30)}>
  <ellipse cx="900" cy="760" rx="170" ry="130" fill="#FFD23F"/>
  <circle cx="830" cy="610" r="100" fill="#FFD23F"/>
  <ellipse cx="740" cy="630" rx="50" ry="26" fill="#FF8A3D"/>
  <rect x="80" y="420" width="180" height="520" rx="70" fill="#F4A6B8" opacity="0.8"/>
  <rect x="130" y="340" width="80" height="120" rx="20" fill="#FFFFFF" opacity="0.8"/>
</g>
${bokeh(R, 34, [0, 80, W, 1000], ['#FFFFFF', '#E8FBFF', '#D8F2FF', '#FFE9F4'], 14, 56, 0.2, 0.55, 5)}
<!-- soap dish bathtub -->
<ellipse cx="540" cy="1050" rx="760" ry="170" fill="#7FA9B5" opacity="0.5" ${B(30)}/>
<path d="M-200,1040 Q540,840 1280,1040 L1280,${H} L-200,${H} Z" fill="url(#bDish)"/>
<path d="M-200,1040 Q540,840 1280,1040" stroke="#FFFFFF" stroke-width="26" fill="none" opacity="0.9" ${B(4)}/>
<path d="M-200,1078 Q540,890 1280,1078" stroke="#7FB4C6" stroke-width="16" fill="none" opacity="0.55" ${B(3)}/>
<!-- inside of the dish: shallow soapy water -->
<path d="M-120,1110 Q540,940 1200,1110 L1200,${H} L-120,${H} Z" fill="url(#bWater)"/>
<path d="M-120,1110 Q540,940 1200,1110" stroke="#FFFFFF" stroke-width="8" fill="none" opacity="0.8" ${B(2)}/>
<g opacity="0.5">${Array.from({ length: 9 }, (_, i) => `<path d="M${-100 + i * 30},${1180 + i * 46} Q540,${1040 + i * 52} ${1180 - i * 30},${1180 + i * 46}" stroke="#FFFFFF" stroke-width="${2 + i * 0.6}" fill="none" opacity="${0.5 - i * 0.04}" ${B(1.5)}/>`).join('')}</g>
<!-- a bar of soap, the fly's island -->
<ellipse cx="545" cy="1478" rx="440" ry="120" fill="#2F6E84" opacity="0.40" ${B(22)}/>
<path d="M140,1400 C140,1320 300,1290 540,1290 C780,1290 940,1320 940,1400 L940,1440 C940,1520 780,1555 540,1555 C300,1555 140,1520 140,1440 Z" fill="#F2C7D3"/>
<path d="M140,1400 C140,1320 300,1290 540,1290 C780,1290 940,1320 940,1400 C940,1470 780,1505 540,1505 C300,1505 140,1470 140,1400 Z" fill="#FCE3EA"/>
<ellipse cx="540" cy="1398" rx="300" ry="70" fill="#F6D2DC" opacity="0.9" ${B(3)}/>
<ellipse cx="530" cy="1390" rx="290" ry="64" fill="#FFF0F4"/>
<ellipse cx="440" cy="1350" rx="200" ry="26" fill="#FFFFFF" opacity="0.85" ${B(9)}/>
<path d="M150,1405 C170,1480 340,1505 540,1505 C760,1505 920,1475 935,1405" stroke="#FFFFFF" stroke-width="4" fill="none" opacity="0.7" ${B(1.5)}/>
<path d="M940,1420 C930,1500 780,1540 560,1548" stroke="#C98CA0" stroke-width="16" fill="none" opacity="0.45" ${B(8)}/>
<!-- reflection of the soap in the water -->
<ellipse cx="540" cy="1600" rx="360" ry="40" fill="#F5C9D6" opacity="0.25" ${B(14)}/>
<!-- foam -->
${foam(120, 1160, 26, 120, 18, 54, 5)}
${foam(960, 1150, 26, 130, 18, 58, 6)}
<g ${B(6)}>${foam(80, 1700, 10, 90, 30, 70, 7)}${foam(1010, 1760, 10, 90, 30, 70, 8)}</g>
<rect x="0" y="1520" width="${W}" height="400" fill="#5E9DB0" opacity="0.18" ${B(30)}/>
<rect width="${W}" height="${H}" fill="url(#bVig)"/>
${grain(0.05)}`;
  return wrap(body, content);
}

function bubble(x, y, r) {
  return `<g><circle cx="${r2(x)}" cy="${r2(y)}" r="${r2(r)}" fill="url(#bBub)"/>
<circle cx="${r2(x)}" cy="${r2(y)}" r="${r2(r)}" fill="none" stroke="#9AD7EA" stroke-width="${r2(r * 0.05)}" opacity="0.6"/>
<ellipse cx="${r2(x - r * 0.35)}" cy="${r2(y - r * 0.4)}" rx="${r2(r * 0.25)}" ry="${r2(r * 0.14)}" fill="#fff" opacity="0.9" transform="rotate(-35 ${r2(x - r * 0.35)} ${r2(y - r * 0.4)})"/>
<path d="M${r2(x + r * 0.5)},${r2(y + r * 0.55)} a${r2(r * 0.8)},${r2(r * 0.8)} 0 0 0 ${r2(r * 0.35)},${r2(-r * 0.5)}" stroke="#FFC6E6" stroke-width="${r2(r * 0.08)}" fill="none" opacity="0.7"/></g>`;
}

// ---------------- BEDROOM ----------------
function bedroom() {
  blurIds.clear();
  const R = rng(303);
  const top = 1040;
  const body = `
<linearGradient id="nWall" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1E2148"/><stop offset="0.6" stop-color="#2C2A5A"/><stop offset="1" stop-color="#3A2F5C"/></linearGradient>
<linearGradient id="nWood" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5A3E4E"/><stop offset="0.4" stop-color="#6B4A4F"/><stop offset="1" stop-color="#3B2833"/></linearGradient>
<radialGradient id="nMoon" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#FFFBEA"/><stop offset="0.6" stop-color="#F4EDC8"/><stop offset="1" stop-color="#E5DDB0"/></radialGradient>
<radialGradient id="nGlow" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#B8C8FF" stop-opacity="0.55"/><stop offset="1" stop-color="#B8C8FF" stop-opacity="0"/></radialGradient>
<radialGradient id="nLamp" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#FFC977" stop-opacity="0.85"/><stop offset="1" stop-color="#FF9F4A" stop-opacity="0"/></radialGradient>
<linearGradient id="nBeam" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#C9D6FF" stop-opacity="0.35"/><stop offset="1" stop-color="#C9D6FF" stop-opacity="0"/></linearGradient>
<radialGradient id="nPool" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#AFC0F5" stop-opacity="0.45"/><stop offset="1" stop-color="#AFC0F5" stop-opacity="0"/></radialGradient>
${vignette('nVig', '#0a0a1e', 0.6)}`;
  const stars = []; for (let i = 0; i < 40; i++) { const x = 40 + R() * 440, y = 120 + R() * 560; stars.push(`<circle cx="${r2(x)}" cy="${r2(y)}" r="${r2(1 + R() * 2.5)}" fill="#FFFFFF" opacity="${r2(0.3 + R() * 0.6)}"/>`); }
  const content = `
<rect width="${W}" height="${H}" fill="url(#nWall)"/>
<!-- window with moon, top-left, out of focus -->
<g ${B(10)}>
  <rect x="20" y="90" width="480" height="640" rx="24" fill="#1A2A5E"/>
  <rect x="20" y="90" width="480" height="640" rx="24" fill="none" stroke="#4B4478" stroke-width="30"/>
  ${stars.join('')}
</g>
<circle cx="140" cy="250" r="240" fill="url(#nGlow)"/>
<circle cx="140" cy="250" r="82" fill="url(#nMoon)" ${B(5)}/>
<g ${B(8)} opacity="0.25"><circle cx="120" cy="238" r="16" fill="#CFC59A"/><circle cx="165" cy="275" r="11" fill="#CFC59A"/><circle cx="158" cy="220" r="7" fill="#CFC59A"/></g>
<g ${B(12)}><rect x="245" y="80" width="26" height="660" fill="#4B4478"/><rect x="10" y="400" width="500" height="26" fill="#4B4478"/></g>
<!-- curtain -->
<path d="M-40,40 C60,300 0,600 80,900 L-40,900 Z" fill="#6E4E8E" ${B(18)} opacity="0.9"/>
<path d="M560,40 C470,300 540,620 470,920 L620,920 L640,40 Z" fill="#6E4E8E" ${B(20)} opacity="0.8"/>
<!-- moon beam -->
<path d="M120,160 L520,140 L1100,1500 L300,1600 Z" fill="url(#nBeam)" ${B(30)}/>
<!-- warm night-light, far right -->
<circle cx="930" cy="640" r="260" fill="url(#nLamp)"/>
<g ${B(24)}><ellipse cx="930" cy="640" rx="90" ry="110" fill="#FFD9A0"/><rect x="900" y="740" width="60" height="300" fill="#4A3550"/></g>
${bokeh(R, 18, [560, 160, W, 980], ['#FFD08A', '#FFE6B8', '#C9D6FF'], 12, 40, 0.15, 0.45, 5)}
<!-- nightstand surface -->
<rect x="-10" y="${top - 26}" width="${W + 20}" height="52" fill="#7B5A68" ${B(10)}/>
<rect x="0" y="${top}" width="${W}" height="${H - top}" fill="url(#nWood)"/>
<g ${B(1.4)}>${woodSurface(R, top, [540, 600], ['#2E1E28', '#4A3240', '#8A6A78', '#241620'])}</g>
<rect x="0" y="${top}" width="${W}" height="120" fill="#5A4458" opacity="0.6" ${B(16)}/>
<ellipse cx="560" cy="1330" rx="560" ry="260" fill="url(#nPool)"/>
<!-- the matchbox bed, back right -->
<g ${B(3.5)}>
  <ellipse cx="860" cy="1150" rx="210" ry="34" fill="#0E0A18" opacity="0.5"/>
  <path d="M660,1040 L1060,1040 L1060,1140 L660,1140 Z" fill="#D9C7A0"/>
  <path d="M660,1040 L1060,1040 L1040,1010 L680,1010 Z" fill="#F0E2BE"/>
  <path d="M680,1040 L1040,1040 L1040,1140 L680,1140 Z" fill="#C24A3A"/>
  <path d="M690,1060 L1030,1060 L1030,1120 L690,1120 Z" fill="#E7D9B4" opacity="0.9"/>
  <ellipse cx="760" cy="1050" rx="60" ry="30" fill="#FFFFFF" opacity="0.9"/>
  <path d="M790,1060 C860,980 1000,990 1050,1060 C990,1100 860,1110 790,1060 Z" fill="#5E9A4A"/>
  <path d="M800,1060 C880,1040 960,1040 1045,1060" stroke="#9BCB72" stroke-width="5" fill="none"/>
</g>
<!-- a thimble cup and a sleeping crumb-pillow on the left, blurred -->
<g ${B(8)}>
  <rect x="60" y="1000" width="150" height="160" rx="20" fill="#9AA3C8"/>
  <ellipse cx="135" cy="1000" rx="75" ry="20" fill="#C3CAE8"/>
</g>
<g ${B(9)}><ellipse cx="140" cy="1730" rx="90" ry="44" fill="#6B4A5C" opacity="0.8"/><ellipse cx="960" cy="1800" rx="80" ry="40" fill="#5A3E52" opacity="0.8"/></g>
<rect x="0" y="1520" width="${W}" height="400" fill="#140E22" opacity="0.30" ${B(30)}/>
<rect width="${W}" height="${H}" fill="url(#nVig)"/>
${grain(0.08)}`;
  return wrap(body, content);
}

// ---------------- GARDEN ----------------
function garden() {
  blurIds.clear();
  const R = rng(404);
  const body = `
<linearGradient id="gSky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#CDEBFF"/><stop offset="0.45" stop-color="#E9F7E4"/><stop offset="1" stop-color="#A9D48C"/></linearGradient>
<radialGradient id="gSun" cx="0.15" cy="0.08" r="0.8"><stop offset="0" stop-color="#FFFBE0" stop-opacity="1"/><stop offset="0.3" stop-color="#FFF3B8" stop-opacity="0.5"/><stop offset="1" stop-color="#FFF3B8" stop-opacity="0"/></radialGradient>
<linearGradient id="gLeaf" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#9ED36A"/><stop offset="0.5" stop-color="#6DB24A"/><stop offset="1" stop-color="#3F8A3A"/></linearGradient>
<radialGradient id="gPool" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#F4FFD0" stop-opacity="0.45"/><stop offset="1" stop-color="#F4FFD0" stop-opacity="0"/></radialGradient>
${vignette('gVig', '#16341a', 0.4)}`;
  const flower = (cx, cy, r, petal, center, n, rot) => {
    const out = [];
    for (let i = 0; i < n; i++) {
      const a = rot + i * 360 / n;
      out.push(`<ellipse cx="${cx}" cy="${cy - r * 0.55}" rx="${r * 0.3}" ry="${r * 0.6}" fill="${petal}" transform="rotate(${a} ${cx} ${cy})"/>`);
    }
    out.push(`<circle cx="${cx}" cy="${cy}" r="${r * 0.28}" fill="${center}"/>`);
    return out.join('');
  };
  // leaf the fly stands on: big, fills the lower half, central vein toward the viewer
  const veins = [];
  for (let i = 0; i < 9; i++) {
    const y = 1080 + i * 110;
    for (const s of [-1, 1]) veins.push(`<path d="M540,${y + 40} Q${540 + s * 220},${y - 10} ${540 + s * (520 + i * 30)},${y - 70 + i * 6}" stroke="#C9EC9A" stroke-width="${4 + i * 0.6}" fill="none" opacity="0.5"/>`);
  }
  const content = `
<rect width="${W}" height="${H}" fill="url(#gSky)"/>
<rect width="${W}" height="${H}" fill="url(#gSun)"/>
<!-- far foliage -->
<g ${B(34)}>
  <ellipse cx="900" cy="760" rx="420" ry="300" fill="#7EBF5E"/>
  <ellipse cx="140" cy="860" rx="380" ry="260" fill="#8CC86A"/>
  <ellipse cx="560" cy="980" rx="700" ry="200" fill="#6AAE4E"/>
</g>
<!-- giant out-of-focus flowers -->
<g ${B(22)}>${flower(880, 420, 300, '#F6A6C1', '#F7D046', 6, 10)}</g>
<g ${B(26)}>${flower(130, 700, 240, '#FFE07A', '#E58A2E', 8, 0)}</g>
<g ${B(16)} opacity="0.9">${flower(760, 860, 140, '#FFFFFF', '#F5C842', 10, 5)}</g>
<g ${B(30)} opacity="0.7"><path d="M860,640 C840,800 900,900 880,1100" stroke="#5B9C45" stroke-width="40" fill="none"/></g>
${bokeh(R, 30, [0, 60, W, 980], ['#FFFFFF', '#FFF7C8', '#E9FFD6', '#FFE0EC'], 14, 64, 0.2, 0.55, 6)}
<!-- the leaf -->
<path d="M-160,1180 C120,960 900,940 1240,1150 L1240,${H} L-160,${H} Z" fill="#2E6A2A" opacity="0.45" ${B(20)}/>
<path d="M-140,1150 C160,980 880,960 1220,1130 L1220,${H} L-140,${H} Z" fill="url(#gLeaf)"/>
<path d="M-140,1150 C160,980 880,960 1220,1130" stroke="#D8F5A8" stroke-width="10" fill="none" opacity="0.7" ${B(3)}/>
<g ${B(2)}>${veins.join('')}</g>
<path d="M540,1000 Q530,1500 560,${H}" stroke="#D9F3AE" stroke-width="22" fill="none" opacity="0.75" ${B(2)}/>
<path d="M548,1000 Q540,1500 572,${H}" stroke="#4E8F3A" stroke-width="6" fill="none" opacity="0.5" ${B(2)}/>
<rect x="0" y="1000" width="${W}" height="140" fill="#7DB85A" opacity="0.6" ${B(14)}/>
<ellipse cx="480" cy="1340" rx="560" ry="260" fill="url(#gPool)"/>
<!-- dew drops -->
${[[190, 1260, 22], [880, 1230, 16], [960, 1420, 26], [130, 1480, 14]].map(([x, y, r]) => `<g><ellipse cx="${x + 4}" cy="${y + r * 0.6}" rx="${r}" ry="${r * 0.4}" fill="#2E6A2A" opacity="0.35" ${B(3)}/><circle cx="${x}" cy="${y}" r="${r}" fill="#E8FFE0" opacity="0.45"/><circle cx="${x}" cy="${y}" r="${r}" fill="none" stroke="#FFFFFF" stroke-width="2" opacity="0.6"/><ellipse cx="${x - r * 0.35}" cy="${y - r * 0.4}" rx="${r * 0.3}" ry="${r * 0.18}" fill="#FFFFFF"/><path d="M${x - r * 0.6},${y + r * 0.4} a${r},${r} 0 0 0 ${r * 1.2},0" stroke="#3F8A3A" stroke-width="${r * 0.18}" fill="none" opacity="0.4"/></g>`).join('')}
<g ${B(10)}><ellipse cx="110" cy="1760" rx="80" ry="40" fill="#4F9A3E" opacity="0.8"/><ellipse cx="980" cy="1720" rx="70" ry="36" fill="#A6D97A" opacity="0.7"/></g>
<rect x="0" y="1520" width="${W}" height="400" fill="#2E6A2A" opacity="0.2" ${B(30)}/>
<rect width="${W}" height="${H}" fill="url(#gVig)"/>
${grain(0.05)}`;
  return wrap(body, content);
}

function wrap(gradDefs, content) {
  // content must be generated before defsCommon so blur ids are registered
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${W} ${H}">
${defsCommon(gradDefs)}
${content}
</svg>`;
}

function writeAll() {
  const dir = __dirname;
  for (const [name, fn] of Object.entries({ room_kitchen: kitchen, room_bath: bath, room_bedroom: bedroom, room_garden: garden })) {
    fs.writeFileSync(path.join(dir, `${name}.svg`), fn());
  }
}
module.exports = { writeAll };
