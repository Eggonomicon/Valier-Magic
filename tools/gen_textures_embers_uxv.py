"""Draws the Valier Embers UXV age's original textures from code (no image is used as input): the four Confluence
Ascendant pieces (icons, 16x16, and the two worn layers, 64x32), the Eternal Spark, the Stellar Heart and the
confluence core part (grey, tinted by its material like every forged part). Palette: magmatter violet, star-matter
gold and the Embers glow. Run from anywhere:

    python tools/gen_textures_embers_uxv.py
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures')
ITEMS = os.path.join(TEX, 'items', 'embers')
ARMOR = os.path.join(TEX, 'models', 'armor', 'embers')

PALETTE = {
    '.': None,
    'k': (22, 16, 34),      # outline
    'v': (70, 36, 120),     # magmatter dark
    'V': (128, 74, 200),    # magmatter
    'w': (196, 160, 255),   # magmatter light
    'g': (160, 110, 28),    # star matter dark
    'G': (236, 186, 58),    # star matter
    'Y': (255, 238, 150),   # star matter light
    'e': (236, 120, 40),    # ember glow
    'E': (255, 210, 110),   # ember core
    's': (255, 255, 255),   # starlight
    '1': (52, 52, 58),      # greys (tinted parts)
    '2': (96, 96, 104),
    '3': (150, 150, 158),
    '4': (206, 206, 212),
    '5': (246, 246, 250),
}

HELM = [
    "................",
    "................",
    ".....kkkkkk.....",
    "....kVwwwwVk....",
    "...kVVVwwVVVk...",
    "..kVVVVVVVVVVk..",
    "..kGGGGYYGGGGk..",
    "..kVkkEssEkkVk..",
    "..kVk.kEEk.kVk..",
    "..kVk......kVk..",
    "..kVk......kVk..",
    "..kGk......kGk..",
    "...k........k...",
    "................",
    "................",
    "................",
]

CHEST = [
    "................",
    "..kkkk....kkkk..",
    ".kVVwVk..kVwVVk.",
    ".kVVVVVkkVVVVVk.",
    ".kkkVVGGGGVVkkk.",
    "...kVVGEEGVVk...",
    "...kVVGEEGVVk...",
    "...kVVVGGVVVk...",
    "...kVwVVVVwVk...",
    "...kVVVVVVVVk...",
    "...kGGGYYGGGk...",
    "...kVVVVVVVVk...",
    "...kVVVkkVVVk...",
    "....kkk..kkk....",
    "................",
    "................",
]

LEGS = [
    "................",
    "................",
    "...kkkkkkkkkk...",
    "...kGGGYYGGGk...",
    "...kVVVEEVVVk...",
    "...kVVVkkVVVk...",
    "...kVVk..kVVk...",
    "...kVwk..kwVk...",
    "...kVVk..kVVk...",
    "...kVVk..kVVk...",
    "...kVwk..kwVk...",
    "...kVVk..kVVk...",
    "...kGGk..kGGk...",
    "...kkkk..kkkk...",
    "................",
    "................",
]

BOOTS = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "...kkkk..kkkk...",
    "...kVVk..kVVk...",
    "...kVwk..kwVk...",
    "...kVVk..kVVk...",
    "...kGGk..kGGk...",
    "..kVVVk..kVVVk..",
    ".kVVVVk..kVVVVk.",
    ".kVVVEk..kEVVVk.",
    ".kGGYGk..kGYGGk.",
    ".kkkkkk..kkkkkk.",
    "................",
]


def outline(grid):
    for y in range(16):
        for x in range(16):
            if grid[y][x] != '.':
                continue
            if any(0 <= x + dx < 16 and 0 <= y + dy < 16 and grid[y + dy][x + dx] not in '.k'
                   for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                grid[y][x] = 'k'
    return [''.join(r) for r in grid]


def spark():
    """A four-pointed star of star matter round an ember core, magmatter at its tips."""
    grid = [['.'] * 16 for _ in range(16)]
    c = 7.5
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - c), abs(y - c)
            star = min(dx, dy) <= 0.5 and dx + dy <= 7.0 or dx * dy <= 2.0 and dx + dy <= 4.0  # arms along the axes
            if not star:
                continue
            r = math.hypot(dx, dy)
            grid[y][x] = 'E' if r < 1.3 else 'e' if r < 2.3 else 'Y' if r < 3.6 else 'G' if r < 5.2 else 'V'
    return outline(grid)


def heart():
    """A cut stellar gem in magmatter, a gold setting and a white highlight."""
    grid = [['.'] * 16 for _ in range(16)]
    c = 7.5
    for y in range(16):
        for x in range(16):
            dx, dy = x - c, y - c
            d = abs(dx) + abs(dy) * 1.15  # a lozenge, a little wider than tall
            if d > 6.8:
                continue
            if d > 5.6:
                grid[y][x] = 'G' if dy < 0 else 'g'
            else:
                grid[y][x] = 'w' if dx + dy < -3 else 'V' if dx + dy < 2 else 'v'
    grid[5][6] = grid[5][7] = grid[6][6] = 's'
    grid[7][7] = grid[7][8] = grid[8][7] = grid[8][8] = 'E'
    return outline(grid)


def core():
    """The confluence core: a grey orb with a ring and four sparks (drawn in greys, tinted by its material)."""
    grid = [['.'] * 16 for _ in range(16)]
    c = 7.5
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - c, y - c)
            if r > 6.6:
                continue
            if r > 5.6:
                grid[y][x] = '2'
            elif 3.2 < r < 4.2:
                grid[y][x] = '5' if (x + y) % 3 == 0 else '4'
            else:
                grid[y][x] = '3' if x + y < 14 else '2'
    for x, y in ((7, 2), (8, 13), (2, 8), (13, 7)):
        grid[y][x] = '5'
    grid[6][6] = grid[6][7] = grid[7][6] = '5'
    return [''.join('1' if ch == 'k' else ch for ch in row) for row in outline(grid)]


def draw(rows, path):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (path, y, len(row))
        for x, ch in enumerate(row):
            col = PALETTE[ch]
            if col is not None:
                img.putpixel((x, y), col + (255,))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def layer(path, seed, trim_rows):
    """A worn layer (64x32): magmatter cloth with a fine weave, star specks and gold trim on the given rows."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    for y in range(32):
        for x in range(64):
            v = PALETTE['V'] if (x * 3 + y * 5) % 7 else PALETTE['v']
            if (x + y) % 4 == 0:
                v = tuple(min(255, c + 18) for c in v)
            if y in trim_rows:
                v = PALETTE['G'] if (x + y) % 3 else PALETTE['Y']
            if rnd.random() < 0.025:
                v = PALETTE['s'] if rnd.random() < 0.5 else PALETTE['w']
            img.putpixel((x, y), v + (255,))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def main():
    draw(HELM, os.path.join(ITEMS, 'confluence_helm.png'))
    draw(CHEST, os.path.join(ITEMS, 'confluence_chest.png'))
    draw(LEGS, os.path.join(ITEMS, 'confluence_legs.png'))
    draw(BOOTS, os.path.join(ITEMS, 'confluence_boots.png'))
    draw(spark(), os.path.join(ITEMS, 'eternal_spark.png'))
    draw(heart(), os.path.join(ITEMS, 'stellar_heart.png'))
    draw(core(), os.path.join(ITEMS, 'forged', 'part_core_confluence.png'))
    layer(os.path.join(ARMOR, 'confluence_layer_1.png'), 1301, {0, 7, 16, 19, 31})
    layer(os.path.join(ARMOR, 'confluence_layer_2.png'), 1302, {16, 20, 31})
    print('wrote the UXV textures under', TEX)


if __name__ == '__main__':
    main()
