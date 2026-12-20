"""Draws the six textures Valier Magic 1.7.4 asked for but never shipped (they showed pink and black in NEI). Drawn
from code with the Confluence helpers; no image is used as input and nothing is copied or traced from any other mod.
Run from the repo root:

    python -I tools/gen_textures_175.py [--sheet PATH]

- The arena altar (blocks/confluence/realm_altar_arena): realm stone with the altars' carved Dawnstone ring, and in
  it crossed blades of ember and starlight over a dark well (the altar that calls the earlier bosses back).
- Confluence Signet (ring): a Dawnstone band with a two-tone stone, ember on the warm side, starlight on the cool side.
- Quintessence Vial (belt): a glass vial on a leather loop, filled with gold and blue Quintessence, copper stopper.
- Orrery Belt: a leather strap with a brass orrery buckle, two rings and three small planets.
- Kindled Charm: a copper charm on a cord with an ember flame in a dark setting.
- Rune Charm: a slate disc on a silver cord with three cut rune marks, glowing blue.
"""
import importlib.util
import math
import os
import sys

from PIL import Image

sys.dont_write_bytecode = True


def _load(name):
    spec = importlib.util.spec_from_file_location(name, os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                                                     name + '.py'))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


C = _load('gen_textures_confluence')
mix, step, shade, blank, outline = C.mix, C.step, C.shade, C.blank, C.outline
DAWN, EMBER, STAR, SILVER, COPPER = C.DAWN, C.EMBER, C.STAR, C.SILVER, C.COPPER
GOLDQ, BLUEQ, WHITE = C.GOLDQ, C.BLUEQ, C.WHITE
REALM = [(14, 12, 30), (22, 20, 44), (30, 28, 58), (40, 38, 74), (52, 50, 92), (66, 64, 112), (84, 82, 134)]
LEATHER = [(40, 24, 14), (58, 36, 20), (78, 50, 28), (98, 64, 36), (120, 80, 46)]
SLATE = [(30, 32, 40), (44, 46, 56), (58, 60, 72), (74, 76, 90), (92, 94, 110)]
GLASS_EDGE = (150, 180, 210)


def P(c, a=255):
    return tuple(c[:3]) + (a,)


def save(img, kind, name):
    return C.save(img, kind, name)


def disc(px, cx, cy, r, colour_at):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if d <= r:
                c = colour_at(x, y, d)
                if c is not None:
                    px[x, y] = P(c)


def lit(x, y, cx, cy):
    return C.facing(x + 0.5, y + 0.5, cx, cy)


# ---------------------------------------------------------------- the arena altar

def arena_altar():
    img = C.stone(301, pal=REALM)
    px = img.load()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if 5.2 < r < 6.4:
                px[x, y] = P(step(DAWN, 0.5 + 0.3 * (1 if (x + y) % 2 else 0)))
            elif r <= 4.4:
                px[x, y] = P(mix((10, 8, 18), (30, 24, 50), r / 4.4))
    # two crossed blades: ember from top left to bottom right, starlight from top right to bottom left
    for i in range(-3, 4):
        x1, y1 = 7 + i, 7 + i
        x2, y2 = 8 - i, 7 + i
        t = 0.45 + 0.08 * (3 - abs(i))
        px[x1, y1] = P(step(EMBER, t - 0.05))
        px[x2, y2] = P(step(STAR, t + 0.1))
    for (x, y) in ((4, 4), (11, 4)):  # the hilts
        px[x, y] = P(DAWN[5])
    px[7, 8] = px[8, 8] = P((255, 246, 214))  # where they cross
    C.bevel(img, up=1.3, down=0.6)
    save(img, 'blocks', 'realm_altar_arena')


# ---------------------------------------------------------------- the baubles

def signet():
    img = blank()
    px = img.load()
    cx, cy = 8.0, 9.5

    def band(x, y, d):
        if d < 3.4:
            return None
        return step(DAWN, 0.45 + 0.35 * lit(x, y, cx, cy))
    disc(px, cx, cy, 5.4, band)
    # the stone on top of the band, split warm and cool
    for y in range(2, 7):
        for x in range(5, 11):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 4.5)
            if d <= 2.9:
                t = 0.55 + 0.3 * C.facing(x + 0.5, y + 0.5, 8, 4.5)
                px[x, y] = P(step(EMBER, t) if x < 8 else step(STAR, t + 0.1))
    outline(img, (40, 24, 8))
    px[6, 3] = P((255, 246, 214))
    px[9, 3] = P(STAR[6])
    save(img, 'items', 'confluence_signet')


def vial():
    img = blank()
    px = img.load()
    # the leather loop it hangs from
    for x in range(4, 12):
        px[x, 1] = P(step(LEATHER, 0.6 if x % 3 else 0.3))
    px[4, 2] = px[11, 2] = P(LEATHER[2])
    # the copper stopper
    for y in (2, 3):
        for x in range(6, 10):
            px[x, y] = P(step(COPPER, 0.75 if y == 2 else 0.45))
    # the neck and body of the vial
    for y in range(4, 15):
        half = 1 if y < 7 else 3 if y < 9 else 4
        for x in range(8 - half, 8 + half):
            edge = x in (8 - half, 8 + half - 1) or y == 14
            if edge:
                px[x, y] = P(GLASS_EDGE)
            elif y >= 7:
                v = C.qfield(x, y, 0.15)
                px[x, y] = P(C.qcolour(v))
            else:
                px[x, y] = P((90, 110, 140), 200)
    outline(img, (20, 24, 40))
    px[6, 9] = px[6, 10] = P(WHITE)  # the glint
    save(img, 'items', 'quintessence_vial')


def orrery():
    img = blank()
    px = img.load()
    # the strap across the middle
    for y in range(6, 10):
        for x in range(16):
            t = 0.55 if y in (7, 8) else 0.3
            px[x, y] = P(step(LEATHER, t + (0.1 if (x + y) % 5 == 0 else 0)))
    for x in range(0, 16, 3):
        px[x, 7] = P(LEATHER[0])  # the stitching
    cx, cy = 8.0, 8.0

    def buckle(x, y, d):
        if 4.6 < d <= 5.6 or 2.6 < d <= 3.4:
            return step(DAWN, 0.5 + 0.35 * lit(x, y, cx, cy))
        if d <= 1.6:
            return step(GOLDQ, 0.9 - d * 0.2)
        return None
    disc(px, cx, cy, 5.6, buckle)
    px[12, 4] = P(STAR[5])   # a planet on the outer ring
    px[3, 10] = P(EMBER[4])  # one on the outer ring the other side
    px[10, 10] = P(SILVER[4])  # one on the inner ring
    outline(img, (30, 18, 8))
    save(img, 'items', 'orrery_belt')


def kindled_charm():
    img = blank()
    px = img.load()
    for i in range(5):  # the cord, a V from the top corners
        px[3 + i, i] = px[12 - i, i] = P(step(LEATHER, 0.5))
    cx, cy = 8.0, 10.0

    def setting(x, y, d):
        if d > 3.6:
            return step(COPPER, 0.4 + 0.35 * lit(x, y, cx, cy))
        return (24, 10, 6)
    disc(px, cx, cy, 5.0, setting)
    # the flame inside
    flame = [(8, 7), (7, 8), (8, 8), (7, 9), (8, 9), (9, 9), (6, 10), (7, 10), (8, 10), (9, 10), (7, 11), (8, 11),
             (9, 11), (8, 12)]
    for (x, y) in flame:
        t = 0.95 - (abs(x + 0.5 - 8) + abs(y - 10)) * 0.17
        px[x, y] = P(step(EMBER, t))
    outline(img, (36, 16, 6))
    px[6, 7] = P(COPPER[5])
    save(img, 'items', 'kindled_charm')


def rune_charm():
    img = blank()
    px = img.load()
    for i in range(5):  # a silver chain
        px[3 + i, i] = px[12 - i, i] = P(SILVER[4] if i % 2 else SILVER[2])
    cx, cy = 8.0, 10.0

    def slate(x, y, d):
        if d > 4.3:
            return step(SILVER, 0.5 + 0.3 * lit(x, y, cx, cy))
        return step(SLATE, 0.5 + 0.35 * lit(x, y, cx, cy))
    disc(px, cx, cy, 5.3, slate)
    runes = [[(5, 8), (5, 9), (5, 10), (6, 9)],      # the first mark
             [(8, 7), (7, 8), (9, 8), (8, 9), (8, 10)],
             [(10, 9), (11, 10), (10, 11), (11, 8)]]
    for k, mark in enumerate(runes):
        for (x, y) in mark:
            px[x, y] = P(step(STAR, 0.7 + 0.1 * k))
    outline(img, (16, 18, 26))
    save(img, 'items', 'rune_charm')


def sheet(path):
    names = [('blocks', 'realm_altar_arena'), ('items', 'confluence_signet'), ('items', 'quintessence_vial'),
             ('items', 'orrery_belt'), ('items', 'kindled_charm'), ('items', 'rune_charm')]
    out = Image.new('RGBA', (len(names) * 136 + 8, 144), (40, 40, 48, 255))
    for i, (kind, name) in enumerate(names):
        img = Image.open(os.path.join(C.ASSETS, kind, 'confluence', name + '.png')).resize((128, 128), Image.NEAREST)
        out.alpha_composite(img, (8 + i * 136, 8))
    out.save(path)


def main():
    arena_altar()
    signet()
    vial()
    orrery()
    kindled_charm()
    rune_charm()
    if '--sheet' in sys.argv:
        sheet(sys.argv[sys.argv.index('--sheet') + 1])
    for p in C.WRITTEN:
        print(os.path.relpath(p, C.ROOT))


if __name__ == '__main__':
    main()
