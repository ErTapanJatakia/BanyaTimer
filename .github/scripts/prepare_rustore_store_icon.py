#!/usr/bin/env python3
"""Create the RuStore 512x512 icon from the repository's original BanyaTimer logo.

The source logo is never modified. The output is an RGB PNG with an opaque,
fully filled background, sized and compressed for the RuStore listing.
"""
from pathlib import Path
from PIL import Image, ImageOps
import hashlib
import statistics

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "assets/branding/BanyaTimer_Logo.png"
OUTPUT = ROOT / "assets/branding/BanyaTimer_RuStore_Icon_512.png"
SIZE = (512, 512)
MAX_BYTES = 3 * 1024 * 1024

if not SOURCE.is_file():
    raise SystemExit(f"Source logo not found: {SOURCE}")

with Image.open(SOURCE) as opened:
    source = ImageOps.exif_transpose(opened).convert("RGBA")

if source.width < 512 or source.height < 512:
    raise SystemExit(f"Source logo is too small: {source.width}x{source.height}")

# Derive an unobtrusive opaque canvas colour from the original logo's corners.
corners = [
    source.getpixel((0, 0)),
    source.getpixel((source.width - 1, 0)),
    source.getpixel((0, source.height - 1)),
    source.getpixel((source.width - 1, source.height - 1)),
]
opaque = [pixel[:3] for pixel in corners if pixel[3] >= 250]
if opaque:
    background = tuple(round(statistics.median(channel)) for channel in zip(*opaque))
else:
    background = (255, 255, 255)

canvas = Image.new("RGB", SIZE, background)
contained = ImageOps.contain(source, SIZE, method=Image.Resampling.LANCZOS)
layer = Image.new("RGBA", SIZE, (*background, 255))
x = (SIZE[0] - contained.width) // 2
y = (SIZE[1] - contained.height) // 2
layer.alpha_composite(contained, (x, y))
result = layer.convert("RGB")
result.save(OUTPUT, format="PNG", optimize=True, compress_level=9)

with Image.open(OUTPUT) as check:
    if check.size != SIZE or check.mode != "RGB":
        raise SystemExit(f"Output validation failed: {check.size}, {check.mode}")
if OUTPUT.stat().st_size > MAX_BYTES:
    raise SystemExit(f"Output exceeds 3 MB: {OUTPUT.stat().st_size} bytes")

digest = hashlib.sha256(OUTPUT.read_bytes()).hexdigest()
print(f"Created: {OUTPUT.relative_to(ROOT)}")
print(f"Dimensions: 512x512; mode: RGB; bytes: {OUTPUT.stat().st_size}")
print(f"SHA-256: {digest}")
