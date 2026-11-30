"""Draws Valier Magic 1.4's automata textures (Embers' part) from code. No image is used as input; nothing is copied,
traced or sampled from Thaumcraft, Thaumic Horizons, Embers, Astral Sorcery or any other mod. Run from the repo root:

    python -I tools/gen_textures_automata.py [--sheet PATH]

- The Spirit Lantern, one face for each age from MV to UHV: a frame in that age's GT metal (aluminium, stainless,
  titanium, tungstensteel, HSS-G, naquadah alloy, neutronium, cosmic neutronium), glass warm on the left and cool on
  the right, a spirit glowing in the middle and one Dawnstone pip on the base for each age past LV.
- The Companion Bell: a Dawnstone bell with an emberglass band and a Quintessence clapper.
- The Lantern Companion's five forms, one for each ember aspect (Iron hound, Copper moth, Lead tortoise, Silver owl,
  Dawnstone salamander): small glowing spirit sprites drawn as letter grids, with a faint halo, for the billboard
  renderer (textures/entity/confluence/companion_<form>.png).
- The automata: a body icon and a folded-automaton icon for each body (Sunsteel, Astralite, Dawnforged, Nova,
  Eventide, Transcendent Sunsteel, in the Athanor alloys' palettes; the folded one has its eyes and core lit), a 64 x 32
  skin for each in the vanilla biped UV layout, and the Automaton Bench, the Automaton Dock and the three Workplace
  Markers.

--sheet PATH also writes a contact sheet of everything at 8x to PATH.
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
A = _load('gen_textures_alchemy')
mix, step, shade, clamp = C.mix, C.step, C.shade, C.clamp
DAWN, EMBER, STAR, WHITE = C.DAWN, C.EMBER, C.STAR, C.WHITE

WRITTEN = []


def save(img, kind, name):
    WRITTEN.append(C.save(img, kind, name))


def P(c, a=255):
    return tuple(c[:3]) + (a,)


# ---------------------------------------------------------------- the Spirit Lantern

# The ages' frame metals, dark to light (GT's own colours for the plates the lanterns are made from).
METALS = [
    ('mv', [(60, 70, 90), (96, 108, 130), (136, 150, 170), (176, 188, 206), (214, 222, 234), (240, 244, 250)]),
    ('hv', [(66, 70, 80), (100, 105, 116), (136, 141, 152), (170, 175, 186), (202, 206, 215), (232, 235, 242)]),
    ('ev', [(70, 56, 74), (108, 88, 112), (148, 124, 152), (184, 160, 188), (214, 194, 218), (240, 226, 242)]),
    ('iv', [(24, 28, 46), (40, 48, 78), (60, 72, 112), (86, 100, 148), (120, 136, 184), (170, 184, 224)]),
    ('luv', [(54, 46, 20), (90, 78, 34), (130, 114, 52), (170, 150, 72), (206, 186, 104), (236, 220, 150)]),
    ('zpm', [(20, 14, 26), (36, 26, 46), (56, 42, 70), (80, 62, 98), (110, 88, 132), (150, 126, 176)]),
    ('uv', [(90, 90, 96), (130, 130, 138), (170, 170, 178), (204, 204, 212), (232, 232, 238), (252, 252, 255)]),
    ('uhv', [(6, 6, 14), (14, 14, 28), (26, 26, 48), (42, 42, 72), (70, 70, 110), (120, 120, 170)]),
]


def lantern(i):
    name, pal = METALS[i]
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            frame = y <= 2 or y >= 13 or x <= 1 or x >= 14
            if frame:
                # brushed metal: lighter towards the top left, a seam under the cap and over the base
                t = 0.62 - 0.02 * (x + y) / 2 + (0.08 if (x * 7 + y * 3) % 5 == 0 else 0)
                if y in (2, 13):
                    t -= 0.22
                px[x, y] = P(step(pal, t))
            else:
                # glass, warm left and cool right, with the spirit glowing in the middle
                warm = x < 8
                base = mix((40, 18, 10), (12, 18, 48), 0.0 if warm else 1.0)
                r = math.hypot(x - 7.5, y - 7.5)
                g = max(0.0, 1.0 - r / 5.2)
                glow = step(EMBER if warm else STAR, 0.35 + 0.65 * g)
                c = mix(base, glow, min(1.0, g * 1.35))
                if r < 1.3:
                    c = mix(c, WHITE, 0.7)
                # a glint on the glass, top left
                if (x, y) in ((3, 4), (4, 3), (3, 5)):
                    c = mix(c, (255, 255, 255), 0.45)
                px[x, y] = P(c)
    C.bevel(img, up=1.35, down=0.6)
    C.bevel(img, (2, 3, 13, 12), inset=True, up=1.25, down=0.7)
    # a Dawnstone pip on the base for each age past LV (MV one ... UHV eight)
    n = i + 1
    x = (16 - (2 * n - 1)) // 2
    for k in range(n):
        px[x + 2 * k, 14] = P(step(DAWN, 0.9))
    # cosmic neutronium: stars in the frame
    if name == 'uhv':
        for (sx, sy) in ((4, 1), (11, 0), (0, 6), (15, 9), (7, 15)):
            px[sx, sy] = P((220, 226, 255))
    save(img, 'blocks', 'spirit_lantern_' + name)


# ---------------------------------------------------------------- sprites from letter grids

def sprite(rows, colours, mirror=False, halo=None):
    """Paints a 16 x 16 sprite. rows are 16 letters wide (8 when mirror: the right half is the left one flipped);
    colours maps a letter to an RGB or RGBA; '.' is clear. halo puts a faint glow of that colour around the outline."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        if mirror:
            row = row + row[::-1]
        assert len(row) == 16, (len(row), row)
        for x, ch in enumerate(row):
            if ch == '.':
                continue
            c = colours[ch]
            px[x, y] = c if len(c) == 4 else P(c)
    if halo:
        clear = [(x, y) for y in range(16) for x in range(16) if px[x, y][3] == 0]
        for (x, y) in clear:
            near = sum(1 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
                       if 0 <= x + dx < 16 and 0 <= y + dy < 16 and px[x + dx, y + dy][3] == 255)
            if near:
                px[x, y] = P(halo, 70 + 25 * near)
    return img


def spirit_colours(pal, eye=(236, 244, 255), core=None):
    """A spirit's letters from its aspect palette (six tones, dark to light). The body is a touch see-through."""
    return {
        'o': P(pal[0]), 'd': P(pal[1], 235), 'b': P(pal[2], 225), 'l': P(pal[4], 230), 'h': P(pal[5]),
        'e': P(eye), 'k': P((20, 16, 28)), 'c': P(core or EMBER[4]), 's': P(STAR[5]), 'y': P(DAWN[5]),
    }


IRON = [(40, 42, 48), (74, 76, 84), (112, 114, 122), (146, 148, 156), (184, 186, 192), (226, 228, 232)]
COPPER = [(70, 38, 20), (107, 62, 33), (150, 89, 49), (198, 120, 66), (226, 152, 96), (246, 196, 150)]
LEAD = [(30, 30, 44), (48, 48, 68), (70, 70, 96), (96, 96, 126), (130, 130, 160), (176, 176, 204)]
SILVER = [(46, 50, 64), (82, 88, 106), (122, 130, 150), (162, 170, 188), (200, 208, 224), (240, 244, 252)]
DAWNSTONE = [(80, 44, 14), (124, 74, 24), (182, 112, 38), (226, 148, 54), (255, 190, 88), (255, 230, 164)]

FORMS = {
    # the Iron hound, side on, facing right
    'iron': (IRON, False, [
        "................",
        "................",
        "...........o.o..",
        "..........olol..",
        "..........obbbo.",
        ".o........obebbo",
        "olo......obbbbdo",
        ".olo....obbbboo.",
        "..oooooobbbbbo..",
        "..obllllbbbbdo..",
        "..oblbcbbbbbdo..",
        "..obbbbbbbbddo..",
        "..odbdo..obddo..",
        "..odo.....odo...",
        "..odo.....odo...",
        "..oo......oo....",
    ]),
    # the Copper moth, wings open (left half, mirrored)
    'copper': (COPPER, True, [
        "........",
        "...o....",
        "....o...",
        ".oooo.oo",
        "ollllooe",
        "olhlbbod",
        "olbcbbob",
        "olbbbbob",
        ".obbbood",
        "..ooolob",
        ".ollbbob",
        ".olbcbod",
        ".olbbbob",
        "..ooo.od",
        "......oo",
        "........",
    ]),
    # the Lead tortoise, side on, facing right
    'lead': (LEAD, False, [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".....oooooo.....",
        "...oolllllloo...",
        "..olblbdblbblo..",
        ".olbbdbbbdbbblo.",
        ".obbdbbcbbdbbooo",
        ".oddddddddddobeo",
        "..ooooooooooobbo",
        "..odo..odo..ooo.",
        "..oo...oo.......",
        "................",
        "................",
    ]),
    # the Silver owl, face on (left half, mirrored)
    'silver': (SILVER, True, [
        "........",
        "...o....",
        "...oo...",
        "...obooo",
        "..obllll",
        "..oleell",
        "..olekll",
        "..obllly",
        "..obbbbd",
        ".obdbbbb",
        ".obdbcbb",
        ".obdbbbb",
        ".obdbbbb",
        "..obbbbb",
        "....oyoo",
        "........",
    ]),
    # the Dawnstone salamander, side on, facing right, tail curled up behind
    'dawnstone': (DAWNSTONE, False, [
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "..........oooo..",
        ".oo......olbbeo.",
        "olo...ooolbbbbbo",
        "olo.oolllbcbbbo.",
        ".oloobbbbbbbbbo.",
        "..olbbbbbbbbdo..",
        "...oodbdooodbo..",
        "....oo.oo..oo...",
        "................",
        "................",
    ]),
}


def companions():
    for form, (pal, mirror, rows) in FORMS.items():
        col = spirit_colours(pal, core=STAR[5] if form in ('silver', 'lead') else EMBER[4])
        img = sprite(rows, col, mirror, halo=EMBER[4] if form in ('iron', 'copper', 'dawnstone') else STAR[4])
        save(img, 'entity', 'companion_' + form)


def bell():
    rows = [
        "................",
        ".......oo.......",
        "......oyyo......",
        "......oooo......",
        ".....oyhyyo.....",
        "....oyhyyyyo....",
        "....oyhyyyyo....",
        "....oyyyyydo....",
        "...oggggggggo...",
        "...oyhyyyyydo...",
        "..oyhyyyyyyydo..",
        "..oooooooooooo..",
        "......oqqo......",
        "......oqro......",
        ".......oo.......",
        "................",
    ]
    col = {
        'o': P(DAWN[0]), 'y': P(DAWN[4]), 'h': P(DAWN[6]), 'd': P(DAWN[2]),
        'g': P(EMBER[3]), 'q': P(C.GOLDQ[3]), 'r': P(C.BLUEQ[3]),
    }
    img = sprite(rows, col)
    px = img.load()
    # the band glows brighter in the middle
    for x in range(5, 11):
        px[x, 8] = P(EMBER[4] if 6 <= x <= 9 else EMBER[3])
    save(img, 'items', 'companion_bell')


# ---------------------------------------------------------------- the automata

BODY_AGES = ['sunsteel', 'astralite', 'dawnforged', 'nova', 'eventide', 'transcendent']


def alloy(name):
    for i, (n, pal) in enumerate(A.AGES):
        if n == name:
            return i, pal
    raise KeyError(name)


def metal(ti, pal, t, x, y):
    return P(A.age_colour(ti, pal, max(0.0, min(0.999, t)), x, y))


FIGURE = [
    "........",
    "......oo",
    ".....ohl",
    ".....ovv",
    ".....obb",
    "...ooooo",
    "..ohllll",
    "..olobbl",
    "..olobcc",
    "..olobbb",
    "..ooobbb",
    ".....obb",
    ".....olo",
    ".....olo",
    ".....ooo",
    "........",
]
TONE = {'o': 0.04, 'd': 0.3, 'b': 0.52, 'l': 0.74, 'h': 0.95}


def figure(name, lit):
    ti, pal = alloy(name)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, half in enumerate(FIGURE):
        row = half + half[::-1]
        for x, ch in enumerate(row):
            if ch == '.':
                continue
            if ch in TONE:
                t = TONE[ch] * (0.82 if x >= 8 else 1.0)
                px[x, y] = metal(ti, pal, t, x, y)
            elif ch == 'v':
                px[x, y] = P((18, 14, 24))
            elif ch == 'c':
                px[x, y] = P(EMBER[5] if lit else (60, 40, 30))
    # the eyes: ember on the left, starlight on the right (dark until it is woken)
    px[6, 3] = P(EMBER[5] if lit else (40, 30, 30))
    px[9, 3] = P(STAR[5] if lit else (30, 30, 44))
    return img


def automata_icons():
    for name in BODY_AGES:
        save(figure(name, False), 'items', 'automaton_body_' + name)
        save(figure(name, True), 'items', 'automaton_' + name)


# The vanilla biped skin's faces (64 x 32): (x0, y0, x1, y1) of each face, by part.
HEAD = [(8, 0, 16, 8), (16, 0, 24, 8), (0, 8, 8, 16), (8, 8, 16, 16), (16, 8, 24, 16), (24, 8, 32, 16)]
BODY = [(20, 16, 28, 20), (28, 16, 36, 20), (16, 20, 20, 32), (20, 20, 28, 32), (28, 20, 32, 32), (32, 20, 40, 32)]
ARM = [(44, 16, 48, 20), (48, 16, 52, 20), (40, 20, 44, 32), (44, 20, 48, 32), (48, 20, 52, 32), (52, 20, 56, 32)]
LEG = [(4, 16, 8, 20), (8, 16, 12, 20), (0, 20, 4, 32), (4, 20, 8, 32), (8, 20, 12, 32), (12, 20, 16, 32)]


def skin(name):
    ti, pal = alloy(name)
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    px = img.load()
    import random
    rnd = random.Random(sum(map(ord, name)) * 7 + 3)
    for faces in (HEAD, BODY, ARM, LEG):
        for (x0, y0, x1, y1) in faces:
            for y in range(y0, y1):
                for x in range(x0, x1):
                    t = 0.5 + (rnd.random() - 0.5) * 0.1
                    # light from the top left of each face, panel seams every four pixels
                    t += 0.12 * (1 - (y - y0) / max(1, y1 - y0 - 1)) - 0.06 * ((x - x0) / max(1, x1 - x0 - 1))
                    if (y - y0) % 4 == 3 and y1 - y0 > 4:
                        t -= 0.18
                    px[x, y] = metal(ti, pal, t, x, y)
            # edges darker
            for x in range(x0, x1):
                px[x, y1 - 1] = metal(ti, pal, 0.18, x, y1 - 1)
            for y in range(y0, y1):
                px[x1 - 1, y] = metal(ti, pal, 0.22, x1 - 1, y)
    # the head: a dark visor with the two eyes
    for x in range(9, 15):
        px[x, 11] = P((18, 14, 24))
        px[x, 12] = P((26, 20, 34))
    px[10, 11], px[13, 11] = P(EMBER[5]), P(STAR[5])
    px[10, 12], px[13, 12] = P(EMBER[3]), P(STAR[3])
    # the chest: a glowing core in a Dawnstone ring
    for (x, y) in ((22, 23), (25, 23), (22, 26), (25, 26), (23, 22), (24, 22), (23, 27), (24, 27),
                   (21, 24), (21, 25), (26, 24), (26, 25)):
        px[x, y] = P(DAWN[4])
    for (x, y) in ((23, 24), (24, 24), (23, 25), (24, 25)):
        px[x, y] = P(EMBER[5])
    for (x, y) in ((22, 24), (22, 25), (25, 24), (25, 25), (23, 23), (24, 23), (23, 26), (24, 26)):
        px[x, y] = P(EMBER[3])
    # the back: a small vent of starlight
    for y in range(23, 29):
        px[36, y] = P(STAR[4] if y % 2 else STAR[3])
    # joints: dark bands at the shoulders and hips
    for x in range(40, 56):
        px[x, 20] = P((24, 20, 26))
    for x in range(0, 16):
        px[x, 20] = P((24, 20, 26))
    save(img, 'entity', 'automaton_' + name)


def plate_face(name, seed, base=0.55):
    ti, pal = alloy(name)
    import random
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = metal(ti, pal, base + (rnd.random() - 0.5) * 0.12, x, y)
    return img


def bench():
    top = plate_face('sunsteel', 41)
    px = top.load()
    # a three by three crafting grid in dark iron, an ember glyph in the middle
    for i in (1, 5, 10, 14):
        for j in range(1, 15):
            px[i, j] = P(A.IRON[1])
            px[j, i] = P(A.IRON[1])
    for (x, y) in ((7, 6), (8, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9)):
        px[x, y] = P(EMBER[4])
    px[7, 7] = px[8, 8] = P(EMBER[6])
    C.bevel(top, up=1.3, down=0.6)
    save(top, 'blocks', 'automaton_bench_top')
    side = A.athanor_base(42)
    px = side.load()
    ti, pal = alloy('sunsteel')
    for x in range(2, 14):
        for y in (6, 7, 8, 9):
            px[x, y] = metal(ti, pal, 0.75 if y < 8 else 0.45, x, y)
    # three tools hanging on the band: hammer, gear, file
    for (x, y) in ((4, 7), (4, 8), (3, 7), (5, 7), (8, 7), (7, 8), (9, 8), (8, 9), (11, 7), (12, 8)):
        px[x, y] = P(A.IRON[2])
    save(side, 'blocks', 'automaton_bench_side')


def dock():
    top = A.iron_plate(51)
    px = top.load()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if 4.2 < r < 6.4:
                px[x, y] = P(step(DAWN, 0.55 + 0.3 * (1 if x < 8 else 0)))
            elif r <= 4.2:
                warm = x < 8
                px[x, y] = P(step(EMBER if warm else STAR, 0.3 + 0.5 * (1 - r / 4.2)))
    C.bevel(top, up=1.35, down=0.6)
    save(top, 'blocks', 'automaton_dock_top')
    side = A.athanor_base(52)
    px = side.load()
    for y in range(3, 13):
        for x in (6, 7, 8, 9):
            warm = x < 8
            px[x, y] = P(step(EMBER if warm else STAR, 0.35 + 0.4 * (1 - abs(y - 7.5) / 5)))
    save(side, 'blocks', 'automaton_dock_side')


def markers():
    for m, name in enumerate(('sunsteel', 'dawnforged', 'eventide')):
        img = C.stone(60 + m)
        px = img.load()
        ti, pal = alloy(name)
        # a crystal in the middle in the marker's alloy
        for y in range(4, 12):
            w = 3 - abs(y - 7.5) // 1.5
            for x in range(int(8 - w), int(8 + w)):
                px[x, y] = metal(ti, pal, 0.5 + 0.4 * (1 if x < 8 else 0) - 0.05 * abs(y - 7.5), x, y)
        # corner marks pointing out: the box
        for (cx, cy, sx, sy) in ((1, 1, 1, 1), (14, 1, -1, 1), (1, 14, 1, -1), (14, 14, -1, -1)):
            for i in range(3):
                px[cx + sx * i, cy] = P(step(DAWN, 0.85))
                px[cx, cy + sy * i] = P(step(DAWN, 0.7))
        # one pip a size
        for k in range(m + 1):
            px[6 + 2 * k, 13] = P(EMBER[5])
        C.bevel(img, up=1.3, down=0.62)
        save(img, 'blocks', 'workplace_marker_%d' % m)


def automata():
    automata_icons()
    for name in BODY_AGES:
        skin(name)
    bench()
    dock()
    markers()


def sheet(path):
    imgs = [Image.open(p) for p in WRITTEN]
    s, per = 6, 12
    cell = 16 * s + 8
    rows = (len(imgs) + per - 1) // per
    out = Image.new('RGBA', (per * cell + 8, rows * cell + 8), (40, 40, 48, 255))
    for i, im in enumerate(imgs):
        w, h = im.size
        f = 16 * s // max(w, h) * (1 if w == h else 1)
        big = im.resize((w * f, h * f), Image.NEAREST)
        out.alpha_composite(big, (8 + i % per * cell, 8 + i // per * cell))
    out.save(path)


def main():
    for i in range(len(METALS)):
        lantern(i)
    bell()
    companions()
    automata()
    if '--sheet' in sys.argv:
        sheet(sys.argv[sys.argv.index('--sheet') + 1])
    for p in WRITTEN:
        print(os.path.relpath(p, C.ROOT))


if __name__ == '__main__':
    main()
