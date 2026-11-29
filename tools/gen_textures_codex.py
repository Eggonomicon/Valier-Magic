"""Draws the Valier Magic codex textures (research map backgrounds, frame and node widgets, the book spread) from
code: no image is used as input. One look for both schools: Sorcery's deep starry blue and Embers' warm brass, blended
on shared tabs. Run from anywhere:

    python tools/gen_textures_codex.py
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures', 'gui', 'codex')

INDIGO = (14, 18, 46)
NIGHT = (30, 42, 92)
UMBER = (38, 24, 16)
EMBER = (92, 52, 24)
BRASS = (196, 150, 72)
BRASS_DARK = (110, 78, 34)
BRASS_LIGHT = (240, 206, 128)
STAR = (196, 222, 255)
PARCHMENT = (226, 210, 172)
PARCHMENT_DARK = (190, 168, 124)


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def tile_noise(size, cells, seed):
    """Smooth value noise that tiles: a periodic lattice of `cells` x `cells`, cosine-interpolated."""
    rnd = random.Random(seed)
    lat = [[rnd.random() for _ in range(cells)] for _ in range(cells)]
    out = [[0.0] * size for _ in range(size)]
    step = size / cells
    for y in range(size):
        gy, fy = divmod(y / step, 1)
        gy = int(gy)
        ty = (1 - math.cos(fy * math.pi)) / 2
        for x in range(size):
            gx, fx = divmod(x / step, 1)
            gx = int(gx)
            tx = (1 - math.cos(fx * math.pi)) / 2
            a = lat[gy % cells][gx % cells]
            b = lat[gy % cells][(gx + 1) % cells]
            c = lat[(gy + 1) % cells][gx % cells]
            d = lat[(gy + 1) % cells][(gx + 1) % cells]
            out[y][x] = (a + (b - a) * tx) * (1 - ty) + (c + (d - c) * tx) * ty
    return out


def fbm(size, seed, octaves=((4, 0.55), (8, 0.3), (16, 0.15))):
    layers = [tile_noise(size, c, seed + i) for i, (c, _) in enumerate(octaves)]
    return [[sum(layers[i][y][x] * w for i, (_, w) in enumerate(octaves)) for x in range(size)] for y in range(size)]


def background(name, low, high, seed, stars, grid):
    size = 256
    n = fbm(size, seed)
    img = Image.new('RGB', (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            px[x, y] = mix(low, high, max(0.0, min(1.0, (n[y][x] - 0.25) * 1.6)))
    d = ImageDraw.Draw(img)
    if grid:  # faint brass grid on the map's 32-pixel cells, and rivets where lines cross
        for i in range(0, size, 32):
            for y in range(size):
                c = px[i, y]
                px[i, y] = mix(c, BRASS_DARK, 0.28)
            for x in range(size):
                c = px[x, i]
                px[x, i] = mix(c, BRASS_DARK, 0.28)
        for i in range(0, size, 32):
            for j in range(0, size, 32):
                d.point((i, j), fill=mix(px[i, j], BRASS, 0.6))
    rnd = random.Random(seed * 7 + 1)
    for _ in range(stars):  # stars: mostly faint points, a few with a soft cross
        x, y = rnd.randrange(size), rnd.randrange(size)
        b = rnd.random()
        px[x, y] = mix(px[x, y], STAR, 0.35 + 0.65 * b)
        if b > 0.93:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                xx, yy = (x + dx) % size, (y + dy) % size
                px[xx, yy] = mix(px[xx, yy], STAR, 0.35)
    img.save(os.path.join(OUT, name))


def bevel_rect(d, box, outer, light, dark, width):
    x0, y0, x1, y1 = box
    for i in range(width):
        t = i / max(1, width - 1)
        c = mix(light, dark, t)
        d.rectangle((x0 + i, y0 + i, x1 - i, y1 - i), outline=c)
    d.rectangle(box, outline=outer)


COPPER = (168, 96, 56)
COPPER_DARK = (92, 48, 24)


def widgets():
    img = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Frame 9-slice at (0, 0), 48 x 48, 16-pixel corners, edges tiled: an outer dark line, a brass bevel, a copper
    # channel (where the ember runes sit, drawn by the screen) and a thin inner brass lip.
    d.rectangle((0, 0, 47, 47), fill=(30, 20, 10, 255))
    bevel_rect(d, (1, 1, 46, 46), (30, 20, 10, 255), BRASS_LIGHT + (255,), BRASS_DARK + (255,), 3)
    d.rectangle((4, 4, 43, 43), fill=COPPER_DARK + (255,))
    for i in range(4, 10):  # the copper channel: darker toward its middle
        t = abs(i - 6.5) / 3.5
        c = mix(COPPER, COPPER_DARK, 1 - t)
        d.rectangle((i, i, 47 - i, 47 - i), outline=c + (255,))
    d.rectangle((10, 10, 37, 37), outline=BRASS_LIGHT + (255,))
    d.rectangle((11, 11, 36, 36), outline=(24, 16, 8, 255))
    d.rectangle((12, 12, 35, 35), fill=(0, 0, 0, 0))
    for cx, cy in ((7, 7), (40, 7), (7, 40), (40, 40)):  # brass rosettes with a star rivet on the corners
        d.ellipse((cx - 6, cy - 6, cx + 6, cy + 6), fill=BRASS + (255,), outline=BRASS_DARK + (255,))
        d.polygon([(cx, cy - 4), (cx + 1, cy - 1), (cx + 4, cy), (cx + 1, cy + 1), (cx, cy + 4), (cx - 1, cy + 1),
                   (cx - 4, cy), (cx - 1, cy - 1)], fill=BRASS_LIGHT + (255,))
        d.point((cx, cy), fill=(255, 255, 255, 255))
    # Brass ring node at (48, 0), 26 x 26: a copper rim inside brass, a dark well for the icon.
    d.ellipse((48, 0, 73, 25), fill=(30, 20, 8, 255))
    d.ellipse((49, 1, 72, 24), fill=BRASS + (255,))
    d.ellipse((50, 2, 71, 23), outline=BRASS_LIGHT + (255,))
    d.ellipse((52, 4, 69, 21), fill=COPPER_DARK + (255,))
    d.ellipse((53, 5, 68, 20), fill=(16, 14, 22, 240))
    # The older round frame at (74, 0) stays (other code may draw it).
    d.ellipse((74, 0, 99, 25), fill=(30, 20, 8, 255))
    d.ellipse((75, 1, 98, 24), fill=BRASS + (255,))
    d.ellipse((76, 2, 97, 23), outline=BRASS_LIGHT + (255,))
    d.ellipse((77, 3, 96, 22), fill=(16, 14, 22, 235))
    # Glow at (100, 0), 32 x 32: soft white, tinted when drawn.
    for r in range(16, 0, -1):
        a = int(150 * (1 - r / 16) ** 1.6)
        d.ellipse((116 - r, 16 - r, 116 + r - 1, 16 + r - 1), fill=(255, 255, 255, a))
    # Star dot at (132, 0), 8 x 8.
    d.ellipse((133, 1, 138, 6), fill=(255, 255, 255, 90))
    for x, y in ((135, 3), (136, 3), (135, 4), (136, 4)):
        d.point((x, y), fill=(255, 255, 255, 255))
    # Major research frame at (176, 0), 36 x 36: a crystal-cut square with four brass spikes and starlight facets.
    cx, cy = 193.5, 17.5
    spikes = []
    for k in range(8):
        a = math.pi / 4 * k
        r = 17.5 if k % 2 == 0 else 11.5
        spikes.append((cx + r * math.cos(a - math.pi / 4), cy + r * math.sin(a - math.pi / 4)))
    d.polygon(spikes, fill=BRASS_DARK + (255,), outline=(30, 20, 8, 255))
    inner = [(cx + 0.82 * (x - cx), cy + 0.82 * (y - cy)) for x, y in spikes]
    d.polygon(inner, fill=BRASS + (255,))
    d.rectangle((183, 7, 204, 28), fill=(60, 70, 130, 255), outline=BRASS_LIGHT + (255,))
    d.polygon([(184, 8), (203, 8), (193, 17)], fill=(84, 100, 170, 255))
    d.polygon([(184, 27), (203, 27), (193, 18)], fill=(40, 48, 100, 255))
    d.rectangle((186, 10, 201, 25), fill=(16, 14, 26, 240))
    # Tabs at (0, 48): 28 x 24, plain and chosen; the right-side ones (mirrored) at (56, 48) and (84, 48).
    for i, (fill, edge) in enumerate((((54, 40, 30), BRASS_DARK), ((92, 70, 44), BRASS_LIGHT))):
        x = i * 28
        d.rounded_rectangle((x, 48, x + 27, 71), radius=4, fill=fill + (255,), outline=edge + (255,))
        d.line((x + 27, 49, x + 27, 70), fill=fill + (255,))
        x = 56 + i * 28
        d.rounded_rectangle((x, 48, x + 27, 71), radius=4, fill=fill + (255,), outline=edge + (255,))
        d.line((x, 49, x, 70), fill=fill + (255,))
    # Eight rune glyphs at (0, 96), 8 x 8 each, white (tinted ember when drawn): Valier's own marks.
    glyphs = [
        [(1, 1, 1, 6), (1, 1, 5, 1), (1, 4, 4, 4)],
        [(3, 0, 3, 7), (0, 3, 6, 3), (1, 6, 5, 6)],
        [(0, 6, 3, 1), (3, 1, 6, 6), (1, 4, 5, 4)],
        [(1, 0, 1, 7), (5, 0, 5, 7), (1, 3, 5, 5)],
        [(0, 1, 6, 1), (3, 1, 3, 6), (1, 6, 5, 6)],
        [(1, 1, 5, 5), (5, 1, 1, 5), (3, 0, 3, 7)],
        [(0, 3, 3, 0), (3, 0, 6, 3), (3, 0, 3, 7)],
        [(1, 1, 5, 1), (5, 1, 5, 6), (1, 6, 5, 6), (1, 3, 3, 3)],
    ]
    for i, g in enumerate(glyphs):
        for x0, y0, x1, y1 in g:
            d.line((i * 8 + x0, 96 + y0, i * 8 + x1, 96 + y1), fill=(255, 255, 255, 255))
    img.save(os.path.join(OUT, 'widgets.png'))


def book():
    img = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # The spread at (0, 0), 256 x 180: a dark cover edge, two parchment pages, the binding, brass corners.
    d.rounded_rectangle((0, 0, 255, 179), radius=6, fill=(44, 30, 22, 255), outline=(20, 12, 8, 255))
    rnd = random.Random(5)
    n = fbm(128, 11, ((4, 0.6), (16, 0.4)))
    for side in (0, 1):
        x0 = 8 + side * 122
        for y in range(6, 174):
            for x in range(x0, x0 + 118):
                v = n[y % 128][x % 128]
                edge = min(x - x0, x0 + 117 - x, y - 6, 173 - y)
                t = (v - 0.3) * 0.5 + (0.35 if edge < 4 else 0.0)
                c = mix(PARCHMENT, PARCHMENT_DARK, max(0.0, min(1.0, t)))
                img.putpixel((x, y), c + (255,))
    for y in range(6, 174):  # the binding: shade toward the middle
        for x in range(118, 138):
            t = 1 - abs(x - 127.5) / 10
            c = img.getpixel((x, y))
            if c[3] == 0 or (126 <= x <= 129):
                img.putpixel((x, y), mix((60, 40, 28), (30, 20, 14), t) + (255,))
            else:
                img.putpixel((x, y), mix(c[:3], (120, 96, 64), t * 0.6) + (255,))
    for cx, cy in ((4, 4), (251, 4), (4, 175), (251, 175)):
        d.ellipse((cx - 5, cy - 5, cx + 5, cy + 5), fill=BRASS + (255,), outline=BRASS_DARK + (255,))
        d.point((cx, cy), fill=BRASS_LIGHT + (255,))
    # Arrows at (0, 184): next (18 x 10), previous, then their hover versions below; back (16 x 16) at (36, 184).
    for row, col in ((0, BRASS_DARK), (1, BRASS_LIGHT)):
        y = 184 + row * 12
        d.polygon([(0, y + 2), (12, y + 2), (12, y), (17, y + 5), (12, y + 10), (12, y + 8), (0, y + 8)],
                  fill=col + (255,), outline=(30, 20, 8, 255))
        d.polygon([(35, y + 2), (23, y + 2), (23, y), (18, y + 5), (23, y + 10), (23, y + 8), (35, y + 8)],
                  fill=col + (255,), outline=(30, 20, 8, 255))
    for row, col in ((0, BRASS_DARK), (1, BRASS_LIGHT)):
        x = 36 + row * 16
        d.arc((x + 2, 186, x + 14, 198), 200, 520, fill=col + (255,), width=2)
        d.polygon([(x + 1, 190), (x + 6, 190), (x + 3, 194)], fill=col + (255,))
    # A sunburst halo at (72, 184), 48 x 48, for a recipe's result: soft gold rays, drawn turning.
    for k in range(16):
        a = math.pi * 2 * k / 16
        long = 23 if k % 2 == 0 else 16
        x1, y1 = 96 + long * math.cos(a), 208 + long * math.sin(a)
        xl, yl = 96 + 4 * math.cos(a + 0.18), 208 + 4 * math.sin(a + 0.18)
        xr, yr = 96 + 4 * math.cos(a - 0.18), 208 + 4 * math.sin(a - 0.18)
        d.polygon([(xl, yl), (x1, y1), (xr, yr)], fill=(255, 214, 120, 120 if k % 2 == 0 else 80))
    for r in range(12, 0, -1):
        d.ellipse((96 - r, 208 - r, 96 + r, 208 + r), fill=(255, 236, 180, int(140 * (1 - r / 12))))
    d.ellipse((86, 198, 106, 218), outline=BRASS + (255,))
    # Divider flourishes at (124, 184): a long one (96 x 8) and a short one (32 x 8) below it.
    y = 188
    d.line((126, y, 214, y), fill=BRASS_DARK + (255,))
    d.polygon([(170, y - 3), (174, y), (170, y + 3), (166, y)], fill=BRASS_DARK + (255,))
    for cx in (152, 188):
        d.ellipse((cx - 2, y - 2, cx + 2, y + 2), outline=BRASS_DARK + (255,))
    d.polygon([(124, y), (130, y - 2), (130, y + 2)], fill=BRASS_DARK + (255,))
    d.polygon([(219, y), (213, y - 2), (213, y + 2)], fill=BRASS_DARK + (255,))
    y = 198
    d.line((126, y, 154, y), fill=BRASS_DARK + (255,))
    d.polygon([(140, y - 3), (143, y), (140, y + 3), (137, y)], fill=BRASS_DARK + (255,))
    img.save(os.path.join(OUT, 'book.png'))


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    background('map_sorcery.png', INDIGO, NIGHT, 21, 260, False)
    background('map_embers.png', UMBER, EMBER, 22, 40, True)
    background('map_shared.png', (24, 22, 40), (70, 50, 52), 23, 140, False)
    widgets()
    book()
    print('codex textures written to', OUT)
