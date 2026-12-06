"""Draws Valier Magic 1.5's realm textures (Embers' part) from code. No image is used as input; nothing is copied,
traced or sampled from any other mod. Run from the repo root:

    python -I tools/gen_textures_realm.py [--sheet PATH]

- Realm stone: deep violet-blue stone flecked with starlight; realm soil; realm turf (a glowing moss of gold and
  blue on top, a moss lip over soil on the sides); the riverbed (stone scorched by the ember rivers, orange veins);
  realm bricks (realm stone laid in Dawnstone mortar).
- The Realm Gate: a dark frame in the Confluence colours round a swirl of gold and blue; the Return Gate the same
  with the swirl turned the other way and a pale ring.
- The realm's altars (the Cinder, Forge and Dim wardens', the Heart's, the Heart Lock) and the three Warden Keys.
- The realm's bosses' skins, drawn with Sorcery's boss skin painters (gen_textures_sorcery_confluence.py, loaded as a
  module, its saving pointed at Confluence's folder): the Warden of Cinders on the golem model's layout, the Warden of
  the Forge on the biped's, the Gyre on Sorcery's orb model's.
- The Confluence Engine: Engine Casing (dark spacetime metal, cyan seams), the controller's top (a turning core of
  both arts) and sides (casing with a lit vent), and the Gyre Heart (a storm caught in a sphere).
"""
import importlib.util
import math
import os
import random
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
mix, step, shade = C.mix, C.step, C.shade
DAWN, EMBER, STAR, WHITE = C.DAWN, C.EMBER, C.STAR, C.WHITE
WRITTEN = []


def save(img, kind, name):
    WRITTEN.append(C.save(img, kind, name))


def P(c, a=255):
    return tuple(c[:3]) + (a,)


REALM = [(14, 12, 30), (22, 20, 44), (30, 28, 58), (40, 38, 74), (52, 50, 92), (66, 64, 112), (84, 82, 134)]
SOIL = [(20, 14, 22), (30, 22, 32), (40, 30, 42), (52, 40, 54), (64, 50, 66)]
MOSS = [(10, 40, 46), (16, 62, 66), (26, 88, 88), (44, 120, 112), (80, 160, 140)]
BED = [(26, 14, 12), (38, 22, 18), (50, 30, 24), (62, 38, 30), (76, 48, 38)]


def realm_stone():
    img = C.stone(301, pal=REALM)
    px = img.load()
    rnd = random.Random(302)
    for _ in range(5):
        x, y = rnd.randrange(16), rnd.randrange(16)
        px[x, y] = P(STAR[5] if rnd.random() < 0.6 else DAWN[5])
    save(img, 'blocks', 'realm_stone')
    return img


def realm_soil():
    img = C.stone(311, pal=SOIL, lo=0.1, hi=0.9)
    save(img, 'blocks', 'realm_soil')
    return img


def realm_turf(soil):
    top = Image.new('RGBA', (16, 16))
    px = top.load()
    n = C.fbm(321)
    rnd = random.Random(322)
    for y in range(16):
        for x in range(16):
            px[x, y] = P(step(MOSS, (n(x + 0.5, y + 0.5) - 0.25) / 0.5 + (rnd.random() - 0.5) * 0.2))
    for _ in range(7):
        x, y = rnd.randrange(16), rnd.randrange(16)
        px[x, y] = P(DAWN[5] if rnd.random() < 0.5 else STAR[5])
    save(top, 'blocks', 'realm_turf_top')
    side = soil.copy()
    sp = side.load()
    for x in range(16):
        lip = 3 + int(1.5 + 1.5 * math.sin(x * 1.3))
        for y in range(lip):
            sp[x, y] = P(step(MOSS, 0.9 - y * 0.18))
        if x % 5 == 2:
            sp[x, lip] = P(STAR[4])
    save(side, 'blocks', 'realm_turf')


def realm_bed():
    img = C.stone(331, pal=BED)
    px = img.load()
    # orange veins where the rivers have run
    for x in range(16):
        y = int(7 + 4 * math.sin(x * 0.6) + 2 * math.sin(x * 1.7))
        for dy in (0, 1):
            if 0 <= y + dy < 16:
                px[x, y + dy] = P(EMBER[3] if dy == 0 else EMBER[2])
    save(img, 'blocks', 'realm_bed')


def realm_bricks(stone):
    img = stone.copy()
    px = img.load()
    for y in range(16):
        for x in range(16):
            mortar = y % 8 == 7 or (x + (4 if (y // 8) % 2 else 0)) % 8 == 7
            if mortar:
                px[x, y] = P(step(DAWN, 0.35))
    C.bevel(img, up=1.15, down=0.75)
    save(img, 'blocks', 'realm_bricks')


def gate(name, turn, ring):
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if x <= 1 or x >= 14 or y <= 1 or y >= 14:
                px[x, y] = P(step(C.STEEL, 0.3 if (x + y) % 3 else 0.5))
            else:
                a = math.atan2(y - 7.5, x - 7.5) + turn * r * 0.55
                gold = math.sin(a * 2) > 0
                t = max(0.0, 1 - r / 7.0)
                c = step(C.GOLDQ if gold else C.BLUEQ, 0.25 + 0.7 * t)
                if r < 1.5:
                    c = mix(c, WHITE, 0.7)
                if ring and 5.2 < r < 6.0:
                    c = mix(c, (230, 236, 255), 0.6)
                px[x, y] = P(c)
    # Dawnstone corners
    for (cx, cy) in ((0, 0), (15, 0), (0, 15), (15, 15)):
        px[cx, cy] = P(DAWN[5])
    C.bevel(img, up=1.3, down=0.6)
    save(img, 'blocks', name)


SPACETIME = [(6, 6, 22), (14, 16, 46), (26, 32, 86), (42, 78, 150), (80, 182, 236), (184, 244, 255)]


def casing():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    rnd = random.Random(401)
    for y in range(16):
        for x in range(16):
            px[x, y] = P(step(SPACETIME, 0.12 + rnd.random() * 0.12))
    for i in range(16):
        for (x, y) in ((i, 0), (0, i), (i, 15), (15, i)):
            px[x, y] = P(SPACETIME[3])
    for i in range(3, 13):
        px[i, 7] = px[i, 8] = P(SPACETIME[4] if i % 3 else SPACETIME[5])
    C.bevel(img, up=1.4, down=0.6)
    save(img, 'blocks', 'realm_engine_casing')
    return img


def engine(cas):
    top = cas.copy()
    px = top.load()
    for y in range(2, 14):
        for x in range(2, 14):
            r = math.hypot(x - 7.5, y - 7.5)
            if r > 5.6:
                continue
            # concentric bands round the lens, nothing turning (P2-ARTFIX-10: the old spiral read as a pinwheel)
            gold = int(r * 1.25) % 2 == 0
            c = step(C.GOLDQ if gold else C.BLUEQ, 0.3 + 0.65 * (1 - r / 5.6))
            if r < 1.4:
                c = mix(c, WHITE, 0.75)
            px[x, y] = P(c)
    save(top, 'blocks', 'confluence_engine_top')
    side = cas.copy()
    sp = side.load()
    for y in range(4, 12):
        for x in range(5, 11):
            warm = x < 8
            sp[x, y] = P(step(EMBER if warm else STAR, 0.4 + 0.4 * (1 - abs(y - 7.5) / 4)))
    save(side, 'blocks', 'confluence_engine_side')


def gyre_heart():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r > 6.6:
                continue
            a = math.atan2(y - 7.5, x - 7.5) - r * 0.9
            band = (math.sin(a * 2) + 1) / 2
            c = mix(SPACETIME[2], SPACETIME[5], band * (1 - r / 7))
            if r > 5.8:
                c = SPACETIME[1]
            px[x, y] = P(c)
    px[5, 5] = px[6, 4] = P(WHITE)
    save(img, 'items', 'gyre_heart')


ALTAR_COLOURS = [EMBER, DAWN, STAR, C.GOLDQ, C.SILVER]


def altars(stone):
    for m, pal in enumerate(ALTAR_COLOURS):
        img = stone.copy()
        px = img.load()
        # a carved ring with the altar's own fire in the middle
        for y in range(16):
            for x in range(16):
                r = math.hypot(x - 7.5, y - 7.5)
                if 5.2 < r < 6.4:
                    px[x, y] = P(step(DAWN, 0.5 + 0.3 * (1 if (x + y) % 2 else 0)))
                elif r <= 3.6:
                    px[x, y] = P(step(pal, 0.35 + 0.6 * (1 - r / 3.6)))
        if m == 4:  # the Lock: three keyholes
            for (x, y) in ((4, 11), (8, 12), (12, 11)):
                px[x, y] = px[x, y - 1] = P((10, 8, 14))
        C.bevel(img, up=1.3, down=0.6)
        save(img, 'blocks', 'realm_altar_%d' % m)


def keys():
    rows = [
        "................",
        "................",
        "...oooo.........",
        "..ollllo........",
        ".olc..clo.......",
        ".ol....lo.......",
        ".olc..clo.......",
        "..ollllooooooo..",
        "...oooo.llllllo.",
        "........oooolo..",
        "...........olo..",
        "...........oo...",
        "................",
        "................",
        "................",
        "................",
    ]
    for m, pal in enumerate((EMBER, DAWN, STAR)):
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        px = img.load()
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch == 'o':
                    px[x, y] = P(step(C.STEEL, 0.15))
                elif ch == 'l':
                    px[x, y] = P(step(C.STEEL, 0.7))
                elif ch == 'c':
                    px[x, y] = P(step(pal, 0.85))
        px[3, 5] = px[4, 5] = P(step(pal, 0.95))
        save(img, 'items', 'warden_key_%d' % m)



def boss_skins():
    S = _load('gen_textures_sorcery_confluence')

    def to_confluence(img, kind, *path):
        out = os.path.join(C.ASSETS, kind, 'confluence', *path)
        os.makedirs(os.path.dirname(out), exist_ok=True)
        img.save(out)
        WRITTEN.append(out)
        return out

    S.save = to_confluence
    S.golem_tex('realm_cinder_warden', (40, 22, 18), (255, 150, 40), 91)
    S.biped_tex('realm_forge_warden', (70, 70, 82), (230, 180, 70), (255, 140, 40), 93, style='smith')
    S.orb_tex('the_gyre', (80, 182, 236), (26, 32, 86), (184, 244, 255), 95)



def vent():
    top = C.stone(431, pal=BED)
    px = top.load()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r < 3.2:
                px[x, y] = P(step(EMBER, 0.45 + 0.55 * (1 - r / 3.2)))
            elif r < 4.4:
                px[x, y] = P(step(EMBER, 0.25))
    for (x, y) in ((2, 3), (3, 4), (12, 11), (13, 12), (11, 3), (4, 12)):
        px[x, y] = P(EMBER[3])
    save(top, 'blocks', 'ember_vent_top')
    side = C.stone(432, pal=BED)
    sp = side.load()
    for x in range(16):
        h = 3 + int(2 * math.sin(x * 0.9))
        for y in range(h):
            sp[x, y] = P(step(EMBER, 0.6 - y * 0.12))
    save(side, 'blocks', 'ember_vent_side')


def sheet(path):
    imgs = [Image.open(p) for p in WRITTEN]
    s = 8
    out = Image.new('RGBA', (len(imgs) * (16 * s + 8) + 8, 16 * s + 16), (40, 40, 48, 255))
    for i, im in enumerate(imgs):
        out.alpha_composite(im.resize((16 * s, 16 * s), Image.NEAREST), (8 + i * (16 * s + 8), 8))
    out.save(path)


def main():
    stone = realm_stone()
    soil = realm_soil()
    realm_turf(soil)
    realm_bed()
    realm_bricks(stone)
    gate('realm_gate', 1, False)
    gate('realm_return_gate', -1, True)
    engine(casing())
    gyre_heart()
    altars(stone)
    keys()
    boss_skins()
    vent()
    if '--sheet' in sys.argv:
        sheet(sys.argv[sys.argv.index('--sheet') + 1])
    for p in WRITTEN:
        print(os.path.relpath(p, C.ROOT))


if __name__ == '__main__':
    main()
