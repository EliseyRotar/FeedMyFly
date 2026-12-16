#!/usr/bin/env python3
"""Write the update.json that installed copies of the app poll on launch.

Shipped next to the APK on the same GitHub release, so the app can ask for
`releases/latest/download/update.json` and never touch the rate-limited API.
"""
import argparse
import json
import os

p = argparse.ArgumentParser()
p.add_argument("--apk", required=True)
p.add_argument("--repo", required=True, help="owner/name")
p.add_argument("--tag", required=True, help="the release tag, e.g. v2.1.0")
p.add_argument("--version", required=True, help='"<versionCode> <versionName>"')
p.add_argument("--notes", default="")
p.add_argument("--out", required=True)
a = p.parse_args()

code, name = a.version.split()
apk_name = os.path.basename(a.apk)

manifest = {
    "versionCode": int(code),
    "versionName": name,
    "apkUrl": f"https://github.com/{a.repo}/releases/download/{a.tag}/{apk_name}",
    "sizeBytes": os.path.getsize(a.apk),
    "notes": a.notes,
}

with open(a.out, "w") as f:
    json.dump(manifest, f, indent=2)
    f.write("\n")
