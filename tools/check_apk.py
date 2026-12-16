#!/usr/bin/env python3
"""Fail if the resource shrinker has eaten the artwork or the sounds.

R8 cannot see drawables that the app resolves by name at runtime, so a release
build silently shipped an invisible fly once. res/raw/keep.xml fixes it; this is
the guard that stops it coming back.
"""
import sys
import zipfile

apk = sys.argv[1]
with zipfile.ZipFile(apk) as z:
    images = sum(
        i.file_size
        for i in z.infolist()
        if i.filename.startswith("res/") and i.filename.endswith((".png", ".webp"))
    )
    wavs = sum(1 for n in z.namelist() if n.endswith(".wav"))
    assets = {n for n in z.namelist() if n.startswith("assets/")}

print(f"{apk}: {images} image bytes, {wavs} wavs, {len(assets)} assets")

problems = []
if images < 3_000_000:
    problems.append("the resource shrinker stripped the artwork")
if wavs < 10:
    problems.append("the resource shrinker stripped the sounds")
for needed in ("assets/connectome.json", "assets/fly_manifest.json"):
    if needed not in assets:
        problems.append(f"{needed} is missing")

if problems:
    sys.exit("; ".join(problems))
