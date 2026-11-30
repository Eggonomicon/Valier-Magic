"""Draws every Confluence Circles texture from code (no image is used as input; nothing is copied or traced from
Embers, Astral Sorcery, GregTech, vanilla Minecraft or any other mod). Run from anywhere:

    python tools/gen_textures_confluence.py [--preview]

Confluence pieces wear both trims at once: ember (dark archaic stone, copper and Dawnstone, orange-red glow) on the
left or warm side, starlight (deep blue, silver, white-blue sparkle) on the right or cool side. Quintessence, the
fused fifth essence, is gold and blue. Blocks go to textures/blocks/confluence, items to textures/items/confluence;
the two Quintessence fluids are vertical animation strips with a .png.mcmeta beside them.

--preview also writes docs/confluence/textures-preview.png with every texture side by side, enlarged, and the fluid
frames in rows of their own.
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures')
WRITTEN = []


def save(img, kind, name):
    # Confluence's textures live in a 'confluence' folder inside each kind: textures/blocks/confluence/x.png
    out = os.path.join(ASSETS, kind, 'confluence', name + '.png')
    os.makedirs(os.path.dirname(out), exist_ok=True)
    img.save(out)
    WRITTEN.append(out)
    return out


def save_mcmeta(kind, name, frametime):
    out = os.path.join(ASSETS, kind, 'confluence', name + '.png.mcmeta')
    with open(out, 'w', encoding='utf-8', newline='\n') as f:
        f.write('{"animation":{"frametime":%d}}\n' % frametime)
    return out


# ---------------------------------------------------------------- colour helpers

def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def shade(c, f):
    return tuple(clamp(v * f) for v in c[:3])


def step(pal, t):
    """The palette entry for t in [0, 1], in equal bins (keeps the pixel-art look: no smooth gradients)."""
    t = 0.0 if t < 0 else 0.999 if t >= 1 else t
    return pal[int(t * len(pal))]


def blank():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


# Palettes run dark to light. The ember metals and stone take their tone from the Embers blocks they sit with.
STONE = [(36, 28, 27), (48, 39, 37), (59, 48, 46), (71, 59, 56), (83, 69, 65), (96, 81, 77), (112, 96, 91)]
COPPER = [(70, 38, 20), (107, 62, 33), (150, 89, 49), (184, 108, 58), (212, 132, 74), (238, 172, 118)]
DAWN = [(66, 44, 18), (101, 70, 29), (154, 102, 42), (196, 128, 50), (236, 158, 62), (255, 194, 90), (255, 230, 160)]
EMBER = [(90, 22, 0), (150, 40, 0), (214, 70, 4), (250, 112, 24), (255, 160, 60), (255, 214, 120), (255, 246, 214)]
SILVER = [(46, 50, 64), (82, 88, 106), (122, 130, 150), (162, 170, 188), (200, 208, 224), (234, 238, 248)]
STAR = [(10, 12, 38), (20, 26, 72), (34, 52, 140), (56, 92, 208), (104, 146, 248), (172, 202, 255), (232, 242, 255)]
STEEL = [(44, 45, 52), (70, 72, 80), (98, 100, 110), (124, 126, 136), (150, 152, 162), (184, 186, 196)]
GOLDQ = [(120, 64, 6), (186, 112, 16), (232, 160, 34), (255, 204, 80), (255, 236, 160)]
BLUEQ = [(16, 22, 84), (30, 52, 160), (52, 96, 222), (104, 150, 255), (178, 206, 255)]
WARM_TINT, COOL_TINT = (130, 70, 30), (48, 66, 130)
WHITE = (255, 255, 255)
WARM_WHITE, COOL_WHITE = (255, 236, 196), (218, 230, 255)

LIGHT = (-0.7071, -0.7071)  # light comes from the top left


# ---------------------------------------------------------------- shared shapes

def vnoise(seed, cell):
    """Smooth value noise that tiles over 16 pixels."""
    g = 16 // cell
    rnd = random.Random(seed)
    grid = [[rnd.random() for _ in range(g)] for _ in range(g)]

    def f(x, y):
        gx, gy = x / cell, y / cell
        x0, y0 = math.floor(gx), math.floor(gy)
        fx, fy = gx - x0, gy - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        a, b = grid[y0 % g][x0 % g], grid[y0 % g][(x0 + 1) % g]
        c, d = grid[(y0 + 1) % g][x0 % g], grid[(y0 + 1) % g][(x0 + 1) % g]
        top, bot = a + (b - a) * fx, c + (d - c) * fx
        return top + (bot - top) * fy
    return f


def fbm(seed):
    parts = ((vnoise(seed, 8), 0.5), (vnoise(seed + 1, 4), 0.32), (vnoise(seed + 2, 2), 0.18))
    return lambda x, y: sum(f(x, y) * w for f, w in parts)


def stone(seed, lo=0.12, hi=0.86, split=False, pal=STONE):
    """Archaic stone: soft mottling, a few pits; split=True warms the left half and cools the right."""
    n = fbm(seed)
    rnd = random.Random(seed * 31 + 7)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            t = (n(x + 0.5, y + 0.5) - 0.28) / 0.44 + (rnd.random() - 0.5) * 0.24
            c = step(pal, lo + (hi - lo) * t)
            if split:
                c = mix(c, WARM_TINT if x < 8 else COOL_TINT, 0.17)
            px[x, y] = c + (255,)
    for _ in range(6):
        x, y = rnd.randrange(16), rnd.randrange(16)
        px[x, y] = shade(px[x, y], 0.72) + (255,)
    return img


def bevel(img, rect=(0, 0, 15, 15), up=1.28, down=0.62, inset=False):
    """Lights the top and left edge of rect and darkens the bottom and right (the other way round when inset)."""
    px = img.load()
    x0, y0, x1, y1 = rect
    hi, lo = (down, up) if inset else (up, down)
    for x in range(x0, x1 + 1):
        px[x, y0] = shade(px[x, y0], hi) + (px[x, y0][3],)
        px[x, y1] = shade(px[x, y1], lo) + (px[x, y1][3],)
    for y in range(y0 + 1, y1):
        px[x0, y] = shade(px[x0, y], hi) + (px[x0, y][3],)
        px[x1, y] = shade(px[x1, y], lo) + (px[x1, y][3],)


def sparkle(px, x, y, core=WHITE, arm=(170, 200, 255), big=False, size=16):
    """A star twinkle: a white core, soft arms (and longer faint arms when big)."""
    def blend(xx, yy, col, t):
        if 0 <= xx < size and 0 <= yy < size:
            p = px[xx, yy]
            if p[3] == 0:
                px[xx, yy] = col + (clamp(255 * t),)
            else:
                px[xx, yy] = mix(p, col, t) + (255,)
    blend(x, y, core, 1.0)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        blend(x + dx, y + dy, arm, 0.75)
        if big:
            blend(x + 2 * dx, y + 2 * dy, arm, 0.4)


def layers(mask):
    """For every pixel in mask, how far it is from the outside (1 = edge), stepping through 4-neighbours."""
    depth = {}
    frontier = []
    for (x, y) in mask:
        if any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            depth[(x, y)] = 1
            frontier.append((x, y))
    d = 1
    while frontier:
        d += 1
        nxt = []
        for (x, y) in frontier:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + dx, y + dy)
                if q in mask and q not in depth:
                    depth[q] = d
                    nxt.append(q)
        frontier = nxt
    return depth


def facing(x, y, cx=7.5, cy=7.5):
    """How much the pixel at (x, y) faces the light, from -1 (away) to 1, seen from the centre (cx, cy)."""
    dx, dy = x - cx, y - cy
    r = math.hypot(dx, dy) or 1.0
    return (dx * LIGHT[0] + dy * LIGHT[1]) / r


def outline(img, col):
    px = img.load()
    edge = [(x, y) for y in range(16) for x in range(16) if px[x, y][3] == 0 and any(
        0 <= x + dx < 16 and 0 <= y + dy < 16 and px[x + dx, y + dy][3] > 0
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    for (x, y) in edge:
        px[x, y] = col + (255,)


def two_tone(x, warm, cool):
    return warm if x < 8 else cool


# ---------------------------------------------------------------- the Confluence Stone

def confluence_stone():
    """The circle's centre: an archaic block framed in Dawnstone on its ember half and silver on its star half."""
    # side: trims top and bottom, a seam post down the middle with a fused gem, an ember crack and a star field
    img = stone(11, split=True)
    px = img.load()
    for x in range(16):
        pal = DAWN if x < 8 else SILVER
        px[x, 0] = step(pal, 0.9) + (255,)
        px[x, 1] = step(pal, 0.6) + (255,)
        px[x, 2] = shade(px[x, 2], 0.62) + (255,)
        px[x, 13] = step(pal, 0.75) + (255,)
        px[x, 14] = step(pal, 0.5) + (255,)
        px[x, 15] = step(pal, 0.22) + (255,)
    for y in range(2, 13):
        px[7, y] = step(DAWN, 0.62 if y % 4 else 0.85) + (255,)
        px[8, y] = step(SILVER, 0.5 if y % 4 else 0.75) + (255,)
        px[6, y] = shade(px[6, y], 0.8) + (255,)
        px[9, y] = shade(px[9, y], 0.7) + (255,)
    px[7, 7], px[8, 7] = step(GOLDQ, 0.99) + (255,), step(BLUEQ, 0.7) + (255,)
    px[7, 8], px[8, 8] = step(BLUEQ, 0.5) + (255,), step(GOLDQ, 0.7) + (255,)
    for (x, y) in ((6, 7), (6, 8)):
        px[x, y] = mix(px[x, y], EMBER[4], 0.35) + (255,)
    for (x, y) in ((9, 7), (9, 8)):
        px[x, y] = mix(px[x, y], STAR[4], 0.35) + (255,)
    bevel(img, (0, 3, 5, 12), up=0.75, down=1.15)
    bevel(img, (10, 3, 15, 12), up=0.75, down=1.15)
    # an ember crack wandering down the warm panel, glowing at its heart
    crack = [(3, 4), (3, 5), (2, 6), (3, 7), (4, 8), (3, 9), (3, 10), (2, 11)]
    for i, (x, y) in enumerate(crack):
        px[x, y] = step(EMBER, 0.55 + 0.4 * math.sin(i / (len(crack) - 1) * math.pi)) + (255,)
        for dx in (-1, 1):
            q = (x + dx, y)
            if q not in crack and 0 <= q[0] < 6:
                px[q] = mix(px[q], EMBER[2], 0.3) + (255,)
    px[1, 4] = step(EMBER, 0.45) + (255,)
    # a scatter of stars on the cool panel
    for (x, y) in ((13, 5), (11, 10), (14, 11), (11, 4)):
        px[x, y] = mix(px[x, y], STAR[5], 0.8) + (255,)
    sparkle(px, 12, 7, arm=STAR[4])
    save(img, 'blocks', 'confluence_stone_side')

    # top: a circle glyph, Dawnstone on the left and silver on the right, a fused gem at its heart
    img = stone(12, split=True)
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            pal = DAWN if x < 8 else SILVER
            if abs(d - 4.6) < 0.62:
                base = 0.55 if x < 8 else 0.7
                px[x, y] = step(pal, base + 0.4 * facing(x + 0.5, y + 0.5, 8, 8)) + (255,)
            elif abs(d - 4.6) < 1.2:
                px[x, y] = shade(px[x, y], 0.66 if d < 4.6 else 0.8) + (255,)
    for (x, y) in ((7, 1), (1, 7), (1, 8), (7, 14)):
        px[x, y] = step(DAWN, 0.8) + (255,)
    for (x, y) in ((8, 1), (14, 7), (14, 8), (8, 14)):
        px[x, y] = step(SILVER, 0.8) + (255,)
    px[7, 7], px[8, 7] = step(GOLDQ, 0.99) + (255,), step(BLUEQ, 0.75) + (255,)
    px[7, 8], px[8, 8] = step(BLUEQ, 0.45) + (255,), step(GOLDQ, 0.6) + (255,)
    for (x, y) in ((6, 7), (6, 8), (7, 6), (7, 9)):
        px[x, y] = mix(px[x, y], EMBER[3], 0.3) + (255,)
    for (x, y) in ((9, 7), (9, 8), (8, 6), (8, 9)):
        px[x, y] = mix(px[x, y], STAR[4], 0.3) + (255,)
    bevel(img)
    for (x, y) in ((0, 0), (0, 15)):
        px[x, y] = step(DAWN, 0.5) + (255,)
    for (x, y) in ((15, 0), (15, 15)):
        px[x, y] = step(SILVER, 0.45) + (255,)
    save(img, 'blocks', 'confluence_stone_top')

    # bottom: plain dressed stone with Dawnstone and silver corner studs
    img = stone(13, split=True, lo=0.08, hi=0.72)
    px = img.load()
    bevel(img)
    bevel(img, (1, 1, 14, 14), up=1.12, down=0.82)
    for (x, y, pal) in ((2, 2, DAWN), (2, 13, DAWN), (13, 2, SILVER), (13, 13, SILVER)):
        px[x, y] = step(pal, 0.85) + (255,)
        px[x + 1, y] = step(pal, 0.45) + (255,)
        px[x, y + 1] = step(pal, 0.4) + (255,)
        px[x + 1, y + 1] = step(pal, 0.15) + (255,)
    save(img, 'blocks', 'confluence_stone_bottom')


# ---------------------------------------------------------------- floor inlays and ring joints

def channel_cross(img, rim, fill, seed, node=None):
    """A 4-wide channel crossing the tile edge to edge (so neighbours join), rimmed in metal, filled by fill(x, y,
    rnd); node(px) draws the crossing."""
    px = img.load()
    rnd = random.Random(seed)
    inside = set()
    for i in range(16):
        for j in range(6, 10):
            inside.add((i, j))
            inside.add((j, i))
    for y in range(16):
        for x in range(16):
            if (x, y) not in inside:
                near = any((x + dx, y + dy) in inside for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1)))
                if near:
                    px[x, y] = shade(px[x, y], 0.62) + (255,)
                continue
            on_v, on_h = 6 <= x <= 9, 6 <= y <= 9
            # the rim: the outer pixel pair of each arm, lit on its top/left side
            edge_v = on_v and x in (6, 9) and not on_h
            edge_h = on_h and y in (6, 9) and not on_v
            if edge_v:
                px[x, y] = step(rim, 0.8 if x == 6 else 0.35) + (255,)
            elif edge_h:
                px[x, y] = step(rim, 0.8 if y == 6 else 0.35) + (255,)
            else:
                px[x, y] = fill(x, y, rnd) + (255,)
    # the inner corners where the arms meet
    for (x, y, t) in ((6, 6, 0.9), (9, 6, 0.55), (6, 9, 0.55), (9, 9, 0.2)):
        px[x, y] = step(rim, t) + (255,)
    if node:
        node(px)


def ember_grit(rich):
    def f(x, y, rnd):
        r = rnd.random()
        if rich:
            return step(EMBER, 0.45 + r * 0.55) if r > 0.25 else step(DAWN, 0.75)
        return step(EMBER, 0.15 + r * 0.7) if r > 0.12 else step(STONE, 0.3)
    return f


def star_dust(x, y, rnd):
    r = rnd.random()
    return STAR[6] if r > 0.9 else step(STAR, 0.15 + r * 0.6)


def plate(px, pal, rect, glow=None):
    """A small square metal plate with clipped corners, lit from the top left."""
    x0, y0, x1, y1 = rect
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if (x in (x0, x1)) and (y in (y0, y1)):
                continue
            t = 0.55
            if x == x0 or y == y0:
                t = 0.85
            if x == x1 or y == y1:
                t = 0.25
            px[x, y] = step(pal, t) + (255,)


def inlays():
    # grade 1: copper channel with glowing ember grit, a copper plate at the crossing with one ember in it
    img = stone(21, lo=0.05, hi=0.66)

    def node1(px):
        plate(px, COPPER, (5, 5, 10, 10))
        for (x, y) in ((7, 7), (8, 7), (7, 8), (8, 8)):
            px[x, y] = step(EMBER, 0.55) + (255,)
        px[7, 7] = EMBER[5] + (255,)
        px[8, 8] = EMBER[2] + (255,)
    channel_cross(img, COPPER, ember_grit(False), 22, node1)
    bevel(img, up=1.15, down=0.75)
    save(img, 'blocks', 'ember_inlay')

    # grade 2: Dawnstone channel set with gold-orange crystal, a faceted crystal at the crossing, a warm glow
    img = stone(23, lo=0.05, hi=0.66)
    px = img.load()

    def node2(px):
        plate(px, DAWN, (4, 4, 11, 11))
        gem = {(7, 5): 0.95, (8, 5): 0.8, (6, 6): 0.85, (7, 6): 0.99, (8, 6): 0.7, (9, 6): 0.5, (5, 7): 0.8, (6, 7): 0.9,
               (7, 7): 0.99, (8, 7): 0.6, (9, 7): 0.45, (10, 7): 0.35, (5, 8): 0.6, (6, 8): 0.7, (7, 8): 0.55,
               (8, 8): 0.45, (9, 8): 0.35, (10, 8): 0.25, (6, 9): 0.5, (7, 9): 0.4, (8, 9): 0.3, (9, 9): 0.2,
               (7, 10): 0.3, (8, 10): 0.2}
        for (x, y), t in gem.items():
            px[x, y] = step(EMBER, 0.3 + t * 0.69) + (255,)
        px[7, 6] = WHITE + (255,)
    channel_cross(img, DAWN, ember_grit(True), 24, node2)
    for y in range(16):
        for x in range(16):
            if not (5 <= x <= 10 or 5 <= y <= 10):
                d = min(abs(x - 7.5), abs(y - 7.5))
                if d < 4.5:
                    px[x, y] = mix(px[x, y], EMBER[2], 0.16) + (255,)
    # crystal chips along each arm
    for (x, y) in ((7, 1), (8, 13), (1, 8), (13, 7)):
        px[x, y] = EMBER[6] + (255,)
    bevel(img, up=1.15, down=0.75)
    save(img, 'blocks', 'ember_inlay_2')

    # the test-only star inlay: silver channel, star dust, a small star at the crossing
    img = stone(25, lo=0.05, hi=0.66, pal=[mix(c, (40, 50, 90), 0.3) for c in STONE])

    def node3(px):
        plate(px, SILVER, (5, 5, 10, 10))
        for (x, y) in ((7, 6), (8, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9)):
            px[x, y] = STAR[3] + (255,)
        for (x, y) in ((7, 7), (8, 7), (7, 8), (8, 8)):
            px[x, y] = STAR[5] + (255,)
        px[7, 7] = WHITE + (255,)
    channel_cross(img, SILVER, star_dust, 26, node3)
    bevel(img, up=1.15, down=0.75)
    save(img, 'blocks', 'test_star_inlay')


JOINTS = {
    'joint_starmetal': [(12, 16, 52), (26, 36, 104), (44, 64, 164), (72, 104, 216), (130, 162, 248), (214, 226, 255)],
    'joint_astralite': [(70, 84, 130), (108, 126, 186), (148, 170, 230), (186, 204, 246), (218, 228, 255), (250, 252, 255)],
    'joint_nova': [(66, 12, 54), (124, 26, 104), (192, 52, 162), (236, 102, 206), (255, 166, 232), (255, 230, 250)],
    'joint_cosmic_sunsteel': [(104, 70, 26), (170, 122, 46), (222, 182, 84), (246, 220, 144), (255, 242, 206),
                              (255, 255, 244)],
}


def joints():
    """Ring joints: a domed metal stud where the channels of the ring meet, its stubs rimmed in the same metal."""
    for i, (name, pal) in enumerate(JOINTS.items()):
        img = stone(31 + i, lo=0.05, hi=0.66)
        px = img.load()
        channel_cross(img, pal, lambda x, y, rnd: step(STONE, 0.05 + rnd.random() * 0.2), 40 + i)
        for y in range(16):
            for x in range(16):
                dx, dy = x + 0.5 - 8, y + 0.5 - 8
                d = max(abs(dx), abs(dy)) * 0.62 + math.hypot(dx, dy) * 0.45  # a rounded octagon
                if d <= 5.2:
                    if d > 4.1:
                        t = 0.35 + 0.35 * facing(x + 0.5, y + 0.5, 8, 8)  # the rim
                    else:
                        # a dome: bright towards the light, a darker crescent opposite it
                        lx, ly = (dx + 1.4) / 4.1, (dy + 1.4) / 4.1
                        t = 0.95 - 0.5 * math.hypot(lx, ly)
                        if d > 3.2:
                            t -= 0.12
                    px[x, y] = step(pal, t) + (255,)
                elif d <= 5.9:
                    px[x, y] = shade(px[x, y], 0.55) + (255,)
        px[6, 6] = WHITE + (255,)
        if name == 'joint_starmetal':
            for (x, y) in ((8, 9), (9, 8)):
                px[x, y] = pal[5] + (255,)
        elif name == 'joint_nova':
            for (x, y) in ((7, 8), (8, 7), (8, 8)):
                px[x, y] = pal[5] + (255,)
            sparkle(px, 8, 8, arm=pal[4])
        elif name == 'joint_cosmic_sunsteel':
            sparkle(px, 9, 9, arm=pal[4])
            for (x, y, big) in ((2, 2, True), (13, 13, True), (13, 2, False), (2, 13, False)):
                sparkle(px, x, y, arm=pal[3], big=big)
        bevel(img, up=1.15, down=0.75)
        save(img, 'blocks', name)


# ---------------------------------------------------------------- focus plinth and hatch

def focus_plinth():
    """A short archaic pedestal (the block is 10 wide and 12 tall: its faces show x 3-12, y 4-15 of the side and
    x 3-12, y 3-12 of the top). A copper band round it, a blue star mark on top."""
    img = stone(51, split=True)
    px = img.load()
    for y in range(16):
        for x in range(16):
            if y <= 6:  # the cap, a lighter dressed slab
                px[x, y] = shade(px[x, y], 1.18) + (255,)
    for x in range(16):
        px[x, 4] = shade(px[x, 4], 1.25) + (255,)
        px[x, 6] = shade(px[x, 6], 0.7) + (255,)
        px[x, 7] = step(COPPER, 0.85) + (255,)
        px[x, 8] = step(COPPER, 0.55) + (255,)
        px[x, 9] = step(COPPER, 0.2) + (255,)
        px[x, 10] = shade(px[x, 10], 0.65) + (255,)
        px[x, 13] = shade(px[x, 13], 1.2) + (255,)
        px[x, 14] = shade(px[x, 14], 0.95) + (255,)
        px[x, 15] = shade(px[x, 15], 0.6) + (255,)
    for x in (5, 10):  # rivets on the band
        px[x, 8] = step(COPPER, 0.99) + (255,)
    px[7, 8], px[8, 8] = EMBER[4] + (255,), STAR[4] + (255,)
    for x in range(3, 13):  # fluting on the shaft
        if x in (5, 10):
            for y in (11, 12):
                px[x, y] = shade(px[x, y], 0.7) + (255,)
    for y in range(4, 16):
        px[3, y] = shade(px[3, y], 1.15) + (255,)
        px[12, y] = shade(px[12, y], 0.72) + (255,)
    save(img, 'blocks', 'focus_plinth')

    img = stone(52, split=True)
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = shade(px[x, y], 1.12) + (255,)
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if abs(d - 3.9) < 0.6:
                px[x, y] = step(COPPER, 0.5 + 0.4 * facing(x + 0.5, y + 0.5, 8, 8)) + (255,)
            elif d < 3.3:
                px[x, y] = mix(px[x, y], STAR[1], 0.55) + (255,)
    for (x, y) in ((7, 5), (8, 5), (7, 10), (8, 10), (5, 7), (5, 8), (10, 7), (10, 8)):
        px[x, y] = STAR[4] + (255,)
    for (x, y) in ((7, 6), (8, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9)):
        px[x, y] = STAR[5] + (255,)
    for (x, y) in ((7, 7), (8, 7), (7, 8), (8, 8)):
        px[x, y] = STAR[6] + (255,)
    px[7, 7] = WHITE + (255,)
    bevel(img, (3, 3, 12, 12))
    save(img, 'blocks', 'focus_plinth_top')


def casing(seed):
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            px[x, y] = step(STEEL, 0.62 + (rnd.random() - 0.5) * 0.14) + (255,)
    bevel(img, up=1.3, down=0.55)
    bevel(img, (1, 1, 14, 14), up=0.8, down=1.12)
    return img


def quint_glass(px, cx, cy, r):
    """A round window onto swirling Quintessence."""
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if d <= r:
                v = qfield(x, y + 5, 0.25)
                px[x, y] = qcolour(v) + (255,)
    px[int(cx - r * 0.5), int(cy - r * 0.5)] = WHITE + (255,)


def hatch():
    """A GregTech-style hatch: a steel casing, a bolted port onto the Quintessence, ember and star trim lines."""
    img = casing(61)
    px = img.load()
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            d = max(abs(dx), abs(dy))
            if d <= 4.5 and not (abs(dx) > 3.6 and abs(dy) > 3.6):
                px[x, y] = step(STEEL, 0.15 if d > 3.5 else 0.05) + (255,)
    quint_glass(px, 8, 8, 3.2)
    bevel(img, (4, 4, 11, 11), up=0.7, down=1.3)
    for y in range(4, 12):
        px[2, y] = step(EMBER, 0.62 if 5 <= y <= 10 else 0.3) + (255,)
        px[13, y] = step(STAR, 0.7 if 5 <= y <= 10 else 0.45) + (255,)
    for (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
        px[x, y] = STEEL[5] + (255,)
        px[x + 1, y + 1] = STEEL[1] + (255,)
    save(img, 'blocks', 'confluence_hatch')

    img = casing(62)
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if d <= 5.3:
                px[x, y] = step(STEEL, 0.55 + 0.35 * facing(x + 0.5, y + 0.5, 8, 8)) + (255,)
            if d <= 3.9:
                px[x, y] = step(STEEL, 0.08) + (255,)
    quint_glass(px, 8, 8, 2.9)
    for (x, y) in ((7, 3), (12, 7), (8, 12), (3, 8)):
        px[x, y] = STEEL[5] + (255,)
    for y in range(3, 13):
        px[1, y] = step(EMBER, 0.62 if 4 <= y <= 11 else 0.3) + (255,)
        px[14, y] = step(STAR, 0.7 if 4 <= y <= 11 else 0.45) + (255,)
    save(img, 'blocks', 'confluence_hatch_top')


# ---------------------------------------------------------------- Quintessence

def qfield(x, y, t, flow=False):
    """A swirl that tiles over 16 pixels and loops as t runs 0..1: below 0 is the blue essence, above 0 the gold."""
    T = 2 * math.pi * t
    k = 2 * math.pi / 16
    if flow:
        y = y - 16 * t  # one full tile of fall per loop
        wx = x + 1.3 * math.sin(k * y + T) + 0.6 * math.sin(k * 2 * y - T)
        wy = y + 0.8 * math.sin(k * x)
        return 0.62 * math.sin(k * 2 * wx + 0.6 * math.sin(k * wy)) + 0.38 * math.sin(k * (wx + 2 * wy) + T)
    wx = x + 1.8 * math.sin(k * y + T) + 0.7 * math.sin(k * 2 * (x + y) - T)
    wy = y + 1.8 * math.cos(k * x - T) + 0.7 * math.cos(k * 2 * (x - y) + 2 * T)
    return 0.55 * math.sin(k * wx + T) * math.cos(k * wy) + 0.45 * math.sin(k * (wx + wy) - T)


def qcolour(v):
    """Gold above 0, blue below, a pale bright seam where the two meet."""
    if abs(v) < 0.09:
        return (255, 246, 214)
    if v > 0:
        return step(GOLDQ[::-1], (v - 0.09) / 0.7)
    return step(BLUEQ[::-1], (-v - 0.09) / 0.7)


def quintessence_fluids():
    for name, frames, flow in (('quintessence_still', 16, False), ('quintessence_flow', 32, True)):
        strip = Image.new('RGBA', (16, 16 * frames))
        px = strip.load()
        rnd = random.Random(71 if not flow else 72)
        motes = [(rnd.randrange(16), rnd.randrange(16), rnd.random()) for _ in range(5)]
        for f in range(frames):
            t = f / frames
            for y in range(16):
                for x in range(16):
                    px[x, f * 16 + y] = qcolour(qfield(x + 0.5, y + 0.5, t, flow)) + (255,)
            for (mx, my, ph) in motes:
                if flow:
                    my = int(my + 16 * t) % 16
                b = math.sin(2 * math.pi * (t * 2 + ph))
                if b > 0.3:
                    y0 = f * 16 + my
                    px[mx, y0] = mix(px[mx, y0], WHITE, 0.4 + 0.6 * b) + (255,)
        save(strip, 'blocks', name)
        save_mcmeta('blocks', name, 2)


def quintessence_cluster():
    """A storage block of grown Quintessence: flat crystal facets, gold and blue, each lit along its top and left
    edge and shadowed along the others. The facets wrap round the edges, so a wall of clusters tiles."""
    rnd = random.Random(81)
    seeds = [(1.5, 2.5), (8.5, 1.0), (13.5, 4.5), (4.0, 8.0), (10.0, 8.5), (2.0, 13.5), (7.5, 13.0), (13.5, 12.5),
             (6.5, 5.0)]
    fam = [GOLDQ, BLUEQ, GOLDQ, BLUEQ, GOLDQ, GOLDQ, BLUEQ, BLUEQ, BLUEQ]
    lum = [rnd.uniform(0.3, 0.62) for _ in seeds]

    def owner(x, y):
        best, bd = 0, 1e9
        for i, (sx, sy) in enumerate(seeds):
            dx = min(abs(x - sx), 16 - abs(x - sx))
            dy = min(abs(y - sy), 16 - abs(y - sy))
            d = dx * dx * 1.0 + dy * dy * 1.3
            if d < bd:
                best, bd = i, d
        return best

    own = {(x, y): owner(x + 0.5, y + 0.5) for y in range(16) for x in range(16)}
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            i = own[(x, y)]
            sx, sy = seeds[i]
            dx = ((x + 0.5 - sx + 8) % 16) - 8
            dy = ((y + 0.5 - sy + 8) % 16) - 8
            t = lum[i] - 0.05 * (dx + dy)  # each facet catches the light on its upper left
            if own[(x, (y - 1) % 16)] != i or own[((x - 1) % 16, y)] != i:
                t = 0.97 if fam[i] is GOLDQ else 0.9
            elif own[(x, (y + 1) % 16)] != i or own[((x + 1) % 16, y)] != i:
                t -= 0.3
            px[x, y] = step(fam[i], t) + (255,)
    for (x, y) in ((2, 3), (11, 2), (7, 13), (13, 9)):
        sparkle(px, x, y, arm=(255, 236, 190))
    save(img, 'blocks', 'quintessence_cluster')


# ---------------------------------------------------------------- items: Quintessence and wards

def grid_image(rows, palette):
    img = blank()
    px = img.load()
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row)
        for x, c in enumerate(row):
            if c != '.':
                px[x, y] = palette[c] + (255,)
    return img


def quintessence_bucket():
    rows = [
        "................",
        ".....kkkkkk.....",
        "...kk......kk...",
        "..kkkkkkkkkkkk..",
        ".kLQQqWWbBBbbmk.",
        ".kLqQqqWbbBbbmk.",
        ".kLgqqWbbbBbbmk.",
        ".kkLLllmmmmmdkk.",
        "..kLllmmmmmmdk..",
        "..kLlmmmmmmddk..",
        "..kDLDDDDDDLDk..",
        "...kLmmmmmmdk...",
        "...kLlmmmmddk...",
        "...kLmmmmmddk...",
        "....kkkkkkkk....",
        "................",
        "................",
    ]
    pal = {'k': (34, 34, 42), 'L': (228, 230, 236), 'l': (196, 198, 208), 'm': (158, 160, 170), 'd': (112, 114, 124),
           'D': (82, 84, 94), 'Q': GOLDQ[4], 'q': GOLDQ[3], 'g': GOLDQ[2], 'W': (255, 246, 214), 'B': BLUEQ[3],
           'b': BLUEQ[2]}
    save(grid_image(rows, pal), 'items', 'quintessence_bucket')


def quintessence_crystal():
    """A brilliant-cut gem: a glowing gold table in a ring of blue facets."""
    img = blank()
    px = img.load()
    normals = [(math.cos(math.pi / 8 + k * math.pi / 4), math.sin(math.pi / 8 + k * math.pi / 4)) for k in range(8)]
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            r = max(dx * nx + dy * ny for nx, ny in normals)
            if r > 6.6:
                continue
            if r <= 2.8:
                t = 0.98 - math.hypot(dx + 0.8, dy + 0.8) * 0.2
                px[x, y] = step(GOLDQ, t) + (255,)
                continue
            a = math.atan2(dy, dx)
            sector = int(((a + math.pi) / (2 * math.pi)) * 8) % 8
            mid = -math.pi + (sector + 0.5) * math.pi / 4
            lit = math.cos(mid) * LIGHT[0] + math.sin(mid) * LIGHT[1]
            t = 0.5 + 0.4 * lit + (0.2 if sector % 2 else 0.0)
            if r > 5.6:
                t -= 0.22
            px[x, y] = step(BLUEQ, t) + (255,)
    outline(img, (12, 14, 50))
    px[6, 6] = WHITE + (255,)
    px[4, 5] = STAR[6] + (255,)
    for (x, y) in ((7, 9), (9, 7)):
        px[x, y] = GOLDQ[2] + (255,)
    save(img, 'items', 'quintessence_crystal')


def cold_star_shard():
    """A shard of a fallen cold star, pale icy blue, still set in a lump of grey stone."""
    img = blank()
    d = ImageDraw.Draw(img)
    ice = [(70, 104, 150), (120, 162, 206), (176, 212, 240), (226, 242, 255)]
    # the star point, sharp, leaning up and right
    d.polygon([(10, 0), (12, 6), (15, 8), (11, 10), (7, 11), (6, 6)], fill=ice[1] + (255,))
    d.polygon([(10, 0), (11, 6), (7, 9), (6, 6)], fill=ice[2] + (255,))
    d.line([(10, 1), (9, 7)], fill=ice[3] + (255,))
    d.polygon([(11, 6), (15, 8), (11, 10)], fill=ice[0] + (255,))
    # the stone it is set in
    rock = [(1, 10), (3, 7), (7, 8), (10, 9), (13, 11), (12, 14), (7, 15), (2, 14)]
    d.polygon(rock, fill=(118, 118, 124, 255))
    px = img.load()
    rnd = random.Random(91)
    for y in range(16):
        for x in range(16):
            if px[x, y][:3] == (118, 118, 124):
                t = 0.55 - (y - 7) * 0.05 + (rnd.random() - 0.5) * 0.2 - (x - 6) * 0.02
                px[x, y] = step([(58, 58, 64), (84, 84, 92), (112, 112, 120), (140, 140, 148), (170, 170, 176)], t) + (255,)
    for (x, y) in ((4, 12), (9, 13)):
        px[x, y] = ice[2] + (255,)
    outline(img, (26, 28, 40))
    px[10, 2] = WHITE + (255,)
    sparkle(px, 13, 3, arm=ice[2])
    save(img, 'items', 'cold_star_shard')


def shield_mask():
    half = {3: 5.5, 4: 6, 5: 6, 6: 6, 7: 6, 8: 6, 9: 5.6, 10: 5, 11: 4.2, 12: 3.2, 13: 2.1, 14: 1}
    m = set()
    for y, w in half.items():
        for x in range(16):
            if abs(x + 0.5 - 8) <= w:
                m.add((x, y))
    return m


def ward_focus():
    """A small shield-shaped amulet on a loop: copper rim, a warm and a cool half, a blue gem at its heart."""
    img = blank()
    px = img.load()
    m = shield_mask()
    dep = layers(m)
    for (x, y), dd in dep.items():
        if dd == 1:
            px[x, y] = COPPER[0] + (255,)
        elif dd == 2:
            px[x, y] = step(COPPER, 0.6 + 0.35 * facing(x + 0.5, y + 0.5, 8, 8.5)) + (255,)
        else:
            base = (64, 30, 18) if x < 8 else (22, 28, 70)
            px[x, y] = shade(base, 1.25 if dd == 3 and (y <= 5 or x <= 4) else 1.0) + (255,)
    for (x, y) in ((7, 3), (8, 3)):
        px[x, y] = COPPER[5] + (255,)
    gem = {(7, 6): 5, (8, 6): 4, (6, 7): 5, (7, 7): 6, (8, 7): 4, (9, 7): 3, (6, 8): 4, (7, 8): 4, (8, 8): 3,
           (9, 8): 2, (7, 9): 3, (8, 9): 2}
    for (x, y), i in gem.items():
        px[x, y] = STAR[i] + (255,)
    for (x, y) in ((7, 5), (8, 5), (5, 7), (5, 8), (10, 7), (10, 8), (7, 10), (8, 10)):
        px[x, y] = COPPER[3] + (255,)
    # the loop for the cord
    for (x, y, c) in ((7, 0, 4), (8, 0, 3), (6, 1, 4), (9, 1, 2), (7, 2, 3), (8, 2, 2)):
        px[x, y] = COPPER[c] + (255,)
    px[3, 4] = EMBER[4] + (255,)
    px[12, 4] = STAR[5] + (255,)
    save(img, 'items', 'ward_focus')


# ---------------------------------------------------------------- items: Heartstones

TIERS = [
    ('lv', (152, 152, 160)), ('mv', (226, 136, 64)), ('hv', (238, 210, 64)), ('ev', (110, 132, 168)),
    ('iv', (210, 214, 224)), ('luv', (238, 128, 190)), ('zpm', (64, 212, 222)), ('uv', (72, 200, 92)),
    ('uhv', (222, 52, 52)), ('uev', (150, 72, 222)), ('uiv', (34, 120, 62)), ('umv', (232, 64, 172)),
    ('uxv', (255, 176, 255)),
]

SPARKS = [(13, 2, False), (2, 13, False), (1, 3, False), (14, 12, False), (12, 14, True), (3, 1, True),
          (14, 6, False), (1, 9, False), (8, 0, False), (15, 15, True), (0, 0, False), (6, 15, False)]


HEART = [
    "................",
    "................",
    "...xxxx..xxxx...",
    "..xxxxx..xxxxx..",
    ".xxxxxxxxxxxxxx.",
    ".xxxxxxxxxxxxxx.",
    ".xxxxxxxxxxxxxx.",
    ".xxxxxxxxxxxxxx.",
    "..xxxxxxxxxxxx..",
    "...xxxxxxxxxx...",
    "....xxxxxxxx....",
    ".....xxxxxx.....",
    "......xxxx......",
    ".......xx.......",
    "................",
    "................",
]


def heart_mask():
    return {(x, y) for y, row in enumerate(HEART) for x, c in enumerate(row) if c == 'x'}


def heartstones():
    """One gem heart for every age, ember on its left half and starlight on its right, in a setting tinted with
    the age's GregTech colour. The later the age, the more it sparkles."""
    m = heart_mask()
    dep = layers(m)
    for ti, (age, col) in enumerate(TIERS):
        setting = [shade(col, 0.32), shade(col, 0.55), shade(col, 0.8), col, mix(col, WHITE, 0.45),
                   mix(col, WHITE, 0.8)]
        img = blank()
        px = img.load()
        for (x, y), dd in dep.items():
            if dd == 1:
                px[x, y] = setting[0] + (255,)
            elif dd == 2:
                px[x, y] = step(setting, 0.6 + 0.4 * facing(x + 0.5, y + 0.5, 8, 7)) + (255,)
            else:
                pal = EMBER if x < 8 else STAR
                dx, dy = x + 0.5 - 8, y + 0.5 - 7.8
                a = math.atan2(dy, dx)
                sector = int(((a + math.pi) / (2 * math.pi)) * 6) % 6
                t = 0.42 + 0.1 * (sector % 3) + 0.25 * facing(x + 0.5, y + 0.5, 8, 7.8)
                if dd >= 5:
                    t += 0.2
                if dd == 3:
                    t -= 0.08
                px[x, y] = step(pal, t) + (255,)
        px[4, 4] = WHITE + (255,)
        px[10, 4] = STAR[6] + (255,)
        # the seam where the arts meet, a fused bright line
        for y in range(5, 12):
            if (7, y) in dep and dep[(7, y)] >= 3:
                px[7, y] = mix(px[7, y], GOLDQ[4], 0.5) + (255,)
                px[8, y] = mix(px[8, y], BLUEQ[4], 0.45) + (255,)
        n = ti  # LV none, UXV twelve
        for (x, y, big) in SPARKS[:n]:
            sparkle(px, x, y, arm=mix(col, WHITE, 0.5), big=big and ti >= 8)
        if ti >= 10:
            sparkle(px, 8, 8, arm=mix(col, WHITE, 0.6))
        save(img, 'items', 'heartstone_' + age)


# ---------------------------------------------------------------- items: rite sigils

ACCENT = {
    'g': (255, 196, 84), 'G': (255, 238, 170), 'u': (120, 164, 255), 'U': (200, 220, 255), 'w': (255, 255, 246),
    'o': (255, 120, 28), 'y': (255, 222, 96), 'r': (214, 50, 60), 'R': (255, 120, 130), 'l': (122, 206, 82),
    'L': (56, 136, 54), 'e': (148, 98, 58), 'E': (196, 146, 96), 's': (150, 150, 162), 'c': (90, 230, 230),
    'k': (14, 10, 16), 'p': (255, 150, 200), 'D': (98, 60, 34), 'Y': (255, 250, 214),
}


def grid(rows):
    out = {}
    for y, row in enumerate(rows):
        assert len(row) == 10, (row, len(row))
        for x, c in enumerate(row):
            if c != '.':
                out[(x, y)] = c
    return out


def g_rings(spec):
    """Circles in a 10x10 glyph: spec is a list of (cx, cy, r, char); later rings draw over earlier ones."""
    out = {}
    for y in range(10):
        for x in range(10):
            for (cx, cy, r, c) in spec:
                if abs(math.hypot(x + 0.5 - cx, y + 0.5 - cy) - r) < 0.62:
                    out[(x, y)] = c
    return out


def g_link():
    out = {}
    for y in range(10):
        for x in range(10):
            a = abs(math.hypot(x + 0.5 - 3.6, y + 0.5 - 5) - 2.7) < 0.7
            b = abs(math.hypot(x + 0.5 - 6.4, y + 0.5 - 5) - 2.7) < 0.7
            if a and b:
                out[(x, y)] = 'g' if y < 5 else 'u'  # over and under where they cross
            elif a:
                out[(x, y)] = 'g'
            elif b:
                out[(x, y)] = 'u'
    return out


def g_hammer():
    """A smith's hammer at a slant, head up and right, sparks flying off where it strikes."""
    out = {}
    r2 = math.sqrt(2)
    for y in range(10):
        for x in range(10):
            px_, py_ = x + 0.5, y + 0.5
            u = ((px_ - 6.3) + (py_ - 3.7)) / r2
            v = ((px_ - 6.3) - (py_ - 3.7)) / r2
            if abs(u) <= 3.3 and abs(v) <= 1.3:
                out[(x, y)] = 'w' if abs(u) > 2.4 else '#'
                continue
            hu = ((px_ - 1.5) + (py_ - 8.5)) / r2
            t = ((px_ - 1.5) - (py_ - 8.5)) / r2
            if abs(hu) <= 0.72 and -0.2 <= t <= 6.0:
                out[(x, y)] = 'E' if hu < 0 else 'e'
    for (x, y, c) in ((8, 7, 'y'), (7, 8, 'o'), (9, 6, 'o'), (6, 9, 'y')):
        out[(x, y)] = c
    return out


def g_stillness():
    out = {}
    for y in range(10):
        for x in range(10):
            d = math.hypot(x + 0.5 - 5, y + 0.5 - 5)
            a = math.degrees(math.atan2(y + 0.5 - 5, x + 0.5 - 5))
            if abs(d - 4.1) < 0.6 and not (-80 < a < -20):
                out[(x, y)] = '#'
    for y in range(3, 7):
        for x in (3, 6):
            out[(x, y)] = 'U'
            out[(x + 1, y)] = 'U'
    out[(6, 1)] = 'w'
    return out


def g_eventide():
    out = {}
    for y in range(10):
        for x in range(10):
            inner = math.hypot(x + 0.5 - 5.0, y + 0.5 - 5.0) <= 4.3
            bite = math.hypot(x + 0.5 - 6.9, y + 0.5 - 4.0) <= 3.6
            if inner and not bite:
                out[(x, y)] = 'U' if x < 3 else '#'
    for (x, y, c) in ((5, 4, 'g'), (6, 3, 'g'), (7, 3, 'g'), (8, 4, 'g'), (6, 5, 'g'), (7, 5, 'g'), (6, 4, 'w'),
                      (7, 4, 'k')):
        out[(x, y)] = c
    return out


GLYPHS = {
    'fusion': grid([
        "..........",
        "..gg..uu..",
        ".ggg..uuu.",
        ".ggg..uuu.",
        "gggGwwUuuu",
        "gggGwwUuuu",
        ".ggg..uuu.",
        ".ggg..uuu.",
        "..gg..uu..",
        "..........",
    ]),
    'hearthward': grid([
        "..........",
        ".########.",
        ".#......#.",
        ".#...o..#.",
        ".#..oo..#.",
        ".#..ooo.#.",
        ".#.oyyo.#.",
        "..#oyyo#..",
        "...#oo#...",
        "....##....",
    ]),
    'tempering': g_hammer(),
    'greening': grid([
        "..........",
        "......ll..",
        "..L..llll.",
        ".LLL.lll..",
        ".LLLLLl...",
        "..LL.L....",
        ".....L....",
        "....L.....",
        ".eeeeeeee.",
        "..EEEEEE..",
    ]),
    'lodestar': grid([
        "....yy....",
        "...yYYy...",
        "....yy....",
        ".rr....uu.",
        ".RR....UU.",
        ".ss....ss.",
        ".sss..sss.",
        "..ssssss..",
        "...ssss...",
        "..........",
    ]),
    'kindling': grid([
        "..........",
        ".....o....",
        "....oo....",
        "....oyo...",
        ".o..oyo.o.",
        "oo.oyyooo.",
        "oyo.oo.oyo",
        ".o......o.",
        ".eeeeeeee.",
        "..........",
    ]),
    'veinsight': grid([
        "..........",
        "...####...",
        ".##.uu.##.",
        "#..ukku..#",
        ".##.uu.##.",
        "...####...",
        "..........",
        ".g..gg..o.",
        "..gg..gg..",
        "...o..g...",
    ]),
    'confluence_link': g_link(),
    'stillness': g_stillness(),
    'sanctuary': grid([
        "..........",
        ".rrr..rrr.",
        "rRrrrrrrrr",
        "rRrr##rrrr",
        "rr######rr",
        ".r######r.",
        "..rr##rr..",
        "...r##r...",
        "....rr....",
        "..........",
    ]),
    'earthshaping': grid([
        "..........",
        ".......ll.",
        ".......ee.",
        ".....llEe.",
        ".....eeee.",
        "...llEeee.",
        "...eeeeee.",
        ".llEeeeee.",
        ".eeeeeeee.",
        "..........",
    ]),
    'biome_shaping': grid([
        "...uuuu...",
        ".uu.uu.u..",
        ".u..uu..u.",
        "uuuuuuuuu.",
        "u...uu..u.",
        ".u..uu.ll.",
        ".uu.uu.lll",
        "...uuuLlll",
        "......Lll.",
        ".....L....",
    ]),
    'eventide_watch': g_eventide(),
    'ore_seeding': grid([
        "..........",
        ".g..Ee..u.",
        "...EEee...",
        "...Eeee.c.",
        "..EEeeeD..",
        "r.EeeeeD..",
        "..EeeeeD.g",
        "...eeeD...",
        ".u..DD..r.",
        "..........",
    ]),
    'confluence_field': g_rings([(5, 5, 4.2, '#'), (5, 5, 2.4, 'g'), (5, 5, 0.55, 'w')]),
    'calling': grid([
        "..........",
        "...####...",
        "..######..",
        ".########.",
        ".#kk##kk#.",
        ".#kk##kk#.",
        ".###kk###.",
        "..######..",
        "..#.##.#..",
        "..........",
    ]),
    'worldbridge': grid([
        "..........",
        ".###..###.",
        "#...##...#",
        "#.l.##.u.#",
        "#...##...#",
        ".###..###.",
        "..........",
        "..######..",
        ".#......#.",
        "..........",
    ]),
    'ascension': grid([
        "....##....",
        "...####...",
        "..#.##.#..",
        ".#..##..#.",
        "....##....",
        ".##.##.##.",
        "#..####..#",
        "....##....",
        "...#ww#...",
        "..........",
    ]),
}


def sigils():
    """Rite sigils: a disc, copper on its ember half and silver on its star half, a glyph for each rite set in its
    recessed face (tinted warm on the left and cool on the right)."""
    for name, glyph in GLYPHS.items():
        img = blank()
        px = img.load()
        field = set()
        for y in range(16):
            for x in range(16):
                dx, dy = x + 0.5 - 8, y + 0.5 - 8
                d = math.hypot(dx, dy)
                if d > 7.6:
                    continue
                pal = COPPER if x < 8 else SILVER
                f = facing(x + 0.5, y + 0.5, 8, 8)
                if d > 6.75:
                    px[x, y] = pal[0] + (255,)
                elif d > 6.0:
                    px[x, y] = step(pal, 0.58 + 0.4 * f) + (255,)
                elif d > 5.25:
                    px[x, y] = step(pal, 0.4 - 0.35 * f) + (255,)
                else:
                    base = (58, 32, 22) if x < 8 else (22, 26, 62)
                    px[x, y] = shade(base, 0.78 if f > 0.3 and d > 3.8 else 1.0) + (255,)
                    field.add((x, y))
        for (x, y), c in glyph.items():
            p = (x + 3, y + 3)
            if p not in field:
                continue
            col = two_tone(p[0], WARM_WHITE, COOL_WHITE) if c == '#' else ACCENT[c]
            px[p] = col + (255,)
        for (x, y), c in glyph.items():  # a cut shadow under and right of each stroke
            q = (x + 4, y + 4)
            if q in field and (x + 1, y + 1) not in glyph:
                px[q] = shade(px[q], 0.55) + (255,)
        for (x, y, col) in ((7, 1, DAWN[6]), (8, 1, STAR[5]), (7, 14, DAWN[4]), (8, 14, STAR[4])):
            px[x, y] = col + (255,)
        save(img, 'items', 'sigil_' + name)


# ---------------------------------------------------------------- items: foci

def focus_frame():
    """The foci's shared frame: an octagon of Dawnstone with a rock-crystal point on its crown. Returns the image and
    the set of pixels inside the frame."""
    img = blank()
    px = img.load()
    m = set()
    for y in range(1, 15):
        for x in range(1, 15):
            if min(x - 1, 14 - x) + min(y - 1, 14 - y) >= 2:
                m.add((x, y))
    dep = layers(m)
    inner = set()
    for (x, y), dd in dep.items():
        if dd == 1:
            px[x, y] = DAWN[0] + (255,)
        elif dd == 2:
            px[x, y] = step(DAWN, 0.62 + 0.4 * facing(x + 0.5, y + 0.5, 8, 8)) + (255,)
        else:
            inner.add((x, y))
            px[x, y] = shade((40, 26, 34), 0.8 if dd == 3 and (x < 8 or y < 8) else 1.0) + (255,)
    # the rock-crystal accent: a small pointed stone set into the crown of the frame
    crystal = {(7, 0): (240, 248, 255), (8, 0): (196, 218, 242), (6, 1): (214, 232, 250), (7, 1): (255, 255, 255),
               (8, 1): (176, 204, 236), (9, 1): (130, 160, 204), (7, 2): (190, 215, 240), (8, 2): (140, 172, 214)}
    for p, c in crystal.items():
        px[p] = c + (255,)
    for p in ((6, 0), (9, 0), (5, 1), (10, 1)):
        px[p] = DAWN[0] + (255,)
    return img, inner


FOCUS_GLYPHS = {
    'shaping': grid([
        "..........",
        "......ee..",
        ".....eE...",
        "....eE....",
        "...ss.....",
        "..sUss....",
        ".sUsss....",
        ".ssss.....",
        "..ss......",
        "..........",
    ]),
    'biome': grid([
        "..........",
        "......lll.",
        "....lllll.",
        "...llLlll.",
        "..lllLll..",
        "..llLll...",
        "..lLll....",
        "..Lll.....",
        ".L........",
        "..........",
    ]),
    'link': g_link(),
    'ore_seed': grid([
        "..........",
        "..........",
        "...ssss...",
        "..sgssUs..",
        ".ssssrsss.",
        ".suss.sgs.",
        ".ssgsssss.",
        "..sssss...",
        "..........",
        "..........",
    ]),
}


def foci():
    """Rite foci in their shared Dawnstone frame: a soul lens, and four glyph plates."""
    img, inner = focus_frame()
    px = img.load()
    # the soul lens: pale glass with a faint ghost drifting in it
    for (x, y) in inner:
        px[x, y] = (176, 214, 232, 120) if (x + y) % 7 else (200, 230, 244, 140)
    ghost = grid([
        "..........",
        "..........",
        "....##....",
        "...####...",
        "...#kk#...",
        "...####...",
        "..#####...",
        "..####.#..",
        "..#.#.#...",
        "..........",
    ])
    for (x, y), c in ghost.items():
        p = (x + 3, y + 3)
        if p in inner:
            px[p] = ((50, 80, 104, 170) if c == 'k' else (236, 250, 255, 165))
    for p in ((4, 5), (4, 6), (5, 4), (11, 11)):
        if p in inner:
            px[p] = (255, 255, 255, 220)
    save(img, 'items', 'focus_soul_lens')
    for name, glyph in FOCUS_GLYPHS.items():
        img, inner = focus_frame()
        px = img.load()
        for (x, y), c in glyph.items():
            p = (x + 3, y + 3)
            if p in inner:
                px[p] = (two_tone(p[0], WARM_WHITE, COOL_WHITE) if c == '#' else ACCENT[c]) + (255,)
        if name == 'ore_seed':
            for (x, y) in ((5, 7), (10, 8), (6, 9)):
                if px[x, y][:3] == ACCENT['s']:
                    px[x, y] = (110, 110, 122, 255)
        save(img, 'items', 'focus_' + name)


# ---------------------------------------------------------------- preview

def preview(paths, strips):
    from PIL import ImageFont
    font = ImageFont.load_default()
    scale, cols = 6, 10
    cell, label_h = 16 * scale + 8, 26
    per_row, fscale = 16, 4
    fcell = 16 * fscale + 4
    rows = (len(paths) + cols - 1) // cols
    strip_imgs = [(p, Image.open(p).convert('RGBA')) for p in strips]
    strip_h = sum(14 + ((im.size[1] // 16 + per_row - 1) // per_row) * fcell + 6 for _, im in strip_imgs)
    width = max(cols * cell, per_row * fcell) + 8
    sheet = Image.new('RGBA', (width, 8 + rows * (cell + label_h) + strip_h + 4), (40, 40, 48, 255))
    d = ImageDraw.Draw(sheet)
    for i, p in enumerate(paths):
        t = Image.open(p).convert('RGBA').crop((0, 0, 16, 16)).resize((16 * scale, 16 * scale), Image.NEAREST)
        x, y = 8 + (i % cols) * cell, 8 + (i // cols) * (cell + label_h)
        sheet.alpha_composite(t, (x, y))
        name = os.path.basename(p)[:-4]
        for k in range(0, min(len(name), 32), 16):
            d.text((x, y + 16 * scale + 1 + k // 16 * 11), name[k:k + 16], fill=(200, 200, 210, 255), font=font)
    y0 = 8 + rows * (cell + label_h)
    for p, im in strip_imgs:
        n = im.size[1] // 16
        d.text((8, y0), '%s: %d frames' % (os.path.basename(p)[:-4], n), fill=(200, 200, 210, 255), font=font)
        y0 += 14
        for f in range(n):
            t = im.crop((0, f * 16, 16, f * 16 + 16)).resize((16 * fscale, 16 * fscale), Image.NEAREST)
            sheet.alpha_composite(t, (8 + (f % per_row) * fcell, y0 + (f // per_row) * fcell))
        y0 += ((n + per_row - 1) // per_row) * fcell + 6
    out = os.path.join(ROOT, 'docs', 'confluence', 'textures-preview.png')
    os.makedirs(os.path.dirname(out), exist_ok=True)
    sheet.save(out)
    return out


def main():
    confluence_stone()
    inlays()
    joints()
    focus_plinth()
    hatch()
    quintessence_cluster()
    quintessence_fluids()
    quintessence_bucket()
    quintessence_crystal()
    cold_star_shard()
    ward_focus()
    heartstones()
    sigils()
    foci()
    if '--preview' in sys.argv:
        strips = [p for p in WRITTEN if os.path.basename(p) in ('quintessence_still.png', 'quintessence_flow.png')]
        print('preview:', preview(WRITTEN, strips))
    print(len(WRITTEN), 'textures written to', os.path.join(ASSETS, '{blocks,items}', 'confluence'))


if __name__ == '__main__':
    main()
