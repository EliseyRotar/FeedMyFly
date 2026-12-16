#!/usr/bin/env node
// Feed My Fly asset pipeline. Usage:  node art/render.js [fly|rooms|props|icon|sfx|all]
// Renders SVG sources with headless Chromium (Playwright), then crops/packs with Python (art/pack.py).
'use strict';
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const { chromium } = require('playwright');

const ART = __dirname;
const ROOT = path.resolve(ART, '..');
const TMP = path.join(ART, '.build');
const RES = path.join(ROOT, 'app/src/main/res');
fs.mkdirSync(TMP, { recursive: true });

const what = process.argv[2] || 'all';
const want = (k) => what === 'all' || what === k;

async function shot(page, svg, w, h, out, scale) {
  await page.setViewportSize({ width: w, height: h });
  await page.setContent(`<!doctype html><html><head><style>html,body{margin:0;background:transparent}svg{display:block}</style></head><body>${svg}</body></html>`);
  await page.waitForTimeout(50);
  await page.screenshot({ path: out, omitBackground: true, clip: { x: 0, y: 0, width: w, height: h } });
}

async function renderFly(browser) {
  delete require.cache[require.resolve('./fly/fly.js')];
  delete require.cache[require.resolve('./lib.js')];
  const fly = require('./fly/fly.js').build();
  fs.writeFileSync(path.join(ART, 'fly/fly.svg'), fly.svg);
  const ctx = await browser.newContext({ deviceScaleFactor: 2 });
  const page = await ctx.newPage();
  const dir = path.join(TMP, 'fly');
  fs.mkdirSync(dir, { recursive: true });
  for (const p of fly.parts) {
    const css = `<style>.part{display:none}#p_${p.name}{display:inline}</style>`;
    await shot(page, css + fly.svg, 1024, 1024, path.join(dir, `${p.name}.png`));
  }
  await ctx.close();
  fs.writeFileSync(path.join(dir, 'parts.json'), JSON.stringify({ parts: fly.parts, eyes: fly.eyes }, null, 1));
  execFileSync('python3', [path.join(ART, 'pack.py'), 'fly'], { stdio: 'inherit' });
}

async function renderSvgDir(browser, sub, scale) {
  const srcDir = path.join(ART, sub);
  const out = path.join(TMP, sub);
  fs.mkdirSync(out, { recursive: true });
  const ctx = await browser.newContext({ deviceScaleFactor: scale });
  const page = await ctx.newPage();
  for (const f of fs.readdirSync(srcDir).filter((f) => f.endsWith('.svg')).sort()) {
    const svg = fs.readFileSync(path.join(srcDir, f), 'utf8');
    const m = svg.match(/viewBox="0 0 ([\d.]+) ([\d.]+)"/);
    const w = Math.round(+m[1]), h = Math.round(+m[2]);
    await shot(page, svg.replace(/<svg /, `<svg width="${w}" height="${h}" `), w, h, path.join(out, f.replace('.svg', '.png')));
    console.log(`rendered ${sub}/${f}`);
  }
  await ctx.close();
}

(async () => {
  if (['fly', 'rooms', 'props', 'icon', 'all'].includes(what)) {
    // generated SVG sources (rooms/props/icon are built by small JS generators so they share the palette)
    if (want('rooms')) require('./rooms/rooms.js').writeAll();
    if (want('props')) require('./props/props.js').writeAll();
    const browser = await chromium.launch();
    if (want('fly')) await renderFly(browser);
    if (want('rooms')) { await renderSvgDir(browser, 'rooms', 1); execFileSync('python3', [path.join(ART, 'pack.py'), 'rooms'], { stdio: 'inherit' }); }
    if (want('props')) { await renderSvgDir(browser, 'props', 2); execFileSync('python3', [path.join(ART, 'pack.py'), 'props'], { stdio: 'inherit' }); }
    if (want('icon')) {
      require('./icon/icon.js').writeAll();
      await renderSvgDir(browser, 'icon', 1);
      execFileSync('python3', [path.join(ART, 'pack.py'), 'icon'], { stdio: 'inherit' });
    }
    await browser.close();
  }
  if (want('sfx')) execFileSync('python3', [path.join(ART, 'sfx.py')], { stdio: 'inherit' });
})().catch((e) => { console.error(e); process.exit(1); });
