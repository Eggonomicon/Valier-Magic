"""Draws the materials of the Starlight machines' 3D models (16 x 16 block textures, the same scale as GregTech's and
Thaumcraft's blocks) and the sprites their renderers use (crystals, glow). Valier's own art, drawn from code: no image
is used as input. The look sits beside the Ember machines: brass and copper trims, polished marble, Starmetal's deep
blue, and starlight. Run from anywhere:

    python tools/gen_textures_sorcery_models.py
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BLOCKS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures', 'blocks', 'sorcery', 'model')
SPRITES = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures', 'models', 'sorcery')


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def shade(c, k):
    return tuple(clamp(v * k) for v in c)


def noise(seed, size=16):
    r = random.Random(seed)
    return [[r.random() for _ in range(size)] for _ in range(size)]


def save(img, name, folder=BLOCKS):
    os.makedirs(folder, exist_ok=True)
    img.save(os.path.join(folder, name + '.png'))


def marble(name, base, vein, seed):
    """A carved marble panel: a bevel round the edge (light top left, shadow bottom right), a groove two pixels in,
    soft veins running across, so a big face reads as dressed stone, like GregTech's casings."""
    img = Image.new('RGBA', (16, 16))
    n = noise(seed)
    r = random.Random(seed + 1)
    veins = [(r.uniform(-4, 16), r.uniform(0.6, 1.4), r.uniform(0.6, 1.4)) for _ in range(2)]
    for y in range(16):
        for x in range(16):
            c = mix(base, shade(base, 0.9), n[y][x] * 0.7)
            for off, slope, width in veins:
                d = abs((y - off) - slope * x * 0.6 - math.sin(x * 0.7 + off) * 1.2)
                if d < width:
                    c = mix(c, vein, (1 - d / width) * 0.5)
            if x == 0 or y == 0:
                c = mix(c, (255, 255, 255), 0.3)
            elif x == 15 or y == 15:
                c = shade(c, 0.72)
            elif (x in (2, 13) and 2 <= y <= 13) or (y in (2, 13) and 2 <= x <= 13):
                c = shade(c, 0.86 if (x == 2 or y == 2) else 1.06)  # the groove: shadowed above, lit below
            img.putpixel((x, y), c + (255,))
    # a small four-point star cut into the middle of the panel (shadowed edge, lit edge)
    for (x, y) in ((7, 5), (8, 5), (5, 7), (5, 8), (7, 6), (8, 6), (6, 7), (6, 8), (7, 7), (8, 7), (7, 8)):
        img.putpixel((x, y), shade(img.getpixel((x, y))[:3], 0.84) + (255,))
    for (x, y) in ((7, 10), (8, 10), (10, 7), (10, 8), (8, 9), (9, 8), (8, 8)):
        img.putpixel((x, y), mix(img.getpixel((x, y))[:3], (255, 255, 255), 0.2) + (255,))
    save(img, name)


def metal(name, light, dark, seed, rivets=True, stars=False, panel=False, engraved=False):
    """Brushed metal: lit from the top left, a bright edge line, a dark lip, brass rivets in the corners."""
    img = Image.new('RGBA', (16, 16))
    n = noise(seed)
    r = random.Random(seed)
    for y in range(16):
        for x in range(16):
            t = (y / 15) * 0.7 + (x / 15) * 0.3
            c = mix(light, dark, t)
            c = mix(c, shade(c, 1.08 if (y % 3 == 0) else 0.97), 0.5)  # brushed lines
            c = mix(c, shade(c, 0.9), n[y][x] * 0.35)
            if y == 0 or x == 0:
                c = mix(c, (255, 255, 255), 0.35)
            if y == 15 or x == 15:
                c = shade(dark, 0.7)
            img.putpixel((x, y), c + (255,))
    if panel:  # a raised plate: a dark seam two pixels in, lit on its lower right
        for i in range(2, 14):
            for (x, y) in ((i, 2), (2, i)):
                img.putpixel((x, y), shade(dark, 0.65) + (255,))
            for (x, y) in ((i, 13), (13, i)):
                img.putpixel((x, y), mix(light, (255, 255, 255), 0.25) + (255,))
    if engraved:  # a fine engraved line along the middle
        for x in range(3, 13):
            img.putpixel((x, 7), shade(dark, 0.8) + (255,))
            img.putpixel((x, 8), mix(light, (255, 255, 255), 0.3) + (255,))
    if rivets:
        for cx, cy in ((2, 2), (13, 2), (2, 13), (13, 13)):
            img.putpixel((cx, cy), mix(light, (255, 255, 255), 0.6) + (255,))
            img.putpixel((cx + 1, cy + 1), shade(dark, 0.6) + (255,))
    if stars:
        for _ in range(6):
            x, y = r.randrange(2, 14), r.randrange(2, 14)
            img.putpixel((x, y), (220, 236, 255, 255))
    save(img, name)


def inlay(name, ground, line, seed):
    """A dark starfield inlay with one small constellation drawn in light lines (for the altars' tops)."""
    img = Image.new('RGBA', (16, 16))
    r = random.Random(seed)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 10.6
            img.putpixel((x, y), mix(ground, shade(ground, 0.55), d) + (255,))
    for _ in range(10):
        x, y = r.randrange(1, 15), r.randrange(1, 15)
        img.putpixel((x, y), mix(ground, (200, 220, 255), 0.5) + (255,))
    pts = [(3, 11), (6, 6), (9, 8), (12, 4), (10, 12)]
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        steps = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(steps + 1):
            x = round(x0 + (x1 - x0) * i / steps)
            y = round(y0 + (y1 - y0) * i / steps)
            img.putpixel((x, y), mix(ground, line, 0.55) + (255,))
    for x, y in pts:
        img.putpixel((x, y), line + (255,))
    save(img, name)


def glass(name, tint, seed):
    """Lens glass: clear with a soft tint, a bright crescent highlight and a thin rim."""
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            c = mix(tint, (255, 255, 255), 0.25 + 0.25 * (1 - d / 10.6))
            if 4.5 < math.hypot(x - 5.5, y - 5.5) < 6.0 and x < 8 and y < 8:
                c = mix(c, (255, 255, 255), 0.7)
            img.putpixel((x, y), c + (255,))
    save(img, name)


def ember(name):
    """Glowing ember stone: hot cracks in a dark crust."""
    img = Image.new('RGBA', (16, 16))
    n = noise(77)
    for y in range(16):
        for x in range(16):
            v = n[y][x]
            hot = (math.sin(x * 1.3 + y * 0.7) + math.sin(y * 1.1 - x * 0.4)) * 0.5
            c = mix((60, 24, 10), (255, 150, 50), max(0.0, hot * 0.8 + v * 0.3))
            img.putpixel((x, y), c + (255,))
    save(img, name)


def crystal_sprite(name, tint):
    """A crystal face (32 x 32): pale facets with a bright edge, for the renderers' floating crystals."""
    img = Image.new('RGBA', (32, 32))
    for y in range(32):
        for x in range(32):
            t = y / 31
            c = mix((255, 255, 255), tint, 0.25 + 0.6 * t)
            if (x + y) % 11 == 0:
                c = mix(c, (255, 255, 255), 0.5)
            if x < 2 or y < 2:
                c = mix(c, (255, 255, 255), 0.7)
            img.putpixel((x, y), c + (235,))
    save(img, name, SPRITES)


def glow_sprite(name):
    """A soft white disc (64 x 64) with a faint four-point star, tinted and added when drawn."""
    img = Image.new('RGBA', (64, 64))
    for y in range(64):
        for x in range(64):
            d = math.hypot(x - 31.5, y - 31.5) / 32
            a = max(0.0, 1 - d) ** 2.2
            ray = max(0.0, 1 - abs(x - 31.5) / 1.6) * max(0.0, 1 - d) + max(0.0, 1 - abs(y - 31.5) / 1.6) * max(0.0, 1 - d)
            img.putpixel((x, y), (255, 255, 255, clamp(255 * min(1.0, a + ray * 0.6))))
    save(img, name, SPRITES)


if __name__ == '__main__':
    marble('marble', (214, 208, 196), (160, 158, 168), 1)
    marble('marble_dark', (64, 60, 72), (112, 110, 134), 2)
    metal('brass', (236, 198, 112), (140, 96, 40), 3, engraved=True)
    metal('gold', (255, 232, 140), (196, 140, 40), 4)
    metal('copper', (226, 140, 92), (120, 60, 30), 5)
    metal('starmetal', (92, 112, 210), (24, 30, 80), 6, rivets=False, stars=True, panel=True)
    metal('neutronium', (110, 104, 126), (30, 28, 40), 7, rivets=True, panel=True)
    inlay('inlay', (14, 20, 56), (150, 200, 255), 8)
    inlay('inlay_celestial', (34, 16, 60), (230, 190, 255), 9)
    glass('glass', (176, 214, 255), 10)
    glass('glass_ember', (255, 196, 140), 11)
    ember('ember')
    crystal_sprite('crystal', (150, 196, 255))
    crystal_sprite('crystal_celestial', (196, 150, 255))
    glow_sprite('glow')
    print('model textures ->', BLOCKS, 'and', SPRITES)
