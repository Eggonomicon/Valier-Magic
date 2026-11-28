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


def widgets():
    img = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Frame 9-slice at (0, 0), 48 x 48, 16-pixel corners: brass band, dark inner lip, a star rivet in each corner.
    bevel_rect(d, (0, 0, 47, 47), (40, 26, 10, 255), BRASS_LIGHT + (255,), BRASS_DARK + (255,), 5)
    d.rectangle((5, 5, 42, 42), outline=(24, 16, 8, 255))
    d.rectangle((6, 6, 41, 41), fill=(0, 0, 0, 0))
    for cx, cy in ((7, 7), (40, 7), (7, 40), (40, 40)):
        d.polygon([(cx, cy - 4), (cx + 1, cy - 1), (cx + 4, cy), (cx + 1, cy + 1), (cx, cy + 4), (cx - 1, cy + 1),
                   (cx - 4, cy), (cx - 1, cy - 1)], fill=BRASS_LIGHT + (255,))
        d.point((cx, cy), fill=(255, 255, 255, 255))
    # Square node frame at (48, 0), 26 x 26.
    bevel_rect(d, (48, 0, 73, 25), (30, 20, 8, 255), BRASS_LIGHT + (255,), BRASS_DARK + (255,), 3)
    d.rectangle((51, 3, 70, 22), fill=(16, 14, 22, 235))
    # Round node frame at (74, 0), 26 x 26.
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
    d.point((135, 3), fill=(255, 255, 255, 255))
    d.point((136, 3), fill=(255, 255, 255, 255))
    d.point((135, 4), fill=(255, 255, 255, 255))
    d.point((136, 4), fill=(255, 255, 255, 255))
    # Tabs at (0, 48): 28 x 24, plain and chosen (sticks out further, brighter).
    for i, (fill, edge) in enumerate((((54, 40, 30), BRASS_DARK), ((92, 70, 44), BRASS_LIGHT))):
        x = i * 28
        d.rounded_rectangle((x, 48, x + 27, 71), radius=4, fill=fill + (255,), outline=edge + (255,))
        d.line((x + 27, 49, x + 27, 70), fill=fill + (255,))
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
    # A starlight ribbon down from the top of the right page.
    for y in range(0, 60):
        for x in range(214, 222):
            t = (x - 214) / 7
            img.putpixel((x, y), mix(NIGHT, (70, 96, 180), 1 - abs(t - 0.5) * 2) + (255,))
    d.polygon([(214, 60), (218, 55), (222, 60)], fill=(0, 0, 0, 0))
    img.putpixel((218, 20), STAR + (255,))
    img.putpixel((218, 34), STAR + (255,))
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
    img.save(os.path.join(OUT, 'book.png'))


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    background('map_sorcery.png', INDIGO, NIGHT, 21, 260, False)
    background('map_embers.png', UMBER, EMBER, 22, 40, True)
    background('map_shared.png', (24, 22, 40), (70, 50, 52), 23, 140, False)
    widgets()
    book()
    print('codex textures written to', OUT)
