#!/usr/bin/env python3
"""Post-processing for the Feed My Fly art pipeline (called by art/render.js).

fly   : crops the full-canvas part renders tightly, writes PNGs + manifest.json
rooms : converts 1080x1920 PNG renders to WebP q85 into res/drawable-nodpi
props : crops prop renders, writes prop_<name>.png
icon  : writes ic_launcher_fg.png and art/icon_512.png
"""
import json, os, shutil, sys
from PIL import Image

ART = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(ART)
TMP = os.path.join(ART, '.build')
NODPI = os.path.join(ROOT, 'app/src/main/res/drawable-nodpi')
ASSETS = os.path.join(ROOT, 'app/src/main/assets')
os.makedirs(NODPI, exist_ok=True)


def alpha_bbox(im, thr=3):
    a = im.getchannel('A').point(lambda v: 255 if v > thr else 0)
    return a.getbbox()


def save_png(im, path):
    im.save(path, optimize=True)


def fly():
    src = os.path.join(TMP, 'fly')
    meta = json.load(open(os.path.join(src, 'parts.json')))
    scale = 2
    margin = 4  # px at 2x
    parts = []
    for p in meta['parts']:
        im = Image.open(os.path.join(src, p['name'] + '.png')).convert('RGBA')
        W, H = im.size
        bb = alpha_bbox(im)
        x0 = max(0, bb[0] - margin); y0 = max(0, bb[1] - margin)
        x1 = min(W, bb[2] + margin); y1 = min(H, bb[3] + margin)
        # align to even pixels so fly-space numbers are whole units
        x0 -= x0 % 2; y0 -= y0 % 2; x1 += x1 % 2; y1 += y1 % 2
        crop = im.crop((x0, y0, x1, y1))
        fname = 'fly_' + p['name']
        save_png(crop, os.path.join(NODPI, fname + '.png'))
        parts.append({'name': p['name'], 'file': fname, 'z': p['z'],
                      'x': x0 // scale, 'y': y0 // scale, 'w': (x1 - x0) // scale, 'h': (y1 - y0) // scale,
                      'pivotX': round(p['pivot'][0], 1), 'pivotY': round(p['pivot'][1], 1)})
    parts.sort(key=lambda q: (q['z'], q['name']))
    man = {'space': 1024, 'scale': scale,
           'notes': 'Coordinates in fly-space units (PNG pixels / scale). l/r = the fly\'s own left/right '
                    '(fly faces the viewer, so l is on screen right). Draw in ascending z. Pivots are rotation '
                    'joints: wing hinge, coxa (leg upper), knee (leg lower = end of upper), antenna base, '
                    'proboscis base (scale along +y from it), head at neck.',
           'parts': parts,
           'eyes': {k: {kk: round(vv, 2) for kk, vv in v.items()} for k, v in meta['eyes'].items()}}
    with open(os.path.join(ART, 'fly/manifest.json'), 'w') as f:
        json.dump(man, f, indent=1)
    os.makedirs(ASSETS, exist_ok=True)
    shutil.copy(os.path.join(ART, 'fly/manifest.json'), os.path.join(ASSETS, 'fly_manifest.json'))
    # reassemble from the cropped parts as a self-check of the manifest
    neutral = assemble(parts, {'proboscis': 0.5})
    neutral.resize((1024, 1024), Image.LANCZOS).save(os.path.join(ART, 'fly/preview.png'))
    print('fly: %d parts' % len(parts))


def assemble(parts, prob_scale=None, scale=2):
    """Re-assemble the fly from cropped parts exactly as the app would (manifest self-check)."""
    canvas = Image.new('RGBA', (1024 * scale, 1024 * scale), (0, 0, 0, 0))
    for q in parts:
        im = Image.open(os.path.join(NODPI, q['file'] + '.png'))
        x, y = q['x'] * scale, q['y'] * scale
        k = (prob_scale or {}).get(q['name'])
        if k:
            py = q['pivotY'] * scale
            h = max(1, int(im.height * k))
            im = im.resize((im.width, h), Image.LANCZOS)
            y = int(py + (y - py) * k)
        canvas.alpha_composite(im, (int(x), int(y)))
    return canvas


def rooms():
    src = os.path.join(TMP, 'rooms')
    for f in sorted(os.listdir(src)):
        if not f.endswith('.png'):
            continue
        im = Image.open(os.path.join(src, f)).convert('RGB')
        name = f[:-4]
        im.save(os.path.join(NODPI, name + '.webp'), 'WEBP', quality=85, method=6)
        print('room', name)


def props():
    src = os.path.join(TMP, 'props')
    for f in sorted(os.listdir(src)):
        if not f.endswith('.png'):
            continue
        im = Image.open(os.path.join(src, f)).convert('RGBA')
        bb = alpha_bbox(im, 1)
        m = 6
        bb = (max(0, bb[0] - m), max(0, bb[1] - m), min(im.width, bb[2] + m), min(im.height, bb[3] + m))
        im = im.crop(bb)
        save_png(im, os.path.join(NODPI, 'prop_' + f))
        print('prop', f, im.size)


def icon():
    src = os.path.join(TMP, 'icon')
    fg = Image.open(os.path.join(src, 'ic_launcher_fg.png')).convert('RGBA')
    save_png(fg, os.path.join(NODPI, 'ic_launcher_fg.png'))
    full = Image.open(os.path.join(src, 'icon_full.png')).convert('RGB')
    full.save(os.path.join(ART, 'icon_512.png'))
    print('icon ok')


if __name__ == '__main__':
    {'fly': fly, 'rooms': rooms, 'props': props, 'icon': icon}[sys.argv[1]]()
