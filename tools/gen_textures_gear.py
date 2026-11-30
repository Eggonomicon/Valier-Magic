"""Draws the combined gear's textures (Valier Magic 1.3) from code. No image is used as input; nothing is copied,
traced or sampled from Tinkers' Construct, Thaumcraft, Tainted Magic or any other mod. Run from the repo root:

    python -I tools/gen_textures_gear.py [--sheet PATH]

Every piece is dark iron trimmed in Dawnstone gold, with an ember-orange core gem and a starlight-blue inlay (the core
and the attunement), in the Athanor's and the Kindled Cores' palette: the Confluence Plate (four icons and the two
64 x 32 armour layers in the vanilla biped UV layout), the Confluence Blade, Glaive and Bow (standby and three pulling
frames), the Confluence Gauntlet, the gauntlet plate, the Invocation Glyph and Stencil and the Waymark Stone.

Icons are drawn as letter grids: some letters are fixed colours, and the region letters (p o plate, g gold, e gem,
s inlay, b d obsidian) are shaded by region, each lit along its upper left and shadowed along its lower right, so
neighbouring plates read as separate pieces. The helpers and palettes come from gen_textures_confluence.py and
gen_textures_alchemy.py, loaded as modules so their own mains do not run.

--sheet PATH also writes a contact sheet (icons at 8x and 1x/2x, the armour layers at 6x with their UV boxes, and the
armour put together on a figure, front and back) to PATH.
"""
import importlib.util
import math
import os
import sys

from PIL import Image, ImageDraw

sys.dont_write_bytecode = True


def _load(name):
    spec = importlib.util.spec_from_file_location(name, os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                                                     name + '.py'))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


A = _load('gen_textures_alchemy')
C = A.C
mix, step, facing = C.mix, C.step, C.facing
DAWN, EMBER, STAR, WHITE = C.DAWN, C.EMBER, C.STAR, C.WHITE
P = A.P

WRITTEN = []


def save(img, kind, name):
    WRITTEN.append(C.save(img, kind, name))


# Palettes run dark to light. The plate is the Athanor's dark iron, a touch cooler and with brighter edges, so the
# icons read on an inventory slot.
PLATE = [(22, 20, 26), (36, 34, 40), (52, 50, 58), (72, 69, 76), (96, 92, 98), (124, 120, 124), (162, 158, 158)]
OBSIDIAN = [(10, 7, 16), (20, 14, 32), (32, 24, 50), (46, 36, 72), (64, 52, 98), (90, 78, 132), (124, 112, 168)]
LEATHER = [(34, 20, 14), (56, 34, 22), (82, 52, 32), (110, 74, 46)]
PAPER = [(150, 128, 92), (192, 174, 136), (220, 206, 170), (238, 228, 198), (250, 244, 224)]
INK = (34, 26, 36)
OUTLINE = (14, 12, 16)

FIXED = {
    'k': OUTLINE, 'q': PLATE[1], 'Q': PLATE[0], 'P': PLATE[5], 'L': PLATE[6],
    'Y': DAWN[6], 'h': DAWN[2], 'E': EMBER[5], 'R': EMBER[2], 'F': EMBER[6],
    'S': STAR[5], 'T': STAR[3], 'W': WHITE, 'n': INK,
    'w': PAPER[3], 'v': PAPER[2], 'u': PAPER[1], 'l': LEATHER[2], 'c': LEATHER[1],
}
REGION = {'p': (PLATE, 0.55), 'o': (PLATE, 0.47), 'g': (DAWN, 0.62), 'b': (OBSIDIAN, 0.45), 'd': (OBSIDIAN, 0.36)}


def components(cells, letter):
    """The connected pieces of one letter. A plate's pieces reach across the gems and inlays set into it, so a plate
    split by an inlay still shades as one piece; the returned piece holds those cells too (they are not repainted)."""
    joins = {letter} | (set('es') if letter in REGION else set())
    seen, out = set(), []
    for start in sorted(p for p, c in cells.items() if c == letter):
        if start in seen:
            continue
        comp, todo = [], [start]
        seen.add(start)
        while todo:
            x, y = todo.pop()
            comp.append((x, y))
            for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if q not in seen and cells.get(q) in joins:
                    seen.add(q)
                    todo.append(q)
        out.append(sorted(comp))
    return out


def shade_comp(px, comp, letter, cells):
    s = set(comp)
    n = len(comp)
    cx = sum(x for x, _ in comp) / n + 0.5
    cy = sum(y for _, y in comp) / n + 0.5
    first = min(comp, key=lambda p: (p[0] + p[1], p[1]))
    if letter == 'e':  # a gem: a white-hot glint on its upper left, deeper towards its lower right
        for (x, y) in comp:
            t = 0.62 + 0.3 * (facing(x + 0.5, y + 0.5, cx, cy) if n > 1 else 0)
            if (x + 1, y) not in s and (x, y + 1) not in s and n > 1:
                t = 0.3
            px[x, y] = P(step(EMBER, t))
        px[first] = P(EMBER[6])
        return
    if letter == 's':  # a starlight inlay: bright blue with a glint where it starts
        for (x, y) in comp:
            px[x, y] = P(STAR[4] if (x + 1, y) in s or (x, y + 1) in s or n == 1 else STAR[3])
        px[first] = P(STAR[6] if n >= 3 else STAR[5])
        return
    pal, base = REGION[letter]
    for (x, y) in comp:
        if cells[(x, y)] != letter:
            continue
        t = base + 0.18 * (facing(x + 0.5, y + 0.5, cx, cy) if n > 1 else 0)
        if (x - 1, y) not in s or (x, y - 1) not in s:
            t += 0.2
        elif (x + 1, y) not in s or (x, y + 1) not in s:
            t -= 0.2
        px[x, y] = P(step(pal, t))


def paint(rows, fixed=None):
    """A letter grid to an image: fixed letters as they are, region letters shaded region by region."""
    fx = dict(FIXED, **(fixed or {}))
    w, h = len(rows[0]), len(rows)
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    px = img.load()
    cells = {}
    for y, row in enumerate(rows):
        assert len(row) == w, (row, len(row))
        for x, c in enumerate(row):
            if c != '.':
                cells[(x, y)] = c
    for (x, y), c in cells.items():
        if c in fx:
            px[x, y] = P(fx[c])
    for letter in sorted(set(cells.values())):
        if letter in REGION or letter in 'es':
            for comp in components(cells, letter):
                shade_comp(px, comp, letter, cells)
    return img


def mirror(left):
    """Full rows from left halves (8 letters each), mirrored about the middle."""
    return [row + row[::-1] for row in left]


def outline(img, col=OUTLINE):
    px = img.load()
    w, h = img.size
    edge = [(x, y) for y in range(h) for x in range(w) if px[x, y][3] == 0 and any(
        0 <= x + dx < w and 0 <= y + dy < h and px[x + dx, y + dy][3] > 0
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    for (x, y) in edge:
        px[x, y] = P(col)
    return img


def put(px, x, y, c, a=255):
    if 0 <= x < 16 and 0 <= y < 16:
        px[x, y] = P(c, a)


# ---------------------------------------------------------------- Confluence Plate: icons

def plate_icons():
    """Helmet, chestplate, leggings and boots, front on: a gold band and an ember gem on each, starlight inlay."""
    helmet = mirror([
        "........",
        "........",
        "....ppps",
        "...pppps",
        "..ppppps",
        "..ppppps",
        "..gggggE",
        "..ggggge",
        "..ppp...",
        "..ppp...",
        "..ppp...",
        "..ggg...",
        "........",
        "........",
        "........",
        "........",
    ])
    chest = mirror([
        "........",
        "..ppp...",
        ".pppppg.",
        ".pppppgg",
        ".ggggppp",
        "...ppspp",
        "...pppse",
        "...ppppe",
        "...ppppp",
        "...ppppp",
        "...oooop",
        "....oooo",
        "....gggg",
        "........",
        "........",
        "........",
    ])
    legs = mirror([
        "........",
        "........",
        "..gggggg",
        "..ppppee",
        "..pppppp",
        "..ppppp.",
        "..ppppp.",
        "..gsssg.",
        "..ooooo.",
        "..ppppp.",
        "..ppppp.",
        "..ppppp.",
        "..ggggg.",
        "........",
        "........",
        "........",
    ])
    boots = mirror([
        "........",
        "........",
        "........",
        "........",
        "...gggg.",
        "...ppep.",
        "...pspp.",
        "...pppp.",
        "..ppppp.",
        ".pppppp.",
        ".pppppp.",
        ".QQQQQQ.",
        "........",
        "........",
        "........",
        "........",
    ])
    for name, rows in (('helmet', helmet), ('chestplate', chest), ('leggings', legs), ('boots', boots)):
        img = outline(paint(rows))
        save(img, 'items', 'confluence_plate_' + name)


# ---------------------------------------------------------------- Confluence Plate: armour layers

def face(w, h, fill='p'):
    return [[fill] * w for _ in range(h)]


def rows_of(f):
    return [''.join(r) for r in f]


def hline(f, y, ch, x0=0, x1=None):
    for x in range(x0, len(f[0]) if x1 is None else x1 + 1):
        f[y][x] = ch


def blank_rows(f, y0, y1):
    for y in range(y0, y1 + 1):
        hline(f, y, '.')


def layer_put(img, x0, y0, f):
    img.alpha_composite(paint(rows_of(f)), (x0, y0))


def plate_layers():
    """The vanilla 64 x 32 biped layout. Layer 1: the helmet (head and its crest on the hat box), the cuirass (body)
    with pauldrons (arms) and the boots (lower legs). Layer 2: the fauld and belt (body) and the leg plates."""
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    # helmet: a gold brow band all round, a ring inlay on the crown, a visor with an eye slit and a nasal
    top = face(8, 8)
    for i in range(1, 7):
        top[1][i] = top[6][i] = top[i][1] = top[i][6] = 's'
    layer_put(img, 8, 0, top)
    for x0, kind in ((0, 'side'), (8, 'front'), (16, 'side'), (24, 'back')):
        f = face(8, 8)
        hline(f, 3, 'g')
        hline(f, 7, 'g')
        if kind == 'front':
            for y in range(3):
                f[y][3] = f[y][4] = 's'
            f[3][3] = f[3][4] = 'e'
            for x in (1, 2, 5, 6):
                f[4][x] = 'k'
            for y in (5, 6, 7):
                for x in (2, 3, 4, 5):
                    f[y][x] = '.'
            f[5][3] = f[5][4] = 'o'
        elif kind == 'back':
            for y in range(3):
                f[y][3] = f[y][4] = 's'
            hline(f, 6, 'o')
        else:
            f[3][1] = 'Y'
        layer_put(img, x0, 8, f)
    # the crest, on the hat box (drawn a little proud of the helmet)
    crest = face(8, 8, '.')
    for y in range(8):
        crest[y][3] = crest[y][4] = 'g'
    layer_put(img, 40, 0, crest)
    for x0, n in ((40, 2), (56, 3)):
        f = face(8, 8, '.')
        for y in range(n):
            f[y][3] = f[y][4] = 'g'
        layer_put(img, x0, 8, f)
    # cuirass: a gold collar and hem, a starlight V down to the ember gem, fauld plates, a back with a spine inlay
    for x0, w, kind in ((16, 4, 'side'), (20, 8, 'front'), (28, 4, 'side'), (32, 8, 'back')):
        f = face(w, 12)
        hline(f, 0, 'g')
        for y in (7, 8):
            hline(f, y, 'o')
        hline(f, 11, 'g')
        if kind == 'front':
            for (x, y) in ((1, 1), (2, 2), (6, 1), (5, 2)):
                f[y][x] = 's'
            for (x, y) in ((3, 3), (4, 3), (3, 4), (4, 4)):
                f[y][x] = 'e'
        elif kind == 'back':
            for y in range(1, 7):
                f[y][3] = f[y][4] = 's'
        layer_put(img, x0, 20, f)
    layer_put(img, 20, 16, face(8, 4))
    layer_put(img, 28, 16, face(8, 4, 'o'))
    # arms: a pauldron with a gold rim, a starlight ring round the upper arm, a gold cuff
    for x0, kind in ((40, 'side'), (44, 'front'), (48, 'side'), (52, 'back')):
        f = face(4, 12)
        hline(f, 4, 'g')
        for y in (5, 6, 7, 9, 10):
            hline(f, y, 'o')
        hline(f, 8, 's')
        hline(f, 11, 'g')
        if kind == 'front':
            f[1][1] = f[1][2] = f[2][1] = f[2][2] = 'e'
        layer_put(img, x0, 20, f)
    layer_put(img, 44, 16, face(4, 4))
    layer_put(img, 48, 16, face(4, 4, 'o'))
    # boots: the lower five rows of each leg face, a gold cuff with a gem in front, a starlight toe line, a dark sole
    for x0, kind in ((0, 'side'), (4, 'front'), (8, 'side'), (12, 'back')):
        f = face(4, 12)
        blank_rows(f, 0, 6)
        hline(f, 7, 'g')
        hline(f, 11, 'Q')
        if kind == 'front':
            f[7][1] = f[7][2] = 'e'
            hline(f, 9, 's')
        layer_put(img, x0, 20, f)
    layer_put(img, 8, 16, face(4, 4, 'Q'))
    save(img, 'models/armor', 'plate_layer_1')

    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    # the fauld: a gold belt with an ember buckle, two rows of plates below it
    for x0, w, kind in ((16, 4, 'side'), (20, 8, 'front'), (28, 4, 'side'), (32, 8, 'back')):
        f = face(w, 12)
        blank_rows(f, 0, 6)
        hline(f, 7, 'g')
        hline(f, 10, 'o')
        hline(f, 11, 'o')
        if kind == 'front':
            f[7][3] = f[7][4] = 'e'
            f[9][3] = f[9][4] = 's'
        layer_put(img, x0, 20, f)
    layer_put(img, 28, 16, face(8, 4, 'o'))
    # the legs: cuisses, a gold-rimmed knee with a starlight inlay in front, greaves; the ankle left to the boots
    for x0, kind in ((0, 'side'), (4, 'front'), (8, 'side'), (12, 'back')):
        f = face(4, 12)
        hline(f, 4, 'g')
        hline(f, 5, 'o')
        hline(f, 6, 'o')
        blank_rows(f, 11, 11)
        if kind == 'front':
            f[5][1] = f[5][2] = 's'
        layer_put(img, x0, 20, f)
    layer_put(img, 4, 16, face(4, 4))
    save(img, 'models/armor', 'plate_layer_2')


# ---------------------------------------------------------------- weapons

def uv(u, v):
    """The pixel at diagonal coordinates u = x + y (along a blade running bottom left to top right) and v = x - y."""
    if (u + v) % 2:
        return None
    return (u + v) // 2, (u - v) // 2


def confluence_blade():
    """A sword, point to the top right: a bright-edged blade with a starlight fuller, a gold crossguard set with the
    ember gem, a leather grip and a gold pommel."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    cells = {}
    for v in range(-3, 13):
        for u in (14, 15, 16):
            p = uv(u, v)
            if p is None:
                continue
            if v >= 11 and u != 15:
                continue  # the point narrows
            cells[p] = PLATE[6] if u == 14 else PLATE[2] if u == 16 else (STAR[4] if -1 <= v <= 8 else PLATE[4])
    for v in (-5, -4):  # the crossguard, across the blade
        for u in range(11, 21):
            p = uv(u, v)
            if p:
                cells[p] = DAWN[5] if v == -4 and u < 15 else DAWN[4] if u < 17 else DAWN[2]
    for p, c in ((uv(15, -5), EMBER[6]), (uv(16, -4), EMBER[3])):
        cells[p] = c
    for v in range(-9, -5):  # the grip
        for u in (15, 16):
            p = uv(u, v)
            if p:
                cells[p] = LEATHER[3] if u == 15 else LEATHER[1]
    for (u, v), c in (((15, -11), DAWN[5]), ((16, -10), DAWN[4]), ((14, -10), DAWN[5]), ((15, -9), DAWN[3]),
                      ((16, -12), DAWN[2]), ((14, -12), DAWN[4]), ((15, -13), DAWN[3])):
        cells[uv(u, v)] = c
    cells[uv(15, -11)] = EMBER[4]  # a small gem in the pommel
    for (x, y), c in cells.items():
        put(px, x, y, c)
    outline(img)
    put(px, 13, 1, WHITE)
    save(img, 'items', 'confluence_blade')


def confluence_glaive():
    """A polearm along the diagonal: a long dark haft banded in gold, the ember gem at the socket and a long curved
    blade, its edge bellying out to the upper left, a gold spine, a starlight line, the tip sweeping back."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    cells = {}
    for (u, v), c in (((15, 1), EMBER[6]), ((16, 0), EMBER[3]), ((14, 0), DAWN[5]), ((17, 1), DAWN[3]),
                      ((15, -1), DAWN[4]), ((16, 2), DAWN[3]), ((14, 2), DAWN[5])):
        cells[uv(u, v)] = c  # the socket
    for v in range(-15, 0):  # the haft
        for u in (15, 16):
            p = uv(u, v)
            if p and p not in cells:
                band = v in (-12, -7)
                cells[p] = (DAWN[5] if u == 15 else DAWN[3]) if band else (PLATE[4] if u == 15 else PLATE[2])
    for y in range(16):  # the blade, between its spine and its edge
        for x in range(16):
            u, v = x + y, x - y
            if not 1 < v <= 13:
                continue
            s_ = (v - 1) / 12.0
            back = 16.4 + 1.6 * s_ * s_
            wid = (2.8 + 2.6 * math.sin(math.pi * s_)) * (1 - s_ ** 4)
            edge = back - wid
            if edge <= u <= back:
                if u < edge + 1.3:
                    c = PLATE[6]
                elif u > back - 1.1:
                    c = DAWN[4]
                elif 0.12 < s_ < 0.75 and abs(u - (back - 0.55 * wid)) < 0.8:
                    c = STAR[4]
                else:
                    c = PLATE[4]
                cells.setdefault((x, y), c)
    for (x, y), c in cells.items():
        put(px, x, y, c)
    outline(img)
    save(img, 'items', 'confluence_glaive')


def bow_frames():
    """The bow: dark iron limbs on a round arc with starlight inlay, a gold grip set with the ember gem, gold nocks.
    The string runs between the tips; drawn, it comes back towards the bottom left with an arrow on it, further each
    frame, the arrow sliding back with it."""
    tip1, tip2, apex = (2.5, 3.5), (12.5, 13.5), (10.47, 5.53)
    # the circle through both tips and the apex
    mx, my = (tip1[0] + tip2[0]) / 2, (tip1[1] + tip2[1]) / 2
    half = math.hypot(tip1[0] - mx, tip1[1] - my)
    sag = math.hypot(apex[0] - mx, apex[1] - my)
    r = (half * half + sag * sag) / (2 * sag)
    ox, oy = apex[0] - r / math.sqrt(2), apex[1] + r / math.sqrt(2)
    a1 = math.atan2(tip1[1] - oy, tip1[0] - ox)
    a2 = math.atan2(tip2[1] - oy, tip2[0] - ox)

    def limbs():
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        px = img.load()
        cells = {}
        steps = 200
        for k in range(steps + 1):
            t = k / steps
            a = a1 + (a2 - a1) * t
            for dr, outer in ((0.0, False), (0.95, True)):
                if outer and not 0.2 < t < 0.8:
                    continue  # the limbs thin towards their tips
                x, y = ox + (r + dr) * math.cos(a), oy + (r + dr) * math.sin(a)
                p = (int(x), int(y))
                if t < 0.07 or t > 0.93:
                    col = DAWN[5] if not outer else DAWN[3]  # the nocks
                elif 0.42 < t < 0.58:
                    col = DAWN[4] if not outer else DAWN[2]  # the grip
                elif not outer and (0.15 < t < 0.36 or 0.64 < t < 0.85):
                    col = STAR[4]  # starlight inlay along the inside of each limb
                else:
                    col = PLATE[4] if not outer else PLATE[2]
                cells.setdefault(p, col)
        for (x, y), c in cells.items():
            put(px, x, y, c)
        gx, gy = int(apex[0]), int(apex[1])
        put(px, gx, gy, EMBER[6])
        put(px, gx + 1, gy, EMBER[3])
        put(px, gx, gy + 1, EMBER[4])
        outline(img)
        return img

    def line(px, a, b, col):
        (x0, y0), (x1, y1) = a, b
        n = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(n + 1):
            x = round(x0 + (x1 - x0) * i / n)
            y = round(y0 + (y1 - y0) * i / n)
            if px[x, y][3] == 0 or px[x, y][:3] == OUTLINE:
                put(px, x, y, col)

    string = (214, 218, 230)
    for name, d in (('standby', 0), ('pulling_0', 1), ('pulling_1', 2), ('pulling_2', 3)):
        img = limbs()
        px = img.load()
        nock = (7 - d, 8 + d)
        line(px, (2, 3), nock, string)
        line(px, nock, (12, 13), string)
        if d:
            length = 8
            for j in range(1, length):
                put(px, nock[0] + j, nock[1] - j, (150, 116, 74) if j % 2 else (124, 94, 58))
            hx, hy = nock[0] + length, nock[1] - length
            put(px, hx, hy, (206, 212, 222))
            put(px, hx - 1, hy, (150, 156, 168))
            put(px, hx, hy + 1, (150, 156, 168))
            put(px, hx + 1, hy - 1, (236, 240, 248))
            for (dx, dy) in ((-1, 0), (0, 1), (-1, 1)):  # fletching at the nock
                put(px, nock[0] + dx, nock[1] + dy, (226, 226, 232) if dx == 0 or dy == 0 else (186, 186, 196))
            put(px, nock[0], nock[1], (226, 226, 232))
        save(img, 'items', 'confluence_bow_' + name)


# ---------------------------------------------------------------- the Gauntlet and its plate

def gauntlet():
    """An armoured gauntlet, back of the hand: four plated fingers and a thumb, a gold knuckle band with the ember gem,
    a gold-framed socket on the back of the hand for a plate (glowing starlight inside), a flared cuff."""
    rows = [
        "................",
        ".......pp.......",
        "....pp.pp.pp....",
        "....pp.pp.pp....",
        "....pp.pp.pp.pp.",
        "....pp.pp.pp.pp.",
        "....ggggeeggggg.",
        ".oooppgggggpppp.",
        ".oooppgsssgpppp.",
        "..ooppgggggpppp.",
        "....ppppppppppp.",
        "....ggggggggggg.",
        "...oooooooooooo.",
        "...oooooooooooo.",
        "...gggggggggggg.",
        "................",
    ]
    img = outline(paint(rows))
    save(img, 'items', 'confluence_gauntlet')


def gauntlet_plate():
    """A small etched plate for the Gauntlet's socket: dark iron in a gold rim, a starlight rune cut into it, the ember
    gem at its crown."""
    rows = mirror([
        "........",
        "........",
        "........",
        "....ggge",
        "...gpppp",
        "...gpppp",
        "...gpppp",
        "...gpppp",
        "...gpppp",
        "...gpppp",
        "...gpppp",
        "...gpppp",
        "....gggg",
        "........",
        "........",
        "........",
    ])
    # the rune: a fork over a stem on a base bar
    rows = [list(r) for r in rows]
    for (x, y) in ((5, 5), (10, 5), (6, 6), (9, 6), (7, 7), (8, 7), (7, 8), (8, 8), (7, 9), (8, 9), (6, 10), (7, 10),
                   (8, 10), (9, 10)):
        rows[y][x] = 's'
    img = paint([''.join(r) for r in rows])
    px = img.load()
    for y in range(15, 3, -1):  # a cut shadow below and right of each stroke
        for x in range(15, 3, -1):
            if rows[y - 1][x - 1] == 's' and rows[y][x] == 'p':
                px[x, y] = P(PLATE[1])
    outline(img)
    save(img, 'items', 'gauntlet_plate')


# ---------------------------------------------------------------- Invocation

def invocation_glyph():
    """A paper slip with a glyph inked on it: a stem forking at both ends, crossed by a bar, an ember-red seal at the
    head and starlight-blue ink at the bar's ends; the foot torn."""
    rows = [
        "................",
        "....wwwwwwwv....",
        "....wwwRRwwv....",
        "....wwwRRwwv....",
        "....wnwwwwnv....",
        "....wwnwwnwv....",
        "....wwwnnwwv....",
        "....wwwnnwwv....",
        "....wSnnnnSv....",
        "....wwwnnwwv....",
        "....wwwnnwwv....",
        "....wwnwwnwv....",
        "....wnwwwwnv....",
        "....wwwwwwwv....",
        "....wv.wv.wv....",
        "................",
    ]
    img = paint(rows, {'R': EMBER[2], 'S': STAR[3]})
    px = img.load()
    px[7, 2] = P(EMBER[4])
    px[4, 1] = P(PAPER[4])
    outline(img, PAPER[0])
    save(img, 'items', 'invocation_glyph')


def invocation_stencil():
    """A stencil sheet of dark iron in a gold frame, with two glyphs cut through it (bridged so their middles stay):
    an arrow with a forked tail and a ring over a bar, the cut edges in shadow along their tops. The ember gem is set
    in the frame, a starlight inlay runs along the foot."""
    rows = [
        "................",
        "................",
        "..ggggggeegggg..",
        "..gppppppppppg..",
        "..gppppppppppg..",
        "..gppppppppppg..",
        "..gppppppppppg..",
        "..gppppppppppg..",
        "..gppppppppppg..",
        "..gppppppppppg..",
        "..gppppppppppg..",
        "..gppppppppppg..",
        "..gpsssssssspg..",
        "..gggggggggggg..",
        "................",
        "................",
    ]
    img = outline(paint(rows))
    px = img.load()
    arrow = [(5, 3), (4, 4), (5, 4), (6, 4), (3, 5), (4, 5), (5, 5), (6, 5), (7, 5), (5, 6), (5, 7), (5, 8), (5, 9),
             (4, 10), (6, 10), (3, 11), (7, 11)]
    ring = [(10, 4), (11, 4), (9, 5), (9, 6), (12, 6), (10, 7), (11, 7), (9, 9), (10, 9), (11, 9), (12, 9)]
    cut = set(arrow + ring)
    for (x, y) in cut:
        px[x, y] = (0, 0, 0, 0)
    for (x, y) in sorted(cut):  # the cut faces in shadow just above each hole
        q = (x, y - 1)
        if q not in cut and 3 <= q[0] <= 12 and 3 <= q[1] <= 11:
            px[q] = P(PLATE[1])
    save(img, 'items', 'invocation_stencil')


# ---------------------------------------------------------------- Homeward

def waymark_stone():
    """A carved obsidian waystone on a plinth: glassy facets, and a faint mark, gold on its left and starlight blue
    on its right, an upward chevron over a point."""
    rows = mirror([
        "........",
        "......bb",
        ".....bbb",
        "....bbbb",
        "....bbbb",
        "....bbbb",
        "....bbbb",
        "...bbbbb",
        "...bbbbb",
        "...bbbbb",
        "...bbbbb",
        "...bbbbb",
        "..dddddd",
        "..dddddd",
        "........",
        "........",
    ])
    img = paint(rows)
    px = img.load()
    for (x, y) in ((5, 4), (5, 5), (4, 7), (4, 8), (6, 11)):  # glassy streaks on the lit side
        px[x, y] = P(OBSIDIAN[5])
    px[6, 2] = P(OBSIDIAN[6])
    mark = {(7, 6): DAWN[6], (6, 7): DAWN[5], (5, 8): DAWN[4], (8, 6): STAR[6], (9, 7): STAR[5], (10, 8): STAR[4],
            (7, 10): DAWN[5], (8, 10): STAR[5]}
    for (x, y), c in mark.items():  # a faint glow round the mark, then the mark
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in mark and px[q][3]:
                px[q] = P(mix(px[q][:3], c, 0.22))
    for (x, y), c in mark.items():
        px[x, y] = P(c)
    outline(img, (6, 4, 10))
    save(img, 'items', 'waymark_stone')


# ---------------------------------------------------------------- the contact sheet

def contact_sheet(out):
    from PIL import ImageFont
    font = ImageFont.load_default()
    icons = [p for p in WRITTEN if '/armor/' not in p.replace(os.sep, '/')]
    layers = [p for p in WRITTEN if '/armor/' in p.replace(os.sep, '/')]
    scale, cols = 8, 6
    cell, label_h = 16 * scale + 10, 14
    rows = (len(icons) + cols - 1) // cols
    lscale = 6
    width = max(cols * cell, 2 * (64 * lscale + 12)) + 16
    height = 8 + rows * (cell + label_h) + 2 * 40 + 32 * lscale + 30 + 32 * 8 + 40
    sheet = Image.new('RGBA', (width, height), (40, 40, 48, 255))
    d = ImageDraw.Draw(sheet)
    slot = (139, 139, 139, 255)
    for i, p in enumerate(icons):
        x, y = 8 + (i % cols) * cell, 8 + (i // cols) * (cell + label_h)
        d.rectangle([x, y, x + 16 * scale - 1, y + 16 * scale - 1], fill=slot)
        sheet.alpha_composite(Image.open(p).convert('RGBA').resize((16 * scale, 16 * scale), Image.NEAREST), (x, y))
        d.text((x, y + 16 * scale + 1), os.path.basename(p)[:-4][:22], fill=(220, 220, 228, 255), font=font)
    y0 = 8 + rows * (cell + label_h)
    for sc in (1, 2):  # icons at 1x and 2x on the slot grey
        for i, p in enumerate(icons):
            x = 8 + i * (16 * sc + 4)
            d.rectangle([x, y0, x + 16 * sc - 1, y0 + 16 * sc - 1], fill=slot)
            sheet.alpha_composite(Image.open(p).convert('RGBA').resize((16 * sc, 16 * sc), Image.NEAREST), (x, y0))
        y0 += 16 * sc + 8
    # the armour layers at 6x on a checker, with the UV boxes marked
    boxes = [(8, 0, 8, 8), (16, 0, 8, 8), (0, 8, 32, 8), (40, 0, 8, 8), (48, 0, 8, 8), (32, 8, 32, 8),
             (4, 16, 4, 4), (8, 16, 4, 4), (0, 20, 16, 12), (20, 16, 8, 4), (28, 16, 8, 4), (16, 20, 24, 12),
             (44, 16, 4, 4), (48, 16, 4, 4), (40, 20, 16, 12)]
    for k, p in enumerate(layers):
        x0 = 8 + k * (64 * lscale + 12)
        chk = Image.new('RGBA', (64 * lscale, 32 * lscale))
        dc = ImageDraw.Draw(chk)
        for yy in range(0, 32 * lscale, 12):
            for xx in range(0, 64 * lscale, 12):
                dc.rectangle([xx, yy, xx + 11, yy + 11], fill=(120, 120, 128, 255) if (xx + yy) // 12 % 2 else
                             (100, 100, 108, 255))
        chk.alpha_composite(Image.open(p).convert('RGBA').resize((64 * lscale, 32 * lscale), Image.NEAREST))
        dc = ImageDraw.Draw(chk)
        for (bx, by, bw, bh) in boxes:
            dc.rectangle([bx * lscale, by * lscale, (bx + bw) * lscale - 1, (by + bh) * lscale - 1],
                         outline=(255, 80, 200, 255))
        sheet.alpha_composite(chk, (x0, y0))
        d.text((x0, y0 + 32 * lscale + 2), os.path.basename(p), fill=(220, 220, 228, 255), font=font)
    y0 += 32 * lscale + 20
    # the armour on a figure, front and back, at 8x
    l1 = Image.open(layers[0]).convert('RGBA')
    l2 = Image.open(layers[1]).convert('RGBA')

    def figure(view):
        fig = Image.new('RGBA', (16, 32), (0, 0, 0, 0))
        dfig = ImageDraw.Draw(fig)
        dfig.rectangle([4, 0, 11, 7], fill=(196, 150, 120, 255))
        dfig.rectangle([4, 8, 11, 19], fill=(70, 110, 150, 255))
        dfig.rectangle([0, 8, 3, 19], fill=(196, 150, 120, 255))
        dfig.rectangle([12, 8, 15, 19], fill=(196, 150, 120, 255))
        dfig.rectangle([4, 20, 11, 31], fill=(50, 54, 110, 255))
        front = view == 'front'
        head, hat = ((8, 8), (40, 8)) if front else ((24, 8), (56, 8))
        body, arm, leg = ((20, 20), (44, 20), (4, 20)) if front else ((32, 20), (52, 20), (12, 20))
        for layer, parts in ((l2, ('body', 'legs')), (l1, ('body', 'arms', 'legs', 'head'))):
            if 'legs' in parts:
                lg = layer.crop((leg[0], leg[1], leg[0] + 4, leg[1] + 12))
                fig.alpha_composite(lg, (4, 20))
                fig.alpha_composite(lg.transpose(Image.FLIP_LEFT_RIGHT), (8, 20))
            if 'body' in parts:
                fig.alpha_composite(layer.crop((body[0], body[1], body[0] + 8, body[1] + 12)), (4, 8))
            if 'arms' in parts:
                ar = layer.crop((arm[0], arm[1], arm[0] + 4, arm[1] + 12))
                fig.alpha_composite(ar, (0, 8))
                fig.alpha_composite(ar.transpose(Image.FLIP_LEFT_RIGHT), (12, 8))
            if 'head' in parts:
                fig.alpha_composite(layer.crop((head[0], head[1], head[0] + 8, head[1] + 8)), (4, 0))
                fig.alpha_composite(layer.crop((hat[0], hat[1], hat[0] + 8, hat[1] + 8)), (4, 0))
        return fig

    for k, view in enumerate(('front', 'back')):
        sheet.alpha_composite(figure(view).resize((16 * 8, 32 * 8), Image.NEAREST), (8 + k * 150, y0))
    os.makedirs(os.path.dirname(os.path.abspath(out)), exist_ok=True)
    sheet.save(out)
    return out


def main():
    plate_icons()
    plate_layers()
    confluence_blade()
    confluence_glaive()
    bow_frames()
    gauntlet()
    gauntlet_plate()
    invocation_glyph()
    invocation_stencil()
    waymark_stone()
    if '--sheet' in sys.argv:
        print('sheet:', contact_sheet(sys.argv[sys.argv.index('--sheet') + 1]))
    print(len(WRITTEN), 'files written under', C.ASSETS)


if __name__ == '__main__':
    main()
