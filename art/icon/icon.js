// Builds the launcher icon SVGs from the fly parts (head, eyes, antennae) so the icon matches the in-game fly.
// ic_launcher_fg.svg: 432x432 transparent adaptive-icon foreground (head inside the central 264px safe zone)
// icon_full.svg     : 512x512 Play Store icon on the same background colour (#F3D9B1, values/colors.xml ic_launcher_bg)
'use strict';
const fs = require('fs');
const path = require('path');
const { build } = require('../fly/fly.js');

const BG = '#F3D9B1';
const SHOW = ['head', 'eye_l', 'eye_r', 'antenna_l', 'antenna_r'];

function flyInner() {
  const svg = build().svg;
  return svg.replace(/^<svg[^>]*>/, '').replace(/<\/svg>\s*$/, '');
}
function headGroup(cx, cy, scale) {
  // head bbox centre in fly space ~ (512, 590)
  return `<style>.part{display:none}${SHOW.map((s) => `#p_${s}`).join(',')}{display:inline}</style>
<g transform="translate(${cx} ${cy}) scale(${scale}) translate(-512 -600)">${flyInner()}</g>`;
}

function writeAll() {
  const dir = __dirname;
  // thorax peeks out behind the head as "shoulders"; clip the bottom so it reads as a portrait
  const fg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 432 432">
<defs><radialGradient id="glow" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#FFF6E4" stop-opacity="0.9"/><stop offset="1" stop-color="#FFF6E4" stop-opacity="0"/></radialGradient>
<filter id="sh" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="8"/></filter></defs>
<ellipse cx="222" cy="312" rx="110" ry="22" fill="#5a4630" opacity="0.25" filter="url(#sh)"/>
${headGroup(216, 216, 0.56)}
</svg>`;
  fs.writeFileSync(path.join(dir, 'ic_launcher_fg.svg'), fg);
  const full = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
<defs>
<radialGradient id="bg" cx="0.3" cy="0.25" r="0.95"><stop offset="0" stop-color="#FFF1DA"/><stop offset="0.55" stop-color="${BG}"/><stop offset="1" stop-color="#E2B884"/></radialGradient>
<filter id="sh" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="12"/></filter>
</defs>
<rect width="512" height="512" fill="url(#bg)"/>
<circle cx="120" cy="96" r="70" fill="#FFFFFF" opacity="0.35" filter="url(#sh)"/>
<ellipse cx="262" cy="392" rx="160" ry="30" fill="#5a4630" opacity="0.28" filter="url(#sh)"/>
${headGroup(256, 252, 0.8)}
</svg>`;
  fs.writeFileSync(path.join(dir, 'icon_full.svg'), full);
}
module.exports = { writeAll };
