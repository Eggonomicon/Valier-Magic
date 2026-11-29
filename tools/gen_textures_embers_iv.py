"""Draws the Valier Embers IV age's original item textures from code (no image is used as input): the Grandhammer
and the Astralite Turbine Rotor, 16x16, in the Embers palette with Astralite's pale starry blue. Run from anywhere:

    python tools/gen_textures_embers_iv.py
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures', 'items', 'embers')

PALETTE = {
    '.': None,
    'k': (24, 22, 30),      # outline
    'd': (70, 74, 96),      # tungstensteel dark
    'm': (112, 118, 146),   # tungstensteel
    'a': (150, 172, 232),   # Astralite
    'A': (206, 222, 255),   # Astralite highlight
    'b': (96, 64, 36),      # handle wood/brass dark
    'B': (150, 104, 56),    # handle light
    'e': (236, 120, 40),    # ember glow
    'E': (255, 200, 96),    # ember core
}

ROTOR = [
    "................",
    "......kk........",
    ".....kAak.......",
    ".....kaak...kk..",
    "......kamk.kAak.",
    "..kk...kmkkaamk.",
    ".kAak..kdddmkk..",
    ".kaaakkdEEdk....",
    "..kmmakdEEdkk...",
    "...kkkmdddk.kk..",
    "....kmakk..kmak.",
    "...kaamk...kaak.",
    "...kAak.....kk..",
    "....kk..........",
    "................",
    "................",
]


def draw(rows, name):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (name, y, len(row))
        for x, c in enumerate(row):
            col = PALETTE[c]
            if col is not None:
                img.putpixel((x, y), col + (255,))
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + '.png'))


def grandhammer():
    """A great hammer seen at 45 degrees: a long Astralite-faced head across a brass-bound haft, an ember at its heart."""
    import math
    grid = [['.'] * 16 for _ in range(16)]
    cx, cy, r2 = 10.0, 5.5, math.sqrt(2)
    for y in range(16):
        for x in range(16):
            px, py = x + 0.5, y + 0.5
            u = ((px - cx) + (py - cy)) / r2  # along the head
            v = ((px - cx) - (py - cy)) / r2  # along the haft
            if abs(u) <= 4.6 and abs(v) <= 2.3:
                face = abs(u) > 3.4
                grid[y][x] = ('A' if v < -0.8 else 'a') if face else ('m' if v < 0 else 'd')
                if abs(u) < 1.0 and abs(v) < 1.0:
                    grid[y][x] = 'E' if abs(u) + abs(v) < 0.9 else 'e'
            else:
                hu = ((px - 2.0) - (14.0 - py)) / r2  # distance from the haft line (2,14)-(9,7)
                t = ((px - 2.0) + (14.0 - py)) / r2
                if abs(hu) <= 0.75 and 0 <= t <= 10.5:
                    grid[y][x] = 'B' if hu < 0 else 'b'
    for y in range(16):  # outline
        for x in range(16):
            if grid[y][x] != '.':
                continue
            if any(0 <= x + dx < 16 and 0 <= y + dy < 16 and grid[y + dy][x + dx] not in '.k'
                   for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                grid[y][x] = 'k'
    return [''.join(r) for r in grid]


def main():
    draw(grandhammer(), 'grandhammer')
    draw(ROTOR, 'astralite_rotor')
    print('wrote grandhammer.png and astralite_rotor.png to', OUT)


if __name__ == '__main__':
    main()
