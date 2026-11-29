"""Generate the Scavenger's hand-painted palette atlas and runtime-sized copy."""

from pathlib import Path
import random
import struct
import zlib

ROOT = Path(__file__).resolve().parent
OUT = ROOT / "scavenger_rank_atlas.png"
RUNTIME_OUT = ROOT.parent / "src/main/resources/assets/aliendimensions/textures/entity/scavenger_ape.png"
SIZE = 64
PALETTE = {
    "charcoal": (0x23, 0x1F, 0x20),
    "fur": (0x3B, 0x30, 0x28),
    "bone": (0xEF, 0xEC, 0xE1),
    "bone_shadow": (0xD8, 0xD2, 0xC2),
    "tan": (0x8F, 0x7E, 0x6E),
    "tan_light": (0xA3, 0x93, 0x82),
    "leather": (0x5E, 0x47, 0x38),
    "red": (0x8A, 0x1E, 0x1E),
    "ink": (0x23, 0x1F, 0x20),
}

pixels = [[(0, 0, 0, 255) for _ in range(SIZE)] for _ in range(SIZE)]
rng = random.Random(0x5CA7E)


def shade(color, x, y, amount=5):
    delta = rng.randint(-amount, amount)
    return tuple(max(0, min(255, c + delta)) for c in color) + (255,)


def zone(x0, x1, y0, y1, color, noise=5, second=None):
    for y in range(y0, y1):
        for x in range(x0, x1):
            base = PALETTE[second if (x * 13 + y * 7) % 11 == 0 and second else color]
            pixels[y][x] = shade(base, x, y, noise)


# Zone 1: dark fur/body palette, x=0..23.
zone(0, 24, 0, 64, "charcoal", 4, "fur")
# Zone 2: bone/antler palette, x=24..39 from y=16 downward.
zone(24, 40, 16, 64, "bone", 3, "bone_shadow")
# Zone 3: cloth and shoulder-pelt palette.
zone(40, 52, 0, 64, "tan", 5, "tan_light")
# Zone 4: belt, pouch, spear wood and wrap palette.
zone(52, 64, 0, 64, "leather", 4, "fur")

# A clean 16x16 bone mask decal in the reserved x=24..39, y=0..15 tile.
for y in range(16):
    for x in range(16):
        pixels[y][24 + x] = shade(PALETTE["bone"], x, y, 2)

def rect(x, y, w, h, key):
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            if 0 <= xx < 16 and 0 <= yy < 16:
                pixels[yy][24 + xx] = PALETTE[key] + (255,)

# Red forehead bar, square dark sockets with red centers, and cheek bars.
rect(3, 2, 10, 2, "red")
rect(3, 6, 4, 4, "ink")
rect(9, 6, 4, 4, "ink")
rect(4, 7, 2, 2, "red")
rect(10, 7, 2, 2, "red")
rect(1, 7, 1, 5, "red")
rect(14, 7, 1, 5, "red")
rect(4, 12, 8, 1, "bone_shadow")
rect(6, 13, 4, 1, "bone_shadow")


def write_png(path, width, height, rows):
    raw = bytearray()
    for row in rows:
        raw.append(0)
        for rgba in row:
            raw.extend(rgba)

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

    header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)


write_png(OUT, SIZE, SIZE, pixels)

# The Minecraft renderer uses a shared 256x128 layer atlas. Upscale the 64x64
# semantic atlas 4x horizontally and 2x vertically so its UV zones stay exact.
runtime = []
for y in range(128):
    source_row = pixels[y // 2]
    runtime.append([source_row[x // 4] for x in range(256)])
# The shared Java renderer's standard box UVs reserve a 6.5x6.1 front-face
# window at (128, 0) for this mask. Keep a compact copy there as well; the
# editable Blockbench atlas above retains the full 16x16 decal at (24, 0).
for y in range(8):
    for x in range(8):
        sx = 24 + min(15, x * 2)
        sy = min(15, y * 2)
        runtime[1 + y][129 + x] = pixels[sy][sx]
write_png(RUNTIME_OUT, 256, 128, runtime)
print(f"Wrote {OUT} and {RUNTIME_OUT}")
