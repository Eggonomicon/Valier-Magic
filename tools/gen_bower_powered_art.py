"""The 1.9 powered Bowers' art, made from our own Fairy Bower textures (no outside art).

Run from the repo root:  python -I tools/gen_bower_powered_art.py

- blocks/fairy/bower_arcane_*.png: the Bower's 32x32 faces recoloured to greatwood purple, its trim to brass,
  with a few lit rune pixels.
- blocks/fairy/bower_electric_*.png: the faces recoloured to steel, the trim to copper, rivets and an amber pilot light.
- (the menus: tools/gen_bower_menu.py)
"""

import colorsys
import os

from PIL import Image

ROOT = os.path.join("src", "main", "resources", "assets", "valiermagic", "textures")
BLOCKS = os.path.join(ROOT, "blocks", "fairy")
FACES = ["side", "top", "bottom", "front", "front_active"]


def recolour(im, hue, sat_mul, val_mul, trim_hue=None, trim_sat=None):
    """Shift every pixel's hue to `hue` (0-1); the brightest greens (the trim) go to trim_hue."""
    out = im.copy()
    px = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            hh, ss, vv = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            greenish = 0.2 < hh < 0.55
            if trim_hue is not None and greenish and vv > 0.45:
                nh, ns, nv = trim_hue, min(1, trim_sat), min(1, vv * 1.05)
            elif greenish or ss < 0.25:
                nh, ns, nv = hue, min(1, ss * sat_mul), min(1, vv * val_mul)
            else:
                nh, ns, nv = hh, ss, vv  # other colours (the door's spark) stay
            rr, gg, bb = colorsys.hsv_to_rgb(nh, ns, nv)
            px[x, y] = (round(rr * 255), round(gg * 255), round(bb * 255), a)
    return out


def dot(im, pts, colour):
    px = im.load()
    for x, y in pts:
        px[x, y] = colour + (255,)


def arcane():
    for f in FACES:
        im = Image.open(os.path.join(BLOCKS, "bower_" + f + ".png")).convert("RGBA")
        out = recolour(im, 0.76, 1.6, 1.0, trim_hue=0.11, trim_sat=0.55)
        # runes: lit violet pixels in the corners of each face
        rune = (190, 140, 255) if f != "front_active" else (230, 200, 255)
        dot(out, [(3, 3), (4, 4), (3, 5), (28, 3), (27, 4), (28, 5), (3, 28), (4, 27), (28, 28), (27, 27)], rune)
        out.save(os.path.join(BLOCKS, "bower_arcane_" + f + ".png"))


def electric():
    for f in FACES:
        im = Image.open(os.path.join(BLOCKS, "bower_" + f + ".png")).convert("RGBA")
        out = recolour(im, 0.58, 0.25, 1.15, trim_hue=0.07, trim_sat=0.6)
        rivet = (200, 205, 212)
        dot(out, [(2, 2), (29, 2), (2, 29), (29, 29), (15, 2), (16, 29)], rivet)
        lamp = (255, 176, 48) if f == "front_active" else (120, 84, 30)
        if f in ("front", "front_active", "side"):
            dot(out, [(15, 5), (16, 5), (15, 6), (16, 6)], lamp)
        out.save(os.path.join(BLOCKS, "bower_electric_" + f + ".png"))


# The fuel lamp: a primal shard (a tall diamond) on the lamps' cell, 10 x 10 (the last column and row are the frame).
SHARD = [
    "..........",
    "....#.....",
    "...###....",
    "...#o#....",
    "..##o##...",
    "...#o#....",
    "...###....",
    "....#.....",
    "..ooooo...",
    "..........",
]


if __name__ == "__main__":
    arcane()
    electric()
    print("ok")
