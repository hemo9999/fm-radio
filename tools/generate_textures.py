#!/usr/bin/env python3
"""Generates the mod icon and the 32x32 radio item texture with no dependencies."""
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "fmradio")


def write_png(path, rows):
    height = len(rows)
    width = len(rows[0])
    raw = bytearray()
    for row in rows:
        raw.append(0)
        for (r, g, b, a) in row:
            raw.extend((r, g, b, a))

    def chunk(kind, data):
        return (struct.pack(">I", len(data)) + kind + data
                + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF))

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as handle:
        handle.write(png)


TRANSPARENT = (0, 0, 0, 0)
DARK = (30, 18, 12, 255)
BODY = (74, 52, 36, 255)
BODY_LIGHT = (92, 66, 45, 255)
BODY_DARK = (52, 36, 24, 255)
GOLD = (201, 162, 39, 255)
AMBER = (255, 176, 0, 255)
CREAM = (232, 217, 192, 255)
SCREEN = (8, 14, 6, 255)
METAL = (150, 150, 160, 255)
RED = (220, 70, 50, 255)

SIZE = 32
art = [[TRANSPARENT for _ in range(SIZE)] for _ in range(SIZE)]


def put(x, y, color):
    if 0 <= x < SIZE and 0 <= y < SIZE:
        art[y][x] = color


def rect(x1, y1, x2, y2, color):
    for y in range(y1, y2 + 1):
        for x in range(x1, x2 + 1):
            put(x, y, color)


def border(x1, y1, x2, y2, color):
    for x in range(x1, x2 + 1):
        put(x, y1, color)
        put(x, y2, color)
    for y in range(y1, y2 + 1):
        put(x1, y, color)
        put(x2, y, color)


# Antenna
for i in range(8):
    put(6 + i, 1 + i, METAL)
    put(7 + i, 1 + i, METAL)
put(6, 1, RED)

# Body
rect(5, 8, 26, 27, DARK)
rect(5, 9, 26, 26, BODY)
for y in range(12, 15):
    for x in range(6, 26):
        put(x, y, BODY_LIGHT)
for y in range(23, 26):
    for x in range(6, 26):
        put(x, y, BODY_DARK)
border(4, 8, 27, 27, DARK)
border(5, 9, 26, 26, BODY_LIGHT)
rect(6, 9, 25, 9, METAL)

# Speaker grille
rect(7, 12, 16, 24, DARK)
border(7, 12, 16, 24, GOLD)
for y in range(14, 23, 2):
    rect(8, y, 15, y, GOLD)

# Screws
for (x, y) in ((6, 11), (25, 11), (6, 25), (25, 25)):
    put(x, y, GOLD)

# LCD display with tiny equalizer bars
rect(18, 12, 24, 20, DARK)
border(18, 12, 24, 20, GOLD)
rect(19, 13, 23, 19, SCREEN)
for (x, top) in ((19, 16), (20, 14), (21, 15), (22, 13), (23, 17)):
    for y in range(top, 19):
        put(x, y, AMBER)

# Knobs
rect(18, 22, 21, 24, DARK)
rect(19, 22, 20, 24, GOLD)
rect(23, 22, 25, 24, DARK)
rect(23, 22, 25, 24, GOLD)
put(24, 23, DARK)

# Power LED and feet
put(7, 25, RED)
rect(7, 27, 10, 28, DARK)
rect(22, 27, 25, 28, DARK)

write_png(os.path.join(ASSETS, "textures", "item", "portable_radio.png"), art)

# Mod icon: 4x the item art on a dark wooden background.
icon = []
for y in range(128):
    row = []
    for x in range(128):
        # subtle wooden gradient
        shade = 16 + (y * 10) // 128
        r = shade + 14
        g = shade + 8
        b = shade
        row.append((r, g, b, 255))
    icon.append(row)

for y in range(128):
    for x in range(128):
        if x < 2 or y < 2 or x >= 126 or y >= 126:
            icon[y][x] = (107, 74, 47, 255)
        elif x < 4 or y < 4 or x >= 124 or y >= 124:
            icon[y][x] = (58, 42, 29, 255)

for y in range(SIZE):
    for x in range(SIZE):
        color = art[y][x]
        if color[3] == 0:
            continue
        for dy in range(3):
            for dx in range(3):
                px = 16 + x * 3 + dx
                py = 16 + y * 3 + dy
                if 0 <= px < 128 and 0 <= py < 128:
                    icon[py][px] = color

# Amber corner accents
for i in range(10):
    for thickness in range(2):
        icon[8 + i][8 + thickness] = AMBER
        icon[8 + thickness][8 + i] = AMBER
        icon[8 + i][119 - thickness] = AMBER
        icon[8 + thickness][119 - i] = AMBER
        icon[119 - i][8 + thickness] = AMBER
        icon[119 - thickness][8 + i] = AMBER
        icon[119 - i][119 - thickness] = AMBER
        icon[119 - thickness][119 - i] = AMBER

write_png(os.path.join(ASSETS, "icon.png"), icon)
print("Wrote icon.png and portable_radio.png")
