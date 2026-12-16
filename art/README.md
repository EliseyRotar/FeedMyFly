# Feed My Fly – art & sound pipeline

All art is authored as code-generated SVG (gradients, blurred soft shading, hexagonal facet geometry,
fractal-noise grain) and rasterized with headless Chromium. All sound is synthesized with numpy.
Nothing is downloaded; see `CREDITS.md`.

## One command

```bash
node art/render.js          # everything (fly, rooms, props, icon, sfx)
node art/render.js fly      # or just one of: fly | rooms | props | icon | sfx
```
Needs Node with `playwright` (Chromium) and Python 3 with `numpy` + `pillow` (WebP support).
Intermediate full-canvas renders go to `art/.build/` (git-ignored).

## Layout

| Source | Output |
|---|---|
| `lib.js` | shared helpers: shaded tubes (legs, antennae), bristles, blur registry, light direction |
| `fly/fly.js` → `fly/fly.svg` | `res/drawable-nodpi/fly_<part>.png` (23 parts, 2x), `fly/manifest.json`, `assets/fly_manifest.json`, `fly/preview.png` |
| `rooms/rooms.js` → `rooms/room_*.svg` | `res/drawable-nodpi/room_{kitchen,bath,bedroom,garden}.webp` (1080x1920, q85) |
| `props/props.js` → `props/*.svg` | `res/drawable-nodpi/prop_<name>.png` (2x) |
| `icon/icon.js` → `icon/*.svg` | `res/drawable-nodpi/ic_launcher_fg.png` (432x432), `art/icon_512.png` |
| `sfx.py` | `res/raw/*.wav` (44.1 kHz 16-bit mono) |
| `pack.py` | cropping, manifest writing, WebP conversion (called by render.js) |

## Fly space & manifest

The fly lives in a 1024x1024 "fly space", front view slightly from above, facing the viewer.
`l`/`r` are the **fly's own** sides, so `*_l` parts are on the viewer's right.
Each part PNG is cropped tightly and rendered at `scale` (2) px per unit; `x,y,w,h` give its placement in
fly-space units. Pivots: wing hinge, coxa (leg upper), knee (leg lower; equals the end of the upper segment),
antenna base, proboscis base (scale along +y from it; the PNG is fully extended, ~0.5 looks retracted),
head at the neck (rotate head, eyes, antennae and proboscis together around it).
`eyes` gives each eye as a rotated ellipse so eyelids can be clipped to it.
Draw parts in ascending `z`; front legs (z 12–13) are above the head so grooming can rub the eyes.

Changing geometry in `fly/fly.js` (`G`) and re-running `node art/render.js fly` regenerates the PNGs and both manifests.

## Style rules
Soft light from the top-left, no black outlines, warm tan/brown cuticle, red eyes, neutral grey shadows.
Rooms keep the top ~12% and bottom ~22% calm for UI and a calm, contrasting lower-middle third where the fly stands
(fly feet around y≈1450 on the 1920 canvas). `prop_odor_puff` is white so code can tint it;
`prop_phone_reel_frame.png` (599x1072 px) has a transparent screen hole at PNG pixels x48 y44 w484 h956,
corner radius 64, for drawing reel content behind the frame.
