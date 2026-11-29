"""Draws Valier Sorcery's 1.1 (Confluence Circles) textures from code: the star inlays, the Calling foci, the bosses'
trophies and the bosses themselves. No image is used as input; nothing is copied or traced from any mod. Run from
anywhere:

    python tools/gen_textures_sorcery_confluence.py
"""
import math
import os
import random

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures')


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(rgb, f):
    return tuple(clamp(c * f) for c in rgb[:3])


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def save(img, kind, *path):
    out = os.path.join(ASSETS, kind, 'sorcery', *path)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    img.save(out)
    return out


def noise(w, h, base, spread, seed, alpha=255):
    rnd = random.Random(seed)
    img = Image.new('RGBA', (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            px[x, y] = shade(base, 1 + (rnd.random() - 0.5) * spread) + (alpha,)
    return img


def glow_dot(px, x, y, rgb, w, h, r=1.6, strength=1.0):
    for yy in range(max(0, int(y - r - 1)), min(h, int(y + r + 2))):
        for xx in range(max(0, int(x - r - 1)), min(w, int(x + r + 2))):
            d = math.hypot(xx - x, yy - y)
            if d <= r:
                t = (1 - d / r) * strength
                o = px[xx, yy]
                px[xx, yy] = mix(o[:3], rgb, t) + (max(o[3], clamp(255 * t)),)


def outline(img, rgb):
    """A one-pixel dark edge around the opaque shape (item icons)."""
    px = img.load()
    w, h = img.size
    edge = []
    for y in range(h):
        for x in range(w):
            if px[x, y][3] != 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                xx, yy = x + dx, y + dy
                if 0 <= xx < w and 0 <= yy < h and px[xx, yy][3] > 128:
                    edge.append((x, y))
                    break
    for x, y in edge:
        px[x, y] = rgb + (255,)


def cracks(img, rgb, seed, n=5, length=10, region=None):
    """Glowing cracks: short random walks of a hot colour."""
    px = img.load()
    w, h = img.size
    x0, y0, x1, y1 = region or (0, 0, w, h)
    rnd = random.Random(seed)
    for _ in range(n):
        x, y = rnd.uniform(x0, x1), rnd.uniform(y0, y1)
        a = rnd.uniform(0, 6.28)
        for _ in range(length):
            ix, iy = int(x), int(y)
            if x0 <= ix < x1 and y0 <= iy < y1:
                px[ix, iy] = mix(px[ix, iy][:3], rgb, 0.85) + (255,)
            a += rnd.uniform(-0.8, 0.8)
            x += math.cos(a)
            y += math.sin(a)


def rect(img, box, base, spread, seed, trim=None):
    """Fills a UV region with noise and an optional trim edge."""
    x0, y0, x1, y1 = box
    px = img.load()
    rnd = random.Random(seed)
    for y in range(y0, y1):
        for x in range(x0, x1):
            px[x, y] = shade(base, 1 + (rnd.random() - 0.5) * spread) + (255,)
    if trim:
        for x in range(x0, x1):
            px[x, y0] = trim + (255,)
            px[x, y1 - 1] = shade(trim, 0.6) + (255,)


# ---------------------------------------------------------------- star inlays (blocks, 16 x 16)

def inlays():
    for name, base, line, glint, seed in (
        ('rock_crystal', (218, 222, 230), (150, 190, 235), (240, 250, 255), 31),
        ('starmetal', (44, 52, 110), (190, 200, 240), (255, 255, 255), 37),
    ):
        img = noise(16, 16, base, 0.10, seed)
        px = img.load()
        d = ImageDraw.Draw(img)
        # a four-pointed star across the tile and a thin border: the star half of a circle's ring
        for (ax, ay, bx, by) in ((8, 1, 8, 14), (1, 8, 14, 8), (3, 3, 12, 12), (12, 3, 3, 12)):
            d.line((ax, ay, bx, by), fill=line + (255,))
        for x in range(16):
            px[x, 0] = shade(line, 0.8) + (255,)
            px[x, 15] = shade(line, 0.5) + (255,)
            px[0, x] = shade(line, 0.8) + (255,)
            px[15, x] = shade(line, 0.5) + (255,)
        glow_dot(px, 8, 8, glint, 16, 16, 2.4)
        rnd = random.Random(seed + 5)
        for _ in range(4):
            glow_dot(px, rnd.uniform(3, 13), rnd.uniform(3, 13), glint, 16, 16, 1.1, 0.8)
        save(img, 'blocks', 'confluence', 'star_inlay_' + name + '.png')
    side = noise(16, 16, (90, 100, 150), 0.12, 41)
    save(side, 'blocks', 'confluence', 'star_inlay_side.png')


# ---------------------------------------------------------------- item icons (16 x 16)

def icon():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def gem(img, cx, cy, r, rgb, facets=6):
    d = ImageDraw.Draw(img)
    pts = [(cx + r * math.cos(i * 2 * math.pi / facets - math.pi / 2), cy + r * math.sin(i * 2 * math.pi / facets - math.pi / 2)) for i in range(facets)]
    d.polygon(pts, fill=rgb + (255,))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3] and math.hypot(x - cx, y - cy) <= r:
                t = (x - cx + y - cy) / (2 * r + 0.01)
                px[x, y] = shade(rgb, 1.25 - 0.5 * (t + 0.5)) + (255,)
    glow_dot(px, cx - r * 0.35, cy - r * 0.35, (255, 255, 255), 16, 16, 1.2, 0.9)


def ring(img, cx, cy, r, rgb, width=1.5):
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if abs(d - r) <= width / 2:
                f = 1.2 - 0.4 * ((y - cy + r) / (2 * r))
                px[x, y] = shade(rgb, f) + (255,)


def foci():
    brass, silver, dark = (196, 150, 70), (200, 205, 220), (40, 36, 48)
    ember, star, aurora = (255, 140, 40), (120, 170, 255), (120, 240, 190)
    out = {}
    img = icon(); ring(img, 8, 8, 6, brass, 2); gem(img, 8, 8, 3.5, (170, 210, 255), 8); out['celestial_focus'] = img
    img = icon(); ring(img, 8, 8, 6, brass, 2); gem(img, 8, 8, 4, ember, 6); out['ember_focus'] = img
    img = icon(); ring(img, 8, 8, 6, silver, 2); gem(img, 8, 8, 4, star, 4); out['star_focus'] = img
    img = icon()
    d = ImageDraw.Draw(img)
    d.rectangle((3, 3, 12, 12), fill=(110, 84, 48, 255))
    d.rectangle((5, 5, 10, 10), fill=dark + (255,))
    cracks(img, (255, 150, 60), 7, n=3, length=6, region=(3, 3, 13, 13))
    out['broken_automaton_core'] = img
    img = icon()
    gem(img, 8, 8, 5, ember, 6)
    px = img.load()
    for y in range(16):
        for x in range(8, 16):
            if px[x, y][3]:
                px[x, y] = mix(px[x, y][:3], star, 0.85) + (255,)
    out['unbalanced_focus'] = img
    img = icon(); ring(img, 8, 8, 6, (50, 60, 130), 2.5); gem(img, 8, 8, 3.8, (200, 225, 255), 12); out['starmetal_lens_focus'] = img
    img = icon(); gem(img, 8, 8, 5.5, aurora, 5)
    px = img.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3]:
                px[x, y] = mix(px[x, y][:3], (200, 120, 255), y / 16 * 0.7) + (255,)
    out['aurora_focus'] = img
    # the sky rites' centres: a brass or silver disc with the rite's sign
    def disc(rim, face):
        im = icon()
        ImageDraw.Draw(im).ellipse((2, 2, 13, 13), fill=face + (255,))
        ring(im, 8, 8, 6, rim, 1.5)
        return im
    img = disc(silver, (120, 170, 230))  # Clearsky: a sun breaking a cloud
    d = ImageDraw.Draw(img)
    d.ellipse((5, 4, 10, 9), fill=(255, 220, 90, 255))
    d.rectangle((4, 9, 11, 11), fill=(235, 240, 250, 255))
    out['clearsky_focus'] = img
    img = disc(brass, (110, 170, 240))  # clear: a sun
    glow_dot(img.load(), 8, 8, (255, 230, 100), 16, 16, 3.2)
    out['weather_clear_focus'] = img
    img = disc(brass, (90, 110, 150))  # rain: drops
    px = img.load()
    for (x, y) in ((5, 5), (9, 4), (7, 8), (10, 9), (5, 10)):
        px[x, y] = (120, 190, 255, 255)
        px[x, y + 1] = (90, 150, 230, 255)
    out['weather_rain_focus'] = img
    img = disc(brass, (60, 64, 90))  # storm: a bolt
    ImageDraw.Draw(img).line([(9, 3), (6, 8), (9, 8), (6, 13)], fill=(255, 240, 120, 255))
    out['weather_storm_focus'] = img
    img = disc(brass, (150, 110, 80))  # dawn: a rising sun
    d = ImageDraw.Draw(img)
    d.pieslice((4, 6, 12, 14), 180, 360, fill=(255, 190, 80, 255))
    d.line([(3, 10), (12, 10)], fill=(90, 60, 50, 255))
    out['dawn_focus'] = img
    img = disc(silver, (70, 60, 120))  # dusk: a setting sun under the first stars
    d = ImageDraw.Draw(img)
    d.pieslice((4, 7, 12, 15), 180, 360, fill=(230, 110, 70, 255))
    img.load()[5, 4] = (240, 240, 255, 255)
    img.load()[10, 5] = (240, 240, 255, 255)
    out['dusk_focus'] = img
    img = disc(silver, (150, 200, 240))  # Skyward: a wing
    ImageDraw.Draw(img).polygon([(4, 10), (8, 4), (12, 5), (9, 8), (12, 9), (8, 11)], fill=(250, 250, 255, 255))
    out['skyward_focus'] = img
    img = disc(silver, (30, 30, 70))  # the Vigil: a constellation
    px = img.load()
    pts = [(5, 5), (8, 7), (11, 5), (9, 10), (6, 11)]
    d = ImageDraw.Draw(img)
    d.line(pts, fill=(110, 130, 210, 255))
    for (x, y) in pts:
        glow_dot(px, x, y, (240, 245, 255), 16, 16, 1.1)
    out['vigil_focus'] = img
    for name, im in out.items():
        outline(im, (24, 20, 28))
        save(im, 'items', 'confluence', 'focus_' + name + '.png')


def trophies():
    out = {}
    img = icon()
    d = ImageDraw.Draw(img)
    d.polygon([(8, 14), (2, 7), (4, 3), (8, 5), (12, 3), (14, 7)], fill=(180, 50, 20, 255))
    cracks(img, (255, 190, 60), 3, n=3, length=6)
    out['wardens_heart'] = img
    img = icon()
    d = ImageDraw.Draw(img)
    d.polygon([(8, 1), (14, 4), (13, 10), (8, 15), (3, 10), (2, 4)], fill=(180, 190, 215, 255))
    d.polygon([(8, 4), (11, 6), (10, 10), (8, 12), (6, 10), (5, 6)], fill=(90, 130, 230, 255))
    glow_dot(img.load(), 8, 7, (230, 240, 255), 16, 16, 1.6)
    out['starfallen_crest'] = img
    img = icon()
    d = ImageDraw.Draw(img)
    d.polygon([(8, 14), (2, 7), (4, 3), (8, 5)], fill=(230, 120, 40, 255))
    d.polygon([(8, 14), (14, 7), (12, 3), (8, 5)], fill=(90, 140, 240, 255))
    out['twin_heart'] = img
    img = icon()
    px = img.load()
    for y in range(16):
        for x in range(16):
            dd = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            a = math.atan2(y - 8, x - 8)
            tooth = 6 + (1.5 if math.cos(a * 8) > 0.3 else 0)
            if 2.2 < dd <= tooth:
                px[x, y] = shade((170, 140, 90), 1.15 - dd / 12) + (255,)
    out['colossus_gear'] = img
    img = icon()
    d = ImageDraw.Draw(img)
    d.polygon([(8, 1), (12, 7), (9, 15), (5, 9)], fill=(150, 80, 200, 255))
    d.polygon([(8, 1), (9, 15), (5, 9)], fill=(240, 130, 60, 255))
    out['dissonant_shard'] = img
    img = icon()
    d = ImageDraw.Draw(img)
    d.ellipse((3, 3, 12, 12), fill=(16, 14, 28, 255))
    ring(img, 8, 8, 5.2, (90, 80, 140), 1)
    glow_dot(img.load(), 6, 6, (120, 110, 200), 16, 16, 1.2, 0.6)
    out['starless_core'] = img
    img = icon()
    d = ImageDraw.Draw(img)
    d.polygon([(3, 3), (13, 5), (12, 12), (5, 13)], fill=(110, 230, 190, 255))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3]:
                px[x, y] = mix(px[x, y][:3], (190, 120, 255), (x + y) / 30) + (255,)
                if (x + y) % 4 == 0:
                    px[x, y] = shade(px[x, y][:3], 1.25) + (255,)
    out['aurora_scale'] = img
    img = icon()
    d = ImageDraw.Draw(img)
    d.rectangle((2, 4, 13, 10), fill=(120, 100, 80, 255))
    d.rectangle((3, 5, 12, 9), fill=(160, 135, 95, 255))
    d.rectangle((7, 10, 8, 15), fill=(90, 60, 40, 255))
    cracks(img, (255, 170, 60), 5, n=2, length=5, region=(2, 4, 14, 11))
    out['forge_fathers_hammerhead'] = img
    for name, im in out.items():
        outline(im, (24, 20, 28))
        save(im, 'items', 'confluence', 'trophy_' + name + '.png')


# ---------------------------------------------------------------- bosses (entity textures)

def golem_tex(name, base, hot, seed, metal=False):
    """64 x 64 on the Ancient Golem model's UV layout: plating with glowing seams, eyes on the head's front."""
    img = noise(64, 64, base, 0.22 if not metal else 0.12, seed)
    cracks(img, hot, seed + 1, n=26, length=12)
    px = img.load()
    if metal:  # rivets and plate lines
        for y in range(0, 64, 8):
            for x in range(64):
                px[x, y] = shade(base, 0.6) + (255,)
        for y in range(4, 64, 8):
            for x in range(2, 64, 8):
                px[x, y] = shade(base, 1.5) + (255,)
    # head front face: (40, 40) to (48, 48) for the 8 x 8 x 8 head at (32, 32)
    for ex in (42, 45):
        glow_dot(px, ex + 0.5, 43.5, hot, 64, 64, 1.3)
    # the chest (body2 front: 22..31, 6..14): a glowing core
    glow_dot(px, 26.5, 10, hot, 64, 64, 2.6)
    save(img, 'entity', name + '.png')


def biped_tex(name, base, trim, eye, seed, translucent=False):
    """64 x 32 on the vanilla biped UV layout: armour plates, a trim, a visor slit on the face."""
    a = 200 if translucent else 255
    img = noise(64, 32, base, 0.18, seed, alpha=a)
    px = img.load()
    # plate seams on body, arms and legs
    for y in (20, 26):
        for x in range(0, 56):
            px[x, y] = shade(base, 0.55) + (a,)
    for (x0, x1) in ((20, 28), (44, 48), (4, 8)):  # fronts of body, arm, leg
        for x in range(x0, x1):
            px[x, 16] = trim + (255,)
            px[x, 31] = shade(trim, 0.7) + (255,)
    # face (8..16, 8..16): a visor slit with eyes
    for x in range(8, 16):
        px[x, 11] = shade(base, 0.3) + (255,)
    for ex in (10, 13):
        glow_dot(px, ex + 0.5, 11.5, eye, 64, 32, 1.1)
    # hat layer (32..64, 0..16) left clear except a crest line
    for y in range(0, 16):
        for x in range(32, 64):
            px[x, y] = (0, 0, 0, 0)
    for x in range(40, 48):
        px[x, 8] = trim + (255,)
    save(img, 'entity', name + '.png')


def orb_tex(name, core, shell, shard, seed):
    """64 x 32 for ModelOrb: the core box at (0, 0) 10^3, the shell at (0, 20) 6^3, shards at (40, 0) and (40, 8)."""
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    rect(img, (0, 0, 40, 20), core, 0.25, seed)
    cracks(img, shade(core, 1.6), seed + 3, n=10, length=8, region=(0, 0, 40, 20))
    rect(img, (0, 20, 24, 32), shell, 0.2, seed + 1)
    rect(img, (40, 0, 52, 16), shard, 0.2, seed + 2, trim=shade(shard, 1.4))
    px = img.load()
    for x in range(0, 40, 10):
        glow_dot(px, x + 5, 15, (255, 255, 255), 64, 32, 1.4, 0.7)
    save(img, 'entity', name + '.png')


def serpent_tex():
    """64 x 32 for the Aurora Serpent's head (skull at (0, 0), jaw at (32, 0), horns at (40, 16)) and its segments
    (0, 16)."""
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(61)
    for y in range(32):
        for x in range(64):
            t = (x / 64 + y / 32) / 2
            c = mix((90, 230, 180), (180, 110, 250), t)
            if (x + 2 * y) % 5 == 0:
                c = shade(c, 1.2)
            px[x, y] = shade(c, 1 + (rnd.random() - 0.5) * 0.15) + (255,)
    for x in range(40, 56):  # horns: pale
        for y in range(16, 26):
            px[x, y] = shade((230, 240, 255), 1 - (y - 16) / 30) + (255,)
    for ex in (14, 22):  # eyes on the skull's front (12..20, 12..18)
        glow_dot(px, ex, 14, (255, 255, 230), 64, 32, 1.2)
    save(img, 'entity', 'aurora_serpent.png')


def bosses():
    golem_tex('cinder_warden', (70, 40, 32), (255, 130, 30), 71)
    golem_tex('hollow_colossus', (110, 96, 72), (120, 220, 255), 73, metal=True)
    biped_tex('starfallen_knight', (150, 160, 190), (110, 150, 255), (180, 220, 255), 75)
    biped_tex('starless', (20, 18, 30), (60, 50, 100), (140, 120, 220), 77, translucent=True)
    biped_tex('forge_father', (96, 64, 44), (230, 150, 50), (255, 190, 80), 79)
    orb_tex('twin_ember', (230, 110, 30), (255, 200, 90), (180, 90, 40), 81)
    orb_tex('twin_star', (70, 110, 230), (190, 220, 255), (90, 100, 170), 83)
    orb_tex('dissonant', (140, 70, 170), (240, 140, 60), (90, 60, 130), 85)
    serpent_tex()


if __name__ == '__main__':
    inlays()
    foci()
    trophies()
    bosses()
    print('ok')
