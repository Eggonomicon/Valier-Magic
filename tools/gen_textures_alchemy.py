"""Draws every Confluence Alchemy texture from code (no image is used as input; nothing is copied, traced or sampled
from Thaumcraft, Tinkers' Construct, Astral Sorcery, Embers or any other mod). Run from the repo root:

    python -I tools/gen_textures_alchemy.py [--sheet PATH]

The Athanor (the 3x3x3 alchemical furnace) is dark iron trimmed in Dawnstone gold with an ember-orange glow: its
casing, the controller's furnace mouth, the 13 coils (one per age, each wound in that age's alloy) and the six hatches.
Beside it stand the Conjoining Vessel (steel and Emberglass) and the Vapour Censer (stainless, vented, faint coloured
smoke). Items: Anima, Emberglass, the 13 Kindled Cores, the 21 aspect salts (colours from Aspect.java), the Confluence
Ampoule and Essence Oil. The essence fluids are bright pale-grey strips (each essence tints them in game); Muddied
Essence is a brown-grey sludge. Fluids are vertical animation strips with a .png.mcmeta beside them.

Embers' CropsNH crops, four stages each, as plants on a clear 16 x 16 standing on the bottom edge (CropsNH shows them
on crossed planes): the Dawnstone Oreberry bush, the Emberina (a flame-shaped flower) and the Quintessence Bloom; their
produce (the Dawnstone Oreberry, the Quintessence Petal) and the Block of Ember Crystal. That block takes the eleven
colour values of Embers' ember crystal so the two match; its pixels, like every other here, are drawn by this script.

The shared helpers and palettes (stone, bevel, sparkle, outline, DAWN, EMBER, STEEL ...) come from
gen_textures_confluence.py, loaded as a module so its own main does not run.

--sheet PATH also writes a contact sheet (every texture at 8x with its name, the fluid frames, a 1x/2x row and a few
tiled walls) to PATH.
"""
import importlib.util
import math
import os
import random
import sys

from PIL import Image, ImageDraw

sys.dont_write_bytecode = True
_spec = importlib.util.spec_from_file_location(
    'gen_textures_confluence', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'gen_textures_confluence.py'))
C = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(C)

clamp, mix, shade, step, blank = C.clamp, C.mix, C.shade, C.step, C.blank
bevel, sparkle, outline, layers, facing = C.bevel, C.sparkle, C.outline, C.layers, C.facing
COPPER, DAWN, EMBER, SILVER, STEEL = C.COPPER, C.DAWN, C.EMBER, C.SILVER, C.STEEL
GOLDQ, BLUEQ, WHITE = C.GOLDQ, C.BLUEQ, C.WHITE

WRITTEN = []


def save(img, kind, name):
    WRITTEN.append(C.save(img, kind, name))


def save_mcmeta(kind, name, frametime):
    WRITTEN.append(C.save_mcmeta(kind, name, frametime))


def P(c, a=255):
    return tuple(c[:3]) + (a,)


# Palettes run dark to light.
IRON = [(20, 18, 20), (31, 28, 30), (43, 39, 40), (56, 51, 51), (71, 65, 64), (89, 82, 80), (112, 104, 100)]
STAINLESS = [(66, 70, 80), (100, 105, 116), (136, 141, 152), (170, 175, 186), (202, 206, 215), (232, 235, 242)]
AMBER = [(96, 40, 6), (150, 70, 10), (204, 108, 20), (236, 150, 40), (255, 192, 90), (255, 230, 168)]

# The 13 ages, in AthanorContent.COILS order, each with its alloy's palette (dark to light). The heartstones' age
# colours guide the climb: warm metals first, the star metals, then ever richer and stranger alloys.
AGES = [
    ('dawnstone', [(70, 36, 12), (124, 70, 22), (182, 108, 36), (226, 144, 52), (255, 186, 84), (255, 226, 160)]),
    ('duskmetal', [(32, 22, 44), (58, 40, 76), (88, 64, 112), (120, 92, 146), (156, 128, 178), (198, 178, 214)]),
    ('starmetal', [(14, 18, 56), (26, 38, 110), (42, 66, 170), (72, 108, 222), (130, 164, 250), (210, 226, 255)]),
    ('sunsteel', [(112, 74, 8), (176, 124, 20), (226, 176, 40), (255, 216, 84), (255, 238, 150), (255, 252, 222)]),
    ('astralite', [(54, 66, 114), (90, 110, 170), (130, 152, 216), (170, 188, 242), (208, 220, 255), (244, 248, 255)]),
    ('dawnforged', [(84, 24, 32), (140, 46, 56), (198, 82, 84), (238, 126, 114), (255, 172, 150), (255, 222, 206)]),
    ('nova', [(66, 12, 54), (124, 26, 104), (192, 52, 162), (236, 102, 206), (255, 166, 232), (255, 232, 250)]),
    ('eventide', [(10, 30, 50), (18, 58, 88), (28, 96, 124), (46, 140, 160), (96, 194, 200), (190, 240, 236)]),
    ('cosmic_sunsteel', [(104, 70, 26), (170, 122, 46), (222, 182, 84), (246, 220, 144), (255, 242, 206),
                         (255, 255, 246)]),
    ('starforged', [(40, 14, 82), (74, 30, 142), (112, 56, 204), (154, 102, 240), (198, 162, 255), (238, 222, 255)]),
    ('transcendent', [(74, 76, 102), (122, 126, 154), (170, 174, 198), (208, 212, 230), (236, 238, 248),
                      (255, 255, 255)]),
    ('spacetime', [(6, 6, 22), (14, 16, 46), (26, 32, 86), (42, 78, 150), (80, 182, 236), (184, 244, 255)]),
    ('confluent', [(120, 64, 6), (186, 112, 16), (232, 160, 34), (255, 204, 80), (255, 236, 160), (255, 250, 228)]),
]
IRIDESCENT = [(110, 230, 240), (250, 150, 224), (255, 222, 120)]  # transcendent's shifting sheen
BLUE6 = [(16, 22, 84), (30, 52, 160), (52, 96, 222), (104, 150, 255), (178, 206, 255), (232, 240, 255)]
COSMOS = [(18, 14, 50), (36, 30, 92), (62, 54, 136)]  # cosmic sunsteel's shadows: the night behind the gold


def age_colour(ti, pal, t, x, y, half=None):
    """The age's metal at tone t for the pixel (x, y): cosmic sunsteel is gold with a night-blue shadow, transcendent
    shimmers through three hues, spacetime is mostly dark with a cyan edge, confluent is gold or blue (half picks
    which, by default the left or right side)."""
    name = AGES[ti][0]
    if name == 'cosmic_sunsteel' and t < 0.4:
        return step(COSMOS, t / 0.4)
    if name == 'transcendent':
        tint = IRIDESCENT[((x + y) // 3) % 3]
        return mix(step(pal, t), tint, 0.38)
    if name == 'spacetime':
        return step(pal, t * 0.8)
    if name == 'confluent':
        gold = (x < 8) if half is None else half
        return step(pal if gold else BLUE6, t)
    return step(pal, t)


# ---------------------------------------------------------------- the Athanor

def iron_plate(seed, base=0.5, var=0.16):
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            px[x, y] = P(step(IRON, base + (rnd.random() - 0.5) * var))
    return img


def brackets(px):
    """Dawnstone corner brackets: an L on each corner, so four casings meeting make a gold cross."""
    for (cx, cy, sx, sy) in ((0, 0, 1, 1), (15, 0, -1, 1), (0, 15, 1, -1), (15, 15, -1, -1)):
        for i in range(4):
            px[cx + sx * i, cy] = P(step(DAWN, 0.88 if sy == 1 else 0.42))
            px[cx, cy + sy * i] = P(step(DAWN, 0.78 if sx == 1 else 0.36))
        for i in range(1, 3):
            px[cx + sx * i, cy + sy] = P(step(DAWN, 0.5 if sy == 1 else 0.22))
            px[cx + sx, cy + sy * i] = P(step(DAWN, 0.45 if sx == 1 else 0.2))
        px[cx, cy] = P(step(DAWN, 0.99 if (sx, sy) == (1, 1) else 0.6))


def athanor_base(seed):
    """The casing every Athanor face starts from: dark iron, a recessed panel, Dawnstone brackets, four rivets."""
    img = iron_plate(seed)
    px = img.load()
    bevel(img, up=1.45, down=0.55)
    bevel(img, (2, 2, 13, 13), inset=True, up=1.3, down=0.62)
    brackets(px)
    return img


def rivet(px, x, y, pal=IRON):
    px[x, y] = P(pal[-1])
    px[x + 1, y + 1] = P(pal[0])
    px[x + 1, y] = P(step(pal, 0.55))
    px[x, y + 1] = P(step(pal, 0.45))


def athanor_casing():
    img = athanor_base(101)
    px = img.load()
    for (x, y) in ((3, 3), (11, 3), (3, 11), (11, 11)):
        rivet(px, x, y, IRON[1:] + [(150, 140, 132)])
    save(img, 'blocks', 'athanor_casing')


def athanor_front():
    """The controller: an arched furnace mouth framed in Dawnstone, a grate, glowing coals, a sill and a vent."""
    img = athanor_base(102)
    px = img.load()
    rnd = random.Random(103)
    mouth = set()
    for y in range(3, 13):
        for x in range(3, 13):
            if y >= 8 or math.hypot(x + 0.5 - 8, y + 0.5 - 8.2) <= 5.1:
                mouth.add((x, y))
    dep = layers(mouth)
    for (x, y), d in dep.items():
        if d == 1:
            px[x, y] = P(step(DAWN, 0.58 + 0.38 * facing(x + 0.5, y + 0.5, 8, 9)))
        elif d == 2 and (y < 8 and facing(x + 0.5, y + 0.5, 8, 9) > -0.2 or x == 4):
            px[x, y] = P(step(IRON, 0.12))  # the shadowed inner lip
        else:
            t = 0.2 + 0.72 * (y - 4) / 8 + (rnd.random() - 0.5) * 0.16
            px[x, y] = P(step(EMBER, t))
    for y in range(6, 12):  # the grate
        for x in (6, 9):
            if (x, y) in dep and dep[(x, y)] >= 2:
                px[x, y] = P(step(IRON, 0.35 if y % 3 else 0.6))
    for x in range(5, 11):  # coals
        px[x, 11] = P(EMBER[6] if x % 3 == 1 else EMBER[5] if x % 3 == 2 else EMBER[3])
    px[7, 10], px[8, 9] = P(EMBER[6]), P(EMBER[5])
    for x in range(2, 14):  # the sill
        px[x, 13] = P(step(DAWN, 0.82 if 3 <= x <= 12 else 0.6))
        px[x, 14] = P(step(DAWN, 0.3))
    for x in range(6, 10):  # a vent over the mouth, warm with the heat below
        px[x, 1] = P(step(IRON, 0.05))
        px[x, 2] = P(mix(step(IRON, 0.1), EMBER[2], 0.45))
    save(img, 'blocks', 'athanor_front')


def coils():
    """One coil per age: alloy windings round the furnace's heart, the ember glow between them, iron caps. The later
    the age, the richer the coil: Dawnstone trim on its caps, glints, studs in its own metal, then sparkles."""
    for ti, (name, pal) in enumerate(AGES):
        img = iron_plate(200 + ti)
        px = img.load()
        rnd = random.Random(300 + ti)
        glow_up = 0.02 * ti  # later coils run hotter
        winding_rows = {3: 0, 4: 1, 5: 2, 7: 0, 8: 1, 9: 2, 11: 0, 12: 1, 13: 2}
        for y in range(2, 14):
            for x in range(1, 15):
                r = winding_rows.get(y)
                if r is None:  # the glow between windings (confluent's is Quintessence's pale seam)
                    t = 0.18 + glow_up + 0.3 * (1 - abs(x - 7.5) / 7.5)
                    if name == 'confluent':
                        px[x, y] = P(step([(96, 74, 62), (176, 150, 124), (255, 246, 214)], t - 0.22))
                    else:
                        px[x, y] = P(step(EMBER, t))
                    continue
                t = (0.84, 0.6, 0.3)[r] + 0.1 * (7.5 - x) / 7.5
                if (x + r) % 4 == 0:  # the turns of the wire
                    t -= 0.2
                half = (y - 3) // 4 != 1 if name == 'confluent' else None
                px[x, y] = P(age_colour(ti, pal, t, x, y, half))
        for y in range(2, 14):  # the posts
            px[0, y] = P(step(IRON, 0.62))
            px[15, y] = P(step(IRON, 0.1))
        bevel(img, (0, 0, 15, 1), up=1.45, down=0.6)
        bevel(img, (0, 14, 15, 15), up=1.35, down=0.55)
        if ti >= 3:  # Dawnstone trim on the caps
            for x in range(1, 15):
                px[x, 1] = P(step(DAWN, 0.62 if x % 4 else 0.9))
                px[x, 14] = P(step(DAWN, 0.5 if x % 4 else 0.8))
        # the age badge on the top cap: a small plate of the alloy
        for x in range(6, 10):
            px[x, 0] = P(age_colour(ti, pal, 0.95 if x < 8 else 0.7, x, 0))
            px[x, 1] = P(age_colour(ti, pal, 0.55 if x < 8 else 0.3, x, 1))
        if ti >= 6:  # studs of the alloy on the caps
            for x in (2, 13):
                px[x, 0] = P(age_colour(ti, pal, 0.9, x, 0))
                px[x, 15] = P(age_colour(ti, pal, 0.7, x, 15))
        if ti >= 3:  # glints on the windings
            for (x, y) in ((3, 3), (9, 7), (5, 11)):
                px[x, y] = P(age_colour(ti, pal, 0.99, x, y))
        if name == 'spacetime':  # stars in the dark alloy
            for (x, y) in ((6, 4), (12, 8), (3, 9), (10, 12), (13, 4), (7, 13)):
                px[x, y] = P(WHITE)
        n = max(0, ti - 7)
        spots = [(11, 4), (4, 8), (12, 12), (7, 4), (2, 12)]
        for (x, y) in spots[:n]:
            sparkle(px, x, y, arm=age_colour(ti, pal, 0.8, x, y))
        save(img, 'blocks', 'athanor_coil_' + name)


def port_recess(px, rect, inner=0.08):
    x0, y0, x1, y1 = rect
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px[x, y] = P(step(IRON, inner if (x0 < x < x1 and y0 < y < y1) else 0.25))


def arrows(px, inward, col):
    """Four small arrows in the gaps round the port: pointing at the port (in) or away from it (out)."""
    for i, (lo, hi) in enumerate((((6, 9), (7, 8)) if inward else ((7, 8), (6, 9)))):
        row = 1 + i
        for k in range(lo, hi + 1):
            light = 1.0 if i == 0 else 0.82
            for (x, y) in ((k, row), (k, 15 - row), (row, k), (15 - row, k)):
                px[x, y] = P(shade(col, light))


def hatches():
    IN, OUT = (150, 200, 255), (255, 130, 40)
    # item buses: a 2x2 grid of slots in a square port
    for name, inward in (('item_in', True), ('item_out', False)):
        img = athanor_base(401 if inward else 402)
        px = img.load()
        port_recess(px, (3, 3, 12, 12))
        for (sx, sy) in ((4, 4), (8, 4), (4, 8), (8, 8)):
            for y in range(sy, sy + 4):
                for x in range(sx, sx + 4):
                    if x == sx or y == sy:
                        c = step(IRON, 0.05)
                    elif x == sx + 3 or y == sy + 3:
                        c = step(IRON, 0.75)
                    else:
                        c = step(IRON, 0.3)
                    px[x, y] = P(c)
        rim = SILVER if inward else COPPER
        for i in range(3, 13):
            px[i, 3] = P(step(rim, 0.8))
            px[3, i] = P(step(rim, 0.7))
            px[i, 12] = P(step(rim, 0.3))
            px[12, i] = P(step(rim, 0.35))
        arrows(px, inward, IN if inward else OUT)
        save(img, 'blocks', 'athanor_hatch_' + name)
    # fluid hatches: a round pipe mouth with a droplet
    for name, inward in (('fluid_in', True), ('fluid_out', False)):
        img = athanor_base(403 if inward else 404)
        px = img.load()
        rim = SILVER if inward else COPPER
        for y in range(16):
            for x in range(16):
                d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
                if d <= 5.3:
                    if d > 4.3:
                        px[x, y] = P(step(rim, 0.5 + 0.42 * facing(x + 0.5, y + 0.5, 8, 8)))
                    else:
                        px[x, y] = P(step(IRON, 0.06 if facing(x + 0.5, y + 0.5, 8, 8) > 0.3 and d > 3 else 0.14))
        drop = {(7, 5): 4, (7, 6): 4, (8, 6): 3, (6, 7): 4, (7, 7): 5, (8, 7): 3, (6, 8): 3, (7, 8): 3, (8, 8): 2,
                (9, 8): 2, (6, 9): 3, (7, 9): 2, (8, 9): 2, (9, 9): 1, (7, 10): 1, (8, 10): 1}
        water = [(20, 40, 90), (40, 80, 160), (70, 130, 220), (120, 180, 250), (190, 225, 255), (240, 250, 255)]
        for (x, y), i in drop.items():
            px[x, y] = P(water[i])
        arrows(px, inward, IN if inward else OUT)
        save(img, 'blocks', 'athanor_hatch_' + name)
    # the Ember Receptor hatch: a copper receptor ring round a burning ember, four prongs
    img = athanor_base(405)
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if d <= 5.6:
                if d > 4.4:
                    px[x, y] = P(step(COPPER, 0.5 + 0.45 * facing(x + 0.5, y + 0.5, 8, 8)))
                elif d > 3.6:
                    px[x, y] = P(step(IRON, 0.08))
                else:
                    lx, ly = x + 0.5 - 7.2, y + 0.5 - 7.2
                    px[x, y] = P(step(EMBER, 0.98 - 0.2 * math.hypot(lx, ly)))
    for (x, y) in ((2, 2), (12, 2), (2, 12), (12, 12)):
        px[x, y] = P(COPPER[4])
        px[x + 1, y + 1] = P(COPPER[2])
    px[7, 7] = P(EMBER[6])
    save(img, 'blocks', 'athanor_hatch_ember')
    # the Kindling hatch: a grille over the glow, a gold lightning bolt (power turned into ember)
    img = athanor_base(406)
    px = img.load()
    port_recess(px, (3, 3, 12, 12))
    for y in range(4, 12):
        for x in range(4, 12):
            px[x, y] = P(step(EMBER, 0.08 + 0.05 * (y - 4)) if y % 2 else step(IRON, 0.12))
    bolt = {(9, 4): 0.99, (10, 4): 0.8, (8, 5): 0.99, (9, 5): 0.8, (7, 6): 0.99, (8, 6): 0.8, (6, 7): 0.99,
            (7, 7): 0.99, (8, 7): 0.99, (9, 7): 0.8, (8, 8): 0.99, (9, 8): 0.7, (7, 9): 0.99, (8, 9): 0.7,
            (6, 10): 0.99, (7, 10): 0.7, (6, 11): 0.8}
    for (x, y) in bolt:  # a dark edge round the bolt so it stands off the glow
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in bolt and 4 <= q[0] <= 11 and 4 <= q[1] <= 11:
                px[q] = P(step(IRON, 0.0))
    for (x, y), t in bolt.items():
        px[x, y] = P(step(GOLDQ, t))
    bevel(img, (3, 3, 12, 12), up=0.7, down=1.25)
    save(img, 'blocks', 'athanor_hatch_kindling')


# ---------------------------------------------------------------- the Conjoining Vessel and the Vapour Censer

def steel_plate(seed, pal=STEEL, base=0.62, var=0.14):
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            px[x, y] = P(step(pal, base + (rnd.random() - 0.5) * var))
    return img


def conjoining_vessel():
    """A small alchemical cauldron: a steel body, an Emberglass window showing the essences inside, a round basin on
    top where two pale essences swirl into one."""
    img = steel_plate(501)
    px = img.load()
    bevel(img, up=1.3, down=0.55)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            f = facing(x + 0.5, y + 0.5, 8, 8)
            if d <= 6.6:
                if d > 5.4:  # the Emberglass rim
                    px[x, y] = P(step(AMBER, 0.5 + 0.45 * f))
                elif d > 4.6:
                    px[x, y] = P(step(STEEL, 0.05 if f > 0 else 0.2))
                else:  # two essences swirling together
                    a = math.atan2(y + 0.5 - 8, x + 0.5 - 8) + d * 0.75
                    v = math.sin(a)
                    c = mix((150, 214, 210), (226, 170, 214), (v + 1) / 2)
                    if abs(v) < 0.22:
                        c = (246, 240, 236)
                    px[x, y] = P(shade(c, 0.78 if f > 0.4 and d > 3.2 else 1.0))
    for (x, y) in ((1, 1), (13, 1), (1, 13), (13, 13)):
        rivet(px, x, y, STEEL)
    px[6, 6] = P(WHITE)
    save(img, 'blocks', 'conjoining_vessel_top')

    img = steel_plate(502)
    px = img.load()
    for x in range(16):  # the rim band and the base
        px[x, 0] = P(step(STEEL, 0.95))
        px[x, 1] = P(step(STEEL, 0.75))
        px[x, 2] = P(step(STEEL, 0.25))
        px[x, 13] = P(step(STEEL, 0.85))
        px[x, 14] = P(step(STEEL, 0.5))
        px[x, 15] = P(step(STEEL, 0.15))
    for x in (2, 13):
        px[x, 1] = P(STEEL[5])
        px[x, 14] = P(STEEL[5])
    rnd = random.Random(503)
    for y in range(4, 12):  # the Emberglass window
        for x in range(2, 14):
            if y >= 7:
                c = step(AMBER, 0.62 + (rnd.random() - 0.5) * 0.25 + (0.12 if y == 7 else 0))
            else:
                c = step(AMBER, 0.2 + (rnd.random() - 0.5) * 0.1)
            px[x, y] = P(c)
    for (x, y) in ((4, 9), (10, 10), (8, 8), (12, 9)):  # bubbles
        px[x, y] = P(AMBER[5])
    for y in range(4, 12):  # the straps across it
        for x in (7, 8):
            px[x, y] = P(step(STEEL, 0.7 if x == 7 else 0.35))
    for x in range(3, 13):  # a glint on the glass
        if x in (3, 4):
            px[x, 5] = P(AMBER[4])
    px[3, 6] = P(AMBER[3])
    bevel(img, (1, 3, 14, 12), inset=True, up=1.3, down=0.6)
    for y in range(3, 13):
        px[0, y] = P(step(STEEL, 0.8))
        px[15, y] = P(step(STEEL, 0.2))
    save(img, 'blocks', 'conjoining_vessel_side')


def vapour_censer():
    """A stainless incense burner: vented sides with the coals showing, a pierced lid with faint coloured smoke."""
    img = steel_plate(601, STAINLESS, 0.6, 0.12)
    px = img.load()
    bevel(img, up=1.25, down=0.6)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            f = facing(x + 0.5, y + 0.5, 8, 8)
            if d <= 3.3:
                px[x, y] = P(step(EMBER, 0.75 - 0.2 * d) if d < 2.2 else step(IRON, 0.1))
            elif d <= 4.2:
                px[x, y] = P(step(STAINLESS, 0.6 - 0.45 * f))
            elif abs(d - 5.9) < 0.5:
                a = math.atan2(y + 0.5 - 8, x + 0.5 - 8)
                if int((a + math.pi) / (2 * math.pi) * 12 + 0.5) % 2 == 0:
                    px[x, y] = P(step(IRON, 0.12))
    # faint coloured smoke curling up out of the chimney
    smoke = [(206, 170, 240), (160, 226, 236), (246, 186, 214)]
    done = set()
    for i in range(3):
        a0 = i * 2 * math.pi / 3 + 0.4
        for k in range(40):
            r = 2.2 + k * 0.15
            a = a0 + k * 0.1
            for w in (0.0, 0.7):  # two pixels wide where it rises, thinning as it spreads
                if w and k > 22:
                    continue
                x, y = int(8 + (r + w) * math.cos(a)), int(8 + (r + w) * math.sin(a))
                if 0 <= x < 16 and 0 <= y < 16 and (x, y) not in done:
                    done.add((x, y))
                    px[x, y] = P(mix(px[x, y], smoke[i], 0.66 - k * 0.01))
    save(img, 'blocks', 'vapour_censer_top')

    img = steel_plate(602, STAINLESS, 0.62, 0.1)
    px = img.load()
    for x in range(16):
        px[x, 0] = P(step(STAINLESS, 0.95))
        px[x, 1] = P(step(STAINLESS, 0.4))
        px[x, 14] = P(step(STAINLESS, 0.8))
        px[x, 15] = P(step(STAINLESS, 0.2))
    for vy in (4, 7, 10):  # vents, the coals glowing behind
        for x in range(3, 13):
            t = 0.3 + 0.35 * (1 - abs(x - 7.5) / 5) + 0.06 * (vy - 4)
            px[x, vy] = P(step(EMBER, t))
            px[x, vy - 1] = P(step(STAINLESS, 0.15))
            px[x, vy + 1] = P(step(STAINLESS, 0.95))
    for y in range(2, 14):
        px[0, y] = P(step(STAINLESS, 0.9))
        px[15, y] = P(step(STAINLESS, 0.25))
    for (x, y) in ((1, 2), (14, 2), (1, 12), (14, 12)):
        px[x, y] = P(STAINLESS[5])
    save(img, 'blocks', 'vapour_censer_side')


# ---------------------------------------------------------------- the fluids

def efield(x, y, t, flow=False):
    """A gentle shimmer that tiles over 16 pixels and loops as t runs 0..1, in -1..1."""
    T = 2 * math.pi * t
    k = 2 * math.pi / 16
    if flow:
        y = y - 16 * t
        wx = x + 1.1 * math.sin(k * y + T)
        return 0.6 * math.sin(k * 2 * wx + 0.8 * math.sin(k * y)) + 0.4 * math.sin(k * (wx - 2 * y) - T)
    wx = x + 1.5 * math.sin(k * y - T) + 0.5 * math.sin(k * 2 * (x - y) + T)
    wy = y + 1.5 * math.cos(k * x + T)
    return 0.5 * math.sin(k * (wx + wy) + T) + 0.3 * math.cos(k * (wx - wy) - T) + 0.2 * math.sin(k * 2 * wy - 2 * T)


ESSENCE = [(188, 190, 196), (204, 206, 212), (220, 221, 226), (234, 235, 238), (246, 246, 249)]
MUD = [(42, 36, 30), (54, 47, 39), (66, 58, 48), (80, 70, 58), (96, 85, 70)]


def fluids():
    for name, frames, flow, ft in (('essence_still', 16, False, 3), ('essence_flow', 32, True, 2)):
        strip = Image.new('RGBA', (16, 16 * frames))
        px = strip.load()
        rnd = random.Random(701 if not flow else 702)
        motes = [(rnd.randrange(16), rnd.randrange(16), rnd.random()) for _ in range(5)]
        for f in range(frames):
            t = f / frames
            for y in range(16):
                for x in range(16):
                    v = efield(x + 0.5, y + 0.5, t, flow)
                    px[x, f * 16 + y] = P(step(ESSENCE, (v + 1) / 2))
            for (mx, my, ph) in motes:
                if flow:
                    my = int(my + 16 * t) % 16
                b = math.sin(2 * math.pi * (t + ph))
                if b > 0.4:
                    px[mx, f * 16 + my] = P(mix(px[mx, f * 16 + my], WHITE, 0.5 + 0.5 * b))
        save(strip, 'blocks', name)
        save_mcmeta('blocks', name, ft)
    for name, frames, flow, ft in (('muddied_essence_still', 16, False, 4), ('muddied_essence_flow', 32, True, 3)):
        strip = Image.new('RGBA', (16, 16 * frames))
        px = strip.load()
        rnd = random.Random(711 if not flow else 712)
        lumps = C.fbm(713)
        silt =[(rnd.randrange(16), rnd.randrange(16)) for _ in range(9)]
        bubbles = [(rnd.randrange(2, 14), rnd.randrange(2, 14), rnd.random()) for _ in range(3)]
        for f in range(frames):
            t = f / frames
            for y in range(16):
                for x in range(16):
                    yy = y - 16 * t if flow else y  # lumps that tile, falling with the flow
                    v = efield(x + 0.5, y + 0.5, t, flow) * 0.5 + (lumps(x + 0.5, yy + 0.5) - 0.5) * 1.6
                    px[x, f * 16 + y] = P(step(MUD, (v + 1) / 2))
            for (sx, sy) in silt:
                if flow:
                    sy = int(sy + 16 * t) % 16
                px[sx, f * 16 + sy] = P((116, 104, 86))
            if not flow:
                for (bx, by, ph) in bubbles:
                    p = (t + ph) % 1.0
                    y0 = f * 16
                    if p < 0.25:  # a bubble swelling, then gone
                        px[bx, y0 + by] = P((124, 112, 94))
                    elif p < 0.45:
                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                            px[bx + dx, y0 + by + dy] = P((118, 106, 88))
                        px[bx, y0 + by] = P(MUD[0])
        save(strip, 'blocks', name)
        save_mcmeta('blocks', name, ft)


# ---------------------------------------------------------------- items

CORE = [
    "................",
    "................",
    "................",
    "....xxx..xxx....",
    "...xxxxxxxxxx...",
    "...xxxxxxxxxx...",
    "...xxxxxxxxxx...",
    "...xxxxxxxxxx...",
    "....xxxxxxxx....",
    ".....xxxxxx.....",
    "......xxxx......",
    ".......xx.......",
    "................",
    "................",
    "................",
    "................",
]


def heart_core_mask():
    return {(x, y) for y, row in enumerate(CORE) for x, c in enumerate(row) if c == 'x'}


CORE_SPARKS = [(13, 2, False), (2, 13, False), (2, 1, False), (13, 13, True), (1, 8, False), (14, 9, False),
               (11, 15, True), (7, 1, True), (5, 14, False), (15, 5, False), (0, 4, False), (10, 12, False)]


def cores():
    """Kindled Cores: a small faceted heart of each age's alloy, glowing from within; later ages sparkle."""
    m = heart_core_mask()
    dep = layers(m)
    for ti, (name, pal) in enumerate(AGES):
        img = blank()
        px = img.load()
        for (x, y), d in dep.items():
            if d == 1:
                px[x, y] = P(shade(age_colour(ti, pal, 0.05, x, y), 0.7))
                continue
            dx, dy = x + 0.5 - 8, y + 0.5 - 7.4
            a = math.atan2(dy, dx)
            sector = int(((a + math.pi) / (2 * math.pi)) * 8) % 8
            t = 0.4 + 0.12 * (sector % 2) + 0.32 * facing(x + 0.5, y + 0.5, 8, 7.4)
            if d == 2:
                t -= 0.06
            elif d >= 3:
                t += 0.14
            px[x, y] = P(age_colour(ti, pal, t, x, y))
        px[5, 4] = P(WHITE)
        px[4, 5] = P(age_colour(ti, pal, 0.99, 4, 5))
        for (x, y) in ((7, 6), (8, 6), (7, 7), (8, 7)):  # the kindled heart, glowing through
            px[x, y] = P(mix(age_colour(ti, pal, 0.99, x, y), EMBER[5], 0.3))
        px[7, 6] = P(WHITE)
        if name == 'spacetime':
            for (x, y) in ((5, 6), (10, 5), (9, 9)):
                px[x, y] = P(WHITE)
        for (x, y, big) in CORE_SPARKS[:ti]:
            sparkle(px, x, y, arm=age_colour(ti, pal, 0.99, x, y), big=big and ti >= 8)
        save(img, 'items', 'core_' + name)


ASPECTS = [  # (id, ember?, colour) from Aspect.java, in its order
    ('iron', True, 0xB4B4B4), ('copper', True, 0xD87A3A), ('lead', True, 0x5A5A78), ('silver', True, 0xDCE6F0),
    ('dawnstone', True, 0xE0A040),
    ('aevitas', False, 0x3FD46A), ('armara', False, 0x8FA6C9), ('discidia', False, 0xE0453A),
    ('evorsio', False, 0xC9772E), ('vicio', False, 0x4FD8E8), ('lucerna', False, 0xF3E06B),
    ('mineralis', False, 0xB65FE0), ('horologium', False, 0xE8B83A), ('octans', False, 0x2F6FE0),
    ('bootes', False, 0xA9805A), ('fornax', False, 0xF07A2A), ('pelotrum', False, 0x9BDB3A),
    ('gelu', False, 0xBFEFFF), ('ulteria', False, 0xD8D8F0), ('alcara', False, 0x8A3FD8), ('vorux', False, 0xC0303A),
]


def rgb(v):
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def salts():
    """Aspect salts: a little heap of crystals in the aspect's colour. Ember salts are coarse chunks; star salts are a
    fine powder with a tiny sparkle."""
    for i, (aid, ember, col) in enumerate(ASPECTS):
        c = rgb(col)
        pal = [shade(c, 0.42), shade(c, 0.62), shade(c, 0.82), c, mix(c, WHITE, 0.4), mix(c, WHITE, 0.75)]
        rnd = random.Random(800 + i)
        img = blank()
        px = img.load()
        m = set()
        for x in range(1, 15):
            u = (x + 0.5 - 8) / 6.6
            if abs(u) >= 1:
                continue
            h = (6.2 if ember else 7.0) * (1 - u * u) ** 0.7
            if ember:
                h += (rnd.random() - 0.4) * 1.6 if x % 2 == 0 else 0
            top = int(round(14 - h))
            for y in range(top, 15):
                m.add((x, y))
        if ember:  # coarse: keep the bumps two wide
            for x in range(2, 15, 2):
                col_a = [y for (xx, y) in m if xx == x - 1]
                col_b = [y for (xx, y) in m if xx == x]
                if col_a and col_b:
                    top = min(min(col_a), min(col_b))
                    for y in range(top, 15):
                        m.add((x - 1, y))
                        m.add((x, y))
        for (x, y) in sorted(m):
            f = facing(x + 0.5, y + 0.5, 8, 13)
            if ember:
                cx, cy = (x + (y // 2) % 2) // 2, y // 2
                g = random.Random(cx * 37 + cy * 101 + i).random()
                t = 0.48 + 0.3 * f + (g - 0.5) * 0.4
                lx, ly = (x + (y // 2) % 2) % 2, y % 2
                if lx == 0 and ly == 0:
                    t += 0.15
                elif lx == 1 and ly == 1:
                    t -= 0.15
            else:
                t = 0.5 + 0.3 * f + (rnd.random() - 0.5) * 0.28
            if y == 14:
                t -= 0.15
            px[x, y] = P(step(pal, t))
        outline(img, shade(c, 0.28))
        tops = sorted((y, x) for (x, y) in m)
        ty, tx = tops[0]
        if ember:
            for (x, y) in ((tx - 2, ty + 2), (tx + 2, ty + 4), (tx - 4, ty + 5)):
                if (x, y) in m:
                    px[x, y] = P(pal[5])
        else:
            for (x, y) in ((tx - 2, ty + 3), (tx + 3, ty + 4), (tx - 4, ty + 6), (tx + 1, ty + 6)):
                if (x, y) in m:
                    px[x, y] = P(pal[5])
            sparkle(px, tx + 1, ty - 1 if ty > 1 else ty, core=WHITE, arm=mix(c, WHITE, 0.6))
        save(img, 'items', 'salt_' + aid)


def anima():
    """A living wisp: a green-gold droplet with a flame-like tip curling up and right, a bright heart, motes."""
    img = blank()
    px = img.load()
    m = set()
    for y in range(16):
        for x in range(16):
            # a round body low down, and a flame tongue rising from it that leans and curls to the right
            if math.hypot(x + 0.5 - 7.5, y + 0.5 - 10.5) <= 4.4:
                m.add((x, y))
            if 1 <= y <= 9:
                v = (9.5 - (y + 0.5)) / 8.5  # 0 at the body, 1 at the tip
                cx = 7.5 + 3.4 * v * v - 0.6 * v
                half = 3.6 * (1 - v) ** 0.8
                if abs(x + 0.5 - cx) <= half:
                    m.add((x, y))
    dep = layers(m)
    pal = [(24, 66, 26), (54, 124, 40), (98, 172, 52), (160, 210, 66), (232, 222, 92), (255, 244, 186)]
    for (x, y), dd in dep.items():
        c = pal[0] if dd == 1 else step(pal, 0.12 + 0.19 * dd + 0.1 * facing(x + 0.5, y + 0.5, 7.5, 10))
        if y < 8:  # the tongue turns gold towards its tip, glowing rather than edged
            c = mix(c, (255, 214, 96) if dd > 1 else (196, 160, 44), min(1.0, (8 - y) / 8 * 1.1))
        px[x, y] = P(c)
    tip = min((y, -x) for (x, y) in m)
    px[-tip[1], tip[0]] = P((255, 244, 186))
    px[-tip[1] + 1, tip[0] - 1] = P((255, 226, 120), 255)  # a flick of flame breaking off the tip
    for (x, y) in ((6, 10), (7, 10), (6, 11), (7, 11), (7, 9)):  # the bright heart
        px[x, y] = P(pal[5])
    px[6, 10] = P(WHITE)
    # loose motes drifting off it
    for (x, y, c) in ((13, 6, 4), (2, 6, 3), (13, 12, 3), (3, 2, 4)):
        px[x, y] = P(pal[c])
    sparkle(px, 12, 2, core=pal[5], arm=pal[4])
    save(img, 'items', 'anima')


def emberglass():
    """A shard of amber Emberglass: flat facets, a bright edge, ember flecks caught inside."""
    img = blank()
    d = ImageDraw.Draw(img)
    # a pointed shard leaning to the right: a broad lit face and a narrow bevel face, split by a ridge
    d.polygon([(2, 13), (3, 8), (10, 1), (12, 2), (12, 9), (8, 13)], fill=(1, 1, 1, 255))
    px = img.load()
    m = {(x, y) for y in range(16) for x in range(16) if px[x, y][3]}
    glare = (255, 246, 222)
    for (x, y) in m:
        ridge = 10.4 - (y - 1) * 0.14
        if x + 0.5 > ridge:
            t = 0.38 - 0.02 * (y - 6)
        else:
            t = 0.78 - 0.025 * (y - 4) - 0.02 * (x - 5)
        px[x, y] = P(step(AMBER, t))
    for (x, y) in m:  # a bright rim inside the top and left edges
        if (x - 1, y) not in m or (x, y - 1) not in m:
            if x + 0.5 <= 10.4 - (y - 1) * 0.14:
                px[x, y] = P(AMBER[5])
    for (x, y) in ((6, 8), (7, 7), (8, 6), (9, 5), (5, 11), (6, 10)):  # glare streaks across the face
        if (x, y) in m:
            px[x, y] = P(glare)
    for (x, y) in ((9, 9), (11, 5), (4, 12)):  # embers caught in the glass, glowing
        px[x, y] = P(EMBER[6])
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q in m and px[q][:3] not in (AMBER[5], glare):
                px[q] = P(EMBER[3])
    outline(img, (78, 30, 4))
    save(img, 'items', 'emberglass')


def confluence_ampoule():
    """An empty Emberglass flask: a round body, a long neck with a steel ring, a faint amber cast."""
    img = blank()
    px = img.load()
    glass_edge = (150, 112, 74)
    body = set()
    for y in range(16):
        for x in range(16):
            if math.hypot(x + 0.5 - 8, y + 0.5 - 10.2) <= 5.3:
                body.add((x, y))
    for y in range(1, 6):
        for x in range(6, 10):
            body.add((x, y))
    dep = layers(body)
    for (x, y), dd in dep.items():
        if dd == 1:
            px[x, y] = P(glass_edge if x >= 8 or y > 10 else (196, 160, 118))
        else:
            f = facing(x + 0.5, y + 0.5, 8, 10.2)
            px[x, y] = (236, 222, 200, 70 if f < 0.2 else 100)
    for (x, y) in ((7, 7), (6, 7), (5, 8), (5, 9), (4, 10), (4, 11)):  # a curved highlight on the glass
        if dep.get((x, y), 0) > 1:
            px[x, y] = (255, 250, 240, 215)
    px[6, 7] = (255, 255, 255, 240)
    for (x, y) in ((10, 13), (11, 12)):  # light coming through on the far side
        if dep.get((x, y), 0) > 1:
            px[x, y] = (255, 236, 200, 160)
    for x in range(5, 11):  # the steel ring at the neck and the lip
        px[x, 4] = P(step(STEEL, 0.95 - 0.1 * (x - 5)))
        px[x, 5] = P(step(STEEL, 0.4 - 0.05 * (x - 5)))
        px[x, 1] = P((210, 180, 140) if x < 8 else glass_edge)
    for x in (5, 10):
        px[x, 1] = P(glass_edge)
    px[5, 4], px[10, 5] = P(STEEL[5]), P(STEEL[0])
    save(img, 'items', 'confluence_ampoule')


def essence_oil():
    """A small stoppered vial of amber oil, shimmering."""
    img = blank()
    px = img.load()
    glass = (110, 82, 54)
    vial = set()
    for y in range(4, 15):
        for x in range(5, 11):
            if y == 14 and x in (5, 10):
                continue
            vial.add((x, y))
    dep = layers(vial)
    oil = [(110, 50, 6), (168, 88, 12), (220, 138, 28), (250, 184, 60), (255, 226, 130)]
    for (x, y), dd in dep.items():
        if dd == 1:
            px[x, y] = P(glass)
        elif y <= 5:
            px[x, y] = (220, 210, 190, 110)
        else:
            t = 0.35 + 0.12 * (x < 8) - 0.04 * (y - 6) + (0.3 if (x + y) % 5 == 0 else 0)
            px[x, y] = P(step(oil, t))
    for x in range(6, 10):  # the oil's surface
        px[x, 6] = P(oil[4] if x < 8 else oil[3])
    px[6, 8], px[6, 9], px[8, 11] = P(WHITE), P(oil[4]), P(oil[4])
    cork = [(72, 44, 22), (110, 72, 38), (150, 104, 60), (184, 140, 92)]
    for y in range(1, 4):
        for x in range(6, 10):
            px[x, y] = P(cork[3 if (y == 1 and x < 9) else 2 if x < 8 else 1])
    for x in range(6, 10):
        px[x, 0] = P(cork[0]) if x in (6, 9) else P(cork[1])
    px[5, 2], px[10, 2] = P(cork[0]), P(cork[0])
    for x in range(5, 11):
        px[x, 4] = P(glass if x in (5, 10) else (200, 186, 160))
    save(img, 'items', 'essence_oil')


# ---------------------------------------------------------------- crops (CropsNH), their produce and soil

# CropsNH shows a crop on crossed planes like wheat: each stage is a plant on a clear 16 x 16, standing on the bottom
# edge. The Block of Ember Crystal is the Emberina's soil.
LEAF = [(12, 28, 18), (20, 42, 26), (30, 58, 34), (44, 76, 42), (62, 96, 52), (86, 120, 66)]
WOOD = [(40, 26, 14), (64, 42, 22), (92, 60, 32), (122, 84, 48)]
# Embers' ember crystal colour values (the palette only, so the block matches the crystal it stores)
EMBER_CRYSTAL = [(82, 24, 0), (112, 33, 0), (138, 43, 0), (179, 57, 0), (219, 70, 0), (255, 82, 0), (255, 135, 56),
                 (255, 170, 92), (255, 201, 125), (255, 243, 168), (255, 255, 199)]


def put(px, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        px[x, y] = P(c)


def bush(px, clumps, seed, ragged=0.25, holes=0, pal=LEAF):
    """A leafy mass made of round clumps (cx, cy, r): each clump lit on its upper left, dark creases where clumps
    meet, a ragged edge and a few gaps the light shows through."""
    rnd = random.Random(seed)
    m = {}
    for y in range(16):
        for x in range(16):
            ks = []
            for (cx, cy, r) in clumps:
                dd = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                if dd <= r:
                    ks.append((1 - dd / r, cx, cy))
            if ks:
                ks.sort(reverse=True)
                crease = len(ks) > 1 and ks[0][0] - ks[1][0] < 0.12 and ks[0][0] < 0.55
                m[(x, y)] = (ks[0], crease)
    edge = sorted(p for p in m if any((p[0] + dx, p[1] + dy) not in m for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))))
    for p in edge:
        if rnd.random() < ragged:
            del m[p]
    inner = sorted(p for p, ((k, _, _), _) in m.items() if 0.25 < k < 0.6)
    for p in rnd.sample(inner, min(holes, len(inner))):
        del m[p]
    for (x, y), ((k, cx, cy), crease) in sorted(m.items()):
        f = facing(x + 0.5, y + 0.5, cx, cy)
        t = 0.5 + 0.34 * f * min(1.0, (1 - k) * 1.8) + (rnd.random() - 0.5) * 0.18
        if crease:
            t -= 0.3
        elif f > 0.2 and rnd.random() < 0.14:
            t += 0.22  # a leaf catching the light
        px[x, y] = P(step(pal, t))
    return m


def berry(px, x, y, pal=DAWN):
    """A round 3 x 3 berry, its glint on the upper left."""
    for (dx, dy), i in {(0, 0): 6, (1, 0): 5, (0, 1): 5, (1, 1): 4, (2, 1): 3, (1, 2): 3, (2, 2): 1}.items():
        put(px, x + dx, y + dy, pal[i])


def stems(px, pts, pal=WOOD):
    for (x, y, i) in pts:
        put(px, x, y, pal[i])


def dawnstone_oreberry():
    """An oreberry bush that grows on stone: a woody sprig, a small bush, a bush with green berries, then a full
    dark-leaved bush hung with five Dawnstone berries."""
    trunk = [(7, 15, 2), (8, 15, 1), (7, 14, 2), (8, 14, 1), (7, 13, 2), (8, 13, 1)]
    # stage 1: a woody sprig with a few leaves
    img = blank()
    px = img.load()
    stems(px, [(7, 15, 2), (8, 15, 1), (7, 14, 2), (7, 13, 3), (8, 12, 2), (8, 11, 2), (6, 12, 2), (5, 11, 3),
               (9, 10, 3), (8, 10, 2)])
    bush(px, [(4.6, 10.4, 1.5), (10.4, 9.4, 1.5), (8.0, 9.0, 1.3)], 901, ragged=0)
    save(img, 'blocks', 'crops/dawnstone_oreberry/1')
    # stage 2: a small bush on a short trunk
    img = blank()
    px = img.load()
    stems(px, trunk + [(6, 12, 2), (9, 12, 1)])
    bush(px, [(7.6, 9.4, 2.9), (10.2, 10.6, 2.3), (5.2, 10.8, 2.3)], 902, ragged=0.15)
    save(img, 'blocks', 'crops/dawnstone_oreberry/2')
    # stage 3: a fuller bush with three green berries
    img = blank()
    px = img.load()
    stems(px, trunk + [(6, 13, 2), (5, 12, 2), (9, 13, 1), (10, 12, 1)])
    bush(px, [(8.0, 7.6, 3.8), (4.8, 9.8, 3.0), (11.2, 9.8, 3.0), (8.0, 10.6, 3.2)], 903, ragged=0.2, holes=1)
    unripe = [(70, 72, 26), (98, 100, 34), (128, 126, 44), (156, 150, 58), (184, 176, 80), (206, 198, 110),
              (226, 220, 150)]
    for (x, y) in ((6, 6), (10, 9), (4, 10)):
        for (dx, dy), i in {(0, 0): 5, (1, 0): 3, (0, 1): 3, (1, 1): 1}.items():
            put(px, x + dx, y + dy, unripe[i])
    save(img, 'blocks', 'crops/dawnstone_oreberry/3')
    # stage 4: the full bush, ripe
    img = blank()
    px = img.load()
    stems(px, trunk + [(6, 14, 2), (5, 13, 2), (9, 14, 1), (10, 13, 1)])
    bush(px, [(8.0, 6.4, 4.6), (4.0, 9.6, 3.6), (12.0, 9.6, 3.6), (8.0, 10.6, 4.0), (5.2, 4.6, 2.6),
              (10.8, 4.6, 2.6)], 904, ragged=0.22, holes=3)
    for (x, y) in ((2, 8), (9, 3), (6, 7), (11, 9), (5, 11)):
        berry(px, x, y)
    save(img, 'blocks', 'crops/dawnstone_oreberry/4')


def flame_mask(cx, base, tip_y, half_w, lean):
    """A flame tongue standing on y = base: widest low down, narrowing to a tip at tip_y that leans by lean pixels."""
    m = set()
    h = base - tip_y
    for y in range(tip_y, base + 1):
        v = (base + 0.5 - (y + 0.5)) / h  # 0 at the base, 1 at the tip
        mid = cx + lean * v * v
        w = half_w * math.sin(math.pi * min(1.0, 0.35 + 0.65 * (1 - v))) ** 0.9 * (1 - v) ** 0.35
        for x in range(16):
            if abs(x + 0.5 - mid) <= max(w, 0.45 if v < 0.98 else 0):
                m.add((x, y))
    return m


STEM_E = [(40, 34, 14), (62, 54, 20), (88, 78, 28), (116, 104, 40)]
LEAF_E = [(36, 54, 22), (56, 80, 30), (80, 106, 40), (108, 132, 52)]


def ember_bud(px, x, y):
    """A small ember-crystal point, glowing: 2 wide, 3 tall."""
    for (dx, dy), i in {(0, 0): 9, (1, 0): 7, (0, 1): 7, (1, 1): 5, (0, 2): 4, (1, 2): 2}.items():
        put(px, x + dx, y + dy, EMBER_CRYSTAL[i])


def emberina():
    """A flame-shaped flower: a sprout, a closed red bud, a bud opening at its tip, then a red-orange bloom of three
    flame tongues with small glowing ember-crystal buds on side stems."""
    def stem(px, top, leaves):
        for y in range(top, 16):
            put(px, 7, y, STEM_E[2 if y % 3 else 1])
            if y >= 13:  # the stem thickens at its foot
                put(px, 8, y, STEM_E[1])
        for (x, y, side) in leaves:  # a leaf: three pixels angled up and out, its tip reddened
            for k in range(3):
                put(px, x + side * k, y - (k + 1) // 2, LEAF_E[3 - k] if k < 2 else (150, 62, 22))

    img = blank()
    px = img.load()
    stem(px, 12, [(6, 13, -1), (9, 13, 1)])
    put(px, 7, 11, LEAF_E[3])
    save(img, 'blocks', 'crops/emberina/1')

    img = blank()
    px = img.load()
    stem(px, 8, [(6, 13, -1), (9, 12, 1), (6, 10, -1)])
    for (x, y, c) in ((7, 5, (150, 34, 10)), (7, 6, (118, 26, 8)), (8, 6, (90, 20, 6)), (7, 7, LEAF_E[2]),
                      (6, 7, LEAF_E[1]), (8, 7, LEAF_E[1])):
        put(px, x, y, c)
    save(img, 'blocks', 'crops/emberina/2')

    img = blank()
    px = img.load()
    stem(px, 7, [(6, 13, -1), (9, 12, 1), (6, 10, -1), (9, 9, 1)])
    m = flame_mask(7.5, 6, 1, 2.2, 0.8)
    dep = layers(m)
    for (x, y), dd in dep.items():
        put(px, x, y, step(EMBER, 0.12 + 0.16 * dd + 0.3 * (1 - (6 - y) / 5) * (dd > 1)))
    for (x, y) in ((6, 6), (9, 6), (7, 7), (8, 7)):  # sepals
        put(px, x, y, LEAF_E[2])
    save(img, 'blocks', 'crops/emberina/3')

    img = blank()
    px = img.load()
    stem(px, 9, [])
    for (x, y, i) in ((6, 13, 2), (5, 12, 2), (4, 12, 1), (8, 12, 2), (9, 12, 2), (10, 11, 2), (11, 11, 1)):
        put(px, x, y, STEM_E[i])  # side stems, each bearing an ember-crystal bud
    for (x, y, side) in ((6, 15, -1), (8, 15, 1)):
        put(px, x, y, LEAF_E[2])
        put(px, x + side, y - 1, LEAF_E[3])
    ember_bud(px, 2, 9)
    ember_bud(px, 12, 8)
    put(px, 2, 8, EMBER_CRYSTAL[10])
    put(px, 13, 7, EMBER_CRYSTAL[8])
    # the bloom: a tall central flame and two shorter tongues leaning out, red at the edges, gold at the heart
    tongues = [(flame_mask(7.5, 8, 0, 2.7, 1.0), 0.0), (flame_mask(5.0, 8, 3, 1.9, -1.8), -0.05),
               (flame_mask(10.0, 8, 4, 1.9, 1.6), -0.05)]
    m = set().union(*(t for t, _ in tongues))
    dep = layers(m)
    for (x, y), dd in dep.items():
        lift = max(off for t, off in tongues if (x, y) in t)
        t = 0.1 + 0.2 * dd + 0.3 * (y / 8.0) * (dd > 1) + lift
        put(px, x, y, step(EMBER, t))
    for (x, y) in ((7, 6), (8, 6), (7, 7)):
        put(px, x, y, EMBER[6] if (x, y) == (7, 6) else EMBER[5])
    for (x, y) in ((6, 8), (9, 8), (7, 9), (8, 9)):  # sepals
        put(px, x, y, LEAF_E[2] if x < 8 else LEAF_E[1])
    save(img, 'blocks', 'crops/emberina/4')


STEM_Q = [(36, 66, 54), (58, 100, 78), (92, 140, 108), (146, 186, 156)]
GOLD_P = [GOLDQ[1], GOLDQ[2], GOLDQ[3], GOLDQ[4]]
BLUE_P = [(56, 92, 200), (98, 140, 236), (150, 190, 250), (206, 226, 255)]
SEAM = (255, 246, 214)


def mirrored(rows):
    """Draws a bloom from its left half (8 characters a row): gold on the left, mirrored into pale blue on the right.
    G g o are light, mid and dark gold (blue on the right); W is the bright seam, S a green sepal."""
    out = {}
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == '.':
                continue
            for xx, gold in ((x, True), (15 - x, False)):
                if c in 'Ggo':
                    i = {'G': 3, 'g': 2, 'o': 1}[c]
                    col = GOLD_P[i] if gold else BLUE_P[i if c != 'o' else 0]
                elif c == 'W':
                    col = SEAM
                else:
                    col = STEM_Q[2] if gold else STEM_Q[1]
                out[(xx, y)] = col
    return out


def quintessence_bloom():
    """A slender stem: a sprout, a pair of thin leaves, a closed gold-and-blue bud, then an open bloom, gold on one
    side and pale blue on the other, with a faint sparkle."""
    def stem(px, top, leaves):
        for y in range(top, 16):
            x = 7 if y > 11 or y % 4 else 8  # a slight sway
            put(px, x, y, STEM_Q[2] if y % 2 else STEM_Q[1])
        for (x, y, side, n) in leaves:  # thin leaves angled up and out
            for k in range(n):
                put(px, x + side * k, y - k, STEM_Q[3] if k == n - 1 else STEM_Q[2])

    img = blank()
    px = img.load()
    stem(px, 11, [(8, 13, 1, 2), (6, 12, -1, 2)])
    save(img, 'blocks', 'crops/quintessence_bloom/1')

    img = blank()
    px = img.load()
    stem(px, 7, [(6, 13, -1, 3), (9, 11, 1, 3)])
    save(img, 'blocks', 'crops/quintessence_bloom/2')

    img = blank()
    px = img.load()
    stem(px, 5, [(6, 14, -1, 3), (9, 12, 1, 3), (6, 9, -1, 2)])
    for (x, y), c in mirrored(["........", ".......G", "......gG", "......og", ".......S"]).items():
        put(px, x, y + 1, c)
    save(img, 'blocks', 'crops/quintessence_bloom/3')

    img = blank()
    px = img.load()
    stem(px, 7, [(6, 14, -1, 3), (9, 12, 1, 3), (6, 10, -1, 2)])
    bloom = mirrored([
        "........",
        "..G.....",
        ".gGG..G.",
        ".ogGGgGW",
        "..ogGgGW",
        "...ogGGW",
        "....ogGW",
        ".....oSS",
        "......SS",
    ])
    for (x, y), c in bloom.items():
        put(px, x, y, c)
    sparkle(px, 13, 1, core=WHITE, arm=BLUE_P[3])
    put(px, 2, 5, SEAM)
    save(img, 'blocks', 'crops/quintessence_bloom/4')


def ember_crystal_block():
    """Nine Ember Crystals packed into a block: flat crystal facets lit along their upper left, glinting, in a
    bevelled dark-iron frame with Dawnstone studs."""
    seeds = [(3.5, 3.0), (7.5, 2.8), (11.8, 3.4), (5.0, 7.2), (9.6, 6.8), (12.6, 9.0), (3.2, 11.4), (7.4, 11.0),
             (11.0, 12.6), (7.6, 8.0)]
    lum = [0.5, 0.36, 0.58, 0.44, 0.62, 0.4, 0.54, 0.46, 0.34, 0.66]
    img = iron_plate(951)
    px = img.load()

    def owner(x, y):
        return min(range(len(seeds)), key=lambda i: (x - seeds[i][0]) ** 2 + 0.6 * (y - seeds[i][1]) ** 2)

    own = {(x, y): owner(x + 0.5, y + 0.5) for y in range(2, 14) for x in range(2, 14)}
    for (x, y), i in own.items():
        sx, sy = seeds[i]
        t = lum[i] - 0.03 * ((x + 0.5 - sx) + (y + 0.5 - sy))
        up, left = own.get((x, y - 1), -1), own.get((x - 1, y), -1)
        down, right = own.get((x, y + 1), -1), own.get((x + 1, y), -1)
        if up != i or left != i:
            t = 0.8 if up != -1 and left != -1 else t + 0.1
        elif down != i or right != i:
            t -= 0.32
        px[x, y] = P(step(EMBER_CRYSTAL, t))
    for (x, y) in ((4, 3), (10, 6), (7, 11)):
        sparkle(px, x, y, core=EMBER_CRYSTAL[10], arm=EMBER_CRYSTAL[8])
    bevel(img, up=1.5, down=0.55)
    bevel(img, (1, 1, 14, 14), up=1.2, down=0.7)
    bevel(img, (2, 2, 13, 13), inset=True, up=1.15, down=0.7)
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px[x, y] = P(DAWN[5] if (x, y) == (1, 1) else DAWN[4] if x == 1 or y == 1 else DAWN[3])
    save(img, 'blocks', 'ember_crystal_block')


def dawnstone_oreberry_item():
    """One Dawnstone oreberry: a round metal-gold berry with a glint, a stub of stalk and a dark leaf."""
    img = blank()
    px = img.load()
    m = {(x, y) for y in range(16) for x in range(16) if math.hypot(x + 0.5 - 8, y + 0.5 - 9.2) <= 5.4}
    dep = layers(m)
    for (x, y), dd in dep.items():
        if dd == 1:
            px[x, y] = P(shade(DAWN[0], 0.8))
            continue
        lx, ly = (x + 0.5 - 6.2) / 6, (y + 0.5 - 7.2) / 6
        t = 0.95 - 0.55 * math.hypot(lx, ly)
        px[x, y] = P(step(DAWN, t))
    for (x, y) in ((5, 6), (6, 6), (5, 7)):  # the glint
        px[x, y] = P(DAWN[6] if (x, y) != (5, 6) else WHITE)
    for (x, y) in ((9, 11), (11, 8), (7, 12)):  # small dimples in the skin
        px[x, y] = P(DAWN[2])
    stems(px, [(8, 3, 1), (8, 2, 2), (7, 1, 2)])
    for (x, y, i) in ((9, 2, 4), (10, 1, 3), (11, 1, 2), (10, 2, 2), (9, 3, 1)):
        put(px, x, y, LEAF[i])
    save(img, 'items', 'dawnstone_oreberry')


def quintessence_petal():
    """One petal of the Quintessence Bloom: a curved teardrop, gold on one side of its seam and pale blue on the
    other, with a faint sparkle."""
    img = blank()
    px = img.load()
    bx, by, tx, ty = 3.2, 13.2, 11.4, 4.6
    L = math.hypot(tx - bx, ty - by)
    ux, uy = (tx - bx) / L, (ty - by) / L
    side = {}
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - bx, y + 0.5 - by
            s = (dx * ux + dy * uy) / L  # 0 at the base; the rounded tip ends past 1
            if s < 0:
                continue
            p = dx * -uy + dy * ux  # across the petal (negative: the upper-left side)
            p -= 0.6 * math.sin(math.pi * min(s, 1.0))  # a gentle curve
            # broad and rounded towards the tip, narrowing to a claw at the base
            w = 4.3 * math.sqrt(max(0.0, 1 - ((s - 0.6) / 0.6) ** 2)) * min(1.0, 0.25 + 1.8 * s)
            if abs(p) <= w:
                side[(x, y)] = p
    dep = layers(set(side))
    for (x, y), p in side.items():
        gold = p < 0
        dd = dep[(x, y)]
        if dd == 1:
            c = (120, 64, 6) if gold else (30, 48, 130)
        elif abs(p) < 0.5:
            c = SEAM
        else:
            f = facing(x + 0.5, y + 0.5, 8, 8)
            t = 0.4 + 0.3 * f + (0.15 if dd == 2 else 0)
            c = step(GOLD_P, t) if gold else step(BLUE_P, t + 0.1)
        px[x, y] = P(c)
    sparkle(px, 4, 3, core=WHITE, arm=GOLD_P[3])
    put(px, 12, 9, BLUE_P[3])
    save(img, 'items', 'quintessence_petal')


# ---------------------------------------------------------------- the contact sheet

def contact_sheet(out):
    from PIL import ImageFont
    font = ImageFont.load_default()
    pngs = [p for p in WRITTEN if p.endswith('.png')]
    scale, cols = 8, 9
    cell, label_h = 16 * scale + 10, 14
    rows = (len(pngs) + cols - 1) // cols
    strips = [p for p in pngs if Image.open(p).size[1] > 16]
    fscale, per_row = 4, 16
    fcell = 16 * fscale + 2
    strip_h = sum(14 + ((Image.open(p).size[1] // 16 + per_row - 1) // per_row) * fcell + 6 for p in strips)
    small_h = 2 * (32 + 8) + 16
    tile_h = 16 * 4 * 3 + 60 + 140
    width = max(cols * cell, per_row * fcell, len(pngs) * 34 // 2) + 16
    height = 8 + rows * (cell + label_h) + strip_h + small_h + tile_h + 16
    sheet = Image.new('RGBA', (width, height), (40, 40, 48, 255))
    d = ImageDraw.Draw(sheet)
    slot = (139, 139, 139, 255)
    for i, p in enumerate(pngs):
        t = Image.open(p).convert('RGBA').crop((0, 0, 16, 16)).resize((16 * scale, 16 * scale), Image.NEAREST)
        x, y = 8 + (i % cols) * cell, 8 + (i // cols) * (cell + label_h)
        if '/items/' in p.replace(os.sep, '/') or '/crops/' in p.replace(os.sep, '/'):
            d.rectangle([x, y, x + 16 * scale - 1, y + 16 * scale - 1], fill=slot)
        sheet.alpha_composite(t, (x, y))
        d.text((x, y + 16 * scale + 1), label(p)[:22], fill=(220, 220, 228, 255), font=font)
    y0 = 8 + rows * (cell + label_h)
    for p in strips:
        im = Image.open(p).convert('RGBA')
        n = im.size[1] // 16
        d.text((8, y0), '%s: %d frames' % (os.path.basename(p)[:-4], n), fill=(220, 220, 228, 255), font=font)
        y0 += 14
        for f in range(n):
            t = im.crop((0, f * 16, 16, f * 16 + 16)).resize((16 * fscale, 16 * fscale), Image.NEAREST)
            sheet.alpha_composite(t, (8 + (f % per_row) * fcell, y0 + (f // per_row) * fcell))
        y0 += ((n + per_row - 1) // per_row) * fcell + 6
    # every texture at 1x and 2x, on the inventory grey
    for k, sc in enumerate((1, 2)):
        for i, p in enumerate(pngs):
            t = Image.open(p).convert('RGBA').crop((0, 0, 16, 16)).resize((16 * sc, 16 * sc), Image.NEAREST)
            per = (width - 16) // (16 * sc + 2)
            x = 8 + (i % per) * (16 * sc + 2)
            y = y0 + (i // per) * (16 * sc + 2)
            d.rectangle([x, y, x + 16 * sc - 1, y + 16 * sc - 1], fill=slot)
            sheet.alpha_composite(t, (x, y))
        y0 += ((len(pngs) + per - 1) // per) * (16 * sc + 2) + 8
    # tiled walls: a 3x3 Athanor face (casing, front, hatches) and a ring of coils
    by = {label(p): p for p in pngs}
    wall = [['athanor_casing', 'athanor_hatch_item_in', 'athanor_casing'],
            ['athanor_hatch_fluid_in', 'athanor_front', 'athanor_hatch_item_out'],
            ['athanor_casing', 'athanor_hatch_ember', 'athanor_casing']]
    s4 = 4
    for r, row in enumerate(wall):
        for c, n in enumerate(row):
            t = Image.open(by[n]).convert('RGBA').resize((16 * s4, 16 * s4), Image.NEAREST)
            sheet.alpha_composite(t, (8 + c * 16 * s4, y0 + r * 16 * s4))
    x0 = 8 + 3 * 16 * s4 + 16
    for k, (name, _) in enumerate(AGES):
        t = Image.open(by['athanor_coil_' + name]).convert('RGBA').resize((16 * 3, 16 * 3), Image.NEAREST)
        sheet.alpha_composite(t, (x0 + (k % 7) * 48, y0 + (k // 7) * 48))
    for r in range(3):  # a coil layer between casings
        for c in range(3):
            n = 'athanor_casing' if r != 1 else 'athanor_coil_starmetal'
            t = Image.open(by[n]).convert('RGBA').resize((16 * 3, 16 * 3), Image.NEAREST)
            sheet.alpha_composite(t, (x0 + c * 48, y0 + 100 + r * 48))
    for r in range(3):
        for c in range(3):
            n = 'conjoining_vessel_side' if r else 'conjoining_vessel_top'
            n2 = 'vapour_censer_side' if r else 'vapour_censer_top'
            for k, nn in enumerate((n, n2)):
                t = Image.open(by[nn]).convert('RGBA').resize((16 * 3, 16 * 3), Image.NEAREST)
                if c == 0:
                    sheet.alpha_composite(t, (x0 + 170 + k * 60, y0 + 100 + r * 48))
    # each crop's four stages on its soil, against a pale sky
    y1 = y0 + 16 * 4 * 3 + 60
    soils = {'dawnstone_oreberry': C.stone(961, pal=[(60, 60, 64), (78, 78, 82), (96, 96, 100), (114, 114, 118),
                                                     (132, 132, 136)]),
             'emberina': Image.open(by['ember_crystal_block']).convert('RGBA'),
             'quintessence_bloom': C.stone(962, pal=[(58, 38, 24), (74, 50, 32), (92, 64, 40), (110, 78, 50)])}
    for c, crop in enumerate(('dawnstone_oreberry', 'emberina', 'quintessence_bloom')):
        for st in range(4):
            x = 8 + (c * 4 + st) * 68
            d.rectangle([x, y1, x + 63, y1 + 63], fill=(150, 182, 214, 255))
            sheet.alpha_composite(soils[crop].resize((64, 64), Image.NEAREST), (x, y1 + 64))
            path = os.path.join(C.ASSETS, 'blocks', 'confluence', 'crops', crop, '%d.png' % (st + 1))
            sheet.alpha_composite(Image.open(path).convert('RGBA').resize((64, 64), Image.NEAREST), (x, y1))
    os.makedirs(os.path.dirname(os.path.abspath(out)), exist_ok=True)
    sheet.save(out)
    return out


def label(p):
    """A texture's name for the sheet: its path under confluence/, crops/ dropped."""
    return p.replace(os.sep, '/').split('/confluence/')[-1][:-4].replace('crops/', '')


def main():
    athanor_casing()
    athanor_front()
    coils()
    hatches()
    conjoining_vessel()
    vapour_censer()
    fluids()
    anima()
    emberglass()
    cores()
    salts()
    confluence_ampoule()
    essence_oil()
    dawnstone_oreberry()
    emberina()
    quintessence_bloom()
    ember_crystal_block()
    dawnstone_oreberry_item()
    quintessence_petal()
    if '--sheet' in sys.argv:
        print('sheet:', contact_sheet(sys.argv[sys.argv.index('--sheet') + 1]))
    print(len(WRITTEN), 'files written to', os.path.join(C.ASSETS, '{blocks,items}', 'confluence'))


if __name__ == '__main__':
    main()
