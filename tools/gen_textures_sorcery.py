"""Draws every Valier Sorcery texture from code (no image is used as input; nothing is copied or traced from Astral
Sorcery or any other mod). Run from anywhere:

    python tools/gen_textures_sorcery.py [--preview]

--preview also writes docs/sorcery/textures-preview.png with every block and item texture side by side, enlarged.
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures')


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(rgb, f):
    return tuple(clamp(c * f) for c in rgb[:3]) + tuple(rgb[3:])


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def noise_img(size, base, spread, seed, alpha=255):
    rnd = random.Random(seed)
    img = Image.new('RGBA', (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            f = 1 + (rnd.random() - 0.5) * spread
            px[x, y] = shade(base, f) + (alpha,)
    return img


def save(img, *path):
    # Sorcery's textures live in a 'sorcery' folder inside each kind: textures/blocks/sorcery/x.png
    out = os.path.join(ASSETS, path[0], 'sorcery', *path[1:])
    os.makedirs(os.path.dirname(out), exist_ok=True)
    img.save(out)
    return out


# ---------------------------------------------------------------- marble

MARBLE = (226, 224, 218)
SOOTY = (58, 56, 62)


def veined(base, vein, seed):
    """Stone with soft diagonal veins."""
    img = noise_img(16, base, 0.06, seed)
    px = img.load()
    rnd = random.Random(seed * 7 + 1)
    for _ in range(2):
        x, y = rnd.uniform(0, 16), rnd.uniform(0, 16)
        dx, dy = rnd.uniform(0.6, 1.0), rnd.uniform(0.3, 0.8)
        for _ in range(28):
            ix, iy = int(x) % 16, int(y) % 16
            px[ix, iy] = mix(px[ix, iy], vein + (255,), 0.55)
            x += dx + rnd.uniform(-0.4, 0.4)
            y += dy + rnd.uniform(-0.4, 0.4)
    return img


def bevel(img, light, dark, rect=(0, 0, 15, 15)):
    px = img.load()
    x0, y0, x1, y1 = rect
    for x in range(x0, x1 + 1):
        px[x, y0] = mix(px[x, y0], light + (255,), 0.6)
        px[x, y1] = mix(px[x, y1], dark + (255,), 0.6)
    for y in range(y0, y1 + 1):
        px[x0, y] = mix(px[x0, y], light + (255,), 0.6)
        px[x1, y] = mix(px[x1, y], dark + (255,), 0.6)


def marble_set(prefix, base, seed):
    light, dark = shade(base, 1.12)[:3], shade(base, 0.72)[:3]
    vein = shade(base, 0.82)[:3] if base == MARBLE else shade(base, 1.35)[:3]
    groove = shade(base, 0.66)[:3]
    out = {}
    if prefix == 'sooty_marble':
        raw = veined(base, vein, seed)
        out['raw'] = raw
    # Bricks: two courses of offset bricks.
    b = veined(base, vein, seed + 1)
    d = ImageDraw.Draw(b)
    d.line([(0, 7), (15, 7)], fill=groove + (255,))
    d.line([(0, 15), (15, 15)], fill=groove + (255,))
    d.line([(7, 0), (7, 6)], fill=groove + (255,))
    d.line([(0, 8), (0, 14)], fill=groove + (255,))
    d.line([(15, 8), (15, 14)], fill=groove + (255,))
    out['bricks'] = b
    # Pillar: fluted column side, a capital on top.
    p = veined(base, vein, seed + 2)
    pp = p.load()
    for x in (3, 6, 9, 12):
        for y in range(16):
            pp[x, y] = mix(pp[x, y], groove + (255,), 0.5)
    for x in range(16):
        for y in (0, 15):
            pp[x, y] = mix(pp[x, y], dark + (255,), 0.5)
    out['pillar'] = p
    pt = veined(base, vein, seed + 3)
    dt = ImageDraw.Draw(pt)
    dt.ellipse([2, 2, 13, 13], outline=groove + (255,))
    dt.ellipse([5, 5, 10, 10], outline=shade(base, 0.85)[:3] + (255,))
    bevel(pt, light, dark)
    out['pillar_top'] = pt
    # Arch: a curved keystone band.
    a = veined(base, vein, seed + 4)
    da = ImageDraw.Draw(a)
    da.arc([-4, 3, 19, 26], 180, 360, fill=groove + (255,))
    da.arc([-1, 6, 16, 23], 180, 360, fill=groove + (255,))
    da.line([(7, 3), (8, 6)], fill=groove + (255,))
    bevel(a, light, dark)
    out['arch'] = a
    # Chiseled: a sunken square with a raised diamond.
    c = veined(base, vein, seed + 5)
    bevel(c, light, dark)
    bevel(c, dark, light, (3, 3, 12, 12))
    dc = ImageDraw.Draw(c)
    dc.polygon([(7.5, 4.5), (10.5, 7.5), (7.5, 10.5), (4.5, 7.5)], outline=groove + (255,))
    out['chiseled'] = c
    # Engraved: a four-pointed star cut into a framed face.
    e = veined(base, vein, seed + 6)
    bevel(e, light, dark)
    bevel(e, light, dark, (1, 1, 14, 14))
    de = ImageDraw.Draw(e)
    de.polygon([(7.5, 2.5), (9, 6.5), (12.5, 7.5), (9, 8.5), (7.5, 12.5), (6, 8.5), (2.5, 7.5), (6, 6.5)], outline=groove + (255,))
    out['engraved'] = e
    # Runed: three rows of small cut runes.
    r = veined(base, vein, seed + 7)
    bevel(r, light, dark)
    rr = random.Random(seed + 70)
    pr = r.load()
    for row in (3, 7, 11):
        x = 2
        while x < 13:
            w = rr.choice((1, 2))
            for k in range(w):
                pr[x + k, row] = mix(pr[x + k, row], groove + (255,), 0.85)
            if rr.random() < 0.6:
                pr[x, row + 1] = mix(pr[x, row + 1], groove + (255,), 0.85)
            x += w + 1
    glow = (120, 170, 255) if base == MARBLE else (150, 120, 255)
    pr[7, 7] = glow + (255,)
    out['runed'] = r
    for k, img in out.items():
        save(img, 'blocks', f'{prefix}_{k}.png')
    return out


# ---------------------------------------------------------------- ores and table

def rock_crystal_ore():
    img = noise_img(16, (122, 122, 126), 0.22, 11)
    d = ImageDraw.Draw(img)
    for (x, y, h) in ((4, 11, 6), (8, 12, 8), (11, 10, 5)):
        d.polygon([(x - 1, y), (x, y - h), (x + 1, y)], fill=(236, 246, 255, 255))
        d.line([(x, y - h + 1), (x, y - 1)], fill=(170, 210, 240, 255))
    px = img.load()
    for (x, y) in ((3, 4), (12, 3), (6, 6)):
        px[x, y] = (210, 235, 255, 255)
    return save(img, 'blocks', 'rock_crystal_ore.png')


def aquamarine_ore():
    img = noise_img(16, (219, 207, 160), 0.14, 12)
    px = img.load()
    rnd = random.Random(13)
    for _ in range(6):
        x, y = rnd.randrange(1, 15), rnd.randrange(1, 15)
        px[x, y] = (70, 200, 210, 255)
        px[x + 1, y] = (40, 160, 190, 255)
        px[x, y + 1] = (110, 230, 230, 255)
    return save(img, 'blocks', 'aquamarine_ore.png')


def luminous_table():
    top = veined(MARBLE, shade(MARBLE, 0.82)[:3], 21)
    d = ImageDraw.Draw(top)
    d.rectangle([3, 3, 12, 12], fill=(22, 26, 64, 255))
    rnd = random.Random(22)
    px = top.load()
    for _ in range(9):
        x, y = rnd.randrange(4, 12), rnd.randrange(4, 12)
        px[x, y] = (200, 220, 255, 255)
    px[7, 7] = (255, 255, 255, 255)
    px[8, 8] = (180, 200, 255, 255)
    bevel(top, (245, 243, 238), (150, 148, 142))
    bevel(top, (60, 70, 140), (14, 16, 40), (3, 3, 12, 12))
    save(top, 'blocks', 'luminous_table_top.png')
    side = veined(MARBLE, shade(MARBLE, 0.82)[:3], 23)
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 0, 15, 3], fill=(205, 200, 190, 255))
    ds.line([(0, 3), (15, 3)], fill=(150, 148, 142, 255))
    for x in (2, 13):
        ds.rectangle([x - 1, 4, x, 15], fill=(196, 194, 188, 255))
    ds.rectangle([5, 7, 10, 11], fill=(30, 36, 84, 255))
    side.load()[7, 9] = (190, 210, 255, 255)
    save(side, 'blocks', 'luminous_table_side.png')
    bottom = veined(MARBLE, shade(MARBLE, 0.82)[:3], 24)
    bevel(bottom, (240, 238, 232), (150, 148, 142))
    save(bottom, 'blocks', 'luminous_table_bottom.png')


def starlight_generator():
    """An LV-grey machine casing; on top a ring of Dawnstone round a lens onto the night sky; sides with a glowing
    blue-white window and Dawnstone bands."""
    casing = (150, 152, 160)
    dawn = (166, 120, 60)
    top = noise_img(16, casing, 0.08, 31)
    d = ImageDraw.Draw(top)
    d.ellipse([2, 2, 13, 13], fill=dawn + (255,))
    d.ellipse([4, 4, 11, 11], fill=(22, 26, 64, 255))
    px = top.load()
    for (x, y) in ((6, 6), (9, 7), (7, 9), (8, 5)):
        px[x, y] = (210, 225, 255, 255)
    px[5, 5] = (255, 255, 255, 220)
    bevel(top, shade(casing, 1.2)[:3], shade(casing, 0.6)[:3])
    save(top, 'blocks', 'starlight_generator_top.png')
    side = noise_img(16, casing, 0.08, 32)
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 2, 15, 3], fill=dawn + (255,))
    ds.rectangle([0, 12, 15, 13], fill=dawn + (255,))
    ds.rectangle([5, 5, 10, 10], fill=(30, 40, 96, 255))
    ds.rectangle([6, 6, 9, 9], fill=(120, 160, 255, 255))
    side.load()[7, 7] = (235, 245, 255, 255)
    bevel(side, shade(casing, 1.2)[:3], shade(casing, 0.6)[:3])
    save(side, 'blocks', 'starlight_generator_side.png')
    bottom = noise_img(16, casing, 0.08, 33)
    bevel(bottom, shade(casing, 1.2)[:3], shade(casing, 0.6)[:3])
    save(bottom, 'blocks', 'starlight_generator_bottom.png')



def lenses():
    """Thin lens discs: a ring (Dawnstone, or Dawnstone with ember-red inlays) round pale glass."""
    for name, ring, glow in (('dawnstone_lens', (166, 120, 60), (200, 230, 255)), ('ember_lens', (166, 120, 60), (255, 150, 70))):
        top = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(top)
        d.ellipse([1, 1, 14, 14], fill=ring + (255,))
        d.ellipse([3, 3, 12, 12], fill=(200, 225, 255, 120))
        px = top.load()
        px[5, 5] = (255, 255, 255, 230)
        px[6, 5] = (255, 255, 255, 180)
        if name == 'ember_lens':
            for (x, y) in ((7, 1), (14, 7), (7, 14), (1, 7)):
                px[x, y] = glow + (255,)
        save(top, 'blocks', name + '_top.png')
        side = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        ds = ImageDraw.Draw(side)
        ds.rectangle([1, 13, 14, 15], fill=ring + (255,))
        if name == 'ember_lens':
            ds.line([(4, 14), (11, 14)], fill=glow + (255,))
        save(side, 'blocks', name + '_side.png')



def liquid_starlight():
    """Deep blue liquid with drifting pale motes; the flow version streaked."""
    for name, streak in (('liquid_starlight_still', False), ('liquid_starlight_flow', True)):
        img = noise_img(16, (40, 70, 190), 0.18, 41 if not streak else 42)
        px = img.load()
        rnd = random.Random(43 if not streak else 44)
        for _ in range(12):
            x, y = rnd.randrange(16), rnd.randrange(16)
            px[x, y] = (210, 230, 255, 255)
            if streak:
                px[x, (y + 1) % 16] = (150, 180, 255, 255)
        save(img, 'blocks', name + '.png')


def lightwell():
    """A marble basin: rim on top round a pool of liquid starlight; marble sides with a blue band."""
    top = veined(MARBLE, shade(MARBLE, 0.82)[:3], 51)
    d = ImageDraw.Draw(top)
    d.rectangle([3, 3, 12, 12], fill=(40, 70, 190, 255))
    px = top.load()
    for (x, y) in ((5, 5), (9, 6), (7, 9), (10, 10)):
        px[x, y] = (210, 230, 255, 255)
    bevel(top, (245, 243, 238), (150, 148, 142))
    bevel(top, (30, 50, 140), (15, 25, 80), (3, 3, 12, 12))
    save(top, 'blocks', 'lightwell_top.png')
    side = veined(MARBLE, shade(MARBLE, 0.82)[:3], 52)
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 6, 15, 8], fill=(60, 100, 210, 255))
    ds.line([(0, 6), (15, 6)], fill=(150, 180, 255, 255))
    bevel(side, (245, 243, 238), (150, 148, 142))
    save(side, 'blocks', 'lightwell_side.png')
    bottom = veined(MARBLE, shade(MARBLE, 0.82)[:3], 53)
    bevel(bottom, (245, 243, 238), (150, 148, 142))
    save(bottom, 'blocks', 'lightwell_bottom.png')



def starlight_altar():
    """The table grown up: a Duskmetal-edged marble top round a larger starfield, Duskmetal bands on the sides."""
    dusk = (96, 72, 120)
    top = veined(MARBLE, shade(MARBLE, 0.82)[:3], 61)
    d = ImageDraw.Draw(top)
    d.rectangle([2, 2, 13, 13], fill=(18, 20, 56, 255))
    rnd = random.Random(62)
    px = top.load()
    for _ in range(14):
        x, y = rnd.randrange(3, 13), rnd.randrange(3, 13)
        px[x, y] = (210, 225, 255, 255)
    for (x, y) in ((7, 7), (8, 8), (7, 8)):
        px[x, y] = (255, 255, 255, 255)
    bevel(top, dusk, shade(dusk, 0.6)[:3])
    bevel(top, (70, 80, 160), (12, 14, 36), (2, 2, 13, 13))
    save(top, 'blocks', 'starlight_altar_top.png')
    side = veined(MARBLE, shade(MARBLE, 0.82)[:3], 63)
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 0, 15, 2], fill=dusk + (255,))
    ds.rectangle([0, 13, 15, 15], fill=dusk + (255,))
    ds.rectangle([4, 5, 11, 10], fill=(30, 36, 84, 255))
    side.load()[7, 7] = (200, 220, 255, 255)
    side.load()[8, 8] = (160, 180, 255, 255)
    save(side, 'blocks', 'starlight_altar_side.png')
    bottom = veined(MARBLE, shade(MARBLE, 0.82)[:3], 64)
    bevel(bottom, dusk, shade(dusk, 0.6)[:3])
    save(bottom, 'blocks', 'starlight_altar_bottom.png')


def attunement_altar():
    """Dark Duskmetal round a deep-blue ring of sixteen stars (one per constellation), an ember-orange heart; brass
    (Dawnstone) ember fins on the sides."""
    dusk = (96, 72, 120)
    top = veined(shade(MARBLE, 0.7)[:3], shade(MARBLE, 0.55)[:3], 71)
    d = ImageDraw.Draw(top)
    d.ellipse([1, 1, 14, 14], fill=(16, 18, 52, 255), outline=(70, 80, 160, 255))
    px = top.load()
    import math as _m
    for k in range(16):
        a = 2 * _m.pi * k / 16
        px[int(round(7.5 + 5.6 * _m.cos(a))), int(round(7.5 + 5.6 * _m.sin(a)))] = (220, 232, 255, 255)
    d.ellipse([6, 6, 9, 9], fill=(240, 140, 50, 255), outline=(255, 210, 120, 255))
    bevel(top, dusk, shade(dusk, 0.6)[:3])
    save(top, 'blocks', 'attunement_altar_top.png')
    side = veined(shade(MARBLE, 0.7)[:3], shade(MARBLE, 0.55)[:3], 72)
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 0, 15, 2], fill=dusk + (255,))
    ds.rectangle([0, 13, 15, 15], fill=dusk + (255,))
    for x in (3, 7, 11):
        ds.rectangle([x, 4, x + 1, 11], fill=(166, 120, 60, 255))
        ds.point([(x, 4)], fill=(240, 200, 120, 255))
    ds.rectangle([5, 6, 6, 9], fill=(30, 36, 84, 255))
    ds.rectangle([9, 6, 10, 9], fill=(30, 36, 84, 255))
    side.load()[5, 7] = (200, 220, 255, 255)
    side.load()[10, 8] = (240, 150, 60, 255)
    save(side, 'blocks', 'attunement_altar_side.png')
    bottom = veined(shade(MARBLE, 0.7)[:3], shade(MARBLE, 0.55)[:3], 73)
    bevel(bottom, dusk, shade(dusk, 0.6)[:3])
    save(bottom, 'blocks', 'attunement_altar_bottom.png')


def celestial_altar():
    """The third altar: a white-gold rim (Sunsteel-to-be) round a deep night field with a bright star-cross and a
    ring of sixteen stars; Starmetal-blue bands and gold studs on the sides."""
    gold = (226, 196, 120)
    top = veined(MARBLE, shade(MARBLE, 0.82)[:3], 91)
    d = ImageDraw.Draw(top)
    d.rectangle([1, 1, 14, 14], fill=(10, 12, 40, 255))
    px = top.load()
    import math as _m
    for k in range(16):
        a = 2 * _m.pi * k / 16
        px[int(round(7.5 + 5.2 * _m.cos(a))), int(round(7.5 + 5.2 * _m.sin(a)))] = (200, 214, 255, 255)
    for (x, y) in ((7, 5), (7, 6), (7, 8), (7, 9), (5, 7), (6, 7), (8, 7), (9, 7), (7, 7), (8, 8)):
        px[x, y] = (255, 250, 230, 255)
    bevel(top, gold, shade(gold, 0.55)[:3])
    save(top, 'blocks', 'celestial_altar_top.png')
    side = veined(MARBLE, shade(MARBLE, 0.82)[:3], 92)
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 0, 15, 2], fill=gold + (255,))
    ds.rectangle([0, 13, 15, 15], fill=(64, 72, 190, 255))
    ds.rectangle([3, 5, 12, 10], fill=(14, 18, 60, 255))
    for (x, y) in ((5, 7), (8, 6), (10, 8)):
        side.load()[x, y] = (230, 236, 255, 255)
    for x in (1, 14):
        side.load()[x, 7] = gold + (255,)
    save(side, 'blocks', 'celestial_altar_side.png')
    bottom = veined(MARBLE, shade(MARBLE, 0.82)[:3], 93)
    bevel(bottom, (64, 72, 190), (30, 34, 90))
    save(bottom, 'blocks', 'celestial_altar_bottom.png')


def starlight_nodes():
    """The Collector: a great pale crystal in a Starmetal frame; the Relay: a smaller blue prism in tungstensteel."""
    for name, crystal, frame, seed in (('starlight_collector', (200, 220, 255), (64, 72, 190), 101),
                                       ('starlight_relay', (120, 150, 255), (70, 70, 84), 102),
                                       ('celestial_array', (255, 244, 210), (40, 40, 52), 103)):
        for face in ('top', 'side'):
            img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
            d = ImageDraw.Draw(img)
            d.rectangle([0, 0, 15, 15], outline=frame + (255,))
            d.rectangle([1, 1, 14, 14], outline=shade(frame, 0.7)[:3] + (255,))
            if face == 'top':
                d.polygon([(8, 3), (12, 8), (8, 13), (4, 8)], fill=crystal + (200,), outline=shade(crystal, 0.7)[:3] + (255,))
            else:
                d.polygon([(8, 2), (11, 5), (11, 12), (8, 14), (5, 12), (5, 5)], fill=crystal + (190,),
                          outline=shade(crystal, 0.7)[:3] + (255,))
                d.line([(8, 3), (8, 13)], fill=mix(crystal + (255,), (255, 255, 255, 255), 0.5))
            px = img.load()
            rnd = random.Random(seed + (0 if face == 'top' else 7))
            for _ in range(3):
                x, y = rnd.randrange(6, 10), rnd.randrange(5, 11)
                px[x, y] = (255, 255, 255, 255)
            save(img, 'blocks', name + '_' + face + '.png')


def luv_machines():
    """The Crystal Growth Pool: a HSS-G rimmed basin of glowing liquid starlight with a crystal in it; the
    Observatory: a dark dome-like top with a lens slit and star marks, Starmetal and HSS-G bands on the sides."""
    hssg = (150, 140, 110)
    top = veined(MARBLE, shade(MARBLE, 0.82)[:3], 111)
    d = ImageDraw.Draw(top)
    d.rectangle([1, 1, 14, 14], fill=hssg + (255,))
    d.rectangle([3, 3, 12, 12], fill=(60, 100, 220, 255))
    px = top.load()
    rnd = random.Random(112)
    for _ in range(14):
        x, y = rnd.randrange(3, 13), rnd.randrange(3, 13)
        px[x, y] = mix(px[x, y], (190, 215, 255, 255), 0.6)
    d.polygon([(7, 5), (9, 7), (8, 10), (6, 8)], fill=(225, 238, 250, 255), outline=(130, 160, 200, 255))
    save(top, 'blocks', 'crystal_pool_top.png')
    side = veined(MARBLE, shade(MARBLE, 0.82)[:3], 113)
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 0, 15, 3], fill=hssg + (255,))
    ds.rectangle([0, 4, 15, 5], fill=(60, 100, 220, 255))
    ds.rectangle([0, 14, 15, 15], fill=shade(hssg, 0.7)[:3] + (255,))
    save(side, 'blocks', 'crystal_pool_side.png')
    bottom = veined(MARBLE, shade(MARBLE, 0.82)[:3], 114)
    bevel(bottom, hssg, shade(hssg, 0.6)[:3])
    save(bottom, 'blocks', 'crystal_pool_bottom.png')
    top = Image.new('RGBA', (16, 16), (24, 26, 44, 255))
    d = ImageDraw.Draw(top)
    d.ellipse([1, 1, 14, 14], fill=(40, 44, 70, 255), outline=hssg + (255,))
    d.rectangle([7, 2, 8, 13], fill=(12, 14, 36, 255))
    d.ellipse([6, 6, 9, 9], fill=(190, 225, 255, 255), outline=(110, 124, 230, 255))
    px = top.load()
    for (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11)):
        px[x, y] = (220, 232, 255, 255)
    save(top, 'blocks', 'observatory_top.png')
    side = veined(MARBLE, shade(MARBLE, 0.82)[:3], 115)
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 0, 15, 2], fill=(64, 72, 190, 255))
    ds.rectangle([0, 13, 15, 15], fill=hssg + (255,))
    ds.rectangle([5, 4, 10, 10], fill=(14, 18, 60, 255))
    ds.ellipse([6, 5, 9, 8], outline=(110, 124, 230, 255))
    save(side, 'blocks', 'observatory_side.png')
    bottom = veined(MARBLE, shade(MARBLE, 0.82)[:3], 116)
    bevel(bottom, hssg, shade(hssg, 0.6)[:3])
    save(bottom, 'blocks', 'observatory_bottom.png')


def astral_gateway():
    """An Osmium-framed plate of deep night with a ring of light (the gate) on top; Osmium sides with a starry band."""
    osm = (110, 120, 160)
    top = Image.new('RGBA', (16, 16), (14, 16, 40, 255))
    d = ImageDraw.Draw(top)
    d.rectangle([0, 0, 15, 15], outline=osm + (255,))
    d.ellipse([2, 2, 13, 13], outline=(140, 180, 255, 255))
    d.ellipse([4, 4, 11, 11], outline=(90, 120, 230, 255))
    top.load()[7, 7] = (255, 255, 255, 255)
    top.load()[8, 8] = (200, 220, 255, 255)
    save(top, 'blocks', 'astral_gateway_top.png')
    side = Image.new('RGBA', (16, 16), osm + (255,))
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 6, 15, 9], fill=(20, 24, 60, 255))
    for x in (2, 6, 11, 14):
        side.load()[x, 7 + (x % 2)] = (220, 232, 255, 255)
    ds.rectangle([0, 0, 15, 0], fill=shade(osm, 1.2)[:3] + (255,))
    ds.rectangle([0, 15, 15, 15], fill=shade(osm, 0.6)[:3] + (255,))
    save(side, 'blocks', 'astral_gateway_side.png')
    # The Gate of Worlds: the same plate, its ring split into two (two worlds), in gold.
    top = Image.new('RGBA', (16, 16), (14, 12, 30, 255))
    d = ImageDraw.Draw(top)
    d.rectangle([0, 0, 15, 15], outline=(226, 196, 120, 255))
    d.ellipse([1, 4, 9, 12], outline=(255, 220, 150, 255))
    d.ellipse([6, 4, 14, 12], outline=(160, 190, 255, 255))
    top.load()[7, 8] = (255, 255, 255, 255)
    save(top, 'blocks', 'world_gate_top.png')
    side = Image.new('RGBA', (16, 16), (60, 54, 70, 255))
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 6, 15, 9], fill=(30, 22, 50, 255))
    for x in (1, 5, 10, 13):
        side.load()[x, 7 + (x % 2)] = (255, 230, 170, 255)
    ds.rectangle([0, 0, 15, 0], fill=(226, 196, 120, 255))
    ds.rectangle([0, 15, 15, 15], fill=(226, 196, 120, 255))
    save(side, 'blocks', 'world_gate_side.png')


def endgame():
    """The last ages: the Astral Nexus (sixteen-star ring in gold on black), the Celestial Engine (a furnace of blue
    flame), the Firmament Ward (a night sky with a horizon), the Throne of Stars (a white-gold crown of stars)."""
    import math as _m
    gold = (236, 206, 130)
    def ring(img, col, r, n, ox=7.5, oy=7.5):
        px = img.load()
        for k in range(n):
            a = 2 * _m.pi * k / n
            px[int(round(ox + r * _m.cos(a))), int(round(oy + r * _m.sin(a)))] = col
    # Astral Nexus
    top = Image.new('RGBA', (16, 16), (8, 8, 18, 255))
    d = ImageDraw.Draw(top)
    d.rectangle([0, 0, 15, 15], outline=gold + (255,))
    ring(top, (255, 240, 200, 255), 5.6, 16)
    ring(top, (160, 190, 255, 255), 3.0, 8)
    top.load()[7, 7] = (255, 255, 255, 255)
    save(top, 'blocks', 'astral_nexus_top.png')
    side = Image.new('RGBA', (16, 16), (30, 26, 40, 255))
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 0, 15, 1], fill=gold + (255,))
    ds.rectangle([0, 14, 15, 15], fill=gold + (255,))
    for x in range(1, 16, 3):
        side.load()[x, 7] = (220, 230, 255, 255)
    save(side, 'blocks', 'astral_nexus_side.png')
    # Celestial Engine
    top = Image.new('RGBA', (16, 16), (40, 40, 52, 255))
    d = ImageDraw.Draw(top)
    d.ellipse([3, 3, 12, 12], fill=(40, 90, 230, 255), outline=(150, 190, 255, 255))
    d.ellipse([6, 6, 9, 9], fill=(220, 240, 255, 255))
    save(top, 'blocks', 'celestial_engine_top.png')
    side = Image.new('RGBA', (16, 16), (52, 52, 66, 255))
    ds = ImageDraw.Draw(side)
    ds.rectangle([3, 6, 12, 13], fill=(20, 30, 70, 255))
    for (x, y, c) in ((5, 11, (80, 140, 255)), (8, 10, (140, 190, 255)), (10, 12, (60, 110, 240)), (7, 8, (200, 230, 255))):
        side.load()[x, y] = c + (255,)
    ds.rectangle([0, 0, 15, 1], fill=gold + (255,))
    save(side, 'blocks', 'celestial_engine_side.png')
    # Firmament Ward
    top = Image.new('RGBA', (16, 16), (10, 12, 40, 255))
    rnd = random.Random(131)
    for _ in range(20):
        top.load()[rnd.randrange(16), rnd.randrange(16)] = (210, 225, 255, 255)
    ImageDraw.Draw(top).rectangle([0, 0, 15, 15], outline=(64, 72, 190, 255))
    save(top, 'blocks', 'firmament_ward_top.png')
    side = Image.new('RGBA', (16, 16), (10, 12, 40, 255))
    for _ in range(10):
        side.load()[rnd.randrange(16), rnd.randrange(9)] = (210, 225, 255, 255)
    ImageDraw.Draw(side).rectangle([0, 10, 15, 15], fill=(40, 34, 30, 255))
    ImageDraw.Draw(side).line([(0, 10), (15, 10)], fill=(120, 140, 220, 255))
    save(side, 'blocks', 'firmament_ward_side.png')
    # Throne of Stars
    top = Image.new('RGBA', (16, 16), (250, 244, 225, 255))
    d = ImageDraw.Draw(top)
    d.rectangle([0, 0, 15, 15], outline=gold + (255,))
    d.ellipse([2, 2, 13, 13], outline=gold + (255,))
    ring(top, (90, 120, 230, 255), 4.5, 5)
    top.load()[7, 7] = (255, 255, 255, 255)
    save(top, 'blocks', 'throne_of_stars_top.png')
    side = Image.new('RGBA', (16, 16), (240, 232, 210, 255))
    ds = ImageDraw.Draw(side)
    for x in (1, 5, 9, 13):
        ds.polygon([(x, 6), (x + 1, 2), (x + 2, 6)], fill=gold + (255,))
    ds.rectangle([0, 6, 15, 8], fill=gold + (255,))
    for x in (2, 6, 10, 14):
        side.load()[x, 7] = (90, 120, 230, 255)
    save(side, 'blocks', 'throne_of_stars_side.png')


def crops():
    """CropsNH crops (1.2), four growth stages each, drawn on a transparent 16 x 16 like a plant: the Starmetal
    Oreberry (a dark shrub with deep-blue metal berries), Aquamarina (pale reeds with sea-green crystal buds) and
    Petrastra (a stony stalk that grows clear rock-crystal points). Also the produce: the Starmetal Oreberry and the
    Aquamarine Sliver."""

    def leaf_shrub(stage, seed, leaf, dark):
        """A round, low bush (like an oreberry bush), growing from a tuft to a full dome."""
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        px = img.load()
        rnd = random.Random(seed)
        rx = (2.5, 4.0, 5.5, 7.0)[stage - 1]
        ry = (2.0, 3.5, 5.0, 6.5)[stage - 1]
        cy = 15.5 - ry
        for y in range(16):
            for x in range(16):
                dx, dy = (x + 0.5 - 8) / rx, (y + 0.5 - cy) / ry
                d = dx * dx + dy * dy
                if d <= 1.0 and (d < 0.75 or rnd.random() < 0.6):
                    lit = 1.15 - 0.35 * (y + 0.5 - (cy - ry)) / (2 * ry)  # lighter on top
                    base = leaf if rnd.random() < 0.65 else dark
                    px[x, y] = shade(base, lit * (0.9 + rnd.random() * 0.2)) + (255,)
        return img, int(2 * ry)

    def berries(img, h, seed, metal, glint, n):
        px = img.load()
        rnd = random.Random(seed)
        for _ in range(n):
            x, y = rnd.randrange(3, 13), rnd.randrange(16 - h + 1, 15)
            if px[x, y][3] == 0:
                continue
            px[x, y] = metal + (255,)
            if x + 1 < 16:
                px[x + 1, y] = shade(metal, 0.75) + (255,)
            if y - 1 >= 0:
                px[x, y - 1] = glint + (255,)

    def stalks(stage, seed, stem, tip, crystal, crystal_hi, count):
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        px = img.load()
        rnd = random.Random(seed)
        h = (4, 7, 10, 13)[stage - 1]
        xs = [3 + i * (10 // max(1, count - 1)) for i in range(count)] if count > 1 else [8]
        for i, x in enumerate(xs):
            hh = h - rnd.randrange(0, 3)
            lean = rnd.choice((-1, 0, 1))
            for k in range(hh):
                y = 15 - k
                xx = x + (lean if k > hh // 2 else 0)
                px[xx, y] = shade(stem, 0.85 + 0.3 * k / max(1, hh)) + (255,)
            if stage >= 3:
                ty = 16 - hh
                tx = x + lean
                size = 1 if stage == 3 else 2
                d.polygon([(tx, ty - size - 1), (tx + size, ty), (tx, ty + size), (tx - size, ty)],
                          fill=crystal + (255,), outline=shade(crystal, 0.7) + (255,))
                px[tx, ty - size] = crystal_hi + (255,)
            elif stage == 2:
                px[x + lean, 16 - hh] = tip + (255,)
        return img

    star_leaf, star_dark = (70, 104, 118), (44, 66, 86)
    starmetal, glint = (64, 72, 190), (190, 205, 255)
    for st in range(1, 5):
        img, h = leaf_shrub(st, 700 + st, star_leaf, star_dark)
        if st >= 3:
            berries(img, h, 710 + st, starmetal, glint, 3 if st == 3 else 7)
        save(img, 'blocks', 'crops', 'starmetal_oreberry', '%d.png' % st)
    for st in range(1, 5):
        save(stalks(st, 720 + st, (150, 196, 186), (120, 220, 200), (90, 210, 190), (220, 255, 248), 4),
             'blocks', 'crops', 'aquamarina', '%d.png' % st)
    for st in range(1, 5):
        save(stalks(st, 730 + st, (128, 124, 120), (180, 180, 186), (226, 232, 244), (255, 255, 255), 3),
             'blocks', 'crops', 'petrastra', '%d.png' % st)

    # storage blocks: a Block of Aquamarine (sea-green facets) and a Block of Rock Crystal (clear, cold facets)
    for name, base, hi, lo, seed in (('aquamarine_block', (70, 180, 166), (200, 250, 240), (30, 100, 92), 741),
                                     ('rock_crystal_block', (206, 214, 230), (255, 255, 255), (130, 140, 162), 742)):
        img = noise_img(16, base, 0.08, seed)
        d = ImageDraw.Draw(img)
        rnd = random.Random(seed + 1)
        for _ in range(5):  # facets
            x, y = rnd.randrange(1, 13), rnd.randrange(1, 13)
            w = rnd.randrange(2, 5)
            d.polygon([(x, y + w), (x + w, y), (x + w + 1, y + 1), (x + 1, y + w + 1)], fill=hi + (200,))
        bevel(img, hi, lo)
        save(img, 'blocks', name + '.png')

    # produce: a Starmetal Oreberry and an Aquamarine Sliver
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([3, 4, 12, 13], fill=starmetal + (255,), outline=shade(starmetal, 0.55) + (255,))
    d.ellipse([5, 6, 7, 8], fill=glint + (255,))
    d.line([(8, 4), (9, 1)], fill=(52, 70, 88, 255))
    d.point([(10, 1), (11, 2)], fill=star_leaf + (255,))
    save(img, 'items', 'starmetal_oreberry.png')
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(9, 2), (12, 7), (8, 14), (5, 9)], fill=(90, 210, 190, 255), outline=(40, 120, 110, 255))
    d.line([(9, 3), (7, 10)], fill=(220, 255, 248, 255))
    save(img, 'items', 'aquamarine_sliver.png')


def boon_icons():
    """HUD icons for the star elixirs' Valier boons (textures/boons/sorcery_<name>.png): a dark round badge in the
    constellation's colour with a small sign drawn on it."""
    out = os.path.join(ASSETS, 'boons')
    os.makedirs(out, exist_ok=True)

    def badge(colour):
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.ellipse([0, 0, 15, 15], fill=(20, 22, 36, 230), outline=colour + (255,))
        return img, d

    signs = {
        'foe_glow': ((243, 224, 107), lambda d, c: (d.ellipse([5, 4, 10, 9], outline=c), d.line([(7, 9), (7, 12)], fill=c),
                                                    d.point([(3, 3), (12, 3), (3, 12), (12, 12)], fill=c))),
        'ore_sense': ((182, 95, 224), lambda d, c: (d.polygon([(7, 3), (11, 7), (7, 12), (4, 7)], outline=c),
                                                     d.point([(7, 7)], fill=c))),
        'quick_rests': ((232, 184, 58), lambda d, c: (d.ellipse([3, 3, 12, 12], outline=c), d.line([(7, 7), (7, 4)], fill=c),
                                                       d.line([(7, 7), (10, 8)], fill=c))),
        'swift_swim': ((47, 111, 224), lambda d, c: (d.line([(3, 6), (6, 4), (9, 6), (12, 4)], fill=c),
                                                      d.line([(3, 10), (6, 8), (9, 10), (12, 8)], fill=c))),
        'herd_calm': ((169, 128, 90), lambda d, c: (d.polygon([(7, 4), (9, 7), (12, 7), (9, 10), (10, 13), (7, 11), (4, 13), (5, 10), (2, 7), (5, 7)], outline=c),)),
        'hearty': ((155, 219, 58), lambda d, c: (d.polygon([(7, 12), (3, 7), (4, 4), (7, 5), (10, 4), (11, 7)], fill=c),)),
        'frost_ward': ((191, 239, 255), lambda d, c: (d.line([(7, 2), (7, 13)], fill=c), d.line([(2, 7), (13, 7)], fill=c),
                                                       d.line([(4, 4), (11, 11)], fill=c), d.line([(4, 11), (11, 4)], fill=c))),
        'long_reach': ((216, 216, 240), lambda d, c: (d.line([(3, 12), (12, 3)], fill=c), d.line([(9, 3), (12, 3), (12, 6)], fill=c))),
        'quiet_step': ((138, 63, 216), lambda d, c: (d.ellipse([4, 6, 7, 12], outline=c), d.ellipse([8, 3, 11, 9], outline=c))),
        'creature_sight': ((192, 48, 58), lambda d, c: (d.ellipse([2, 5, 13, 10], outline=c), d.ellipse([6, 6, 9, 9], fill=c))),
    }
    for name, (colour, draw) in signs.items():
        img, d = badge(colour)
        draw(d, colour + (255,))
        img.save(os.path.join(out, 'sorcery_' + name + '.png'))


def star_fractions():
    """The fractions of liquid starlight (still and flowing, 16 x 16) and the Stardust item."""
    for name, base, glint, seed in (('dawnfraction', (246, 213, 138), (255, 246, 214), 761),
                                    ('duskfraction', (138, 123, 224), (214, 206, 255), 762),
                                    ('midnightfraction', (42, 47, 110), (150, 160, 240), 763)):
        for kind, sd in (('still', 0), ('flow', 1)):
            img = noise_img(16, base, 0.12, seed * 3 + sd)
            px = img.load()
            rnd = random.Random(seed * 7 + sd)
            for _ in range(9):
                x, y = rnd.randrange(16), rnd.randrange(16)
                px[x, y] = glint + (255,)
            if kind == 'flow':  # streaks downwards
                for x in range(0, 16, 4):
                    for y in range(16):
                        px[x, y] = mix(px[x, y], glint + (255,), 0.25)
            save(img, 'blocks', name + '_' + kind + '.png')
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(764)
    for _ in range(26):
        x, y = rnd.randrange(3, 13), rnd.randrange(6, 14)
        px[x, y] = rnd.choice(((210, 220, 255, 255), (150, 160, 240, 255), (246, 213, 138, 255), (255, 255, 255, 255)))
    save(img, 'items', 'stardust.png')


def athanor_parts():
    """Sorcery's Athanor parts: the Starlight Lens Hatch (a dark casing with a starmetal-rimmed lens on top) and the
    thirteen Attunement Lattices (a woven lattice in each age alloy's colour, with a pale star at the crossing)."""
    casing = (58, 52, 60)
    top = noise_img(16, casing, 0.1, 771)
    d = ImageDraw.Draw(top)
    d.ellipse([2, 2, 13, 13], fill=(64, 72, 190, 255))
    d.ellipse([4, 4, 11, 11], fill=(150, 190, 255, 255), outline=(220, 235, 255, 255))
    d.point([(6, 6), (7, 5)], fill=(255, 255, 255, 255))
    bevel(top, (110, 100, 112), (30, 26, 32))
    save(top, 'blocks', 'lens_hatch_top.png')
    side = noise_img(16, casing, 0.1, 772)
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 0, 15, 2], fill=(64, 72, 190, 255))
    ds.rectangle([5, 6, 10, 11], fill=(150, 190, 255, 255), outline=(64, 72, 190, 255))
    bevel(side, (110, 100, 112), (30, 26, 32))
    save(side, 'blocks', 'lens_hatch_side.png')
    alloys = [(222, 160, 80), (90, 80, 140), (64, 72, 190), (240, 200, 90), (130, 200, 240), (230, 140, 90),
              (250, 120, 200), (60, 50, 120), (90, 140, 220), (255, 230, 150), (200, 255, 230), (40, 40, 60),
              (255, 255, 255)]
    names = ['dawnstone', 'duskmetal', 'starmetal', 'sunsteel', 'astralite', 'dawnforged', 'nova', 'eventide',
             'cosmic_sunsteel', 'starforged', 'transcendent', 'spacetime', 'confluent']
    out = os.path.join(ASSETS, 'items', 'confluence')
    os.makedirs(out, exist_ok=True)
    for name, col in zip(names, alloys):
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        dark = shade(col, 0.55)[:3]
        for k in (3, 7, 11):
            d.line([(k, 2), (k + 2, 13)], fill=col + (255,))
            d.line([(2, k + 2), (13, k)], fill=dark + (255,))
        d.polygon([(8, 5), (9, 7), (11, 8), (9, 9), (8, 11), (7, 9), (5, 8), (7, 7)], fill=(235, 240, 255, 255))
        img.save(os.path.join(out, 'lattice_' + name + '.png'))
    # the Star Retort: a glass flask on a steel stand, starlight swirling in it
    glass = (180, 210, 230)
    for kind, seed in (('top', 781), ('side', 782), ('bottom', 783)):
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        if kind == 'bottom':
            img = noise_img(16, (110, 110, 118), 0.08, seed)
            bevel(img, (160, 160, 170), (60, 60, 66))
        elif kind == 'top':
            d.rectangle([0, 0, 15, 15], fill=glass + (90,), outline=(200, 225, 240, 200))
            d.ellipse([5, 5, 10, 10], fill=(150, 190, 255, 230), outline=(64, 72, 190, 255))
        else:
            d.rectangle([0, 13, 15, 15], fill=(110, 110, 118, 255))
            d.ellipse([3, 4, 12, 13], fill=glass + (110,), outline=(200, 225, 240, 220))
            d.rectangle([6, 0, 9, 4], fill=glass + (110,), outline=(200, 225, 240, 220))
            d.ellipse([5, 7, 10, 11], fill=(150, 190, 255, 200))
            d.point([(6, 8), (9, 9)], fill=(255, 255, 255, 255))
        save(img, 'blocks', 'star_retort_' + kind + '.png')


def star_vessel():
    """The Star Vessel (1.3): a stoppered crystal flask with starlight swirling inside."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([6, 1, 9, 3], fill=(120, 90, 60, 255))
    d.rectangle([6, 3, 9, 5], fill=(190, 215, 235, 160), outline=(220, 235, 250, 220))
    d.ellipse([2, 5, 13, 15], fill=(60, 80, 180, 200), outline=(220, 235, 250, 230))
    d.ellipse([4, 8, 10, 13], fill=(150, 190, 255, 220))
    for xy in ((5, 9), (9, 10), (7, 12), (11, 8)):
        img.putpixel(xy, (255, 255, 255, 255))
    save(img, 'items', 'star_vessel.png')


def star_baubles():
    """The star baubles (1.3): a night-blue cloak with a star clasp, a silver circlet set with a lens, a dark locket with
    a pale crescent."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(4, 2), (11, 2), (14, 14), (1, 14)], fill=(30, 36, 90, 255), outline=(70, 80, 160, 255))
    for xy in ((5, 8), (9, 6), (11, 11), (6, 12), (8, 10)):
        img.putpixel(xy, (220, 230, 255, 255))
    d.ellipse([6, 1, 9, 4], fill=(230, 200, 90, 255))
    save(img, 'items', 'confluence_cloak.png')
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([1, 4, 14, 13], outline=(200, 205, 220, 255))
    d.ellipse([2, 5, 13, 12], outline=(140, 145, 165, 255))
    d.ellipse([6, 2, 9, 6], fill=(150, 190, 255, 255), outline=(64, 72, 190, 255))
    save(img, 'items', 'astrolabe_circlet.png')
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(7, 0), (5, 4)], fill=(180, 180, 190, 255))
    d.line([(8, 0), (10, 4)], fill=(180, 180, 190, 255))
    d.ellipse([3, 4, 12, 14], fill=(40, 34, 70, 255), outline=(150, 140, 200, 255))
    d.ellipse([5, 6, 10, 12], fill=(230, 230, 250, 255))
    d.ellipse([7, 6, 11, 11], fill=(40, 34, 70, 255))
    save(img, 'items', 'eventide_locket.png')


def automata_art():
    """1.4: the Starlit Mote (a tiny four-pointed star, seen only in its breaking particles) and the automaton anima (a
    pale crystal heart in a Sunsteel cage, a star-blue spark at its core)."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(8, 3), (8, 12)], fill=(200, 215, 255, 200))
    d.line([(4, 8), (12, 8)], fill=(200, 215, 255, 200))
    d.ellipse([6, 6, 10, 10], fill=(235, 240, 255, 255))
    img.putpixel((8, 8), (255, 255, 255, 255))
    save(img, 'blocks', 'starlit_mote.png')
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    sun, sun_dark = (224, 158, 64), (150, 96, 40)
    d.polygon([(8, 1), (13, 6), (11, 14), (5, 14), (3, 6)], fill=(190, 205, 235, 210), outline=(230, 238, 255, 255))
    d.polygon([(8, 4), (11, 7), (10, 12), (6, 12), (5, 7)], fill=(120, 150, 220, 230))
    d.line([(3, 6), (13, 6)], fill=sun + (255,))
    d.line([(4, 10), (12, 10)], fill=sun_dark + (255,))
    d.line([(8, 1), (8, 14)], fill=sun_dark + (180,))
    d.ellipse([6, 7, 9, 10], fill=(150, 200, 255, 255))
    img.putpixel((7, 8), (255, 255, 255, 255))
    save(img, 'items', 'automaton_anima.png')


def fallen_star_art():
    """1.5: the fallen star (a white-hot five-pointed stone, cooling blue at its tips) and Starfall Cinder (a heap of
    dark grains with blue-white sparks)."""
    import math as _m
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    pts = []
    for k in range(10):
        a = -_m.pi / 2 + k * _m.pi / 5
        r = 7.0 if k % 2 == 0 else 3.0
        pts.append((8 + r * _m.cos(a), 8.5 + r * _m.sin(a)))
    d.polygon(pts, fill=(150, 190, 255, 255), outline=(90, 120, 220, 255))
    d.polygon([(8 + (x - 8) * 0.55, 8.5 + (y - 8.5) * 0.55) for x, y in pts], fill=(255, 245, 220, 255))
    img.putpixel((8, 8), (255, 255, 255, 255))
    save(img, 'blocks', 'fallen_star.png')
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([2, 7, 13, 14], fill=(46, 40, 60, 255), outline=(80, 70, 100, 255))
    d.ellipse([4, 5, 11, 11], fill=(60, 52, 78, 255))
    for xy in ((5, 9), (8, 7), (10, 10), (7, 12), (11, 8)):
        img.putpixel(xy, (190, 220, 255, 255))
    img.putpixel((8, 9), (255, 255, 255, 255))
    save(img, 'items', 'starfall_cinder.png')


def realm_art():
    """1.5: the realm crystal (pale violet-blue spires, a spent one dim), the Realm Shard and the Realm Lens (a night
    pane with every star in it)."""
    for name, bright in (('realm_crystal', True), ('realm_crystal_spent', False)):
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        body = (170, 160, 250) if bright else (80, 76, 120)
        edge = (230, 225, 255) if bright else (120, 115, 160)
        for (x0, top, w) in ((3, 6, 3), (7, 1, 3), (11, 5, 3)):
            d.polygon([(x0, 15), (x0 + w, 15), (x0 + w, top + 2), (x0 + w // 2 + 0.5, top), (x0, top + 2)],
                      fill=body + (235,), outline=edge + (255,))
        if bright:
            for xy in ((8, 4), (4, 9), (12, 8)):
                img.putpixel(xy, (255, 255, 255, 255))
        save(img, 'blocks', name + '.png')
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(8, 1), (12, 8), (8, 15), (4, 8)], fill=(170, 160, 250, 240), outline=(230, 225, 255, 255))
    d.line([(8, 2), (8, 14)], fill=(210, 205, 255, 255))
    img.putpixel((7, 6), (255, 255, 255, 255))
    save(img, 'items', 'realm_shard.png')
    img = Image.new('RGBA', (16, 16), (12, 10, 36, 210))
    px = img.load()
    rnd = random.Random(1501)
    for _ in range(14):
        x, y = rnd.randrange(1, 15), rnd.randrange(1, 15)
        px[x, y] = (235, 235, 255, 255)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=(170, 160, 250, 255))
    save(img, 'blocks', 'realm_lens.png')


def regulator_art():
    """1.5: the Celestial Regulator: a dark SpaceTime Astralite case; on top an orrery dial with the moon at its
    hand."""
    side = noise_img(16, (40, 60, 140), 0.08, 1511)
    d = ImageDraw.Draw(side)
    d.rectangle([0, 0, 15, 15], outline=(120, 150, 230, 255))
    d.rectangle([3, 5, 12, 10], fill=(16, 18, 48, 255), outline=(90, 110, 200, 255))
    for x in (5, 8, 11):
        side.putpixel((x, 7), (220, 230, 255, 255))
    save(side, 'blocks', 'celestial_regulator_side.png')
    top = noise_img(16, (40, 60, 140), 0.08, 1512)
    d = ImageDraw.Draw(top)
    d.rectangle([0, 0, 15, 15], outline=(120, 150, 230, 255))
    d.ellipse([2, 2, 13, 13], fill=(16, 18, 48, 255), outline=(150, 170, 240, 255))
    d.line([(8, 8), (11, 4)], fill=(200, 210, 255, 255))
    d.ellipse([10, 2, 13, 5], fill=(235, 235, 250, 255))
    top.putpixel((8, 8), (255, 220, 120, 255))
    save(top, 'blocks', 'celestial_regulator_top.png')


def ritual_pedestal():
    """A runed marble column, a Duskmetal cup on top with a starry inlay where the gem sits."""
    dusk = (96, 72, 120)
    top = veined(MARBLE, shade(MARBLE, 0.82)[:3], 81)
    d = ImageDraw.Draw(top)
    d.ellipse([2, 2, 13, 13], fill=dusk + (255,), outline=shade(dusk, 0.6)[:3] + (255,))
    d.ellipse([4, 4, 11, 11], fill=(18, 20, 56, 255), outline=(70, 80, 160, 255))
    px = top.load()
    for (x, y) in ((6, 6), (9, 7), (7, 9), (8, 8)):
        px[x, y] = (220, 232, 255, 255)
    save(top, 'blocks', 'ritual_pedestal_top.png')
    side = veined(MARBLE, shade(MARBLE, 0.82)[:3], 82)
    ds = ImageDraw.Draw(side)
    ds.rectangle([0, 0, 15, 2], fill=dusk + (255,))
    ds.rectangle([0, 13, 15, 15], fill=shade(MARBLE, 0.7)[:3] + (255,))
    for x in (3, 12):
        ds.line([(x, 4), (x, 11)], fill=shade(MARBLE, 0.65)[:3] + (255,))
    ds.line([(6, 6), (9, 6)], fill=(70, 90, 200, 255))
    ds.line([(7, 8), (8, 8)], fill=(70, 90, 200, 255))
    ds.line([(6, 10), (9, 10)], fill=(70, 90, 200, 255))
    save(side, 'blocks', 'ritual_pedestal_side.png')
    bottom = veined(MARBLE, shade(MARBLE, 0.82)[:3], 83)
    bevel(bottom, shade(MARBLE, 0.9)[:3], shade(MARBLE, 0.6)[:3])
    save(bottom, 'blocks', 'ritual_pedestal_bottom.png')


def constellation_gems():
    """One gem per constellation: a faceted stone in the constellation's colour, a star at its heart, in a Duskmetal
    setting (colours read from Constellations.java)."""
    import re
    src = open(os.path.join(ROOT, 'src', 'main', 'java', 'com', 'valier', 'magic', 'sorcery', 'sky', 'Constellations.java'),
               encoding='utf-8').read()
    found = re.findall(r'"(\w+)",\s*Kind\.\w+,\s*0x([0-9A-Fa-f]+),', src)
    assert len(found) == 16, len(found)
    for name, colour in found:
        col = tuple(int(colour[i:i + 2], 16) for i in (0, 2, 4))
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.polygon([(8, 1), (14, 6), (12, 14), (4, 14), (2, 6)], fill=(96, 72, 120, 255))
        d.polygon([(8, 2), (13, 6), (11, 13), (5, 13), (3, 6)], fill=col + (255,), outline=shade(col, 0.55)[:3] + (255,))
        d.polygon([(8, 2), (10, 6), (6, 6)], fill=mix(col + (255,), (255, 255, 255, 255), 0.5))
        d.line([(6, 6), (8, 12)], fill=shade(col, 0.75)[:3] + (255,))
        d.line([(10, 6), (8, 12)], fill=mix(col + (255,), (255, 255, 255, 255), 0.25))
        px = img.load()
        px[8, 8] = (255, 255, 255, 255)
        for (x, y) in ((7, 8), (9, 8), (8, 7), (8, 9)):
            px[x, y] = mix(px[x, y], (255, 255, 255, 255), 0.6)
        save(img, 'items', 'gem_' + name + '.png')


# ---------------------------------------------------------------- items

def item(draw_fn, name):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    draw_fn(img, ImageDraw.Draw(img))
    return save(img, 'items', name + '.png')


def aquamarine(img, d):
    d.polygon([(8, 2), (13, 6), (11, 13), (5, 13), (3, 6)], fill=(60, 190, 205, 255), outline=(20, 110, 140, 255))
    d.polygon([(8, 2), (10, 6), (6, 6)], fill=(150, 240, 240, 255))
    d.line([(6, 6), (8, 12)], fill=(40, 150, 175, 255))
    d.line([(10, 6), (8, 12)], fill=(90, 210, 220, 255))


def glass_lens(img, d):
    d.ellipse([2, 2, 13, 13], fill=(200, 230, 255, 110), outline=(170, 150, 90, 255))
    d.ellipse([3, 3, 12, 12], outline=(220, 200, 130, 255))
    d.line([(5, 6), (7, 4)], fill=(255, 255, 255, 220))


def starmetal_lens(img, d):
    d.ellipse([2, 2, 13, 13], fill=(150, 170, 255, 130), outline=(52, 60, 160, 255))
    d.ellipse([3, 3, 12, 12], outline=(110, 124, 230, 255))
    d.point([(4, 8), (11, 8), (8, 4), (8, 11)], fill=(200, 210, 255, 255))
    d.line([(5, 6), (7, 4)], fill=(255, 255, 255, 230))
    d.point([(9, 9)], fill=(255, 255, 255, 255))


def astral_sigil(img, d):
    # A round Iridium seal with a five-pointed star (the five great constellations), a gem at its heart.
    import math as _m
    d.ellipse([1, 1, 14, 14], fill=(180, 186, 200, 255), outline=(110, 114, 130, 255))
    d.ellipse([3, 3, 12, 12], fill=(30, 36, 84, 255))
    pts = []
    for k in range(10):
        r = 4.2 if k % 2 == 0 else 1.8
        a = -_m.pi / 2 + k * _m.pi / 5
        pts.append((7.5 + r * _m.cos(a), 7.5 + r * _m.sin(a)))
    d.polygon(pts, fill=(226, 196, 120, 255))
    img.load()[7, 7] = (255, 255, 255, 255)
    img.load()[8, 8] = (200, 220, 255, 255)


def looking_glass(img, d):
    # A short brass-and-Starmetal spyglass, eyepiece bottom left, lens top right.
    d.line([(3, 12), (12, 3)], fill=(64, 72, 160, 255), width=3)
    d.line([(3, 12), (7, 8)], fill=(170, 140, 70, 255), width=3)
    d.line([(4, 13), (13, 4)], fill=(40, 46, 110, 255))
    d.ellipse([10, 1, 14, 5], fill=(190, 225, 255, 230), outline=(110, 124, 230, 255))
    d.point([(11, 2)], fill=(255, 255, 255, 255))
    d.ellipse([1, 11, 4, 14], fill=(60, 190, 205, 255), outline=(20, 110, 140, 255))


def constellation_papers():
    """One star chart per constellation, its stars and lines read from Constellations.java (Valier's own patterns)."""
    import re
    src = open(os.path.join(ROOT, 'src', 'main', 'java', 'com', 'valier', 'magic', 'sorcery', 'sky', 'Constellations.java'),
               encoding='utf-8').read()
    pat = re.compile(r'"(\w+)",\s*Kind\.\w+,\s*0x([0-9A-Fa-f]+),.*?new int\[\]\s*\{([^}]*)\},\s*new int\[\]\s*\{([^}]*)\}', re.S)
    found = pat.findall(src)
    assert len(found) == 16, len(found)
    out = os.path.join(ASSETS, 'items', 'sorcery')
    for name, colour, stars, lines in found:
        st = [int(v) for v in stars.split(',')]
        ln = [int(v) for v in lines.split(',')]
        col = tuple(int(colour[i:i + 2], 16) for i in (0, 2, 4))
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.polygon([(1, 2), (14, 1), (15, 14), (2, 15)], fill=(214, 198, 160, 255), outline=(140, 116, 78, 255))
        d.rectangle([3, 3, 12, 12], fill=(30, 36, 76, 255))
        pts = [(3.5 + st[i] * 8.5 / 30.0, 3.5 + st[i + 1] * 8.5 / 30.0) for i in range(0, len(st), 2)]
        for a, b in zip(ln[0::2], ln[1::2]):
            d.line([pts[a], pts[b]], fill=tuple(int(c * 0.6) for c in col) + (255,))
        for (x, y) in pts:
            d.point([(int(round(x)), int(round(y)))], fill=(255, 255, 255, 255))
        img.save(os.path.join(out, 'constellation_' + name + '.png'))


def parchment(img, d):
    d.polygon([(3, 2), (13, 3), (12, 13), (2, 12)], fill=(232, 220, 182, 255), outline=(170, 150, 105, 255))
    px = img.load()
    for (x, y, c) in ((7, 5, (90, 120, 220, 255)), (7, 7, (60, 90, 200, 255)), (5, 7, (90, 120, 220, 255)),
                      (9, 7, (90, 120, 220, 255)), (7, 9, (90, 120, 220, 255))):
        px[x, y] = c
    d.line([(4, 11), (10, 11)], fill=(180, 165, 125, 255))


def rock_crystal(img, d):
    d.polygon([(7, 1), (10, 5), (10, 13), (7, 15), (5, 12), (5, 5)], fill=(225, 238, 250, 255), outline=(130, 160, 200, 255))
    d.line([(7, 2), (7, 14)], fill=(190, 215, 240, 255))
    d.polygon([(11, 7), (13, 9), (12, 14), (10, 13)], fill=(210, 228, 248, 255), outline=(130, 160, 200, 255))
    img.load()[6, 4] = (255, 255, 255, 255)


def resonating_wand(img, d):
    d.line([(2, 14), (10, 6)], fill=(110, 112, 120, 255), width=2)
    d.line([(3, 14), (10, 7)], fill=(170, 172, 180, 255))
    d.polygon([(11, 2), (14, 5), (12, 8), (9, 6)], fill=(60, 190, 205, 255), outline=(20, 110, 140, 255))
    img.load()[11, 4] = (190, 250, 250, 255)


def starlit_crystal(img, d):
    d.ellipse([3, 3, 12, 12], outline=(166, 120, 60, 255))
    d.ellipse([2, 2, 13, 13], outline=(120, 86, 40, 255))
    d.polygon([(7, 3), (10, 7), (8, 12), (5, 8)], fill=(200, 222, 255, 255), outline=(110, 140, 220, 255))
    px = img.load()
    px[7, 5] = (255, 255, 255, 255)
    for (x, y) in ((3, 4), (12, 11), (12, 4)):
        px[x, y] = (240, 220, 140, 255)


def starlight_bucket(img, d):
    d.polygon([(3, 4), (12, 4), (11, 14), (4, 14)], fill=(170, 172, 180, 255), outline=(100, 102, 110, 255))
    d.rectangle([4, 5, 11, 7], fill=(60, 100, 220, 255))
    img.load()[6, 6] = (220, 235, 255, 255)
    d.arc([3, 0, 12, 8], 180, 360, fill=(120, 122, 130, 255))


def astral_tome(img, d):
    d.rectangle([3, 2, 13, 14], fill=(36, 44, 112, 255), outline=(16, 18, 52, 255))
    d.rectangle([3, 2, 4, 14], fill=(24, 28, 80, 255))
    d.line([(13, 3), (13, 13)], fill=(230, 222, 190, 255))
    px = img.load()
    for (x, y) in ((8, 5), (8, 7), (8, 9), (6, 7), (10, 7)):
        px[x, y] = (230, 200, 90, 255)
    px[8, 7] = (255, 240, 160, 255)


# ---------------------------------------------------------------- sky

def star():
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    px = img.load()
    for y in range(32):
        for x in range(32):
            r = math.hypot(x - 15.5, y - 15.5) / 15.5
            a = max(0.0, 1 - r) ** 2.2
            spike = max(0.0, 1 - abs(x - 15.5) / 1.6) * max(0.0, 1 - r) + max(0.0, 1 - abs(y - 15.5) / 1.6) * max(0.0, 1 - r)
            a = min(1.0, a + 0.45 * spike)
            px[x, y] = (255, 255, 255, clamp(a * 255))
    return save(img, 'environment', 'star.png')


def line():
    img = Image.new('RGBA', (32, 8), (0, 0, 0, 0))
    px = img.load()
    for y in range(8):
        for x in range(32):
            a = max(0.0, 1 - abs(y - 3.5) / 3.5) ** 1.5
            px[x, y] = (255, 255, 255, clamp(a * 255))
    return save(img, 'environment', 'line.png')


# ---------------------------------------------------------------- menus

PANEL = (198, 198, 214)


def panel(d, x0, y0, x1, y1):
    d.rectangle([x0, y0, x1, y1], fill=PANEL + (255,))
    d.line([(x0, y0), (x1, y0)], fill=(255, 255, 255, 255))
    d.line([(x0, y0), (x0, y1)], fill=(255, 255, 255, 255))
    d.line([(x0, y1), (x1, y1)], fill=(85, 85, 105, 255))
    d.line([(x1, y0), (x1, y1)], fill=(85, 85, 105, 255))


def slot(d, x, y, w=18, h=18):
    d.rectangle([x, y, x + w - 1, y + h - 1], fill=(139, 139, 155, 255))
    d.line([(x, y), (x + w - 1, y)], fill=(55, 55, 75, 255))
    d.line([(x, y), (x, y + h - 1)], fill=(55, 55, 75, 255))
    d.line([(x, y + h - 1), (x + w - 1, y + h - 1)], fill=(255, 255, 255, 255))
    d.line([(x + w - 1, y), (x + w - 1, y + h - 1)], fill=(255, 255, 255, 255))


def table_gui():
    img = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    panel(d, 0, 0, 175, 165)
    for r in range(3):
        for c in range(3):
            slot(d, 29 + c * 18, 16 + r * 18)
    slot(d, 119, 30, 26, 26)
    slot(d, 9, 16, 10, 54)  # starlight gauge frame
    # empty arrow
    d.polygon([(92, 39), (106, 39), (106, 35), (113, 42), (106, 49), (106, 45), (92, 45)], fill=(150, 150, 170, 255))
    for r in range(3):
        for c in range(9):
            slot(d, 7 + c * 18, 83 + r * 18)
    for c in range(9):
        slot(d, 7 + c * 18, 141)
    # gauge fill (176, 0), 8 x 52: deep blue to white with flecks
    rnd = random.Random(5)
    px = img.load()
    for y in range(52):
        for x in range(8):
            t = 1 - y / 51
            col = mix((40, 60, 170, 255), (220, 235, 255, 255), t)
            if rnd.random() < 0.06:
                col = (255, 255, 255, 255)
            px[176 + x, y] = col
    # arrow fill (176, 52), 22 x 15
    d.polygon([(176, 56), (190, 56), (190, 52), (197, 59), (190, 66), (190, 62), (176, 62)], fill=(110, 160, 255, 255))
    return save(img, 'gui', 'luminous_table.png')


def preview(paths):
    tiles = [Image.open(p).convert('RGBA') for p in paths]
    scale, cols = 6, 10
    rows = (len(tiles) + cols - 1) // cols
    sheet = Image.new('RGBA', (cols * (16 * scale + 8) + 8, rows * (16 * scale + 8) + 8), (40, 40, 48, 255))
    for i, t in enumerate(tiles):
        t = t.crop((0, 0, 16, 16)).resize((16 * scale, 16 * scale), Image.NEAREST)
        x, y = 8 + (i % cols) * (16 * scale + 8), 8 + (i // cols) * (16 * scale + 8)
        sheet.alpha_composite(t, (x, y))
    out = os.path.join(ROOT, 'docs', 'sorcery', 'textures-preview.png')
    os.makedirs(os.path.dirname(out), exist_ok=True)
    sheet.save(out)
    return out


def main():
    marble_set('marble', MARBLE, 100)
    marble_set('sooty_marble', SOOTY, 200)
    rock_crystal_ore()
    aquamarine_ore()
    luminous_table()
    starlight_generator()
    lenses()
    liquid_starlight()
    lightwell()
    starlight_altar()
    for fn, name in ((aquamarine, 'aquamarine'), (glass_lens, 'glass_lens'), (parchment, 'parchment'), (starmetal_lens, 'starmetal_lens'), (looking_glass, 'looking_glass'), (astral_sigil, 'astral_sigil'),
                     (rock_crystal, 'rock_crystal'), (resonating_wand, 'resonating_wand'), (astral_tome, 'astral_tome'), (starlit_crystal, 'starlit_crystal'), (starlight_bucket, 'starlight_bucket')):
        item(fn, name)
    constellation_papers()
    constellation_gems()
    attunement_altar()
    ritual_pedestal()
    celestial_altar()
    starlight_nodes()
    luv_machines()
    crops()
    boon_icons()
    star_fractions()
    athanor_parts()
    star_vessel()
    star_baubles()
    automata_art()
    fallen_star_art()
    realm_art()
    regulator_art()
    astral_gateway()
    endgame()
    star()
    line()
    table_gui()
    if '--preview' in sys.argv:
        blocks = sorted(os.path.join(ASSETS, 'blocks', 'sorcery', f) for f in os.listdir(os.path.join(ASSETS, 'blocks', 'sorcery')))
        items = sorted(os.path.join(ASSETS, 'items', 'sorcery', f) for f in os.listdir(os.path.join(ASSETS, 'items', 'sorcery')))
        print('preview:', preview(blocks + items))
    print('textures written to', ASSETS)


if __name__ == '__main__':
    main()
