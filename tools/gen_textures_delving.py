"""Draws the Delving Wand's icon (Valier Magic 1.6) from code. No image is used as input; nothing is copied, traced
or sampled from any other mod. Run from the repo root:

    python -I tools/gen_textures_delving.py [--sheet PATH]

Two layers, as the item draws them:
- delving_wand.png: the shaft (dark iron, Dawnstone gold bands and pommel) and the ember gem with a starlight glint;
- delving_wand_head.png: the claw that holds the gem, in greys; the game tints it with the tier's material colour.

--sheet PATH also writes a preview: both layers and the wand tinted for Steam (Bronze), LV (Dawnstone), HV
(Starmetal) and UXV, at 1x and 8x.
"""
import math
import os
import sys

from PIL import Image

sys.dont_write_bytecode = True
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures', 'items', 'confluence')

OUTLINE = (16, 12, 14)
SHAFT = [(40, 33, 34), (70, 59, 56), (104, 90, 80), (146, 130, 112)]
GOLD = [(120, 76, 30), (176, 120, 48), (222, 168, 72), (250, 212, 120)]
GEM = [(120, 24, 8), (196, 58, 14), (246, 118, 28), (255, 186, 80), (255, 236, 180)]
STAR = (170, 214, 255)
GREY = [(70, 70, 74), (104, 104, 108), (140, 140, 144), (178, 178, 182), (214, 214, 218)]

GEM_C = (11, 4)


def draw():
    base = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    head = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    b, h = base.load(), head.load()
    cx, cy = GEM_C

    # shaft: two pixels a row on the diagonal, lit edge and shaded edge; gold bands and pommel (Dawnstone)
    for i in range(6):
        x, y = 3 + i, 12 - i
        band = i in (1, 4)
        pal = GOLD if band else SHAFT
        b[x, y] = pal[3] + (255,)
        b[x + 1, y] = pal[1] + (255,)
    for (x, y), c in {(2, 13): GOLD[3], (3, 13): GOLD[1], (2, 14): GOLD[1], (1, 14): OUTLINE, (3, 14): OUTLINE,
                      (2, 15): OUTLINE, (1, 13): OUTLINE, (4, 13): OUTLINE}.items():
        b[x, y] = c + (255,)

    # claw (tinted): a collar ring round the gem, its corners drawn out into three prongs; lit from the upper left
    ring = []
    for y in range(cy - 2, cy + 3):
        for x in range(cx - 2, cx + 3):
            if max(abs(x - cx), abs(y - cy)) == 2:
                ring.append((x, y))
    prongs = [(cx - 3, cy - 3), (cx + 3, cy - 3), (cx + 3, cy + 3), (cx - 4, cy - 4), (cx + 4, cy - 4)]
    for x, y in ring + prongs:
        if not (0 <= x < 16 and 0 <= y < 16):
            continue
        light = (cx - x) + (cy - y)  # upper left is light
        k = 2 + (1 if light > 0 else -1 if light < 0 else 0) + (1 if light >= 3 else 0) - (1 if light <= -3 else 0)
        h[x, y] = GREY[max(0, min(4, k))] + (255,)
    # where the shaft meets the collar
    for (x, y), k in {(9, 7): 1, (10, 7): 0}.items():
        h[x, y] = GREY[k] + (255,)

    # gem: a 3x3 ember stone, bright core, a starlight glint at its upper left
    for y in range(cy - 1, cy + 2):
        for x in range(cx - 1, cx + 2):
            dx, dy = x - cx, y - cy
            c = GEM[4] if dx == 0 and dy == 0 else GEM[3] if dx + dy < 0 else GEM[2] if dx + dy == 0 else GEM[1]
            b[x, y] = c + (255,)
    b[cx - 1, cy - 1] = STAR + (255,)

    # a dark outline round the shaft, so it reads on any slot
    edge = []
    for y in range(16):
        for x in range(16):
            if b[x, y][3] or h[x, y][3]:
                continue
            n = [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
            if any(0 <= a < 16 and 0 <= c < 16 and b[a, c][3] and b[a, c][:3] in SHAFT + GOLD for a, c in n):
                edge.append((x, y))
    for x, y in edge:
        b[x, y] = OUTLINE + (255,)
    return base, head


def tint(img, rgb):
    out = img.copy()
    p = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, bb, a = p[x, y]
            if a:
                p[x, y] = (r * rgb[0] // 255, g * rgb[1] // 255, bb * rgb[2] // 255, a)
    return out


def sheet(base, head, path):
    # approximate tier tints (the game uses GregTech's colours, brightened)
    tints = [('Steam', (255, 170, 90)), ('LV', (255, 190, 110)), ('HV', (150, 190, 255)), ('UXV', (255, 120, 200))]
    s = Image.new('RGBA', (16 * 8 * (2 + len(tints)) + 10 * (2 + len(tints)), 16 * 8 + 40), (58, 58, 64, 255))
    x = 5
    for img in [base, head] + [Image.alpha_composite(base, tint(head, t)) for _, t in tints]:
        s.alpha_composite(img.resize((128, 128), Image.NEAREST), (x, 5))
        s.alpha_composite(img, (x, 140))
        x += 138
    s.save(path)


def main():
    base, head = draw()
    os.makedirs(OUT, exist_ok=True)
    base.save(os.path.join(OUT, 'delving_wand.png'))
    head.save(os.path.join(OUT, 'delving_wand_head.png'))
    print('wrote', os.path.join(OUT, 'delving_wand.png'), 'and delving_wand_head.png')
    if '--sheet' in sys.argv:
        sheet(base, head, sys.argv[sys.argv.index('--sheet') + 1])


if __name__ == '__main__':
    main()
