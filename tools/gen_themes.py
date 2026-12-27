"""Generates the achievement-card background themes as real PNG textures.

Everything is placed pixel by pixel on purpose: banded dithered gradients (Bayer 4x4, quantized to a
handful of steps) instead of smooth ones, hard 1px highlights and shadows, and per-theme motifs built
from blocks - that is what makes it read as Minecraft pixel art rather than a CSS gradient.
"""
import os
import random

from PIL import Image

W, H = 260, 210
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "themes")

BAYER = [
    [0, 8, 2, 10],
    [12, 4, 14, 6],
    [3, 11, 1, 9],
    [15, 7, 13, 5],
]


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def shade(c, f):
    return tuple(max(0, min(255, int(round(v * f)))) for v in c)


def gradient(img, top, bottom, steps=6, strength=1.0, horizontal=False):
    """Dithered, banded vertical (or horizontal) gradient - the backbone of every theme."""
    px = img.load()
    for y in range(H):
        for x in range(W):
            t = (x / (W - 1)) if horizontal else (y / (H - 1))
            d = (BAYER[y % 4][x % 4] + 0.5) / 16.0 - 0.5
            q = round((t + d * strength / steps) * (steps - 1)) / (steps - 1)
            q = max(0.0, min(1.0, q))
            px[x, y] = lerp(top, bottom, q)


def speckle(img, colors, density, rnd, size=1):
    px = img.load()
    for _ in range(int(W * H * density)):
        x = rnd.randrange(0, W - size)
        y = rnd.randrange(0, H - size)
        c = rnd.choice(colors)
        for dy in range(size):
            for dx in range(size):
                px[x + dx, y + dy] = c


def rect(img, x0, y0, x1, y1, color):
    px = img.load()
    for y in range(max(0, y0), min(H, y1)):
        for x in range(max(0, x0), min(W, x1)):
            px[x, y] = color


def line_px(img, x0, y0, x1, y1, color):
    px = img.load()
    dx = abs(x1 - x0)
    dy = abs(y1 - y0)
    sx = 1 if x0 < x1 else -1
    sy = 1 if y0 < y1 else -1
    err = dx - dy
    x, y = x0, y0
    while True:
        if 3 <= x < W - 3 and 3 <= y < H - 3:
            px[x, y] = color
        if x == x1 and y == y1:
            break
        e2 = 2 * err
        if e2 > -dy:
            err -= dy
            x += sx
        if e2 < dx:
            err += dx
            y += sy


def frame(img, outer, inner, accent):
    """MC-style chiselled border: dark outer line, accent, then a lit inner edge."""
    rect(img, 0, 0, W, 2, outer)
    rect(img, 0, H - 2, W, H, outer)
    rect(img, 0, 0, 2, H, outer)
    rect(img, W - 2, 0, W, H, outer)
    rect(img, 2, 2, W - 2, 3, accent)
    rect(img, 2, H - 3, W - 2, H - 2, shade(accent, 0.6))
    rect(img, 2, 2, 3, H - 2, accent)
    rect(img, W - 3, 2, W - 2, H - 2, shade(accent, 0.6))
    rect(img, 3, 3, W - 3, 4, inner)
    rect(img, 3, 3, 4, H - 3, inner)


DIRS8 = [(1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1), (1, -1)]


def veins(img, color, glow, count, rnd, life=90, branch=0.06, seeds=None):
    """
    Organic crawling cracks - lava seams, sculk veins, roots. Steps one pixel at a time and only
    ever turns to a neighbouring direction, so the line stays continuous and wanders; stepping
    several pixels at once (as this used to) leaves gaps that read as circuit traces, not cracks.
    """
    px = img.load()
    stack = []
    for _ in range(count):
        start = (rnd.randrange(4, W - 4), rnd.randrange(4, H - 4)) if seeds is None else rnd.choice(seeds)
        stack.append((start[0], start[1], rnd.randrange(8), life))
    while stack:
        x, y, d, remaining = stack.pop()
        for _ in range(remaining):
            if not (2 < x < W - 3 and 2 < y < H - 3):
                break
            px[x, y] = color
            if rnd.random() < 0.3:
                px[x, y - 1] = glow
            if rnd.random() < 0.28:  # nudge to an adjacent heading, never a hard right angle
                d = (d + rnd.choice([-1, 1])) % 8
            if rnd.random() < branch and remaining > 20:
                stack.append((x, y, (d + rnd.choice([-2, 2])) % 8, remaining // 2))
            x += DIRS8[d][0]
            y += DIRS8[d][1]
            remaining -= 1


# ---------------------------------------------------------------- themes

def nether(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (40, 18, 18), (14, 8, 10), steps=5)
    speckle(img, [(54, 26, 26), (26, 14, 16), (62, 32, 28)], 0.10, rnd, size=2)
    # Cracks seeded along the bottom, so they crawl upward out of the lava like cooling seams.
    veins(img, (188, 62, 16), (255, 150, 40), 10, rnd, life=120, branch=0.10,
          seeds=[(rnd.randrange(10, W - 10), H - 34) for _ in range(10)])
    speckle(img, [(255, 190, 70), (255, 120, 30)], 0.003, rnd)
    for i in range(26):  # lava lake, brightest at the very bottom
        y = H - 4 - i
        c = lerp((255, 196, 70), (128, 38, 12), i / 26)
        for x in range(4, W - 4):
            if rnd.random() < 0.12 * (i / 26) + 0.02:
                continue  # ragged shoreline instead of a ruler-straight edge
            img.load()[x, y] = c
    frame(img, (10, 5, 6), (92, 40, 26), (208, 84, 24))
    return img


def end(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (12, 9, 20), (30, 22, 46), steps=5)
    speckle(img, [(230, 226, 250), (170, 165, 200), (255, 255, 255)], 0.0035, rnd)
    for _ in range(4):  # chunky floating endstone islands with ragged undersides
        cx, cy = rnd.randrange(40, W - 40), rnd.randrange(34, H - 60)
        w = rnd.randrange(30, 62)
        rect(img, cx - w // 2, cy, cx + w // 2, cy + 4, (232, 232, 178))
        rect(img, cx - w // 2, cy + 4, cx + w // 2, cy + 7, (198, 198, 148))
        depth = rnd.randrange(12, 24)
        left, right = cx - w // 2, cx + w // 2
        for i in range(depth):
            left += rnd.randrange(0, 3)
            right -= rnd.randrange(0, 3)
            if left >= right:
                break
            rect(img, left, cy + 7 + i, right, cy + 8 + i, lerp((170, 170, 126), (78, 76, 60), i / depth))
    for _ in range(60):  # violet void haze
        x, y = rnd.randrange(4, W - 6), rnd.randrange(4, H - 6)
        rect(img, x, y, x + rnd.randrange(2, 5), y + 1, (58, 38, 84))
    frame(img, (8, 6, 14), (86, 60, 130), (168, 118, 224))
    return img


def ocean(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (26, 92, 116), (6, 24, 46), steps=7)
    for y in range(0, H, 8):  # prismarine brick courses
        rect(img, 3, y, W - 3, y + 1, (44, 122, 140))
        off = 0 if (y // 8) % 2 == 0 else 12
        for x in range(3 + off, W - 3, 24):
            rect(img, x, y, x + 1, y + 8, (40, 112, 130))
    speckle(img, [(96, 176, 168), (18, 58, 82)], 0.02, rnd, size=2)
    for _ in range(22):  # bubble columns rising off the sea floor
        x = rnd.randrange(6, W - 6)
        y = rnd.randrange(H - 60, H - 6)
        while y > 6:
            r = rnd.choice([1, 2, 2])
            rect(img, x + rnd.randrange(-1, 2), y, x + r, y + r, (206, 244, 248))
            y -= rnd.randrange(7, 15)
    frame(img, (4, 16, 30), (54, 140, 150), (110, 200, 196))
    return img


def sculk(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (12, 20, 26), (6, 12, 16), steps=4)
    speckle(img, [(18, 30, 36), (10, 16, 20)], 0.14, rnd, size=2)
    sensors = [(rnd.randrange(14, W - 16), rnd.randrange(14, H - 16)) for _ in range(11)]
    veins(img, (16, 58, 66), (54, 190, 180), 11, rnd, life=130, branch=0.16, seeds=sensors)
    for x, y in sensors:  # sculk sensors, each the hub its veins crawl out from
        rect(img, x - 5, y - 5, x + 6, y + 6, (20, 44, 50))
        rect(img, x - 4, y - 4, x + 5, y + 5, (28, 92, 98))
        rect(img, x - 2, y - 2, x + 3, y + 3, (96, 240, 220))
        rect(img, x - 1, y - 1, x + 2, y + 2, (216, 255, 250))
    frame(img, (4, 8, 10), (22, 76, 82), (58, 200, 190))
    return img


def enchant(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (32, 16, 58), (8, 5, 20), steps=6)
    speckle(img, [(220, 210, 255), (150, 130, 220)], 0.0035, rnd)
    glyphs = [  # blocky standard-galactic-ish marks, big enough to actually read as writing
        ["X...X", "XX.XX", "X.X.X", "X...X", "X...X"],
        [".XXX.", "X....", ".XXX.", "....X", ".XXX."],
        ["X...X", ".X.X.", "..X..", ".X.X.", "X...X"],
        ["XXXXX", "..X..", "..X..", "X.X..", ".XX.."],
        [".XXX.", "X...X", "XXXXX", "X...X", "X...X"],
        ["XX...", "X.X..", "X..X.", "X...X", "XXXXX"],
    ]
    for _ in range(30):
        gx, gy = rnd.randrange(4, W - 22), rnd.randrange(4, H - 22)
        s = rnd.choice([2, 2, 3])
        c = rnd.choice([(150, 118, 230), (120, 92, 196), (186, 160, 255)])
        for r, row in enumerate(rnd.choice(glyphs)):
            for cc, ch in enumerate(row):
                if ch == "X":
                    rect(img, gx + cc * s, gy + r * s, gx + cc * s + s, gy + r * s + s, c)
    # The open book on its lectern, front and centre - the thing all that writing comes off.
    bx, by = W // 2 - 30, H // 2 - 10
    rect(img, bx, by, bx + 60, by + 26, (146, 44, 40))
    rect(img, bx + 2, by + 2, bx + 29, by + 24, (238, 232, 208))
    rect(img, bx + 31, by + 2, bx + 58, by + 24, (238, 232, 208))
    rect(img, bx + 29, by, bx + 31, by + 26, (92, 26, 24))
    for i in range(5):
        rect(img, bx + 5, by + 6 + i * 4, bx + 26, by + 7 + i * 4, (176, 168, 148))
        rect(img, bx + 34, by + 6 + i * 4, bx + 55, by + 7 + i * 4, (176, 168, 148))
    frame(img, (8, 4, 16), (96, 70, 160), (178, 150, 255))
    return img


def redstone(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (44, 44, 46), (24, 24, 26), steps=4)
    speckle(img, [(52, 52, 54), (32, 32, 34)], 0.12, rnd, size=2)
    px = img.load()
    for _ in range(16):  # right-angle dust runs, like a redstone board
        x, y = rnd.randrange(10, W - 10), rnd.randrange(10, H - 10)
        for seg in range(rnd.randrange(2, 5)):
            ln = rnd.randrange(14, 50)
            horiz = seg % 2 == 0
            for i in range(ln):
                if horiz:
                    x = min(W - 4, x + 1)
                else:
                    y = min(H - 4, y + 1)
                px[x, y] = (190, 30, 24)
                px[x, min(H - 1, y + 1)] = (110, 16, 14)
    for _ in range(12):  # torches, with a lit halo so they actually read as sources
        x, y = rnd.randrange(10, W - 10), rnd.randrange(10, H - 16)
        for r in range(6, 1, -1):
            for yy in range(y - r, y + r):
                for xx in range(x - r, x + r):
                    if 0 <= xx < W and 0 <= yy < H and (xx - x) ** 2 + (yy - y) ** 2 < r * r:
                        if rnd.random() < 0.16:
                            px[xx, yy] = lerp((80, 30, 26), (150, 50, 36), 1 - r / 6)
        rect(img, x - 1, y + 2, x + 2, y + 12, (104, 74, 48))
        rect(img, x - 1, y + 2, x, y + 12, (138, 100, 64))
        rect(img, x - 2, y - 3, x + 3, y + 2, (206, 44, 34))
        rect(img, x - 1, y - 2, x + 2, y + 1, (255, 108, 76))
    frame(img, (12, 12, 14), (100, 26, 22), (190, 30, 24))
    return img


def copper(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (196, 108, 62), (58, 148, 126), steps=7, horizontal=True)
    speckle(img, [(224, 140, 84), (44, 128, 108), (168, 88, 52)], 0.10, rnd, size=2)
    for _ in range(30):  # oxidation blotches eating across the plate
        cx, cy = rnd.randrange(W), rnd.randrange(H)
        r = rnd.randrange(4, 16)
        for y in range(cy - r, cy + r):
            for x in range(cx - r, cx + r):
                if 0 <= x < W and 0 <= y < H and (x - cx) ** 2 + (y - cy) ** 2 < r * r:
                    if rnd.random() < 0.55:
                        img.load()[x, y] = (74, 160, 134)
    for y in range(0, H, 10):  # cut-copper seams
        rect(img, 3, y, W - 3, y + 1, (40, 30, 26))
    frame(img, (30, 20, 16), (150, 92, 54), (224, 140, 84))
    return img


def library(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (74, 50, 30), (44, 30, 18), steps=4)
    spines = [(150, 40, 36), (52, 84, 140), (60, 120, 60), (170, 130, 40), (110, 60, 130), (190, 180, 160)]
    for shelf in range(5):  # rows of books on plank shelves
        y0 = 8 + shelf * 40
        rect(img, 4, y0 + 30, W - 4, y0 + 36, (96, 66, 38))
        rect(img, 4, y0 + 30, W - 4, y0 + 31, (128, 92, 54))
        x = 8
        while x < W - 12:
            bw = rnd.randrange(4, 9)
            bh = rnd.randrange(18, 29)
            c = rnd.choice(spines)
            rect(img, x, y0 + 30 - bh, x + bw, y0 + 30, c)
            rect(img, x, y0 + 30 - bh, x + 1, y0 + 30, shade(c, 1.35))
            rect(img, x, y0 + 30 - bh + 3, x + bw, y0 + 30 - bh + 4, shade(c, 0.6))
            x += bw + 1
    frame(img, (24, 16, 10), (128, 92, 54), (196, 152, 88))
    return img


def taiga(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (120, 162, 204), (226, 236, 246), steps=6)
    ground = H - 40
    # Two ranks of spruce, the far one smaller and paler, all rooted on the snow line - drawn
    # widest at the base and tapering up, which is the way a spruce actually goes.
    for far in (True, False):
        for _ in range(9 if far else 7):
            bx = rnd.randrange(6, W - 6)
            by = ground - (10 if far else 0) + rnd.randrange(-2, 3)
            h = rnd.randrange(26, 40) if far else rnd.randrange(42, 66)
            wide = rnd.randrange(9, 13) if far else rnd.randrange(13, 19)
            dark = (58, 96, 84) if far else (24, 62, 46)
            light = (92, 130, 116) if far else (46, 98, 70)
            for i in range(h):
                t = i / h
                tier = 0.72 + 0.28 * (((i // 7) % 2))  # stepped tiers, not a smooth cone
                half = max(1, int(wide * (1 - t) * tier))
                rect(img, bx - half, by - i, bx + half + 1, by - i + 1, lerp(dark, light, t))
            rect(img, bx - 1, by, bx + 2, by + 6, (62, 44, 30) if not far else (86, 74, 62))
    rect(img, 0, ground + 4, W, H, (246, 250, 253))  # snow
    rect(img, 0, ground + 4, W, ground + 6, (208, 222, 238))
    for _ in range(40):  # drifts
        x = rnd.randrange(0, W - 12)
        rect(img, x, ground + rnd.randrange(1, 5), x + rnd.randrange(6, 14), ground + 6, (238, 244, 251))
    speckle(img, [(255, 255, 255), (236, 243, 251)], 0.016, rnd)
    frame(img, (54, 74, 96), (168, 196, 220), (240, 248, 255))
    return img


def mushroom(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (92, 78, 96), (52, 44, 56), steps=5)
    speckle(img, [(112, 96, 116), (70, 58, 74), (128, 110, 128)], 0.16, rnd, size=2)
    for _ in range(9):  # huge red caps with mycelium stems
        cx = rnd.randrange(20, W - 20)
        cy = rnd.randrange(40, H - 24)
        r = rnd.randrange(12, 26)
        rect(img, cx - 4, cy, cx + 4, cy + 20, (224, 216, 196))
        for y in range(r):
            half = int((1 - (y / r) ** 2) ** 0.5 * r)
            rect(img, cx - half, cy - y, cx + half, cy - y + 1, (186, 42, 38))
        for _ in range(rnd.randrange(4, 9)):
            sx = rnd.randrange(cx - r + 2, cx + r - 2)
            sy = rnd.randrange(cy - r + 2, cy)
            rect(img, sx, sy, sx + 3, sy + 3, (236, 228, 214))
    frame(img, (32, 26, 34), (128, 110, 128), (186, 42, 38))
    return img


def cherry(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (146, 196, 232), (214, 234, 246), steps=6)  # sky, so the pink reads as blossom
    rect(img, 0, H - 34, W, H, (96, 150, 76))  # grass
    rect(img, 0, H - 34, W, H - 31, (124, 180, 96))

    def blossom(cx, cy, r):
        for _ in range(int(r * r * 1.6)):
            a = rnd.random() * 6.2832
            d = rnd.random() ** 0.5 * r
            x = int(cx + d * (a % 2 - 0.5) * 2.4 + rnd.randrange(-2, 3))
            y = int(cy + d * ((a * 1.7) % 2 - 1) + rnd.randrange(-2, 3))
            s = rnd.choice([2, 2, 3])
            rect(img, x, y, x + s, y + s,
                 rnd.choice([(250, 186, 214), (255, 214, 232), (238, 152, 190), (255, 240, 246)]))

    trunk_x = W // 2 + rnd.randrange(-24, 25)
    base = H - 30
    for i in range(74):  # trunk, leaning slightly as cherry trunks do
        off = i // 12
        rect(img, trunk_x - 5 + off, base - i, trunk_x + 6 + off, base - i + 1, (88, 58, 62))
        rect(img, trunk_x - 5 + off, base - i, trunk_x - 2 + off, base - i + 1, (116, 78, 82))
    for ang, ln in ((-1, 46), (1, 52), (-1, 30), (1, 28)):  # limbs
        x, y = trunk_x + 6, base - rnd.randrange(40, 68)
        for i in range(ln):
            x += ang
            y -= 1 if i % 2 else 0
            rect(img, x, y, x + 3, y + 3, (88, 58, 62))
        blossom(x, y, rnd.randrange(16, 24))
    blossom(trunk_x + 6, base - 84, 34)
    for _ in range(150):  # petals drifting down
        x, y = rnd.randrange(4, W - 6), rnd.randrange(4, H - 6)
        rect(img, x, y, x + 2, y + 2, rnd.choice([(255, 226, 238), (250, 198, 220)]))
    frame(img, (110, 62, 78), (232, 168, 198), (255, 238, 246))
    return img


def amethyst(rnd):
    img = Image.new("RGB", (W, H))
    gradient(img, (52, 52, 58), (28, 28, 34), steps=4)
    speckle(img, [(62, 62, 70), (38, 38, 44)], 0.14, rnd, size=2)
    # Crystals grow in geode pockets, not scattered evenly - a budding wall lined with clusters.
    for _ in range(7):
        px_, py_ = rnd.randrange(24, W - 24), rnd.randrange(24, H - 24)
        pr = rnd.randrange(16, 30)
        for y in range(py_ - pr, py_ + pr):
            for x in range(px_ - pr, px_ + pr):
                if 0 <= x < W and 0 <= y < H and (x - px_) ** 2 + (y - py_) ** 2 < pr * pr:
                    img.load()[x, y] = (46, 38, 58) if rnd.random() < 0.7 else (60, 48, 74)
        for _ in range(rnd.randrange(7, 13)):
            a = rnd.random() * 6.2832
            d = rnd.random() ** 0.5 * (pr - 4)
            cx = int(px_ + d * ((a % 2) - 0.5) * 2)
            cy = int(py_ + d * (((a * 1.7) % 2) - 1))
            h = rnd.randrange(7, 17)
            w = rnd.randrange(2, 6)
            for i in range(h):
                half = max(1, int(w * (1 - i / h)))
                rect(img, cx - half, cy - i, cx + half, cy - i + 1,
                     lerp((110, 66, 172), (214, 176, 255), i / h))
            rect(img, cx - 1, cy - h, cx, cy - h + 2, (240, 226, 255))
    frame(img, (16, 16, 20), (104, 68, 156), (190, 150, 245))
    return img


def bedrock(rnd):
    """Legacy replacement for amethyst on <=1.16.5 (world_bottom)."""
    img = Image.new("RGB", (W, H))
    gradient(img, (44, 46, 52), (16, 17, 22), steps=5)
    tones_upper = [(32, 34, 38), (46, 48, 54), (62, 65, 72), (82, 86, 94), (22, 23, 27)]
    tones_lower = [(10, 11, 14), (20, 21, 26), (34, 36, 42), (56, 58, 66), (96, 100, 110), (124, 128, 138)]
    for y in range(4, H - 4, 4):
        t = y / H
        x = 4
        while x < W - 4:
            bw = rnd.choice([4, 4, 8, 8, 12])
            if t < 0.55:
                col = rnd.choice(tones_upper)
            else:
                col = rnd.choice(tones_lower) if rnd.random() < 0.72 else rnd.choice(tones_upper)
            rect(img, x, y, min(W - 4, x + bw), min(H - 4, y + 4), col)
            if col[0] >= 78:
                rect(img, x, y, min(W - 4, x + bw), y + 1, shade(col, 1.18))
            elif col[0] <= 24:
                rect(img, x, y + 3, min(W - 4, x + bw), min(H - 4, y + 4), (6, 6, 9))
            x += bw
    seeds = [(rnd.randrange(14, W - 14), H - rnd.randrange(8, 28)) for _ in range(10)]
    veins(img, (6, 7, 12), (76, 128, 174), 10, rnd, life=115, branch=0.11, seeds=seeds)
    for _ in range(8):
        ox = rnd.randrange(14, W - 20)
        oy = rnd.randrange(14, H - 48)
        for _ in range(rnd.randrange(5, 9)):
            dx = ox + rnd.randrange(0, 9)
            dy = oy + rnd.randrange(0, 7)
            rect(img, dx, dy, dx + 2, dy + 2, rnd.choice([(54, 196, 210), (108, 238, 246), (206, 255, 255)]))
    px = img.load()
    for _ in range(int(W * (H // 2) * 0.003)):
        x = rnd.randrange(4, W - 4)
        y = rnd.randrange(H // 2, H - 4)
        px[x, y] = rnd.choice([(112, 178, 224), (176, 222, 250)])
    frame(img, (8, 9, 13), (68, 76, 90), (154, 186, 212))
    return img


def monument(rnd):
    """Legacy replacement for sculk on <=1.18.2 (warden_ghost -> Elder Guardian no-hit)."""
    img = Image.new("RGB", (W, H))
    gradient(img, (18, 44, 44), (8, 20, 22), steps=6)
    for row, y in enumerate(range(4, H - 4, 12)):
        off = 0 if row % 2 == 0 else 10
        for x in range(4 - off, W - 4, 20):
            x0, x1 = max(4, x), min(W - 4, x + 20)
            y1 = min(H - 4, y + 12)
            base = lerp((22, 54, 52), (10, 28, 30), y / H)
            if rnd.random() < 0.25:
                base = shade(base, rnd.choice([0.84, 1.16]))
            rect(img, x0, y, x1, y1, base)
            rect(img, x0, y, x1, y + 1, shade(base, 1.32))
            rect(img, x0, y1 - 1, x1, y1, shade(base, 0.58))
            rect(img, x0, y, x0 + 1, y1, shade(base, 1.18))
            rect(img, x1 - 1, y, x1, y1, shade(base, 0.58))
            if rnd.random() < 0.28 and (x1 - x0) >= 14:
                rect(img, x0 + 4, y + 3, x1 - 4, y1 - 3, shade(base, 0.78))
                rect(img, x0 + 5, y + 4, x1 - 5, y1 - 4, shade(base, 1.08))
    speckle(img, [(34, 82, 76), (12, 32, 34), (48, 108, 98)], 0.06, rnd, size=2)
    px = img.load()
    guardians = [(68, 128), (192, 78)]
    line_px(img, 68, 128, 192, 78, (54, 152, 146))
    for i in range(0, 124, 3):
        t = i / 124.0
        lx = int(68 + (192 - 68) * t)
        ly = int(128 + (78 - 128) * t)
        rect(img, lx, ly, lx + 2, ly + 1, (226, 134, 62) if (i // 3) % 2 == 0 else (120, 236, 224))
    for gx, gy in guardians:
        for dx, dy in DIRS8:
            sx, sy = gx + dx * 13, gy + dy * 13
            line_px(img, gx + dx * 8, gy + dy * 8, sx, sy, (86, 128, 136))
            rect(img, sx - 1, sy - 1, sx + 1, sy + 1, (164, 186, 184))
        rect(img, gx - 9, gy - 9, gx + 10, gy + 10, (56, 78, 86))
        rect(img, gx - 8, gy - 8, gx + 9, gy + 9, (182, 186, 174))
        rect(img, gx - 8, gy - 8, gx + 9, gy - 6, (214, 216, 206))
        rect(img, gx - 8, gy + 7, gx + 9, gy + 9, (124, 134, 130))
        rect(img, gx - 5, gy - 3, gx + 6, gy + 4, (44, 58, 64))
        rect(img, gx - 4, gy - 2, gx + 5, gy + 3, (236, 240, 234))
        rect(img, gx - 2, gy - 2, gx + 3, gy + 3, (218, 92, 42))
        rect(img, gx - 1, gy - 1, gx + 2, gy + 2, (255, 174, 88))
    for lx, ly in ((34, 48), (222, 146), (130, 166), (138, 34)):
        for r in range(14, 5, -1):
            for yy in range(ly - r, ly + r + 1):
                for xx in range(lx - r, lx + r + 1):
                    if 4 <= xx < W - 4 and 4 <= yy < H - 4 and (xx - lx) ** 2 + (yy - ly) ** 2 < r * r:
                        if (xx + yy) % 2 == 0 and rnd.random() < 0.22 * (1 - (r - 5) / 10):
                            px[xx, yy] = lerp((26, 86, 84), (124, 224, 214), 1 - (r - 5) / 10)
        rect(img, lx - 5, ly - 5, lx + 6, ly + 6, (62, 142, 136))
        rect(img, lx - 4, ly - 4, lx + 5, ly + 5, (142, 220, 214))
        rect(img, lx - 2, ly - 2, lx + 3, ly + 3, (236, 255, 252))
    for kx in (18, 30, 96, 164, 234, 244):
        kh = rnd.randrange(22, 54)
        for i in range(kh):
            ox = 1 if (i // 6) % 2 == 0 else -1
            rect(img, kx + ox, H - 4 - i, kx + ox + 3, H - 3 - i, (26, 92, 68) if i % 3 else (42, 126, 88))
    frame(img, (8, 16, 18), (58, 108, 102), (196, 202, 188))
    return img


def mineshaft(rnd):
    """Legacy replacement for cherry on 1.12.2 (bee_gauntlet -> 3 Cave Spiders no helmet)."""
    img = Image.new("RGB", (W, H))
    gradient(img, (34, 30, 34), (14, 12, 16), steps=5)
    speckle(img, [(46, 42, 46), (22, 20, 24), (58, 54, 58)], 0.16, rnd, size=2)
    for ly, x0, x1 in ((46, 4, W - 4), (124, 4, 168), (168, 86, W - 4)):
        rect(img, x0, ly, x1, ly + 10, (108, 74, 40))
        rect(img, x0, ly, x1, ly + 2, (140, 98, 54))
        rect(img, x0, ly + 8, x1, ly + 10, (68, 46, 24))
        for px_ in range(x0 + 8, x1 - 8, 22):
            rect(img, px_, ly + 2, px_ + 1, ly + 8, (76, 52, 28))
    for fx, y0, y1 in ((28, 56, H - 4), (154, 56, 124), (218, 56, 168), (94, 134, H - 4)):
        rect(img, fx, y0, fx + 8, y1, (94, 64, 34))
        rect(img, fx, y0, fx + 2, y1, (124, 86, 48))
        rect(img, fx + 6, y0, fx + 8, y1, (60, 40, 22))
    sx, sy = 76, 98
    px = img.load()
    for r in range(24, 8, -1):
        for yy in range(sy - r, sy + 26 + r):
            for xx in range(sx - r, sx + 26 + r):
                if 4 <= xx < W - 4 and 4 <= yy < H - 4:
                    dist2 = (xx - (sx + 13)) ** 2 + (yy - (sy + 13)) ** 2
                    if dist2 < (r + 12) ** 2 and rnd.random() < 0.08 * (1 - r / 26):
                        px[xx, yy] = lerp((64, 34, 18), (186, 94, 32), 1 - r / 26)
    rect(img, sx, sy, sx + 26, sy + 26, (16, 20, 28))
    rect(img, sx + 8, sy + 10, sx + 18, sy + 20, (214, 92, 24))
    rect(img, sx + 10, sy + 12, sx + 16, sy + 18, (255, 198, 66))
    rect(img, sx + 12, sy + 13, sx + 14, sy + 16, (255, 248, 200))
    bar_hi, bar_lo = (98, 124, 146), (48, 64, 82)
    for b in (0, 6, 12, 18, 24):
        rect(img, sx + b, sy, sx + b + 2, sy + 26, bar_hi)
        rect(img, sx + b + 1, sy, sx + b + 2, sy + 26, bar_lo)
        rect(img, sx, sy + b, sx + 26, sy + b + 2, bar_hi)
        rect(img, sx, sy + b + 1, sx + 26, sy + b + 2, bar_lo)
    def cobweb_block(cx, cy, sz=22):
        hi, lo = (230, 234, 240), (156, 164, 174)
        line_px(img, cx, cy, cx + sz, cy + sz, hi)
        line_px(img, cx + sz, cy, cx, cy + sz, hi)
        line_px(img, cx + sz // 2, cy, cx + sz // 2, cy + sz, lo)
        line_px(img, cx, cy + sz // 2, cx + sz, cy + sz // 2, lo)
        for inset in (3, 7):
            x0, y0, x1, y1 = cx + inset, cy + inset, cx + sz - inset, cy + sz - inset
            line_px(img, x0 + 2, y0, x1 - 2, y0, hi if inset == 3 else lo)
            line_px(img, x0 + 2, y1, x1 - 2, y1, hi if inset == 3 else lo)
            line_px(img, x0, y0 + 2, x0, y1 - 2, hi if inset == 3 else lo)
            line_px(img, x1, y0 + 2, x1, y1 - 2, hi if inset == 3 else lo)
    for wx, wy, wsz in ((36, 56, 26), (128, 56, 24), (192, 56, 24), (168, 144, 22), (4, 134, 24), (228, 178, 24)):
        cobweb_block(wx, wy, wsz)
    for tx, ty0, ty1 in ((184, 56, 108), (118, 56, 92), (240, 56, 128), (58, 134, 174)):
        line_px(img, tx, ty0, tx, ty1, (186, 192, 200))
        rect(img, tx - 4, ty1, tx + 5, ty1 + 6, (16, 36, 40))
        rect(img, tx - 3, ty1 + 1, tx + 4, ty1 + 5, (24, 52, 56))
        rect(img, tx - 2, ty1 + 2, tx, ty1 + 4, (226, 34, 34))
        rect(img, tx + 1, ty1 + 2, tx + 3, ty1 + 4, (226, 34, 34))
        px[tx - 2, ty1 + 2] = (255, 140, 120)
        px[tx + 1, ty1 + 2] = (255, 140, 120)
    for ex, ey in ((14, 96), (176, 186), (126, 186)):
        rect(img, ex, ey, ex + 2, ey + 2, (206, 28, 28))
        rect(img, ex + 4, ey, ex + 6, ey + 2, (206, 28, 28))
    frame(img, (18, 12, 10), (108, 72, 38), (206, 198, 186))
    return img


def stormgold(rnd):
    """Legacy replacement for copper on <=1.16.5 (lightning_farmer)."""
    img = Image.new("RGB", (W, H))
    gradient(img, (16, 20, 42), (34, 42, 72), steps=7)
    px = img.load()
    for cx, cy, cw, ch, col in (
        (4, 4, 86, 32, (12, 15, 32)),
        (74, 4, 110, 38, (10, 12, 28)),
        (164, 4, 92, 34, (14, 18, 36)),
        (24, 24, 96, 18, (22, 28, 52)),
        (134, 22, 106, 20, (24, 30, 56)),
    ):
        rect(img, cx, cy, min(W - 4, cx + cw), cy + ch, col)
        rect(img, cx + 4, cy + ch, min(W - 4, cx + cw - 4), cy + ch + 4, shade(col, 1.25))
    ox = W // 2 + 12
    for r in range(36, 6, -2):
        for yy in range(4, min(58, 14 + r)):
            for xx in range(max(4, ox - r), min(W - 4, ox + r)):
                if (xx - ox) ** 2 + (yy - 16) ** 2 < r * r and (xx + yy) % 2 == 0 and rnd.random() < 0.22:
                    px[xx, yy] = lerp((36, 52, 92), (124, 188, 248), 1 - r / 36)
    for _ in range(190):
        rx = rnd.randrange(6, W - 6)
        ry = rnd.randrange(26, H - 24)
        ln = rnd.randrange(6, 12)
        rc = rnd.choice([(74, 98, 146), (104, 138, 192), (56, 74, 114)])
        for i in range(ln):
            xx = rx - i // 3
            yy = ry + i
            if 4 <= xx < W - 4 and 4 <= yy < H - 14:
                px[xx, yy] = rc
    rect(img, 4, H - 18, W - 4, H - 4, (24, 28, 42))
    rect(img, 4, H - 18, W - 4, H - 16, (44, 52, 74))
    def gold_block(bx, by, sz=16):
        bw = min(sz, W - 4 - bx)
        bh = min(sz, H - 4 - by)
        if bw <= 0 or bh <= 0:
            return
        rect(img, bx, by, bx + bw, by + bh, (226, 174, 36))
        rect(img, bx, by, bx + bw, by + 2, (255, 236, 126))
        rect(img, bx, by, bx + 2, by + bh, (248, 212, 74))
        rect(img, bx, by + bh - 2, bx + bw, by + bh, (148, 98, 16))
        rect(img, bx + bw - 2, by, bx + bw, by + bh, (162, 110, 20))
        if bw >= 12 and bh >= 12:
            rect(img, bx + 3, by + 3, bx + bw - 3, by + bh - 3, (238, 192, 46))
            rect(img, bx + 4, by + 4, bx + 8, by + 6, (255, 248, 186))
    cx_mid = W // 2
    for ty, count in ((H - 20, 9), (H - 36, 5), (H - 52, 1)):
        start_x = cx_mid - (count * 16) // 2
        for i in range(count):
            gold_block(start_x + i * 16, ty, 16)
    apex_x, apex_y = cx_mid, H - 52
    pts = [(ox, 4)]
    steps_n = 14
    for s in range(1, steps_n + 1):
        t = s / steps_n
        target_x = int(ox + (apex_x - ox) * t)
        nx = apex_x if s == steps_n else max(18, min(W - 18, target_x + rnd.randrange(-18, 19)))
        ny = apex_y if s == steps_n else int(4 + (apex_y - 4) * t)
        pts.append((nx, ny))
    for i in range(len(pts) - 1):
        x0, y0 = pts[i]
        x1, y1 = pts[i + 1]
        for dx in (-3, -2, -1, 1, 2, 3):
            col = (72, 140, 232) if abs(dx) == 3 else (126, 202, 255)
            line_px(img, x0 + dx, y0, x1 + dx, y1, col)
        line_px(img, x0, y0, x1, y1, (250, 254, 255))
        line_px(img, x0 + 1, y0, x1 + 1, y1, (226, 246, 255))
        if 2 <= i <= steps_n - 3 and rnd.random() < 0.55:
            bdir = -1 if i % 2 == 0 else 1
            bx, by = x1, y1
            for _ in range(rnd.randrange(3, 6)):
                bnx = max(8, min(W - 8, bx + bdir * rnd.randrange(8, 20)))
                bny = min(H - 22, by + rnd.randrange(7, 15))
                line_px(img, bx, by - 1, bnx, bny - 1, (96, 174, 248))
                line_px(img, bx, by, bnx, bny, (224, 246, 255))
                bx, by = bnx, bny
    veins(img, (118, 204, 255), (255, 252, 210), 6, rnd, life=42, branch=0.14, seeds=[(apex_x, apex_y + 2)] * 6)
    rect(img, apex_x - 9, apex_y - 2, apex_x + 10, apex_y + 3, (124, 204, 255))
    rect(img, apex_x - 6, apex_y - 4, apex_x + 7, apex_y + 4, (206, 242, 255))
    rect(img, apex_x - 3, apex_y - 3, apex_x + 4, apex_y + 3, (255, 255, 255))
    for _ in range(36):
        sx = apex_x + rnd.randrange(-46, 47)
        sy = apex_y + rnd.randrange(-24, 28)
        s = rnd.choice([1, 2])
        rect(img, sx, sy, sx + s, sy + s, rnd.choice([(255, 240, 128), (255, 255, 255), (132, 212, 255)]))
    frame(img, (14, 16, 28), (168, 122, 28), (252, 218, 76))
    return img


THEMES = [
    ("nether", "Пепел и лава", nether),
    ("end", "Пустота Края", end),
    ("ocean", "Морская пучина", ocean),
    ("sculk", "Древний город", sculk),
    ("enchant", "Стол зачарований", enchant),
    ("redstone", "Красный камень", redstone),
    ("copper", "Патина", copper),
    ("library", "Библиотека", library),
    ("taiga", "Снежная тайга", taiga),
    ("mushroom", "Грибной остров", mushroom),
    ("cherry", "Цветущая сакура", cherry),
    ("amethyst", "Аметистовая жеода", amethyst),
    ("bedrock", "Глубины бедрока", bedrock),
    ("monument", "Тёмный монумент", monument),
    ("mineshaft", "Паучья шахта", mineshaft),
    ("stormgold", "Грозовое золото", stormgold),
]

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for i, (key, _title, fn) in enumerate(THEMES):
        img = fn(random.Random(1000 + i))
        img.save(os.path.join(OUT, f"{key}.png"))
        print("wrote", key)
