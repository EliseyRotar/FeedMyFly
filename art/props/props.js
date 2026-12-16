// Generates the prop SVGs (art/props/*.svg). Rendered at 2x by art/render.js -> prop_<name>.png.
// Same palette/light as the fly: soft light from the top-left, no hard black outlines.
'use strict';
const fs = require('fs');
const path = require('path');
const { rng, r2 } = require('../lib');

function svg(w, h, body, blurs = [1, 2, 3, 4, 6, 8, 12, 16, 24]) {
  const f = blurs.map((b) => `<filter id="f${String(b).replace('.', '_')}" filterUnits="userSpaceOnUse" x="-200" y="-200" width="${w + 400}" height="${h + 400}"><feGaussianBlur stdDeviation="${b}"/></filter>`).join('');
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${w} ${h}"><defs>${f}
<filter id="grainP" filterUnits="userSpaceOnUse" x="0" y="0" width="${w}" height="${h}"><feTurbulence type="fractalNoise" baseFrequency="0.9" numOctaves="2" seed="3"/><feColorMatrix type="matrix" values="0 0 0 0 0.3  0 0 0 0 0.2  0 0 0 0 0.1  0 0 0 -1.8 1.0"/><feComposite in2="SourceGraphic" operator="in"/></filter>
</defs>${body}</svg>`;
}
const F = (b) => `filter="url(#f${String(b).replace('.', '_')})"`;

const P = {};

P.food_sugar = () => svg(220, 220, `
<linearGradient id="sT" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#EEF0F4"/></linearGradient>
<linearGradient id="sL" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#F4F2EE"/><stop offset="1" stop-color="#DCDCE2"/></linearGradient>
<linearGradient id="sR" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#C9CBD6"/><stop offset="1" stop-color="#AEB1C0"/></linearGradient>
<ellipse cx="112" cy="190" rx="84" ry="16" fill="#2E2B28" opacity="0.25" ${F(6)}/>
<path d="M30,70 L110,40 L190,70 L110,100 Z" fill="url(#sT)"/>
<path d="M30,70 L110,100 L110,195 L32,162 Z" fill="url(#sL)"/>
<path d="M110,100 L190,70 L188,162 L110,195 Z" fill="url(#sR)"/>
<g clip-path="url(#none)">
${(() => { const R = rng(5); let o = ''; for (let i = 0; i < 140; i++) { const face = R(); let x, y; if (face < 0.33) { const u = R(), v = R(); x = 30 + u * 80 + v * 80; y = 70 - u * 30 + v * 30; } else if (face < 0.66) { const u = R(), v = R(); x = 32 + u * 78; y = 70 + u * 30 + v * 92; } else { const u = R(), v = R(); x = 110 + u * 78; y = 100 - u * 30 + v * 92; } o += `<rect x="${r2(x)}" y="${r2(y)}" width="${r2(2 + R() * 4)}" height="${r2(2 + R() * 4)}" fill="${R() < 0.5 ? '#FFFFFF' : '#C7CCDA'}" opacity="${r2(0.4 + R() * 0.5)}" transform="rotate(${r2(R() * 90)} ${r2(x)} ${r2(y)})"/>`; } return o; })()}
</g>
<path d="M34,70 L110,42 L186,70" stroke="#FFFFFF" stroke-width="4" fill="none" stroke-linejoin="round" opacity="0.9" ${F(1)}/>
<path d="M110,100 L110,194" stroke="#FFFFFF" stroke-width="3" opacity="0.7" ${F(1)}/>
<circle cx="60" cy="40" r="5" fill="#FFFFFF" opacity="0.9" ${F(1)}/><circle cx="168" cy="30" r="3.5" fill="#FFFFFF" opacity="0.8"/><circle cx="196" cy="120" r="3" fill="#FFFFFF" opacity="0.8"/>`);

P.food_banana = () => svg(240, 220, `
<radialGradient id="bF" cx="0.42" cy="0.4" r="0.6"><stop offset="0" stop-color="#FFF6D2"/><stop offset="0.7" stop-color="#FBE6A6"/><stop offset="1" stop-color="#EFCB76"/></radialGradient>
<ellipse cx="122" cy="186" rx="92" ry="18" fill="#2E2B28" opacity="0.25" ${F(6)}/>
<ellipse cx="120" cy="128" rx="96" ry="60" fill="#D8A84A"/>
<ellipse cx="120" cy="120" rx="96" ry="60" fill="#F3D27A"/>
<ellipse cx="120" cy="108" rx="96" ry="58" fill="#E6C25E"/>
<ellipse cx="120" cy="104" rx="88" ry="52" fill="url(#bF)"/>
<ellipse cx="120" cy="104" rx="88" ry="52" fill="none" stroke="#F7E3A2" stroke-width="6" opacity="0.8"/>
<ellipse cx="120" cy="104" rx="30" ry="18" fill="#EED596" opacity="0.8" ${F(3)}/>
${[0, 1, 2].map((i) => { const a = i * 120 - 90; const x = 120 + Math.cos(a * Math.PI / 180) * 14, y = 104 + Math.sin(a * Math.PI / 180) * 8.5; return `<ellipse cx="${r2(x)}" cy="${r2(y)}" rx="5" ry="3" fill="#7A5A2A" opacity="0.75"/>`; }).join('')}
${Array.from({ length: 10 }, (_, i) => { const a = i * 36; return `<path d="M120,104 L${r2(120 + Math.cos(a * Math.PI / 180) * 70)},${r2(104 + Math.sin(a * Math.PI / 180) * 41)}" stroke="#E9C978" stroke-width="2" opacity="0.5"/>`; }).join('')}
<ellipse cx="88" cy="80" rx="40" ry="14" fill="#FFFFFF" opacity="0.55" ${F(6)}/>`);

P.food_apple = () => svg(260, 220, `
<linearGradient id="aF" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFF8E4"/><stop offset="1" stop-color="#F3E0B4"/></linearGradient>
<linearGradient id="aS" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#E0473A"/><stop offset="0.5" stop-color="#C62D2D"/><stop offset="1" stop-color="#8E1C22"/></linearGradient>
<ellipse cx="132" cy="188" rx="104" ry="18" fill="#2E2B28" opacity="0.25" ${F(6)}/>
<path d="M20,110 C20,60 80,40 130,52 C180,40 240,60 240,110 L240,128 C240,150 200,176 130,176 C60,176 20,150 20,128 Z" fill="url(#aS)"/>
<path d="M20,110 C20,60 80,40 130,52 C180,40 240,60 240,110 C240,136 200,160 130,160 C60,160 20,136 20,110 Z" fill="url(#aF)"/>
<path d="M30,112 C30,70 84,52 130,62 C176,52 230,70 230,112" stroke="#9BC96A" stroke-width="5" fill="none" opacity="0.6" ${F(1)}/>
<path d="M130,74 C104,82 96,120 130,140 C164,120 156,82 130,74 Z" fill="#EFD9A6" opacity="0.9" ${F(2)}/>
<ellipse cx="118" cy="106" rx="6" ry="11" fill="#5A3218" transform="rotate(-20 118 106)"/><ellipse cx="142" cy="106" rx="6" ry="11" fill="#5A3218" transform="rotate(20 142 106)"/>
<ellipse cx="116" cy="102" rx="2" ry="4" fill="#C58A5A" transform="rotate(-20 116 102)"/><ellipse cx="140" cy="102" rx="2" ry="4" fill="#C58A5A" transform="rotate(20 140 102)"/>
<ellipse cx="70" cy="84" rx="34" ry="12" fill="#FFFFFF" opacity="0.6" ${F(6)}/>
<path d="M40,140 C80,168 190,168 224,136" stroke="#FFB0A0" stroke-width="4" fill="none" opacity="0.6" ${F(1)}/>`);

P.food_bitter = () => svg(220, 230, `
<radialGradient id="cB" cx="0.35" cy="0.3" r="0.8"><stop offset="0" stop-color="#8A5A3A"/><stop offset="0.5" stop-color="#5A3520"/><stop offset="1" stop-color="#2E1A10"/></radialGradient>
<ellipse cx="112" cy="204" rx="78" ry="16" fill="#2E2B28" opacity="0.3" ${F(6)}/>
<ellipse cx="110" cy="112" rx="78" ry="94" fill="url(#cB)" transform="rotate(-18 110 112)"/>
<path d="M78,34 C126,70 70,130 132,194" stroke="#1E100A" stroke-width="12" fill="none" stroke-linecap="round" ${F(2)}/>
<path d="M84,36 C130,72 76,130 138,190" stroke="#A8754E" stroke-width="3" fill="none" stroke-linecap="round" opacity="0.6" transform="translate(6,0)"/>
<ellipse cx="74" cy="72" rx="22" ry="36" fill="#E8B48A" opacity="0.35" transform="rotate(-18 74 72)" ${F(6)}/>
<ellipse cx="68" cy="62" rx="7" ry="12" fill="#FFF0DC" opacity="0.7" transform="rotate(-18 68 62)" ${F(2)}/>
<rect width="220" height="230" fill="#000" opacity="0.08" filter="url(#grainP)"/>
<!-- yucky stink wisps -->
${[[60, 0], [110, -10], [158, 4]].map(([x, d], i) => `<path d="M${x},${30 + d} c-10,-12 10,-20 0,-32" stroke="#8FAF4A" stroke-width="5" fill="none" stroke-linecap="round" opacity="${0.75 - i * 0.1}" ${F(1)}/>`).join('')}`);

P.drop_water = () => svg(160, 220, `
<radialGradient id="dW" cx="0.38" cy="0.6" r="0.6"><stop offset="0" stop-color="#E9FAFF" stop-opacity="0.9"/><stop offset="0.6" stop-color="#8FD6F2" stop-opacity="0.75"/><stop offset="1" stop-color="#3E9ACB" stop-opacity="0.9"/></radialGradient>
<ellipse cx="82" cy="200" rx="52" ry="10" fill="#2E5E78" opacity="0.25" ${F(4)}/>
<path d="M80,14 C96,60 140,96 140,140 C140,176 114,200 80,200 C46,200 20,176 20,140 C20,96 64,60 80,14 Z" fill="url(#dW)"/>
<path d="M80,14 C96,60 140,96 140,140 C140,176 114,200 80,200 C46,200 20,176 20,140 C20,96 64,60 80,14 Z" fill="none" stroke="#2F86B8" stroke-width="3" opacity="0.4"/>
<path d="M44,128 C44,104 58,86 70,72" stroke="#FFFFFF" stroke-width="10" fill="none" stroke-linecap="round" opacity="0.85" ${F(2)}/>
<ellipse cx="104" cy="170" rx="18" ry="10" fill="#FFFFFF" opacity="0.5" ${F(4)}/>`);

P.bath_bubble = () => svg(200, 200, `
<radialGradient id="bb" cx="0.5" cy="0.5" r="0.5"><stop offset="0.7" stop-color="#FFFFFF" stop-opacity="0.04"/><stop offset="0.92" stop-color="#D8F2FF" stop-opacity="0.35"/><stop offset="1" stop-color="#FFFFFF" stop-opacity="0.85"/></radialGradient>
<linearGradient id="bi" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#9FE6FF"/><stop offset="0.35" stop-color="#FFB8E8"/><stop offset="0.65" stop-color="#FFE9A0"/><stop offset="1" stop-color="#A8FFC8"/></linearGradient>
<circle cx="100" cy="100" r="90" fill="url(#bb)"/>
<circle cx="100" cy="100" r="86" fill="none" stroke="url(#bi)" stroke-width="7" opacity="0.55" ${F(2)}/>
<ellipse cx="66" cy="58" rx="24" ry="13" fill="#FFFFFF" opacity="0.9" transform="rotate(-35 66 58)" ${F(1)}/>
<circle cx="96" cy="44" r="5" fill="#FFFFFF" opacity="0.8"/>
<path d="M150,140 A64,64 0 0 1 110,172" stroke="#FFFFFF" stroke-width="5" fill="none" stroke-linecap="round" opacity="0.6" ${F(1)}/>`);

P.bath_sponge = () => svg(260, 220, `
<linearGradient id="spT" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFE38A"/><stop offset="1" stop-color="#F6C94C"/></linearGradient>
<linearGradient id="spS" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#E8B23A"/><stop offset="1" stop-color="#C98E22"/></linearGradient>
<ellipse cx="132" cy="196" rx="110" ry="16" fill="#2E2B28" opacity="0.25" ${F(6)}/>
<path d="M24,86 C24,62 40,52 70,52 L196,52 C222,52 236,64 236,86 L236,150 C236,176 220,186 196,186 L64,186 C40,186 24,176 24,150 Z" fill="url(#spS)"/>
<path d="M24,86 C24,62 40,52 70,52 L196,52 C222,52 236,64 236,86 C236,108 222,116 196,116 L64,116 C40,116 24,108 24,86 Z" fill="url(#spT)"/>
<path d="M24,120 L236,120 L236,124 L24,124 Z" fill="#6FBF73" opacity="0.0"/>
${(() => { const R = rng(9); let o = ''; for (let i = 0; i < 70; i++) { const top = R() < 0.55; const x = 36 + R() * 190; const y = top ? 62 + R() * 46 : 124 + R() * 54; const rx = 2 + R() * 6, ry = rx * (top ? 0.55 : 0.9); o += `<ellipse cx="${r2(x)}" cy="${r2(y)}" rx="${r2(rx)}" ry="${r2(ry)}" fill="#B07A16" opacity="${r2(0.35 + R() * 0.4)}"/><ellipse cx="${r2(x - rx * 0.2)}" cy="${r2(y + ry * 0.4)}" rx="${r2(rx * 0.7)}" ry="${r2(ry * 0.4)}" fill="#FFF1B8" opacity="0.35"/>`; } return o; })()}
<ellipse cx="90" cy="72" rx="60" ry="12" fill="#FFFFFF" opacity="0.45" ${F(6)}/>
${[[200, 46, 16], [222, 70, 10], [40, 50, 12]].map(([x, y, r]) => `<circle cx="${x}" cy="${y}" r="${r}" fill="#FFFFFF" opacity="0.35"/><circle cx="${x}" cy="${y}" r="${r}" fill="none" stroke="#FFFFFF" stroke-width="2" opacity="0.8"/><circle cx="${x - r * 0.35}" cy="${y - r * 0.35}" r="${r * 0.25}" fill="#FFFFFF"/>`).join('')}`);

P.bed_matchbox = () => svg(440, 260, `
<linearGradient id="mbW" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F3E6C6"/><stop offset="1" stop-color="#D6C29A"/></linearGradient>
<linearGradient id="mbR" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#D9574A"/><stop offset="1" stop-color="#A63A30"/></linearGradient>
<linearGradient id="lf" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#8FD06A"/><stop offset="1" stop-color="#3F8A3A"/></linearGradient>
<ellipse cx="222" cy="236" rx="200" ry="18" fill="#141020" opacity="0.35" ${F(8)}/>
<!-- drawer inside -->
<path d="M30,126 L410,126 L398,74 L42,74 Z" fill="#B49A70"/>
<path d="M42,74 L398,74 L400,96 L40,96 Z" fill="#8E7754" opacity="0.6"/>
<!-- cotton-ball pillow -->
<g ${F(1)}><ellipse cx="96" cy="94" rx="58" ry="30" fill="#FFFFFF"/><ellipse cx="80" cy="84" rx="30" ry="16" fill="#FFFFFF"/><ellipse cx="110" cy="104" rx="40" ry="14" fill="#DDE2EE"/></g>
<!-- leaf blanket -->
<path d="M130,104 C190,40 340,36 410,96 C350,132 200,136 130,104 Z" fill="url(#lf)"/>
<path d="M136,104 C220,86 320,84 404,96" stroke="#C8EE98" stroke-width="5" fill="none" opacity="0.9"/>
${[180, 230, 280, 330, 375].map((x, i) => `<path d="M${x},${94 - i * 0.4} Q${x + 18},${76} ${x + 34},${62 + i * 2}" stroke="#B4E084" stroke-width="2.5" fill="none" opacity="0.7"/><path d="M${x},${96} Q${x + 18},${108} ${x + 30},${118 - i}" stroke="#B4E084" stroke-width="2.5" fill="none" opacity="0.6"/>`).join('')}
<ellipse cx="230" cy="68" rx="60" ry="10" fill="#FFFFFF" opacity="0.4" ${F(4)}/>
<!-- drawer front wall -->
<path d="M30,126 L410,126 L410,214 C410,220 404,224 398,224 L42,224 C36,224 30,220 30,214 Z" fill="url(#mbW)"/>
<path d="M30,126 L410,126" stroke="#FFFFFF" stroke-width="5" opacity="0.9"/>
<!-- label -->
<rect x="70" y="142" width="300" height="66" rx="10" fill="url(#mbR)"/>
<rect x="78" y="149" width="284" height="52" rx="7" fill="none" stroke="#F6D9A6" stroke-width="3" opacity="0.8"/>
<g transform="translate(220 175) scale(0.75)">
  <path d="M-10,-22 C10,-12 14,8 0,22 C-14,8 -18,-8 -10,-22 Z" fill="#FFC24A"/>
  <path d="M-4,-6 C4,-2 6,8 0,14 C-6,8 -8,0 -4,-6 Z" fill="#FFF2C0"/>
  <rect x="-3" y="18" width="6" height="24" rx="2" fill="#F6D9A6" opacity="0"/>
</g>
${[-1, 1].map((s) => `<g transform="translate(${220 + s * 92} 175)"><circle r="4" fill="#F6D9A6"/><circle r="10" fill="none" stroke="#F6D9A6" stroke-width="2" opacity="0.6"/></g>`).join('')}
<rect x="30" y="126" width="380" height="98" rx="6" fill="#000" opacity="0.06" filter="url(#grainP)"/>
<path d="M410,134 L410,214 C410,220 404,224 398,224 L300,224" stroke="#8E7754" stroke-width="10" fill="none" opacity="0.4" ${F(4)}/>`);

P.odor_puff = () => svg(300, 240, `
<radialGradient id="op" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#FFFFFF" stop-opacity="0.85"/><stop offset="0.6" stop-color="#FFFFFF" stop-opacity="0.45"/><stop offset="1" stop-color="#FFFFFF" stop-opacity="0"/></radialGradient>
<g ${F(6)}>
${[[100, 130, 70], [160, 110, 80], [210, 140, 60], [140, 160, 56], [80, 90, 40], [230, 90, 38]].map(([x, y, r]) => `<circle cx="${x}" cy="${y}" r="${r}" fill="url(#op)"/>`).join('')}
</g>
${[[120, 96, 20], [180, 80, 14], [200, 150, 10]].map(([x, y, r]) => `<circle cx="${x}" cy="${y}" r="${r}" fill="#FFFFFF" opacity="0.35" ${F(4)}/>`).join('')}
<path d="M60,150 C90,120 120,170 150,140 C180,110 210,160 240,130" stroke="#FFFFFF" stroke-width="5" fill="none" stroke-linecap="round" opacity="0.6" ${F(2)}/>`);

P.hand_shadow = () => svg(420, 520, `
<g ${F(16)} opacity="0.75">
  <path d="M120,520 C100,420 70,360 60,300 C52,250 90,240 104,280 L130,340 L118,150 C114,112 158,108 162,148 L176,300 L182,96 C184,56 232,56 232,98 L230,296 L252,118 C258,78 304,84 300,126 L282,310 L320,190 C332,154 374,166 364,204 L322,370 C306,430 290,470 290,520 Z" fill="#1A1614"/>
</g>
<g ${F(24)} opacity="0.35"><ellipse cx="210" cy="330" rx="190" ry="240" fill="#1A1614"/></g>`);

P.swatter = () => svg(260, 520, `
<linearGradient id="sw" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#7FD6E8"/><stop offset="1" stop-color="#3FA0C8"/></linearGradient>
<linearGradient id="swh" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#FFC24A"/><stop offset="1" stop-color="#E0962A"/></linearGradient>
<pattern id="mesh" width="16" height="16" patternUnits="userSpaceOnUse"><rect width="16" height="16" fill="none"/><circle cx="8" cy="8" r="4.2" fill="#2C7FA6" opacity="0.55"/></pattern>
<ellipse cx="140" cy="508" rx="40" ry="8" fill="#2E2B28" opacity="0.2" ${F(4)}/>
<rect x="116" y="220" width="28" height="290" rx="14" fill="url(#swh)"/>
<rect x="122" y="230" width="7" height="260" rx="3.5" fill="#FFF0C8" opacity="0.7" ${F(1)}/>
<circle cx="130" cy="484" r="7" fill="#B8741C" opacity="0.6"/>
<rect x="20" y="16" width="220" height="230" rx="56" fill="url(#sw)"/>
<rect x="34" y="30" width="192" height="202" rx="44" fill="url(#mesh)"/>
<rect x="20" y="16" width="220" height="230" rx="56" fill="none" stroke="#2C7FA6" stroke-width="6" opacity="0.5"/>
<rect x="34" y="30" width="110" height="40" rx="20" fill="#FFFFFF" opacity="0.45" ${F(6)}/>
<!-- friendly: a little heart cut-out -->
<path d="M130,170 C104,150 100,124 118,118 C126,115 130,122 130,126 C130,122 134,115 142,118 C160,124 156,150 130,170 Z" fill="#FFFFFF" opacity="0.8"/>`);

P.star_spark = () => svg(160, 160, `
<radialGradient id="sg" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#FFF6C8" stop-opacity="0.9"/><stop offset="1" stop-color="#FFD24A" stop-opacity="0"/></radialGradient>
<circle cx="80" cy="80" r="76" fill="url(#sg)"/>
<path d="M80,10 C86,60 100,74 150,80 C100,86 86,100 80,150 C74,100 60,86 10,80 C60,74 74,60 80,10 Z" fill="#FFE070"/>
<path d="M80,28 C84,64 96,76 132,80 C96,84 84,96 80,132 C76,96 64,84 28,80 C64,76 76,64 80,28 Z" fill="#FFF8D8"/>
<circle cx="80" cy="80" r="9" fill="#FFFFFF"/>`);

P.phone_reel_frame = () => svg(300, 540, `
<linearGradient id="ph" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#5B5F86"/><stop offset="1" stop-color="#2E3050"/></linearGradient>
<linearGradient id="phr" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#FF9EC4"/><stop offset="1" stop-color="#9C8CFF"/></linearGradient>
<rect x="18" y="22" width="270" height="510" rx="44" fill="#141428" opacity="0.3" ${F(8)} mask="url(#scr)"/>
<mask id="scr" maskUnits="userSpaceOnUse" x="0" y="0" width="300" height="540"><rect width="300" height="540" fill="#fff"/><rect x="24" y="26" width="242" height="478" rx="32" fill="#000"/></mask>
<rect x="10" y="10" width="270" height="510" rx="44" fill="url(#ph)" mask="url(#scr)"/>
<rect x="10" y="10" width="270" height="510" rx="44" fill="none" stroke="url(#phr)" stroke-width="6"/>
<!-- the screen (x24 y26 w242 h478 r32 in 1x units) is a transparent hole: code draws the reel content behind the frame -->
<rect x="24" y="26" width="242" height="478" rx="32" fill="none" stroke="#000" stroke-width="3" opacity="0.5"/>
<rect x="112" y="36" width="66" height="16" rx="8" fill="#20203A"/>
<circle cx="164" cy="44" r="4" fill="#3A3A66"/>
<path d="M40,40 C80,30 140,30 200,40" stroke="#FFFFFF" stroke-width="10" fill="none" opacity="0.10" stroke-linecap="round" ${F(3)}/>
<rect x="6" y="120" width="6" height="56" rx="3" fill="#8F86D8"/>
<rect x="278" y="150" width="6" height="80" rx="3" fill="#8F86D8"/>
<!-- reels-style UI: heart, comment, share -->
<g opacity="0.9">
<path d="M238,330 C222,318 218,304 228,300 C233,298 238,302 238,305 C238,302 243,298 248,300 C258,304 254,318 238,330 Z" fill="#FF6B8F"/>
<rect x="226" y="350" width="24" height="18" rx="6" fill="#FFFFFF" opacity="0.85"/><path d="M232,368 L230,376 L240,368 Z" fill="#FFFFFF" opacity="0.85"/>
<path d="M228,400 L248,392 L240,412 L238,402 Z" fill="#FFFFFF" opacity="0.85"/>
<rect x="44" y="462" width="120" height="10" rx="5" fill="#FFFFFF" opacity="0.7"/>
<rect x="44" y="478" width="80" height="8" rx="4" fill="#FFFFFF" opacity="0.45"/>
<circle cx="56" cy="440" r="12" fill="url(#phr)"/>
</g>`);

function writeAll() {
  for (const [name, fn] of Object.entries(P)) fs.writeFileSync(path.join(__dirname, name + '.svg'), fn());
}
module.exports = { writeAll };
