"""Draws Forgecraft's textures (Valier Magic 1.7) from code. No image is used as input; nothing is copied, traced or
sampled from Minecraft, Tinkers' Construct, Thaumcraft, JABBA or any other mod. Run from the repo root:

    python -I tools/gen_textures_forgecraft.py [--preview PATH] [--no-write]

Forgecraft's look is steel and brass, with the brass-ember (warm orange) and starlight (cold blue-white) trims. Parts
the game tints by a material are drawn in the house style of gen_forged_sprites.py (its helpers are loaded as a module
and its greys kept): a grey sprite with a dark outline, shaded along the light's diagonal (light top left, dark bottom
right), so the tint's multiply shades it. Overlays that are not tinted keep their own colours.

- textures/items/embers/forged/ (16 x 16): the felling axe's and the scythe's heads on the tool's axes (whole and
  broken, the shine and starlit overlays), the loose part icons (felling and scythe heads, the four armour platings,
  the shield plate, bow limbs, fittings, a spring) and the part stamps (fired and raw) for the stamped kinds.
- textures/items/forgecraft/ (16 x 16): the forged armour's layered icons (plate, fittings, lining, shine for each
  piece), the forged shield's layers, the bow's and crossbow's layers in every draw stage, arrow and bolt (shaft and
  head), the seven linings, the four armour braces, the five forge patterns.
- textures/models/armor/forgecraft/ (64 x 32, the vanilla biped layout): the forged armour's grey plate skin (layer 1:
  helmet, chestplate, boots; layer 2: leggings) and its brass overlay (trims, straps, rivets on top of the plate only).
- textures/blocks/forgecraft/ (16 x 16): the Grand Forge's casing and controller (cold and lit) and its anvil core
  for each tier (HV, IV, LuV, ZPM, UEV).

--preview PATH also writes a contact sheet: the tools and parts tinted with sample metals, the stamps, the armour and
weapons put together from their layers, the full-colour icons, the armour layers and the blocks. --no-write only
writes the preview.
"""
import argparse
import colorsys
import importlib.util
import math
import os
import random
import sys

from PIL import Image

sys.dont_write_bytecode = True
TOOLS = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(TOOLS)
TEX = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures')


def _load(name):
    spec = importlib.util.spec_from_file_location(name, os.path.join(TOOLS, name + '.py'))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


F = _load('gen_forged_sprites')
OUTLINE, DARK, MID, LIGHT, HIGH = F.OUTLINE, F.DARK, F.MID, F.LIGHT, F.HIGH
STOPS = (OUTLINE, DARK, MID, LIGHT, HIGH)

OUT = {}  # path under textures/ (no .png) -> image

FORGED = 'items/embers/forged/'
ITEMS = 'items/forgecraft/'
ARMOR = 'models/armor/forgecraft/'
BLOCKS = 'blocks/forgecraft/'

# five-stop ramps (outline, dark, mid, light, highlight) for the full-colour pieces
BRASS = [(54, 34, 14), (128, 86, 32), (188, 136, 56), (228, 180, 86), (255, 230, 156)]
STEEL = [(24, 26, 32), (74, 80, 92), (118, 124, 136), (160, 166, 178), (214, 220, 230)]
STEEL_BLUE = [(18, 26, 40), (52, 76, 108), (86, 118, 156), (126, 160, 196), (190, 216, 240)]
TUNGSTEN = [(12, 12, 18), (38, 38, 50), (62, 62, 80), (92, 92, 114), (140, 140, 166)]
VIOLET_WHITE = [(30, 14, 50), (98, 64, 150), (150, 116, 206), (206, 186, 244), (252, 246, 255)]
ROSE = [(60, 24, 20), (150, 80, 66), (206, 128, 108), (238, 172, 150), (255, 220, 204)]
EMBER = [(70, 18, 4), (168, 56, 12), (232, 112, 28), (255, 170, 60), (255, 232, 160)]
STARL = [(26, 44, 100), (84, 124, 206), (146, 186, 248), (204, 226, 255), (252, 253, 255)]
WOOD = [(40, 24, 12), (96, 60, 30), (136, 92, 50), (170, 122, 72), (204, 160, 104)]
STARMETAL = [(26, 30, 52), (96, 108, 150), (146, 160, 200), (196, 210, 240), (248, 250, 255)]


# ---------------------------------------------------------------- helpers

def new(w=16, h=16):
    return Image.new('RGBA', (w, h), (0, 0, 0, 0))


def rgba(c, a=255):
    return tuple(c[:3]) + ((c[3],) if len(c) > 3 else (a,))


def put(im, x, y, c, a=255):
    if 0 <= x < im.size[0] and 0 <= y < im.size[1]:
        im.putpixel((x, y), rgba(c, a))


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def ramp(pal, g):
    """A grey level (on the house greys) to a colour on a five-stop ramp."""
    if g <= STOPS[0]:
        return pal[0]
    for i in range(4):
        if g <= STOPS[i + 1]:
            return mix(pal[i], pal[i + 1], (g - STOPS[i]) / float(STOPS[i + 1] - STOPS[i]))
    return pal[4]


def cells_of(rows, chars='#+-'):
    return {(x, y) for y, r in enumerate(rows) for x, c in enumerate(r) if c in chars}


def greys(body, plus=(), minus=(), within=None):
    """gen_forged_sprites.bevel's shading for a set of cells, any size: the light's diagonal across the piece, lit
    edges light, far edges dark. `within` is the set its edges are judged against (default the piece itself)."""
    nb = body if within is None else within
    out = {}
    for (x, y) in body:
        a = 0
        while (x - a - 1, y - a - 1) in nb:
            a += 1
        b = 0
        while (x + b + 1, y + b + 1) in nb:
            b += 1
        g = DARK + (LIGHT - DARK) * (b + 0.5) / (a + b + 1.0)
        up, left = (x, y - 1) in nb, (x - 1, y) in nb
        down, right = (x, y + 1) in nb, (x + 1, y) in nb
        if not up and not left:
            g = HIGH
        elif not up or not left:
            g = max(g, LIGHT)
        elif not down and not right:
            g = min(g, DARK - 14)
        elif not down or not right:
            g = min(g, DARK)
        if (x, y) in plus:
            g = HIGH
        elif (x, y) in minus:
            g = DARK
        out[(x, y)] = int(round(g))
    return out


def ring(cells, size=(16, 16)):
    """The cells round a piece (4-neighbours), inside the image: its outline."""
    w, h = size
    return {(x + dx, y + dy) for (x, y) in cells for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
            if 0 <= x + dx < w and 0 <= y + dy < h and (x + dx, y + dy) not in cells}


def grey(body, plus=(), minus=(), outline=True, size=(16, 16), within=None, around=None, im=None):
    """A grey (tintable) sprite: the shaded piece, and the outline round it (or round `around`)."""
    im = im or new(*size)
    for (x, y), g in greys(body, plus, minus, within).items():
        put(im, x, y, (g, g, g))
    if outline:
        for (x, y) in ring(around if around is not None else body, size):
            if around is None or (x, y) not in body:
                put(im, x, y, (OUTLINE, OUTLINE, OUTLINE))
    return im


def paint(im, body, pal, plus=(), minus=(), outline=True, within=None, around=None):
    """A piece in full colour: the house shading mapped onto a ramp; the outline is the ramp's darkest colour."""
    for (x, y), g in greys(body, plus, minus, within).items():
        put(im, x, y, ramp(pal, g))
    if outline:
        for (x, y) in ring(around if around is not None else body, im.size):
            if (x, y) not in body:
                put(im, x, y, pal[0])
    return im


def mirror(left, keep=''):
    """Rows of 16 from left halves of 8, mirrored; letters in `keep` are turned to their plain letter on the right
    (highlights and shine belong to the lit, left side)."""
    plain = {'+': '#', '*': 'p', 'P': 'p', 'F': 'f'}
    out = []
    for r in left:
        right = ''.join(plain.get(c, c) if c in keep else c for c in r[::-1])
        out.append(r + right)
    return out


def qbez(p0, p1, p2, t):
    a, b, c = (1 - t) ** 2, 2 * (1 - t) * t, t * t
    return a * p0[0] + b * p1[0] + c * p2[0], a * p0[1] + b * p1[1] + c * p2[1]


def swept(p0, p1, p2, w0, w1, side=1, n=500, size=(16, 16), centred=False):
    """The cells a quadratic curve sweeps with a width going from w0 to w1, to one side of it (or centred on it)."""
    cells = set()
    for i in range(n + 1):
        t = i / float(n)
        x, y = qbez(p0, p1, p2, t)
        tx = 2 * (1 - t) * (p1[0] - p0[0]) + 2 * t * (p2[0] - p1[0])
        ty = 2 * (1 - t) * (p1[1] - p0[1]) + 2 * t * (p2[1] - p1[1])
        ln = math.hypot(tx, ty) or 1.0
        nx, ny = -ty / ln * side, tx / ln * side
        w = w0 + (w1 - w0) * t
        k = -w / 2.0 if centred else 0.0
        end = w / 2.0 if centred else w
        while k <= end + 1e-9:
            cells.add((int(math.floor(x + nx * k)), int(math.floor(y + ny * k))))
            k += 0.2
    return {c for c in cells if 0 <= c[0] < size[0] and 0 <= c[1] < size[1]}


def line(p0, p1, n=None):
    """The cells on a straight line between two points (pixel centres at .5)."""
    d = max(abs(p1[0] - p0[0]), abs(p1[1] - p0[1]))
    n = n or max(1, int(d * 4))
    out = []
    for i in range(n + 1):
        t = i / float(n)
        c = (int(math.floor(p0[0] + (p1[0] - p0[0]) * t)), int(math.floor(p0[1] + (p1[1] - p0[1]) * t)))
        if not out or out[-1] != c:
            out.append(c)
    return out


def tuv(u, v):
    """The pixel at the tool's axes u (along the handle) and v (across it), as gen_forged_sprites.uv."""
    return (u + v) // 2, (v - u) // 2


def shine_at(points):
    return F.overlay({p: F.SHINE for p in points})


# ---------------------------------------------------------------- A. forged tools: felling axe and scythe heads

# the felling axe: a broad bit flaring from the eye on the handle's top to a long curved edge on the upper left, its
# beard hooking down toward the handle; the poll just past the eye
FELLING = [
    "......####......",
    "....#######.....",
    "...#########....",
    "..###########...",
    "..######..####..",
    "..####....####..",
    "..###.......#...",
    "..##............",
    "...#............",
]

# the scythe: a collar on the handle's top, the heel, and a long blade sweeping left, its tip curling down
SCYTHE = [
    "......######....",
    "....##########..",
    "...###...######.",
    "..##.......####.",
    ".##.......###...",
    ".#........##....",
    "#...............",
]


def crack(rows, pts):
    rows = [list(r) for r in F.grid(rows)]
    for (x, y) in pts:
        if rows[y][x] != '.':
            rows[y][x] = '-'
    return ["".join(r) for r in rows]


def forged_tool_heads():
    felling_broken = crack(F.broken(FELLING), [(8, 3), (8, 4)])
    scythe_broken = F.broken(SCYTHE)
    for k, rows, br in (('felling', FELLING, felling_broken), ('scythe', SCYTHE, scythe_broken)):
        OUT[FORGED + f'tool_{k}_head'] = F.bevel(rows)
        OUT[FORGED + f'tool_{k}_head_broken'] = F.bevel(br)
        OUT[FORGED + f'overlay_shine_{k}'] = F.shine(rows)
        OUT[FORGED + f'overlay_shine_{k}_broken'] = F.shine(br)
        OUT[FORGED + f'overlay_starlit_{k}'] = F.starlit(rows)


# ---------------------------------------------------------------- A. loose part icons (grey, tinted)

PART_FELLING = [
    "................",
    "................",
    "..###...........",
    "..#+######......",
    "..#++#########..",
    "..#+#######-###.",
    "..#+#######-###-",
    "..#+#######-###.",
    "..#+######......",
    "..#+####........",
    "..#+###.........",
    "..#+##..........",
    "..###...........",
    "..##............",
]

_PS_BLADE = swept((13.2, 3.2), (5.0, -1.4), (0.6, 11.4), 3.4, 0.6, side=-1)
_PS_TANG = {(13, 5), (14, 5), (14, 6), (13, 6), (14, 7), (15, 7), (15, 8)}
PART_SCYTHE = ["".join("#" if (x, y) in (_PS_BLADE | _PS_TANG) else "." for x in range(16)) for y in range(16)]


def riveted(rows):
    """A plate mask with rivets: 'o' is a rivet (a bright dome with its shadow below right), '+' a lit ridge."""
    rows = F.grid(rows)
    body = cells_of(rows, '#+-o')
    plus = cells_of(rows, '+o')
    minus = cells_of(rows, '-') | {(x + 1, y + 1) for (x, y) in cells_of(rows, 'o') if (x + 1, y + 1) in body}
    return grey(body, plus, minus)


PART_PLATING = {
    'helmet': mirror([
        "........",
        "........",
        ".....###",
        "...##+##",
        "..#+####",
        "..#o####",
        ".#######",
        ".#o##o##",
        ".###....",
        ".###....",
        ".#o#....",
        ".###....",
        "..##....",
    ], keep='+'),
    'chestplate': mirror([
        "........",
        ".###....",
        "#o##....",
        "#####...",
        "######..",
        "..#o####",
        "..######",
        "..####+#",
        "..######",
        "..#o####",
        "..######",
        "...#####",
    ], keep='+'),
    'leggings': mirror([
        "........",
        "........",
        ".#######",
        ".#o##o##",
        ".#######",
        ".#####..",
        ".#o###..",
        ".#####..",
        ".#####..",
        ".#####..",
        ".#o###..",
        ".#####..",
        ".#####..",
    ]),
    'boots': mirror([
        "........",
        "........",
        "........",
        "........",
        "........",
        "..###...",
        "..#o#...",
        "..###...",
        "..###...",
        ".####...",
        "#####...",
        "#o###...",
        "#####...",
    ]),
}


def shield_shape(top=1, bottom=15, half=6.5, cx=8.0, shoulder=7.0):
    """A heater shield: straight sides down to `shoulder`, then curving in to a point at `bottom`."""
    cells = set()
    for y in range(top, bottom + 1):
        if y <= shoulder:
            h = half - (0.5 if y == top else 0.0)
        else:
            t = (y + 0.5 - shoulder) / (bottom + 1.0 - shoulder)
            h = half * math.sqrt(max(0.0, 1.0 - t ** 1.6))
        for x in range(16):
            if abs(x + 0.5 - cx) <= h:
                cells.add((x, y))
    return cells


def part_shield():
    body = shield_shape(top=1, bottom=14, half=6.0, shoulder=6.0)
    ridge = {(7, y) for y in range(2, 13) if (7, y) in body}
    rivets = {(3, 3), (12, 3), (7, 2)}
    plus = ridge | rivets
    minus = {(8, y) for y in range(2, 13) if (8, y) in body} | {(4, 4), (13, 4)}
    return grey(body, plus, minus)


def limb_pair(top=1, bottom=14, cx=(4.5, 10.5), bow=2.2, w0=2.2, w1=1.0):
    """Two bow limbs side by side, each a gentle curve thick at the base (bottom) and thin at the nock (top)."""
    cells = set()
    for c in cx:
        cells |= swept((c - 1.5, bottom + 0.5), (c + bow, (top + bottom) / 2.0), (c - 1.5, top + 0.5), w0, w1,
                       centred=True)
    return cells


def part_limbs():
    body = limb_pair()
    nocks = {(2, 1), (8, 1)}
    return grey(body, plus=nocks)


PART_FITTINGS = [
    "................",
    "................",
    "..##.##.........",
    ".#+####.........",
    "...##.....##.##.",
    "...-#....#+####.",
    "...#-......##...",
    "...-#......-#...",
    "...#-......#-...",
    "...-#......-#...",
    "....#.......#...",
    "......###.......",
    ".....#+###......",
    ".....#####......",
    "......-#-.......",
]


def part_spring():
    """A coiled spring lying corner to corner: the front of each turn lit, the back of it darker."""
    cells, back = set(), set()
    turns, r, lean = 4.5, 3.1, 1.1
    ax0, ax1 = (3.0, 13.0), (13.0, 3.0)
    ux, uy = (ax1[0] - ax0[0]), (ax1[1] - ax0[1])
    ln = math.hypot(ux, uy)
    ux, uy = ux / ln, uy / ln
    nx, ny = -uy, ux  # across the axis
    n = 1200
    for i in range(n + 1):
        t = i / float(n)
        th = t * turns * 2 * math.pi
        along = t * ln + lean * math.sin(th)  # the near side of each turn leans one way, the far side the other
        x = ax0[0] + ux * along + nx * r * math.cos(th)
        y = ax0[1] + uy * along + ny * r * math.cos(th)
        c = (int(math.floor(x)), int(math.floor(y)))
        if 0 <= c[0] < 16 and 0 <= c[1] < 16:
            (cells if math.sin(th) >= 0 else back).add(c)
    back -= cells
    body = cells | back
    im = grey(body, minus=back)
    return im


def part_icons():
    OUT[FORGED + 'part_head_felling'] = F.bevel(PART_FELLING)
    OUT[FORGED + 'part_head_scythe'] = F.bevel(PART_SCYTHE)
    for k, rows in PART_PLATING.items():
        OUT[FORGED + f'part_plating_{k}'] = riveted(rows)
    OUT[FORGED + 'part_shield_plate'] = part_shield()
    OUT[FORGED + 'part_limbs'] = part_limbs()
    OUT[FORGED + 'part_fittings'] = F.bevel(PART_FITTINGS)
    OUT[FORGED + 'part_spring'] = part_spring()


# ---------------------------------------------------------------- A. part stamps (a caminite mould, fired or raw)

STAMP_FIRED = {'A': (80, 64, 52), 'B': (182, 152, 122), 'C': (150, 122, 98), 'D': (67, 54, 44), 'E': (105, 85, 68),
               'F': (112, 90, 72)}
STAMP_RAW = {'A': (120, 114, 104), 'B': (222, 214, 200), 'C': (196, 188, 172), 'D': (88, 84, 77), 'E': (137, 131, 120),
             'F': (160, 152, 138)}

# the hollow pressed into the block: ten columns (x 3 to 12), from row 4 down
STAMP_HOLLOWS = {
    'head_felling': [
        "##........",
        "###.......",
        "####...###",
        "##########",
        "####...###",
        "###.......",
        "###.......",
        "##........",
        "#.........",
    ],
    'head_scythe': [
        "...#######",
        ".######..#",
        "###......#",
        "##.......#",
        "#.........",
        "#.........",
    ],
    'plating_helmet': [
        "...####...",
        ".########.",
        "##########",
        "##########",
        "###....###",
        "##......##",
        "##......##",
        ".#......#.",
    ],
    'plating_chestplate': [
        "###....###",
        "####..####",
        "##########",
        "..######..",
        "..######..",
        "..######..",
        "..######..",
        "...####...",
    ],
    'plating_leggings': [
        ".########.",
        ".########.",
        ".###..###.",
        ".###..###.",
        ".###..###.",
        ".###..###.",
        ".###..###.",
        ".###..###.",
    ],
    'plating_boots': [
        "..........",
        "..........",
        ".###..###.",
        ".###..###.",
        ".###..###.",
        "####..####",
        "####..####",
    ],
    'shield_plate': [
        ".########.",
        ".########.",
        ".########.",
        ".########.",
        "..######..",
        "..######..",
        "...####...",
        "....##....",
    ],
    'limbs': [
        "##....##..",
        ".##....##.",
        "..#.....#.",
        "..#.....#.",
        "..#.....#.",
        ".##....##.",
        "##....##..",
    ],
}


def stamp(hollow, pal):
    """The Stamper stamp as the mod's stamps are laid out: a rounded caminite block lit from the top left, the part's
    hollow pressed into it (dark, its far walls catching the light)."""
    im = new()
    P = {k: rgba(v) for k, v in pal.items()}
    for x in range(2, 14):
        im.putpixel((x, 1), P['A'])
        im.putpixel((x, 14), P['A'])
        im.putpixel((x, 2), P['B'])
        im.putpixel((x, 13), P['F'])
    for y in range(3, 13):
        im.putpixel((0, y), P['A'])
        im.putpixel((15, y), P['A'])
        im.putpixel((1, y), P['B'])
        im.putpixel((14, y), P['F'])
        for x in range(2, 14):
            im.putpixel((x, y), P['C'])
    for (x, y) in ((1, 2), (14, 2), (1, 13), (14, 13)):
        im.putpixel((x, y), P['A'])
    im.putpixel((2, 3), P['B'])
    im.putpixel((14, 3), P['B'])
    im.putpixel((13, 12), P['F'])
    hole = {(x + 3, y + 4) for y, r in enumerate(hollow) for x, c in enumerate(r) if c == '#'}
    for (x, y) in hole:
        lit = (x + 1, y) not in hole or (x, y + 1) not in hole
        im.putpixel((x, y), P['E'] if lit else P['D'])
    return im


def stamps():
    for k, hollow in STAMP_HOLLOWS.items():
        OUT[FORGED + f'stamp_{k}'] = stamp(hollow, STAMP_FIRED)
        OUT[FORGED + f'stamp_{k}_raw'] = stamp(hollow, STAMP_RAW)


# ---------------------------------------------------------------- B. armour icons, in four layers

# p plate (P lit, q dark, * lit with a shine on top), f fittings (F lit, g dark), l lining
ARMOUR_ICONS = {
    'helmet': mirror([
        "........",
        "........",
        "......pp",
        "....p*pf",
        "...p*ppf",
        "..pPpppf",
        "..fFffff",
        "..ppllll",
        "..ppl...",
        "..ppl...",
        "..ppl...",
        "..gp....",
    ], keep='*PF'),
    'chestplate': mirror([
        "........",
        ".p*pflll",
        "p*pppfll",
        "pPppppfl",
        "ppppppqf",
        "...ppppp",
        "...p*ppp",
        "...ppppp",
        "...ppppp",
        "...fffFF",
        "...ppppp",
        "....pppp",
        "....qqqq",
    ], keep='*PF'),
    'leggings': mirror([
        "........",
        "..fFffff",
        "..p*pppp",
        "..pPpppp",
        "..ppppq.",
        "..ppppp.",
        "..pfFpp.",
        "..ppppp.",
        "..p*ppp.",
        "..ppppp.",
        "..ppppp.",
        "..lllll.",
    ], keep='*PF'),
    'boots': mirror([
        "........",
        "........",
        "........",
        "........",
        "........",
        "..llll..",
        "..p*pp..",
        "..pppp..",
        "..fFff..",
        "..pppp..",
        ".p*ppp..",
        ".ppppp..",
        ".qqqqq..",
    ], keep='*PF'),
}


def quilt(im, cells, every=2):
    """Darkens every other cell of a lining a little: the stitches of a padded edge."""
    for (x, y) in cells:
        if (x + y) % every == 0:
            r, g, b, a = im.getpixel((x, y))
            im.putpixel((x, y), (int(r * 0.86), int(g * 0.86), int(b * 0.86), a))


def layered(rows):
    """Four sprites from one grid: plate, fittings and lining (grey, each tinted by its own material) and the shine
    (white). The plate layer carries the outline round the whole piece."""
    rows = F.grid(rows)
    plate = cells_of(rows, 'pPq*')
    fit = cells_of(rows, 'fFg')
    lin = cells_of(rows, 'l')
    every = plate | fit | lin
    singles = {c for c in fit if not ({(c[0] + dx, c[1] + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))} & fit)}
    pm = grey(plate, cells_of(rows, 'P*'), cells_of(rows, 'q') | {(x + 1, y + 1) for (x, y) in singles}, within=every,
              around=every)
    for (x, y) in every:  # the plate layer outlines the whole piece, nothing inside it
        if (x, y) not in plate:
            pm.putpixel((x, y), (0, 0, 0, 0))
    fm = grey(fit, cells_of(rows, 'F'), cells_of(rows, 'g'), outline=False)
    lm = grey(lin, outline=False)
    quilt(lm, lin)
    sm = shine_at(cells_of(rows, '*'))
    return pm, fm, lm, sm


def armour_icons():
    for piece, rows in ARMOUR_ICONS.items():
        pm, fm, lm, sm = layered(rows)
        OUT[ITEMS + f'armour_{piece}_plate'] = pm
        OUT[ITEMS + f'armour_{piece}_fittings'] = fm
        OUT[ITEMS + f'armour_{piece}_lining'] = lm
        OUT[ITEMS + f'armour_{piece}_shine'] = sm


# ---------------------------------------------------------------- B. the shield

def shield_layers():
    body = shield_shape(top=1, bottom=15, half=7.0, shoulder=6.0)
    rim = {c for c in body if any((c[0] + dx, c[1] + dy) not in body for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))}
    face = body - rim
    boss = {(x, y) for x in range(5, 11) for y in range(5, 11) if (x + 0.5 - 8) ** 2 + (y + 0.5 - 8) ** 2 <= 4.5}
    strap = {(x, y) for (x, y) in face if y in (7, 8)} - boss
    grip = boss | strap
    face_only = face - grip
    plate = grey(face_only, minus={(8, y) for y in range(2, 15)} & face_only, plus={(7, y) for y in range(2, 6)} &
                 face_only, outline=False, within=face)
    rim_im = grey(rim, outline=False, within=body)
    for (x, y) in ring(body):
        put(rim_im, x, y, (OUTLINE, OUTLINE, OUTLINE))
    grip_im = grey(boss, plus={(6, 6)}, outline=False)
    grey(strap, plus={(x, 7) for x in range(16)}, minus={(x, 8) for x in range(16)}, outline=False, im=grip_im)
    for (x, y) in ring(boss):  # the boss stands proud: a dark rim round it on the strap and face
        if (x, y) in face:
            put(grip_im, x, y, (OUTLINE + 40, OUTLINE + 40, OUTLINE + 40))
    OUT[ITEMS + 'shield_plate'] = plate
    OUT[ITEMS + 'shield_rim'] = rim_im
    OUT[ITEMS + 'shield_grip'] = grip_im
    OUT[ITEMS + 'shield_shine'] = shine_at([(3, 3), (4, 3), (3, 4), (6, 6)])


# ---------------------------------------------------------------- B. the bow

ES = (math.sqrt(0.5), math.sqrt(0.5))    # along the bow, top left to bottom right
EN = (math.sqrt(0.5), -math.sqrt(0.5))   # toward the top right, where the arrow flies
BOW_G = (10.3, 5.7)                      # the grip's middle
# per stage: the bend's radius, each limb's length (along the bow), how far the string is drawn back past its rest
BOW_STAGES = {'': (10.0, 8.4, 0.0), '_pulling_0': (8.6, 8.3, 1.4), '_pulling_1': (7.4, 8.2, 2.6),
              '_pulling_2': (6.4, 8.1, 3.6)}
GRIP_S = 1.3


def bow_point(R, s, n_extra=0.0):
    """The point s along the bow (0 at the grip) on an arc of radius R bulging toward the top right."""
    phi = s / R
    along, off = R * math.sin(phi), -R * (1 - math.cos(phi)) + n_extra
    return BOW_G[0] + along * ES[0] + off * EN[0], BOW_G[1] + along * ES[1] + off * EN[1]


def bow_cells(R, L):
    """The limbs (thicker by the grip, thin at the nocks) and the grip, as cell sets."""
    limbs, grip = set(), set()
    n = 600
    for i in range(n + 1):
        s = -L + 2 * L * i / float(n)
        x, y = bow_point(R, s)
        a = abs(s)
        w = 1.7 if a <= GRIP_S else 1.0 - 0.45 * (a - GRIP_S) / (L - GRIP_S)
        phi = s / R
        dx = math.cos(phi) * ES[0] - math.sin(phi) * EN[0]
        dy = math.cos(phi) * ES[1] - math.sin(phi) * EN[1]
        nx, ny = -dy, dx
        kk = -w / 2.0
        while kk <= w / 2.0 + 1e-9:
            c = (int(math.floor(x + nx * kk)), int(math.floor(y + ny * kk)))
            (grip if a <= GRIP_S else limbs).add(c)
            kk += 0.2
    limbs -= grip
    return limbs, grip


STRING = (236, 230, 212)
STRING_D = (190, 182, 160)
FEATHER, FEATHER_D, VANE_RED, VANE_RED_D = (238, 234, 228), (196, 190, 182), (204, 62, 40), (150, 40, 26)
SHAFT_OUTLINE = (40, 28, 20)


def string_cells(R, L, pull):
    top = bow_point(R, -L)
    bot = bow_point(R, L)
    if pull <= 0:
        return line(top, bot), None
    nock = bow_point(R, 0.0, -R * (1 - math.cos(L / R)) - pull)
    return line(top, nock) + line(nock, bot), nock


ARROW_LEN = 11.4


def nocked_arrow(nock):
    """An arrow from the nock forward along the draw: fletching at the back, wood, a steel head."""
    im = new()
    px = {}
    for i in range(0, int(ARROW_LEN * 4) + 1):
        t = i / 4.0
        x, y = nock[0] + EN[0] * t, nock[1] + EN[1] * t
        c = (int(math.floor(x)), int(math.floor(y)))
        if t < 2.6:
            col = (236, 232, 226) if t < 1.3 else (200, 60, 40)
        elif t < ARROW_LEN - 2.2:
            col = WOOD[4] if (c[0] + c[1]) % 2 == 0 else WOOD[3]
        else:
            col = (220, 226, 236) if t > ARROW_LEN - 1.2 else (150, 156, 168)
        px[c] = col
    # the fletching's vanes either side of the shaft, at the back
    for t in (0.6, 1.6):
        x, y = nock[0] + EN[0] * t, nock[1] + EN[1] * t
        for side in (-1, 1):
            c = (int(math.floor(x + ES[0] * side * 0.9)), int(math.floor(y + ES[1] * side * 0.9)))
            px.setdefault(c, (236, 232, 226) if t < 1 else (200, 60, 40))
    for c, col in px.items():
        put(im, c[0], c[1], col)
    return im


def bow_layers():
    grip_done = False
    for suffix, (R, L, pull) in BOW_STAGES.items():
        limbs, grip = bow_cells(R, L)
        union = limbs | grip
        nocks = {min(limbs, key=lambda c: c[0] + c[1]), max(limbs, key=lambda c: c[0] + c[1])}
        OUT[ITEMS + 'bow_limbs' + suffix] = grey(limbs, plus=nocks, within=union, around=union)
        if not grip_done:
            wrap = {c for c in grip if (c[0] - c[1]) % 2 == 0}
            OUT[ITEMS + 'bow_grip'] = grey(grip, minus=wrap, outline=False, within=union)
            grip_done = True
        sc, nock = string_cells(R, L, pull)
        im = new()
        for i, c in enumerate(sc):
            if c not in union:
                put(im, c[0], c[1], STRING if i % 3 else STRING_D)
        OUT[ITEMS + 'bow_string' + suffix] = im
        if nock is not None:
            OUT[ITEMS + 'bow_arrow' + suffix] = nocked_arrow(nock)


# ---------------------------------------------------------------- B. the crossbow (built on the tool's axes)

def _stock(x, y, u, v):
    # the tiller from the butt (bottom left) to past the prod, a deeper butt, the trigger under the latch
    if v in (15, 16) and -13 <= u <= 9:
        return True
    if -13 <= u <= -9 and v in (17, 18):
        return True
    if u in (-4, -5) and v == 17:
        return True
    return False


def _stirrup(x, y, u, v):
    # the foot loop at the front, to hold the bow down while spanning it
    return 9 <= u <= 12 and 13 <= v <= 18 and (u in (11, 12) or v in (13, 18))


def _prod(x, y, u, v):
    # the prod across the front: its middle on the tiller, its arms swept back toward the shooter
    d = v - 15.5
    if abs(d) > 7.6:
        return False
    return abs(u - (6.0 - 0.055 * d * d)) <= 1.0


XB_LATCH = (-3, 15)


def crossbow_layers():
    stock = cells_of(F.mask(_stock), '#') | cells_of(F.mask(_stirrup), '#')
    prod = cells_of(F.mask(_prod), '#') - stock
    union = stock | prod
    OUT[ITEMS + 'crossbow_stock'] = grey(stock, plus={tuv(-3, 15), tuv(-2, 16)} & stock, within=union, around=union)
    t0 = min(prod, key=lambda c: c[0] + c[1])
    t1 = max(prod, key=lambda c: c[0] + c[1])
    OUT[ITEMS + 'crossbow_limbs'] = grey(prod, plus={t0, t1}, outline=False, within=union)
    # the string: slack straight across between the tips; drawn back to the latch
    a = (t0[0] + 0.5, t0[1] + 0.5)
    b = (t1[0] + 0.5, t1[1] + 0.5)
    lx, ly = tuv(*XB_LATCH)
    latch = (lx + 0.5, ly + 0.5)
    for name, pts in (('crossbow_string', line(a, b)), ('crossbow_string_drawn', line(a, latch) + line(latch, b))):
        im = new()
        for i, c in enumerate(pts):
            if c not in prod:
                put(im, c[0], c[1], STRING if i % 3 else STRING_D)
        OUT[ITEMS + name] = im
    # the bolt on the tiller, from the latch to past the prod: stiff vanes at the back, a steel head at the front
    im = new()
    for u in range(XB_LATCH[0] + 1, 12):
        if (u + 15) % 2:
            continue
        x, y = tuv(u, 15)
        if u <= XB_LATCH[0] + 3:
            col = FEATHER
        elif u >= 10:
            col = (222, 228, 238)
        elif u >= 8:
            col = (150, 156, 168)
        else:
            col = WOOD[4]
        put(im, x, y, col)
    for (u, v) in ((XB_LATCH[0] + 1, 13), (XB_LATCH[0] + 3, 13)):
        x, y = tuv(u, v)
        put(im, x, y, FEATHER_D)
    for (u, v) in ((9, 13), (10, 14)):
        x, y = tuv(u, v)
        put(im, x, y, (176, 182, 194))
    OUT[ITEMS + 'crossbow_bolt'] = im


# ---------------------------------------------------------------- B. arrows and bolts (shaft and tinted head)

def triangle(a, b, c):
    """The cells whose centres lie in a triangle."""
    def side(p, q, r):
        return (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0])
    out = set()
    for y in range(16):
        for x in range(16):
            pt = (x + 0.5, y + 0.5)
            s1, s2, s3 = side(a, b, pt), side(b, c, pt), side(c, a, pt)
            if (s1 >= -1e-9 and s2 >= -1e-9 and s3 >= -1e-9) or (s1 <= 1e-9 and s2 <= 1e-9 and s3 <= 1e-9):
                out.add((x, y))
    return out


def arrow_and_bolt():
    # arrow: a thin shaft corner to corner, feather fletching at the back, a barbed head (tinted) at the front
    shaft = {}
    for u in range(-12, 7):
        c = ((u + 15) // 2, (15 - u) // 2)
        shaft[c] = WOOD[3] if u % 2 else WOOD[2]
    feather = {}
    for i, x in enumerate(range(1, 5)):
        feather[(x, 13 - x)] = FEATHER if i < 3 else FEATHER_D       # the near vane, above the shaft
        feather[(x + 1, 15 - x)] = VANE_RED if i < 3 else VANE_RED_D  # the far vane, below it
    head = triangle((14.9, 0.1), (9.3, 2.7), (12.3, 5.7))
    union = set(shaft) | set(feather) | head
    im = new()
    for c, col in shaft.items():
        if c not in head:
            put(im, c[0], c[1], col)
    for c, col in feather.items():
        put(im, c[0], c[1], col)
    for c in ring(union):
        put(im, c[0], c[1], SHAFT_OUTLINE)
    OUT[ITEMS + 'arrow_shaft'] = im
    OUT[ITEMS + 'arrow_head'] = grey(head, outline=False)
    # bolt: a shorter, thicker shaft, stiff vanes, a heavy blunt head
    im = new()
    bshaft = set()
    for u in range(-8, 6):
        for v in (15, 16):
            if (u + v) % 2 == 0:
                bshaft.add(tuv(u, v))
    vanes = {}
    for i, x in enumerate(range(2, 5)):
        vanes[(x, 12 - x)] = FEATHER if i < 2 else FEATHER_D
        vanes[(x + 2, 15 - x)] = FEATHER_D
    vanes[(1, 12)] = FEATHER
    bhead = triangle((14.4, 1.6), (9.0, 4.0), (12.0, 7.0)) | {(10, 4), (11, 5)}
    bhead -= {(9, 4), (12, 7)}
    bunion = bshaft | set(vanes) | bhead
    for c in bshaft - bhead:
        put(im, c[0], c[1], WOOD[3] if (c[0] + c[1]) % 2 else WOOD[2])
    for c, col in vanes.items():
        if c not in bhead:
            put(im, c[0], c[1], col)
    for c in ring(bunion):
        put(im, c[0], c[1], SHAFT_OUTLINE)
    OUT[ITEMS + 'bolt_shaft'] = im
    OUT[ITEMS + 'bolt_head'] = grey(bhead, outline=False)


# ---------------------------------------------------------------- B. linings (full colour sheets)

def sheet_cells():
    """A cloth sheet with a folded corner: the face, and the turned-back fold at the bottom right."""
    face, fold = set(), set()
    for y in range(2, 15):
        for x in range(1, 15):
            if (x, y) in ((1, 2), (14, 2), (1, 14)):
                continue
            s = x + y
            if s >= 25:
                continue
            if s >= 22 and x >= 10 and y >= 9:
                fold.add((x, y))
            else:
                face.add((x, y))
    return face, fold


def lining_sheet(face_col, edge_light, edge_dark, back_col, outline):
    face, fold = sheet_cells()
    allc = face | fold
    im = new()
    for (x, y) in face:
        put(im, x, y, face_col(x, y))
    for (x, y) in face:
        if (x, y - 1) not in allc or (x - 1, y) not in allc:
            put(im, x, y, mix(im.getpixel((x, y))[:3], edge_light, 0.5))
        elif (x, y + 1) not in allc or (x + 1, y) not in allc:
            put(im, x, y, mix(im.getpixel((x, y))[:3], edge_dark, 0.5))
    for (x, y) in fold:
        t = (x + y - 22) / 2.0
        put(im, x, y, mix(back_col, mix(back_col, (255, 255, 255), 0.3), 1 - t))
    for (x, y) in ring(allc):
        put(im, x, y, outline)
    # the fold's crease
    for (x, y) in fold:
        if (x - 1, y) in face or (x, y - 1) in face:
            put(im, x, y, mix(back_col, outline, 0.35))
    return im


def quilted(base, stitch, puff):
    def f(x, y):
        if (x + y) % 4 == 0 or (x - y) % 4 == 0:
            return stitch
        if (x + y) % 4 == 2 and (x - y) % 4 == 2:
            return puff
        return base
    return f


def linings():
    OUT[ITEMS + 'lining_wool'] = lining_sheet(quilted((234, 232, 226), (180, 176, 168), (254, 253, 250)),
                                              (255, 255, 255), (170, 164, 156), (208, 204, 196), (112, 104, 96))

    rnd = random.Random(1701)
    flecks = {}
    for _ in range(9):
        c = (rnd.randrange(2, 13), rnd.randrange(3, 13))
        flecks[c] = rnd.choice([(255, 150, 40), (255, 200, 90), (214, 80, 20)])

    def ashen(x, y):
        if (x, y) in flecks:
            return flecks[(x, y)]
        n = ((x * 7 + y * 13) % 5)
        return mix((64, 60, 58), (84, 80, 78), n / 4.0) if (x + 2 * y) % 5 else (52, 48, 48)
    OUT[ITEMS + 'lining_ashen'] = lining_sheet(ashen, (110, 104, 100), (36, 32, 32), (48, 44, 44), (22, 18, 18))

    def bio(x, y):
        cx, cy = 7.5, 8.0
        r = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
        for ang in (-90, 30, 150):
            ca, sa = math.cos(math.radians(ang)), math.sin(math.radians(ang))
            near = math.hypot(x + 0.5 - (cx + 2.4 * ca), y + 0.5 - (cy + 2.4 * sa))
            notch = math.hypot(x + 0.5 - (cx + 3.3 * ca), y + 0.5 - (cy + 3.3 * sa))
            if near <= 2.0 and notch > 1.1 and r > 1.0:
                return (236, 232, 120) if near < 1.4 else (204, 200, 90)
        if 1.6 <= r <= 2.3:
            return (204, 200, 90)
        seal = x <= 2 or y <= 3 or x >= 13 or y >= 13
        if seal:
            return (40, 96, 40) if (x + y) % 2 else (48, 108, 46)
        return mix((64, 138, 56), (92, 168, 76), max(0.0, 1 - (x + y) / 16.0))
    OUT[ITEMS + 'lining_bio'] = lining_sheet(bio, (150, 220, 120), (24, 70, 24), (40, 90, 36), (14, 36, 14))

    frost_mark = set()
    for i in range(-3, 4):
        frost_mark |= {(7 + i, 8), (7, 8 + i)}
    for i in (-2, -1, 1, 2):
        frost_mark |= {(7 + i, 8 + i), (7 + i, 8 - i)}

    def frost(x, y):
        if (x, y) in frost_mark:
            return (255, 255, 255) if abs(x - 7) + abs(y - 8) <= 2 else (226, 244, 255)
        return quilted((186, 216, 238), (150, 188, 222), (212, 234, 250))(x, y)
    OUT[ITEMS + 'lining_frost'] = lining_sheet(frost, (236, 248, 255), (110, 150, 190), (150, 186, 214), (52, 80, 112))

    def heat(x, y):
        t = (x + y) / 26.0
        c = mix((255, 132, 52), (196, 52, 22), t)
        if (x - y) % 6 == 0 or (x - y) % 6 == 1 and (x + y) % 3 == 0:
            c = mix(c, (255, 226, 170), 0.6)
        if (x * 3 + y * 5) % 7 == 0:
            c = mix(c, (150, 34, 14), 0.35)
        return c
    OUT[ITEMS + 'lining_heat'] = lining_sheet(heat, (255, 220, 160), (120, 30, 10), (170, 60, 30), (70, 18, 8))

    def radio(x, y):
        if y <= 4 or y >= 12:
            return (240, 200, 40) if ((x + y) // 2) % 2 == 0 else (30, 28, 24)
        n = (x * 5 + y * 3) % 7
        c = mix((88, 90, 100), (104, 106, 116), n / 6.0)
        if (x, y) in ((4, 7), (10, 9), (7, 6)):
            c = (70, 72, 80)
        return c
    OUT[ITEMS + 'lining_radio'] = lining_sheet(radio, (180, 182, 190), (40, 40, 46), (66, 68, 76), (20, 20, 22))

    bolt = {(8, 3), (7, 4), (8, 4), (6, 5), (7, 5), (5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (7, 7), (8, 7), (6, 8),
            (7, 8), (5, 9), (6, 9), (5, 10), (4, 11)}
    core = {(7, 5), (6, 6), (7, 6), (8, 6), (7, 7), (6, 8), (5, 9)}

    def electric(x, y):
        if (x, y) in core:
            return (255, 250, 200)
        if (x, y) in bolt:
            return (255, 212, 40)
        c = (34, 34, 40) if (x + y) % 2 else (40, 40, 46)
        if x - y == 3 or x - y == 4:
            c = (58, 58, 66)
        return c
    OUT[ITEMS + 'lining_electric'] = lining_sheet(electric, (86, 86, 96), (14, 14, 16), (24, 24, 28), (8, 8, 10))


# ---------------------------------------------------------------- B. armour braces (full colour, one per tier)

def brace(tier):
    """A reinforcing frame: a spine with a shoulder yoke and a waist bar; IV closes it with side struts, ZPM adds a
    rib and shoulder guards, UHV an iridescent edge and a starlight heart. Joints in brass (lit pins from IV)."""
    im = new()
    rank = ['hv', 'iv', 'zpm', 'uhv'].index(tier)
    pal = [STEEL_BLUE, TUNGSTEN, VIOLET_WHITE, STEEL][rank]
    struts = set()
    for y in range(1, 15):
        struts |= {(7, y), (8, y)}
    for x in range(2, 14):
        struts |= {(x, 3), (x, 4)}
    for x in range(3, 13):
        struts |= {(x, 11), (x, 12)}
    joints = {(7, 3), (8, 3), (7, 4), (8, 4), (7, 11), (8, 11), (7, 12), (8, 12), (2, 3), (2, 4), (13, 3), (13, 4),
              (3, 11), (3, 12), (12, 11), (12, 12)}
    if rank >= 1:
        for y in range(3, 13):
            xl = 2 if y < 8 else 3
            struts |= {(xl, y), (15 - xl, y)}
    if rank >= 2:
        for x in range(3, 13):
            struts |= {(x, 7)}
        struts |= {(1, 5), (1, 6), (0, 7), (14, 5), (14, 6), (15, 7)}
        joints |= {(7, 7), (8, 7), (2, 7), (13, 7)}
    if rank >= 3:
        struts |= {(7, 0), (8, 0)}
    allc = struts | joints
    paint(im, struts - joints, pal, within=allc, around=allc)
    paint(im, joints, BRASS if rank != 2 else VIOLET_WHITE, outline=False, within=allc)
    pin = [None, (90, 170, 255), (236, 210, 255), (250, 252, 255)][rank]
    if pin:
        for (x, y) in ((8, 4), (8, 12), (2, 4), (13, 4), (3, 12), (12, 12)):
            put(im, x, y, pin)
    if rank == 2:
        put(im, 7, 7, (255, 255, 255))
        put(im, 8, 7, (190, 130, 255))
    if rank == 3:
        # an iridescent edge along the frame's lit sides, and a starlight heart where the rib crosses the spine
        for (x, y) in sorted(allc):
            if (x, y) in joints:
                continue
            if (x, y - 1) not in allc or (x - 1, y) not in allc:
                put(im, x, y, hue(((x * 0.9 + y * 0.6) / 14.0) % 1.0, 0.5, 1.0))
        for (x, y), c in (((7, 7), STARL[4]), ((8, 7), STARL[3]), ((7, 6), STARL[2]), ((8, 8), STARL[2]),
                          ((6, 7), STARL[3]), ((9, 7), STARL[2]), ((7, 0), STARL[4]), ((8, 0), STARL[3])):
            put(im, x, y, c)
    OUT[ITEMS + f'brace_{tier}'] = im


def hue(h, s, v):
    r, g, b = colorsys.hsv_to_rgb(h, s, v)
    return int(r * 255), int(g * 255), int(b * 255)


# ---------------------------------------------------------------- B. forge patterns (full colour)

CARD = [(20, 24, 32), (36, 44, 58), (46, 56, 72), (56, 68, 86), (70, 84, 104)]
INK = (240, 218, 160)
INK_D = (196, 156, 90)
GLOW = (255, 160, 50)


def pattern_card(symbol):
    im = new()
    frame = set()
    for x in range(2, 14):
        frame |= {(x, 1), (x, 14)}
    for y in range(1, 15):
        frame |= {(2, y), (13, y)}
    face = {(x, y) for x in range(3, 13) for y in range(2, 14)}
    paint(im, frame, BRASS, within=frame | face, around=frame | face)
    for (x, y) in face:
        t = ((x - 3) + (y - 2)) / 20.0
        put(im, x, y, mix(CARD[3], CARD[1], t))
    for (x, y) in face:  # the face sits in the frame: shadowed below the top bar and right of the left bar
        if y == 2 or x == 3:
            put(im, x, y, CARD[0])
    for (x, y) in ((2, 1), (13, 1), (2, 14), (13, 14)):
        put(im, x, y, BRASS[4] if (x, y) == (2, 1) else BRASS[2])
    for (x, y), col in symbol.items():
        put(im, x, y, col)
    return im


def sym(rows, cols):
    out = {}
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            if c in cols:
                out[(x + 4, y + 3)] = cols[c]
    return out


PATTERNS = {
    'assemble': ([
        "........",
        ".######.",
        ".#bbbb#.",
        "...##...",
        "...ee...",
        "...##...",
        "...##...",
        "...##...",
        "...##...",
        "...dd...",
    ], {'#': INK, 'b': INK_D, 'e': GLOW, 'd': INK_D}),
    'swap': ([
        "........",
        "....#...",
        "######..",
        "....#...",
        "........",
        "........",
        "...e....",
        "..eeeeee",
        "...e....",
        "........",
    ], {'#': INK, 'e': GLOW}),
    'repair': ([
        "..###...",
        "..####..",
        "..###d..",
        "....d...",
        "...d..e.",
        "..d..e.e",
        ".d......",
        "........",
        "########",
        ".bbbbbb.",
    ], {'#': INK, 'b': INK_D, 'd': INK_D, 'e': GLOW}),
}


def weave():
    """Three threads each way, each crossing going over and under in turn (the under thread shaded by it)."""
    out = {}
    lines = (1, 4, 7)
    for y in lines:
        for x in range(8):
            out[(x + 4, y + 3)] = INK
    for x in lines:
        for y in range(10):
            out[(x + 4, y + 3)] = INK
    for i, y in enumerate(lines):
        for j, x in enumerate(lines):
            if (i + j) % 2 == 0:  # across over down: the down thread dips beside it
                out[(x + 4, y + 2)] = INK_D
                out[(x + 4, y + 4)] = INK_D
            else:
                out[(x + 3, y + 3)] = INK_D
                out[(x + 5, y + 3)] = INK_D
    return out


def accordion():
    """A strip folded in a zig-zag: falling faces in shade, rising faces lit, an ember line under it."""
    out = {}
    pts = [(0.5, 1.5), (2.5, 7.5), (4.5, 1.5), (6.5, 7.5), (7.9, 3.3)]
    for i in range(len(pts) - 1):
        col = INK_D if pts[i + 1][1] > pts[i][1] else INK
        for (x, y) in line(pts[i], pts[i + 1]):
            if 0 <= x < 8:
                out[(x + 4, y + 3)] = col
    for x in range(8):
        out[(x + 4, 12)] = GLOW
    return out


def patterns():
    for k, (rows, cols) in PATTERNS.items():
        OUT[ITEMS + f'forge_pattern_{k}'] = pattern_card(sym(rows, cols))
    OUT[ITEMS + 'forge_pattern_reinforce'] = pattern_card(weave())
    OUT[ITEMS + 'forge_pattern_fold'] = pattern_card(accordion())


# ---------------------------------------------------------------- C. armour layers (64 x 32, the vanilla layout)

def face_plates(img, x0, y0, w, h, bands, ridge=None, holes=()):
    """Fills a box face with horizontal plates (each band of rows shaded as its own piece)."""
    for (r0, r1) in bands:
        cells = {(x, y) for x in range(x0, x0 + w) for y in range(y0 + r0, y0 + r1 + 1)} - set(holes)
        plus, minus = set(), set()
        if ridge is not None:
            plus = {(x0 + ridge, y) for y in range(y0 + r0, y0 + r1 + 1)} & cells
            minus = {(x0 + ridge + 1, y) for y in range(y0 + r0, y0 + r1 + 1)} & cells
        for (x, y), g in greys(cells, plus, minus).items():
            put(img, x, y, (g, g, g))


def layer_overlay(grey_img, marks):
    """Brass marks drawn only where the grey layer has a pixel."""
    im = new(64, 32)
    for (x, y), col in marks.items():
        if 0 <= x < 64 and 0 <= y < 32 and grey_img.getpixel((x, y))[3]:
            put(im, x, y, col)
    return im


def brass_row(marks, x0, x1, y, lit=True):
    for x in range(x0, x1):
        marks[(x, y)] = BRASS[3] if lit else BRASS[2]
    marks[(x0, y)] = BRASS[4] if lit else BRASS[3]
    marks[(x1 - 1, y)] = BRASS[1]


def rivet(marks, x, y):
    marks[(x, y)] = BRASS[4]


def armour_layers():
    g1 = new(64, 32)
    m1 = {}
    # helmet: a skull plate over a brow band, cheek guards and a nasal at the front, a neck guard of two lames behind
    face_plates(g1, 8, 0, 8, 8, [(0, 7)], ridge=3)
    for x0, kind in ((0, 'side'), (8, 'front'), (16, 'side'), (24, 'back')):
        if kind == 'front':
            holes = {(x0 + x, 8 + y) for x in range(2, 6) for y in range(4, 8)} - {(x0 + 3, 12), (x0 + 4, 12),
                                                                                    (x0 + 3, 13), (x0 + 4, 13)}
            face_plates(g1, x0, 8, 8, 8, [(0, 3), (4, 7)], holes=holes)
            rivet(m1, x0 + 1, 13)
            rivet(m1, x0 + 6, 13)
        elif kind == 'back':
            face_plates(g1, x0, 8, 8, 8, [(0, 3), (4, 5), (6, 7)])
        else:
            face_plates(g1, x0, 8, 8, 8, [(0, 3), (4, 7)])
            rivet(m1, x0 + 2, 13)
            rivet(m1, x0 + 5, 13)
        brass_row(m1, x0, x0 + 8, 11)
    for x in range(8, 16):  # a brass comb along the crown
        m1[(x, 3)] = BRASS[3]
    for y in range(0, 8):
        m1[(11, y)] = BRASS[4] if y % 3 == 0 else BRASS[3]
    # cuirass: breastplate with a ridge, two fauld lames; collar and hem in brass, straps across the back
    for x0, w, kind in ((16, 4, 'side'), (20, 8, 'front'), (28, 4, 'side'), (32, 8, 'back')):
        face_plates(g1, x0, 20, w, 12, [(0, 6), (7, 8), (9, 11)], ridge=3 if kind == 'front' else None)
        brass_row(m1, x0, x0 + w, 20)
        brass_row(m1, x0, x0 + w, 27, lit=False)
        if kind == 'front':
            for (x, y) in ((x0, 22), (x0 + 7, 22), (x0, 29), (x0 + 7, 29)):
                rivet(m1, x, y)
        if kind == 'back':  # straps crossed over the back, buckled where they cross
            for i in range(6):
                m1[(x0 + 1 + i, 21 + i)] = BRASS[3] if i % 2 else BRASS[2]
                m1[(x0 + 6 - i, 21 + i)] = BRASS[3] if i % 2 else BRASS[2]
            m1[(x0 + 3, 23)] = BRASS[4]
            m1[(x0 + 4, 23)] = BRASS[1]
        if kind == 'side':
            rivet(m1, x0 + 1, 23)
    face_plates(g1, 20, 16, 8, 4, [(0, 3)])
    face_plates(g1, 28, 16, 8, 4, [(0, 3)])
    # arms: three pauldron lames, the arm plate below; brass on the pauldron's edge and the cuff
    for x0, kind in ((40, 'side'), (44, 'front'), (48, 'side'), (52, 'back')):
        face_plates(g1, x0, 20, 4, 12, [(0, 1), (2, 3), (4, 5), (6, 8), (9, 11)])
        brass_row(m1, x0, x0 + 4, 25)
        brass_row(m1, x0, x0 + 4, 31, lit=False)
        if kind in ('front', 'side'):
            rivet(m1, x0 + 1, 21)
            rivet(m1, x0 + 2, 23)
    face_plates(g1, 44, 16, 4, 4, [(0, 3)])
    face_plates(g1, 48, 16, 4, 4, [(0, 3)])
    # boots: a cuff and the foot plate on the lower five rows of each leg face, a dark sole
    for x0, kind in ((0, 'side'), (4, 'front'), (8, 'side'), (12, 'back')):
        face_plates(g1, x0, 20, 4, 12, [(7, 8), (9, 11)])
        brass_row(m1, x0, x0 + 4, 27)
        if kind == 'front':
            m1[(x0 + 1, 29)] = BRASS[4]
            m1[(x0 + 2, 29)] = BRASS[2]
            rivet(m1, x0 + 1, 31)
            rivet(m1, x0 + 2, 31)
    for x in range(8, 12):
        for y in range(16, 20):
            g = DARK - 30 if (x + y) % 2 else DARK - 14
            put(g1, x, y, (g, g, g))
    OUT[ARMOR + 'forged_layer_1'] = g1
    OUT[ARMOR + 'forged_layer_1_overlay'] = layer_overlay(g1, m1)

    g2 = new(64, 32)
    m2 = {}
    # the fauld: a belt with a brass buckle, two tasset lames below it
    for x0, w, kind in ((16, 4, 'side'), (20, 8, 'front'), (28, 4, 'side'), (32, 8, 'back')):
        face_plates(g2, x0, 20, w, 12, [(7, 8), (9, 11)])
        brass_row(m2, x0, x0 + w, 27)
        if kind == 'front':
            for (x, y) in ((x0 + 3, 27), (x0 + 4, 27)):
                m2[(x, y)] = BRASS[1]
            m2[(x0 + 3, 28)] = BRASS[4]
            m2[(x0 + 4, 28)] = BRASS[2]
            rivet(m2, x0 + 1, 30)
            rivet(m2, x0 + 6, 30)
    face_plates(g2, 28, 16, 8, 4, [(0, 3)])
    # the legs: cuisses, a brass-rimmed knee cop, greaves; the ankle is left to the boots
    for x0, kind in ((0, 'side'), (4, 'front'), (8, 'side'), (12, 'back')):
        face_plates(g2, x0, 20, 4, 12, [(0, 3), (4, 5), (6, 10)])
        brass_row(m2, x0, x0 + 4, 24)
        if kind == 'front':
            rivet(m2, x0 + 1, 25)
            rivet(m2, x0 + 2, 25)
            rivet(m2, x0 + 1, 21)
        if kind == 'back':
            for y in (22, 28):
                m2[(x0 + 1, y)] = BRASS[2]
                m2[(x0 + 2, y)] = BRASS[3]
    face_plates(g2, 4, 16, 4, 4, [(0, 3)])
    OUT[ARMOR + 'forged_layer_2'] = g2
    OUT[ARMOR + 'forged_layer_2_overlay'] = layer_overlay(g2, m2)


# ---------------------------------------------------------------- D. the Grand Forge's blocks

def block_frame(im, pal, trim=BRASS):
    """A heavy steel face: a dark edge, a brass trim ring, a raised steel panel inside."""
    edge = {(x, y) for x in range(16) for y in range(16) if x in (0, 15) or y in (0, 15)}
    trim_c = {(x, y) for x in range(1, 15) for y in range(1, 15) if x in (1, 14) or y in (1, 14)}
    panel = {(x, y) for x in range(2, 14) for y in range(2, 14)}
    for (x, y) in edge:
        put(im, x, y, pal[0] if (x + y) % 2 else mix(pal[0], pal[1], 0.4))
    paint(im, trim_c, trim, outline=False, within=trim_c | panel | edge)
    return panel


def casing():
    im = new()
    panel = block_frame(im, STEEL)
    top = {(x, y) for (x, y) in panel if y <= 7}
    bot = {(x, y) for (x, y) in panel if y >= 8}
    paint(im, top, STEEL, outline=False)
    paint(im, bot, STEEL, outline=False)
    for x in range(2, 14):  # the seam between the two plates
        put(im, x, 7, STEEL[1] if x % 3 else STEEL[0])
    for (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12), (3, 9), (12, 9)):
        put(im, x, y, BRASS[4])
        put(im, x + 1, y + 1, STEEL[0])
    # a brass badge with an ember mark in the upper plate
    for (x, y) in ((6, 4), (7, 4), (8, 4), (9, 4), (6, 5), (9, 5)):
        put(im, x, y, BRASS[3] if y == 4 else BRASS[2])
    put(im, 7, 5, EMBER[2])
    put(im, 8, 5, EMBER[3])
    for x in range(5, 11):  # cooling slots in the lower plate
        if x % 2:
            for y in (10, 11):
                put(im, x, y, STEEL[0])
            put(im, x, 12, STEEL[3])
    return im


def controller(lit):
    im = new()
    panel = block_frame(im, STEEL)
    paint(im, panel, STEEL, outline=False)
    # the mouth: an arch with a brass lintel and keystone, a grate of steel bars
    mouth = set()
    for y in range(6, 14):
        for x in range(4, 12):
            if y == 6 and x in (4, 11):
                continue
            mouth.add((x, y))
    for (x, y) in mouth:
        if lit:
            t = (13 - y) / 7.0
            col = mix((255, 236, 150), (255, 140, 36), min(1, t * 1.3))
            col = mix(col, (150, 36, 8), max(0.0, t - 0.55) * 1.8)
            if (x * 7 + y * 3) % 11 == 0:
                col = mix(col, (255, 250, 210), 0.5)
        else:
            t = (13 - y) / 7.0
            col = mix((44, 34, 30), (18, 14, 14), t)
            if (x * 7 + y * 3) % 11 == 0:
                col = (60, 46, 40)
        put(im, x, y, col)
    for x in (5, 7, 8, 10):
        for y in range(7, 14):
            if x in (7, 8) and y < 8:
                continue
            col = (52, 40, 34) if lit else STEEL[2]
            if not lit and x in (5, 7):
                col = STEEL[3]
            put(im, x, y, col)
    if lit:
        for y in range(7, 14):  # the bars' lit edges
            put(im, 6, y, mix((255, 200, 90), im.getpixel((6, y))[:3], 0.3))
    lintel = {(x, y) for x in range(3, 13) for y in (4, 5)} - {(3, 5), (12, 5)}
    paint(im, lintel, BRASS, outline=False)
    for (x, y) in ((7, 3), (8, 3), (7, 4), (8, 4)):
        put(im, x, y, BRASS[4] if (x, y) == (7, 3) else BRASS[2])
    put(im, 8, 4, EMBER[3] if lit else EMBER[1])
    for (x, y) in ring(mouth):  # the mouth's dark rim
        if 3 <= x <= 12 and 6 <= y <= 13 and (x, y) not in lintel:
            put(im, x, y, STEEL[0])
    for (x, y) in ((3, 12), (12, 12)):
        put(im, x, y, BRASS[4])
    if lit:  # embers spilling onto the sill and the glow on the panel by the mouth
        for (x, y) in ((4, 13), (9, 13), (11, 13)):
            put(im, x, y, (255, 250, 210))
        for y in range(7, 14):
            for x in (3, 12):
                put(im, x, y, mix(im.getpixel((x, y))[:3], (255, 120, 30), 0.45))
    return im


CORE_TIERS = {
    'hv': dict(frame=STEEL, trim=BRASS, inner=(30, 24, 22), glow=(255, 150, 40), hot=(255, 220, 140)),
    'iv': dict(frame=TUNGSTEN, trim=STEEL_BLUE, inner=(14, 18, 30), glow=(70, 150, 255), hot=(190, 225, 255)),
    'luv': dict(frame=STEEL, trim=ROSE, inner=(34, 20, 22), glow=(244, 140, 120), hot=(255, 214, 200)),
    'zpm': dict(frame=TUNGSTEN, trim=VIOLET_WHITE, inner=(22, 12, 36), glow=(176, 100, 255), hot=(240, 220, 255)),
    'uev': dict(frame=VIOLET_WHITE, trim=STARL, inner=(14, 20, 44), glow=(150, 200, 255), hot=(255, 255, 255)),
}

ANVIL = [
    "..............",
    "..............",
    "..............",
    "..############",
    "...###########",
    "......######..",
    ".......####...",
    ".......####...",
    ".....########.",
    "....##########",
    "..............",
]


def forge_core(tier):
    t = CORE_TIERS[tier]
    im = new()
    panel = block_frame(im, t['frame'], trim=t['trim'])
    rank = ['hv', 'iv', 'luv', 'zpm', 'uev'].index(tier)
    for (x, y) in panel:  # the core's hollow, glowing from below
        d = (13.5 - y) / 12.0
        put(im, x, y, mix(mix(t['glow'], t['inner'], 0.55), t['inner'], d))
    # the anvil
    cells = {(x + 1, y + 2) for y, r in enumerate(ANVIL) for x, c in enumerate(r) if c == '#'}
    paint(im, cells, STEEL if tier != 'uev' else STARMETAL, plus={(4, 5), (5, 5)} & cells)
    # its face's hot line, its waist's glow
    for x in range(5, 15):
        if (x, 5) in cells and x % 2 == 0 and rank >= 1:
            put(im, x, 5, t['hot'])
    # glow under the anvil on the floor
    for x in range(3, 13):
        put(im, x, 13, mix(t['glow'], t['hot'], 0.3 if x % 2 else 0.0))
    # corner bolts, and the grander ages' ornaments
    for (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
        put(im, x, y, t['trim'][4] if rank < 2 else t['hot'])
    if rank >= 1:  # glowing seams on the trim ring's middles
        for (x, y) in ((7, 1), (8, 1), (1, 7), (1, 8), (14, 7), (14, 8), (7, 14), (8, 14)):
            put(im, x, y, t['glow'])
    if rank >= 2:  # gems on the corners of the trim
        for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
            put(im, x, y, t['hot'])
    if rank >= 3:  # sparks rising from the face
        for (x, y) in ((6, 3), (10, 2), (12, 4), (3, 3)):
            put(im, x, y, t['hot'] if (x + y) % 2 else t['glow'])
    if rank >= 4:  # a starlight core over the anvil: a bright star and its rays
        for (x, y) in ((8, 2), (7, 3), (8, 3), (9, 3), (8, 4)):
            put(im, x, y, (255, 255, 255))
        for (x, y) in ((6, 3), (10, 3), (5, 3), (11, 3), (8, 1)):
            put(im, x, y, STARL[3])
        for (x, y) in ((6, 2), (10, 2), (6, 4), (10, 4)):
            put(im, x, y, STARL[2])
    return im


def blocks():
    OUT[BLOCKS + 'grand_forge_casing'] = casing()
    OUT[BLOCKS + 'grand_forge_controller'] = controller(False)
    OUT[BLOCKS + 'grand_forge_controller_active'] = controller(True)
    for tier in CORE_TIERS:
        OUT[BLOCKS + f'forge_core_{tier}'] = forge_core(tier)


# ---------------------------------------------------------------- build, save, preview

def build():
    forged_tool_heads()
    part_icons()
    stamps()
    armour_icons()
    shield_layers()
    bow_layers()
    crossbow_layers()
    arrow_and_bolt()
    linings()
    for tier in ('hv', 'iv', 'zpm', 'uhv'):
        brace(tier)
    patterns()
    armour_layers()
    blocks()
    return OUT


def save_all():
    for name, im in sorted(OUT.items()):
        path = os.path.join(TEX, *name.split('/')) + '.png'
        os.makedirs(os.path.dirname(path), exist_ok=True)
        im.save(path)
    print(f'wrote {len(OUT)} textures under {TEX}')


def tint(im, rgb):
    """The game's multiply by a colour (gen_forged_sprites.tint, for any size)."""
    r, g, b = rgb
    t = new(*im.size)
    for y in range(im.size[1]):
        for x in range(im.size[0]):
            p = im.getpixel((x, y))
            if p[3]:
                t.putpixel((x, y), (p[0] * r // 255, p[1] * g // 255, p[2] * b // 255, p[3]))
    return t


def tinted(name, rgb):
    return tint(OUT[name], F.tint_lift(rgb))


def stack(*layers):
    im = new(*layers[0].size)
    for layer in layers:
        im.alpha_composite(layer)
    return im


def preview(path):
    """Rows: the felling axe and scythe in sample metals (whole, broken, dressed); the loose parts tinted; the stamps
    fired and raw; the armour icons in sample plate/fittings/lining mixes; shield, bow and crossbow stages, arrow and
    bolt; linings, braces, patterns; the blocks; then the armour layers (tinted plate under the brass overlay)."""
    GT = F.GT
    handle, binding = F.bevel(F.HANDLE), F.bevel(F.BINDING)
    rows = []
    for k in ('felling', 'scythe'):
        row = []
        for m in GT:
            rgb = F.tint_lift(GT[m])
            row.append(stack(F.tint(handle, F.WOOD), F.tint(binding, rgb), F.tint(OUT[FORGED + f'tool_{k}_head'], rgb),
                             OUT[FORGED + f'overlay_shine_{k}']))
        rgb = F.tint_lift(GT['Dawnstone'])
        row.append(stack(F.tint(handle, F.WOOD), F.tint(binding, rgb),
                         F.tint(OUT[FORGED + f'tool_{k}_head_broken'], rgb), OUT[FORGED + f'overlay_shine_{k}_broken']))
        row.append(stack(F.tint(handle, F.WOOD), F.tint(binding, rgb), F.tint(OUT[FORGED + f'tool_{k}_head'], rgb),
                         OUT[FORGED + f'overlay_shine_{k}'], F.tint(OUT[FORGED + f'overlay_starlit_{k}'],
                                                                     (150, 200, 255))))
        rows.append(row)
    parts = ['part_head_felling', 'part_head_scythe', 'part_plating_helmet', 'part_plating_chestplate',
             'part_plating_leggings', 'part_plating_boots', 'part_shield_plate', 'part_limbs', 'part_fittings',
             'part_spring']
    rows.append([tinted(FORGED + p, GT['Steel' if i % 2 else 'Dawnstone']) for i, p in enumerate(parts)])
    rows.append([OUT[FORGED + f'stamp_{k}'] for k in STAMP_HOLLOWS] + [OUT[FORGED + 'stamp_head_felling_raw'],
                                                                      OUT[FORGED + 'stamp_limbs_raw']])
    mixes = [((128, 128, 128), (255, 196, 92), (150, 30, 30)), ((200, 200, 220), (166, 120, 60), (60, 60, 160)),
             ((255, 128, 0), (128, 128, 128), (230, 230, 220))]
    row = []
    for piece in ARMOUR_ICONS:
        for (pl, ft, ln) in mixes[:2]:
            pre = ITEMS + f'armour_{piece}_'
            row.append(stack(tinted(pre + 'plate', pl), tinted(pre + 'fittings', ft), F.tint(OUT[pre + 'lining'], ln),
                             OUT[pre + 'shine']))
    row.append(stack(tinted(ITEMS + 'shield_plate', (200, 200, 220)), tinted(ITEMS + 'shield_rim', (166, 120, 60)),
                     tinted(ITEMS + 'shield_grip', (128, 128, 128)), OUT[ITEMS + 'shield_shine']))
    row.append(stack(tinted(ITEMS + 'shield_plate', (100, 100, 160)), tinted(ITEMS + 'shield_rim', (255, 196, 92)),
                     F.tint(OUT[ITEMS + 'shield_grip'], (120, 80, 50)), OUT[ITEMS + 'shield_shine']))
    rows.append(row)
    row = []
    for suffix in BOW_STAGES:
        layers = [tinted(ITEMS + 'bow_limbs' + suffix, (166, 120, 60)), F.tint(OUT[ITEMS + 'bow_grip'], (120, 80, 50)),
                  OUT[ITEMS + 'bow_string' + suffix]]
        if ITEMS + 'bow_arrow' + suffix in OUT:
            layers.append(OUT[ITEMS + 'bow_arrow' + suffix])
        row.append(stack(*layers))
    for drawn in (False, True):
        layers = [F.tint(OUT[ITEMS + 'crossbow_stock'], (150, 108, 62)),
                  tinted(ITEMS + 'crossbow_limbs', (128, 128, 128)),
                  OUT[ITEMS + ('crossbow_string_drawn' if drawn else 'crossbow_string')]]
        if drawn:
            layers.append(OUT[ITEMS + 'crossbow_bolt'])
        row.append(stack(*layers))
    row.append(stack(OUT[ITEMS + 'arrow_shaft'], tinted(ITEMS + 'arrow_head', (128, 128, 128))))
    row.append(stack(OUT[ITEMS + 'bolt_shaft'], tinted(ITEMS + 'bolt_head', (166, 120, 60))))
    rows.append(row)
    rows.append([OUT[ITEMS + f'lining_{k}'] for k in ('wool', 'ashen', 'bio', 'frost', 'heat', 'radio', 'electric')] +
                [OUT[ITEMS + f'brace_{t}'] for t in ('hv', 'iv', 'zpm', 'uhv')])
    rows.append([OUT[ITEMS + f'forge_pattern_{k}'] for k in ('assemble', 'swap', 'repair', 'reinforce', 'fold')] +
                [OUT[BLOCKS + n] for n in ('grand_forge_casing', 'grand_forge_controller',
                                           'grand_forge_controller_active')])
    rows.append([OUT[BLOCKS + f'forge_core_{t}'] for t in CORE_TIERS])
    s = 4
    cell = 16 * s + 8
    width = cell * max(len(r) for r in rows)
    arm_h = 32 * s + 8
    sheet = Image.new('RGBA', (max(width, 2 * (64 * s + 8)), cell * len(rows) + arm_h + 8), (139, 139, 139, 255))
    for r, row in enumerate(rows):
        for c, im in enumerate(row):
            sheet.alpha_composite(im.resize((16 * s, 16 * s), Image.NEAREST), (c * cell + 4, r * cell + 4))
    y0 = cell * len(rows) + 4
    for i, n in enumerate(('forged_layer_1', 'forged_layer_2')):
        im = stack(tint(OUT[ARMOR + n], F.tint_lift((128, 128, 128))), OUT[ARMOR + n + "_overlay"])
        sheet.alpha_composite(im.resize((64 * s, 32 * s), Image.NEAREST), (i * (64 * s + 8) + 4, y0))
    sheet.save(path)
    print('preview', path)


def main():
    ap = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    ap.add_argument('--preview', help='also write a contact sheet here')
    ap.add_argument('--no-write', action='store_true', help='only the preview')
    args = ap.parse_args()
    build()
    if not args.no_write:
        save_all()
    if args.preview:
        preview(args.preview)
    return 0


if __name__ == '__main__':
    sys.exit(main())
