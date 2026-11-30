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
    img = disc(silver, (40, 90, 60))  # Timeless Vigil: an hourglass over a sprout
    d = ImageDraw.Draw(img)
    d.polygon([(5, 3), (11, 3), (8, 8)], fill=(240, 220, 150, 255))
    d.polygon([(5, 13), (11, 13), (8, 8)], fill=(200, 180, 110, 255))
    d.line([(5, 3), (11, 3)], fill=(230, 230, 240, 255))
    d.line([(5, 13), (11, 13)], fill=(230, 230, 240, 255))
    img.load()[8, 11] = (120, 230, 120, 255)
    img.load()[7, 10] = (120, 230, 120, 255)
    out['timeless_focus'] = img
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
    img = icon()  # 1.5: the Key of the Dim Isle, a pale key with a star bow
    d = ImageDraw.Draw(img)
    d.ellipse((2, 2, 8, 8), outline=(200, 210, 240, 255))
    d.line([(7, 7), (13, 13)], fill=(200, 210, 240, 255))
    d.line([(11, 11), (13, 9)], fill=(200, 210, 240, 255))
    d.line([(12, 12), (14, 10)], fill=(200, 210, 240, 255))
    glow_dot(img.load(), 5, 5, (230, 240, 255), 16, 16, 1.4)
    out['dim_warden_key'] = img
    img = icon()  # 1.5: the Last Light, a flame of both arts
    d = ImageDraw.Draw(img)
    d.polygon([(8, 1), (12, 8), (10, 14), (6, 14), (4, 8)], fill=(240, 170, 80, 255))
    d.polygon([(8, 4), (10, 9), (9, 13), (7, 13), (6, 9)], fill=(190, 210, 255, 255))
    glow_dot(img.load(), 8, 10, (255, 255, 255), 16, 16, 1.6)
    out['last_light'] = img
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

def box_faces(u, v, w, h, d):
    """The six faces of a model box drawn at texture offset (u, v), as (x0, y0, x1, y1) rectangles (ModelBox's
    layout: top and bottom above, then right, front, left and back in a row)."""
    return {
        'top': (u + d, v, u + d + w, v + d),
        'bottom': (u + d + w, v, u + d + 2 * w, v + d),
        'right': (u, v + d, u + d, v + d + h),
        'front': (u + d, v + d, u + d + w, v + d + h),
        'left': (u + d + w, v + d, u + 2 * d + w, v + d + h),
        'back': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
    }


FACE_LIGHT = {'top': 1.18, 'front': 1.0, 'back': 0.86, 'right': 0.9, 'left': 0.9, 'bottom': 0.7}


def paint_box(img, rnd, u, v, w, h, d, base, spread=0.14, grad=0.22, edge=0.25, alpha=255):
    """Shades every face of a box: a light per face, a top-to-bottom gradient, noise, and lit/dark edges."""
    px = img.load()
    faces = box_faces(u, v, w, h, d)
    for name, (x0, y0, x1, y1) in faces.items():
        f = FACE_LIGHT[name]
        hh = max(1, y1 - y0 - 1)
        for y in range(y0, y1):
            g = 1 + grad * (0.5 - (y - y0) / hh) if name not in ('top', 'bottom') else 1
            for x in range(x0, x1):
                c = shade(base, f * g * (1 + (rnd.random() - 0.5) * spread))
                if y == y0 or x == x0:
                    c = shade(c, 1 + edge)
                elif y == y1 - 1 or x == x1 - 1:
                    c = shade(c, 1 - edge)
                px[x, y] = c + (alpha,)
    return faces


def glow_line(px, pts, rgb, w, h, core=1.0):
    """A glowing seam: a hot core line with a soft halo."""
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
        for i in range(n):
            t = i / max(1, n - 1)
            glow_dot(px, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, rgb, w, h, 1.6, 0.35)
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
        for i in range(n):
            t = i / max(1, n - 1)
            xi, yi = int(round(x0 + (x1 - x0) * t)), int(round(y0 + (y1 - y0) * t))
            if 0 <= xi < w and 0 <= yi < h:
                o = px[xi, yi]
                px[xi, yi] = mix(o[:3], shade(rgb, 1.15), core) + (255,)


def seams(px, rect, rgb, rnd, n, w, h):
    """n glowing cracks wandering inside a face."""
    x0, y0, x1, y1 = rect
    if x1 - x0 < 3 or y1 - y0 < 3:
        return
    for _ in range(n):
        x, y = rnd.uniform(x0 + 1, x1 - 1), rnd.uniform(y0 + 1, y1 - 1)
        pts = [(x, y)]
        a = rnd.uniform(0, 6.28)
        for _ in range(rnd.randint(2, 4)):
            a += rnd.uniform(-1.0, 1.0)
            x = min(x1 - 1, max(x0, x + math.cos(a) * rnd.uniform(1.5, 3)))
            y = min(y1 - 1, max(y0, y + math.sin(a) * rnd.uniform(1.5, 3)))
            pts.append((x, y))
        glow_line(px, pts, rgb, w, h, 0.85)


# the Ancient Golem model's boxes (u, v, w, h, d), as Embers' ModelGolem lays them out
GOLEM = {'leg': (0, 0, 4, 10, 4), 'belly': (16, 16, 8, 4, 4), 'chest': (16, 0, 9, 8, 6), 'arm': (48, 0, 4, 12, 4),
         'fist': (0, 32, 5, 5, 5), 'head': (32, 32, 8, 8, 8)}


def golem_tex(name, base, hot, seed, metal=False):
    """64 x 64 on the golem model's layout. Stone: blocks with mortar and glowing magma seams. Metal: riveted plates
    with panel lines and verdigris."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    px = img.load()
    for part, (u, v, w, h, d) in GOLEM.items():
        faces = paint_box(img, rnd, u, v, w, h, d, base, spread=0.18 if not metal else 0.08)
        for fname, (x0, y0, x1, y1) in faces.items():
            if metal:  # panel lines every 4 px, rivets at the corners, a little verdigris
                for y in range(y0 + 3, y1 - 1, 4):
                    for x in range(x0, x1):
                        px[x, y] = shade(base, 0.62) + (255,)
                for (rx, ry) in ((x0 + 1, y0 + 1), (x1 - 2, y0 + 1), (x0 + 1, y1 - 2), (x1 - 2, y1 - 2)):
                    if x0 <= rx < x1 and y0 <= ry < y1:
                        px[rx, ry] = shade(base, 1.45) + (255,)
                for _ in range((x1 - x0) * (y1 - y0) // 20):
                    xx, yy = rnd.randrange(x0, x1), rnd.randrange(y0, y1)
                    px[xx, yy] = mix(px[xx, yy][:3], (90, 160, 130), 0.5) + (255,)
            else:  # stone blocks: a mortar line across every 4 px
                for y in range(y0 + 3, y1 - 1, 4):
                    for x in range(x0, x1):
                        px[x, y] = shade(base, 0.55) + (255,)
            if fname in ('front', 'back', 'left', 'right') and (x1 - x0) * (y1 - y0) >= 16:
                seams(px, faces[fname], hot, rnd, 1 if part != 'chest' else 2, 64, 64)
    hf = box_faces(*GOLEM['head'])['front']  # brow ridge and two eyes
    for x in range(hf[0], hf[2]):
        px[x, hf[1] + 2] = shade(base, 0.5) + (255,)
    for ex in (hf[0] + 2, hf[0] + 5):
        glow_dot(px, ex + 0.5, hf[1] + 4, hot, 64, 64, 1.5)
        px[ex, hf[1] + 4] = shade(hot, 1.3) + (255,)
    cf = box_faces(*GOLEM['chest'])['front']  # a core in a ring on the chest
    cx, cy = (cf[0] + cf[2]) / 2 - 0.5, (cf[1] + cf[3]) / 2
    for ang in range(0, 360, 20):
        rx, ry = int(cx + math.cos(math.radians(ang)) * 2.6), int(cy + math.sin(math.radians(ang)) * 2.6)
        px[rx, ry] = shade(base, 1.5 if metal else 0.45) + (255,)
    glow_dot(px, cx, cy, hot, 64, 64, 2.2)
    glow_dot(px, cx, cy, (255, 255, 230), 64, 64, 0.9)
    save(img, 'entity', name + '.png')


# the vanilla biped's boxes: head, body, right arm, right leg (the left ones mirror these)
BIPED = {'head': (0, 0, 8, 8, 8), 'body': (16, 16, 8, 12, 4), 'arm': (40, 16, 4, 12, 4), 'leg': (0, 16, 4, 12, 4)}


def clear_hat(px):
    for x in range(32, 64):
        for y in range(0, 16):
            px[x, y] = (0, 0, 0, 0)


def biped_tex(name, base, trim, eye, seed, translucent=False, style='plate'):
    """64 x 32 on the biped layout, shaded face by face.
    'plate': armour plates with a trim, a visor and a star on the chest (the Starfallen Knight).
    'shade': a dark body with star-specks fading out and a hood (the Starless).
    'smith': a dwarf smith: skin, a leather apron, a braided beard, ember-lit eyes (the Forge-Father)."""
    rnd = random.Random(seed)
    a = 215 if translucent else 255
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    px = img.load()
    faces = {}
    for part, (u, v, w, h, d) in BIPED.items():
        faces[part] = paint_box(img, rnd, u, v, w, h, d, base, spread=0.12, alpha=a)
    hf, bf = faces['head']['front'], faces['body']['front']
    if style == 'plate':
        for part in ('body', 'arm', 'leg'):  # plate bands with a trim at the top
            for fname, (x0, y0, x1, y1) in faces[part].items():
                if fname in ('top', 'bottom'):
                    continue
                for x in range(x0, x1):
                    px[x, y0] = trim + (255,)
                for y in range(y0 + 4, y1, 4):
                    for x in range(x0, x1):
                        px[x, y] = shade(base, 0.6) + (255,)
        for x in range(hf[0] + 1, hf[2] - 1):  # the visor: a T slit with eyes behind it
            px[x, hf[1] + 3] = (20, 22, 34, 255)
        for y in range(hf[1] + 3, hf[3] - 1):
            px[hf[0] + 3, y] = (20, 22, 34, 255)
            px[hf[0] + 4, y] = (20, 22, 34, 255)
        for ex in (hf[0] + 2, hf[0] + 5):
            glow_dot(px, ex + 0.5, hf[1] + 3.5, eye, 64, 32, 1.1)
        cx, cy = (bf[0] + bf[2]) / 2 - 0.5, bf[1] + 4  # a four-pointed star on the chest
        for k in range(-2, 3):
            px[int(cx + k), int(cy)] = trim + (255,)
            px[int(cx), int(cy + k)] = trim + (255,)
        glow_dot(px, cx, cy, eye, 64, 32, 1.3)
        clear_hat(px)
        for y in range(0, 8):  # a crest on the hat layer
            px[44, y] = trim + (255,)
    elif style == 'shade':
        for part in faces:  # star-specks that fade toward the bottom
            for fname, (x0, y0, x1, y1) in faces[part].items():
                for _ in range(max(1, (x1 - x0) * (y1 - y0) // 14)):
                    xx, yy = rnd.randrange(x0, x1), rnd.randrange(y0, y1)
                    t = 1 - (yy - y0) / max(1, y1 - y0)
                    px[xx, yy] = mix(px[xx, yy][:3], (170, 160, 240), 0.6 * t) + (a,)
        for x in range(hf[0] + 1, hf[2] - 1):  # the hood's dark opening
            for y in range(hf[1] + 2, hf[3]):
                px[x, y] = (6, 4, 12, 255)
        for ex in (hf[0] + 2, hf[0] + 5):
            glow_dot(px, ex + 0.5, hf[1] + 4.5, eye, 64, 32, 1.0)
        clear_hat(px)
    elif style == 'smith':
        skin, leather, beard = (196, 140, 106), (92, 58, 36), (150, 140, 130)
        paint_box(img, rnd, *BIPED['head'], skin, spread=0.08)
        paint_box(img, rnd, *BIPED['arm'], skin, spread=0.08)
        for x in range(hf[0], hf[2]):  # hair and brow
            px[x, hf[1]] = beard + (255,)
            px[x, hf[1] + 2] = shade(skin, 0.7) + (255,)
        for ex in (hf[0] + 2, hf[0] + 5):
            px[ex, hf[1] + 3] = shade(eye, 1.2) + (255,)
        for y in range(hf[1] + 5, hf[3]):  # the beard, in braids
            for x in range(hf[0] + 1, hf[2] - 1):
                px[x, y] = shade(beard, 0.85 + 0.25 * ((x + y) % 2)) + (255,)
        for x in range(hf[0] + 2, hf[2] - 2):
            px[x, hf[1] + 5] = (40, 30, 30, 255)  # the mouth line
        for y in range(bf[1] + 2, bf[3]):  # the apron, with a hammer sigil
            for x in range(bf[0] + 1, bf[2] - 1):
                px[x, y] = shade(leather, 0.9 + 0.2 * rnd.random()) + (255,)
        for x in range(bf[0], bf[2]):
            px[x, bf[1] + 8] = trim + (255,)
        cx = (bf[0] + bf[2]) // 2
        for x in range(cx - 2, cx + 2):
            px[x, bf[1] + 4] = trim + (255,)
        for y in range(bf[1] + 4, bf[1] + 8):
            px[cx - 1, y] = shade(trim, 0.8) + (255,)
        seams(px, faces['leg']['front'], eye, rnd, 1, 64, 32)
        clear_hat(px)
    save(img, 'entity', name + '.png')


def orb_tex(name, core, shell, shard, seed):
    """64 x 32 for ModelOrb: the core box (0, 0) 10^3 with facets and a burning centre, the shell (0, 20) 6^3, the
    shards (40, 0) and (40, 8)."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    px = img.load()
    faces = paint_box(img, rnd, 0, 0, 10, 10, 10, core, spread=0.12, grad=0.35)
    for fname, (x0, y0, x1, y1) in faces.items():  # facets: a bevelled diagonal, a bright centre
        for i in range(min(x1 - x0, y1 - y0)):
            px[x0 + i, y0 + i] = shade(core, 1.35) + (255,)
        glow_dot(px, (x0 + x1) / 2, (y0 + y1) / 2, shade(core, 1.8), 64, 32, 2.0, 0.8)
    paint_box(img, rnd, 0, 20, 6, 6, 6, shell, spread=0.1)
    for v in (0, 8):
        paint_box(img, rnd, 40, v, 3, 6, 3, shard, spread=0.1, edge=0.4)
    save(img, 'entity', name + '.png')


def serpent_tex():
    """64 x 32 for the Aurora Serpent: the skull (0, 0) 8x6x12, the jaw (32, 0) 6x2x10, the horns (40, 16) 2x2x8 and
    the body segments (0, 16) 8^3; scales in aurora bands."""
    rnd = random.Random(61)
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    px = img.load()

    def aurora(x, y):
        t = (math.sin(x * 0.25) + math.sin(y * 0.4 + x * 0.1)) * 0.25 + 0.5
        return mix((70, 230, 170), (170, 100, 250), t)

    for (u, v, w, h, d) in ((0, 0, 8, 6, 12), (32, 0, 6, 2, 10), (0, 16, 8, 8, 8)):
        for fname, (x0, y0, x1, y1) in box_faces(u, v, w, h, d).items():
            for y in range(y0, y1):
                for x in range(x0, x1):
                    c = shade(aurora(x, y), FACE_LIGHT[fname] * (1 + (rnd.random() - 0.5) * 0.1))
                    if (x + 2 * y) % 4 == 0:  # scale rows
                        c = shade(c, 1.25)
                    if (x - x0) % 3 == 2 and (y - y0) % 2 == 1:
                        c = shade(c, 0.78)
                    px[x, y] = c + (255,)
    paint_box(img, rnd, 40, 16, 2, 2, 8, (225, 235, 255), spread=0.06, edge=0.3)
    sf = box_faces(0, 0, 8, 6, 12)['front']
    for ex in (sf[0] + 1, sf[2] - 2):
        glow_dot(px, ex + 0.5, sf[1] + 1.5, (255, 255, 220), 64, 32, 1.3)
    save(img, 'entity', 'aurora_serpent.png')


def bosses():
    golem_tex('cinder_warden', (66, 40, 34), (255, 120, 30), 71)
    golem_tex('hollow_colossus', (128, 104, 70), (110, 210, 255), 73, metal=True)
    biped_tex('starfallen_knight', (150, 160, 192), (210, 180, 90), (170, 210, 255), 75, style='plate')
    biped_tex('starless', (16, 14, 26), (60, 50, 100), (150, 130, 235), 77, translucent=True, style='shade')
    biped_tex('forge_father', (108, 72, 48), (230, 160, 60), (255, 170, 60), 79, style='smith')
    orb_tex('twin_ember', (230, 110, 30), (255, 200, 90), (180, 90, 40), 81)
    orb_tex('twin_star', (70, 110, 230), (190, 220, 255), (90, 100, 170), 83)
    orb_tex('dissonant', (140, 70, 170), (240, 140, 60), (90, 60, 130), 85)
    serpent_tex()
    # 1.5: the realm's star bosses
    biped_tex('dim_warden', (40, 44, 78), (170, 180, 230), (200, 220, 255), 87, style='plate')
    orb_tex('last_light', (255, 245, 210), (190, 210, 255), (240, 170, 80), 89)


if __name__ == '__main__':
    inlays()
    foci()
    trophies()
    bosses()
    print('ok')
