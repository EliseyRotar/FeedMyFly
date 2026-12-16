// Shared SVG helpers for the Feed My Fly art pipeline.
// All geometry is plain numbers -> SVG strings. Light comes from the top-left.
'use strict';

const LIGHT = norm([-0.6, -0.8]); // direction TOWARD the light (screen space)

function norm(v) { const l = Math.hypot(v[0], v[1]) || 1; return [v[0] / l, v[1] / l]; }
const r2 = (n) => Math.round(n * 100) / 100;
const pt = (p) => `${r2(p[0])},${r2(p[1])}`;
const lerp = (a, b, t) => a + (b - a) * t;

// deterministic RNG (mulberry32)
function rng(seed) {
  let a = seed >>> 0;
  return function () {
    a |= 0; a = (a + 0x6D2B79F5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function catmull(p0, p1, p2, p3, t) {
  const t2 = t * t, t3 = t2 * t;
  return [0, 1].map((i) => 0.5 * ((2 * p1[i]) + (-p0[i] + p2[i]) * t +
    (2 * p0[i] - 5 * p1[i] + 4 * p2[i] - p3[i]) * t2 + (-p0[i] + 3 * p1[i] - 3 * p2[i] + p3[i]) * t3));
}

// sample a smooth centerline through pts with per-point widths
function sampleLine(pts, widths, segs = 14) {
  const C = [], W = [];
  const n = pts.length;
  const P = (i) => pts[Math.max(0, Math.min(n - 1, i))];
  for (let i = 0; i < n - 1; i++) {
    for (let s = 0; s < segs; s++) {
      const t = s / segs;
      C.push(catmull(P(i - 1), P(i), P(i + 1), P(i + 2), t));
      W.push(lerp(widths[i], widths[i + 1], t));
    }
  }
  C.push(pts[n - 1]); W.push(widths[n - 1]);
  return { C, W };
}

// closed outline of a tapered tube with round caps
function tubePath(pts, widths, opts = {}) {
  const { C, W } = sampleLine(pts, widths, opts.segs || 14);
  const L = [], Rr = [];
  const N = [];
  for (let i = 0; i < C.length; i++) {
    const a = C[Math.max(0, i - 1)], b = C[Math.min(C.length - 1, i + 1)];
    const t = norm([b[0] - a[0], b[1] - a[1]]);
    const nn = [-t[1], t[0]];
    N.push({ t, n: nn });
    L.push([C[i][0] + nn[0] * W[i] / 2, C[i][1] + nn[1] * W[i] / 2]);
    Rr.push([C[i][0] - nn[0] * W[i] / 2, C[i][1] - nn[1] * W[i] / 2]);
  }
  const cap = (c, w, n, t, sign) => {
    // half circle from +n side to -n side going around direction sign*t
    const out = [];
    const steps = 8;
    for (let k = 1; k < steps; k++) {
      const ang = Math.PI * k / steps;
      const cs = Math.cos(ang), sn = Math.sin(ang);
      out.push([c[0] + (n[0] * cs + t[0] * sign * sn) * w / 2, c[1] + (n[1] * cs + t[1] * sign * sn) * w / 2]);
    }
    return out;
  };
  const last = C.length - 1;
  const ptsOut = [...L,
    ...(opts.endCap === false ? [] : cap(C[last], W[last], N[last].n, N[last].t, 1)),
    ...Rr.slice().reverse(),
    ...(opts.startCap === false ? [] : cap(C[0], W[0], [-N[0].n[0], -N[0].n[1]], N[0].t, -1))];
  return 'M' + ptsOut.map(pt).join('L') + 'Z';
}

function offsetPts(pts, widths, k) {
  return pts.map((p, i) => [p[0] + LIGHT[0] * widths[i] * k, p[1] + LIGHT[1] * widths[i] * k]);
}

let _uid = 0;
const uid = (p = 'u') => `${p}${++_uid}`;

// a volumetric, softly lit tube (leg segment, antenna stalk...)
function shadedTube(pts, widths, col, opts = {}) {
  const id = uid('tube');
  const d = tubePath(pts, widths, opts);
  const avgW = widths.reduce((a, b) => a + b, 0) / widths.length;
  const hl = tubePath(offsetPts(pts, widths, 0.2), widths.map((w) => w * 0.5), opts);
  const sp = tubePath(offsetPts(pts, widths, 0.3), widths.map((w) => w * 0.14), opts);
  const sh = tubePath(offsetPts(pts, widths, -0.32), widths.map((w) => w * 0.55), opts);
  const blur = Math.max(0.6, avgW * 0.12);
  return `<clipPath id="${id}"><path d="${d}"/></clipPath>
<g>
  <path d="${d}" fill="${col.base}"/>
  <g clip-path="url(#${id})">
    <path d="${sh}" fill="${col.dark}" opacity="0.75" filter="url(#b${blurKey(blur * 1.4)})"/>
    <path d="${hl}" fill="${col.light}" opacity="0.85" filter="url(#b${blurKey(blur)})"/>
    <path d="${sp}" fill="${col.spec || '#fff4dc'}" opacity="${opts.specOpacity ?? 0.55}" filter="url(#b${blurKey(blur * 0.5)})"/>
    <path d="${d}" fill="none" stroke="${col.edge || col.dark}" stroke-width="${r2(avgW * 0.28)}" opacity="0.55" filter="url(#b${blurKey(blur)})"/>
  </g>
</g>`;
}

// blur filter registry so every element can just reference #b<key>
const _blurs = new Set();
function blurKey(sd) {
  const k = Math.max(0.3, Math.round(sd * 10) / 10);
  const key = String(k).replace('.', '_');
  _blurs.add(k);
  return key;
}
function blurDefs(region = [-400, -400, 2000, 2000]) {
  return [..._blurs].map((k) => `<filter id="b${String(k).replace('.', '_')}" filterUnits="userSpaceOnUse" x="${region[0]}" y="${region[1]}" width="${region[2]}" height="${region[3]}"><feGaussianBlur stdDeviation="${k}"/></filter>`).join('\n');
}
function resetDefs() { _blurs.clear(); }

// tapered bristle (hair) from base along a curve
function bristle(base, len, angleDeg, curve = 0.15, w = 2.2, color = '#2a170c', opacity = 0.95) {
  const a = angleDeg * Math.PI / 180;
  const dir = [Math.cos(a), Math.sin(a)];
  const nrm = [-dir[1], dir[0]];
  const mid = [base[0] + dir[0] * len * 0.5 + nrm[0] * len * curve, base[1] + dir[1] * len * 0.5 + nrm[1] * len * curve];
  const tip = [base[0] + dir[0] * len + nrm[0] * len * curve * 1.6, base[1] + dir[1] * len + nrm[1] * len * curve * 1.6];
  return `<path d="${tubePath([base, mid, tip], [w, w * 0.6, w * 0.12], { segs: 6 })}" fill="${color}" opacity="${opacity}"/>`;
}

module.exports = { LIGHT, norm, r2, pt, lerp, rng, tubePath, shadedTube, bristle, blurKey, blurDefs, resetDefs, uid, sampleLine };
