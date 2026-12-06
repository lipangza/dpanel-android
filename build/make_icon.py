#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Generate Android image assets from the original dPanel logo.

Source: docs/dpanel-logo-original.png (downloaded from donknap/dpanel).
Outputs:
  - app/src/main/res/drawable/ic_launcher.png   launcher icon, white background
  - app/src/main/res/drawable/ic_dpanel_logo.png in-app logo, transparent background
"""
import os
from PIL import Image

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(BASE, "docs", "dpanel-logo-original.png")
OUT = os.path.join(BASE, "app", "src", "main", "res", "drawable")

os.makedirs(OUT, exist_ok=True)
src = Image.open(SRC).convert("RGBA")

# Launcher icon: contain the whole logo in a 192x192 white square.
icon = Image.new("RGBA", (192, 192), (255, 255, 255, 255))
logo = src.copy()
logo.thumbnail((164, 164), Image.LANCZOS)
icon.alpha_composite(logo, ((192 - logo.width) // 2, (192 - logo.height) // 2))
icon_path = os.path.join(OUT, "ic_launcher.png")
icon.convert("RGB").save(icon_path, "PNG")

# In-app logo: turn the white background transparent with a soft edge.
transparent = Image.new("RGBA", src.size, (0, 0, 0, 0))
src_px = src.load()
dst_px = transparent.load()
for y in range(src.height):
    for x in range(src.width):
        r, g, b, a = src_px[x, y]
        if r > 200 and g > 200 and b > 200:
            lo = min(r, g, b)
            alpha = int(255 * (255 - lo) / 55.0) if lo < 255 else 0
            dst_px[x, y] = (r, g, b, max(0, min(255, alpha)))
        else:
            dst_px[x, y] = (r, g, b, a)

# Trim transparent padding so the dolphin fills more of the ImageView.
bbox = transparent.getbbox()
if bbox:
    transparent = transparent.crop(bbox)
transparent.thumbnail((160, 160), Image.LANCZOS)
logo_path = os.path.join(OUT, "ic_dpanel_logo.png")
transparent.save(logo_path, "PNG")

print("generated %s (192x192)" % icon_path)
print("generated %s (%dx%d, transparent)" % (logo_path, transparent.width, transparent.height))
