"""Forgecraft's two armour cuts (Valier Magic 1.7.1), Robed and Knight, as custom 3D armour models: the boxes, their UVs,
placeholder textures and a UV guide, all from this script. The boxes, proportions and pixels are Valier's own: the
looks are in the spirit of a magic order's robes and a crimson-order knight's plate, and nothing is copied, traced or
sampled from any other mod's models or textures. No image is read as input.

    python -I tools/gen_armour_models.py [--no-guide]

Writes:
- src/main/resources/assets/valiermagic/models/forgecraft/armour_<cut>.json: every box (slot, layer, parent, position,
  size, inflation, UV, mirrored), the swinging pivots (skirt panels, cape). The game reads this file; it is the model.
- src/main/resources/assets/valiermagic/textures/models/armor/forgecraft/<cut>_<layer>.png (128x64): placeholder art
  for each layer, flat greys shaded by face. The game tints them: metal by the plating's metal, cloth by the lining
  (or a dye), trim by the fittings' metal; detail is drawn untinted (empty in the placeholders).
- docs/armour-171/uv-guide-<cut>.png (x8): each face of each box, coloured by layer and labelled, for the artist.

The game maps UVs as fractions of the sheet, so final art may be drawn at 2x or 4x (256x128, 512x256) on this layout.

Slots: 0 helmet, 1 chestplate, 2 leggings, 3 boots. Parents: the biped parts (head, body, right_arm, left_arm, right_leg,
left_leg) or a pivot. Coordinates are model pixels, as ModelRenderer.addBox takes them; a box marked pair=True also
gets a mirrored copy on the other limb, sharing its UV.
"""
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.dont_write_bytecode = True
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODELS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'models', 'forgecraft')
TEX = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures', 'models', 'armor', 'forgecraft')
DOCS = os.path.join(ROOT, 'docs', 'armour-171')
W, H = 128, 64
LAYERS = ['metal', 'cloth', 'trim', 'detail']
MIRROR_PARENT = {'right_arm': 'left_arm', 'right_leg': 'left_leg'}

# (name, slot, layer, parent, x, y, z, w, h, d, inflate, pair)
ROBED = [
    # helmet: a deep hood with a peak and a drape down the neck, a metal circlet with a brooch, a trimmed face edge
    ('hood', 0, 'cloth', 'head', -4, -8, -4, 8, 8, 8, 0.75, False),
    ('hood_peak', 0, 'cloth', 'head', -2, -10, -2.5, 4, 2, 5, 0.4, False),
    ('hood_drape', 0, 'cloth', 'head', -3, -7, 3.6, 6, 8, 2, 0.5, False),
    ('circlet', 0, 'metal', 'head', -4, -6.5, -4, 8, 1, 8, 1.05, False),
    ('brooch', 0, 'trim', 'head', -1, -7.3, -5.4, 2, 2, 1, 0.1, False),
    ('rim_top', 0, 'trim', 'head', -4, -8.7, -5.0, 8, 1, 1, 0.2, False),
    ('rim_side', 0, 'trim', 'head', -4.6, -8, -5.0, 1, 8, 1, 0.2, False),
    ('rim_side_l', 0, 'trim', 'head', 3.6, -8, -5.0, 1, 8, 1, 0.2, False),
    # chestplate: the robe and sleeves, raised metal pauldrons with a ridge, a short mantle, sash, clasp and cuffs
    ('robe', 1, 'cloth', 'body', -4, 0, -2, 8, 12, 4, 0.6, False),
    ('mantle', 1, 'cloth', 'body', -5, -0.5, -3, 10, 3, 6, 0.35, False),
    ('mantle_back', 1, 'cloth', 'body', -4.5, 2.5, 2.2, 9, 6, 1, 0.3, False),
    ('sash', 1, 'trim', 'body', -4, 9, -2, 8, 2, 4, 0.85, False),
    ('clasp', 1, 'trim', 'body', -1.5, 0.5, -3.4, 3, 2, 1, 0.1, False),
    ('sleeve', 1, 'cloth', 'right_arm', -3, -2, -2, 4, 12, 4, 0.55, True),
    ('cuff', 1, 'trim', 'right_arm', -3, 8, -2, 4, 2, 4, 0.8, True),
    ('pauldron', 1, 'metal', 'right_arm', -4.5, -3, -3, 5, 4, 6, 0.3, True),
    ('pauldron_ridge', 1, 'metal', 'right_arm', -4, -4.6, -2, 4, 1, 4, 0.2, True),
    # leggings: skirt panels hanging from the waist (front and back swing with the legs, the sides ride the legs),
    # greaves and knee plates over them, hems and greave bands
    ('skirt_front', 2, 'cloth', 'front_panel', -4, 0, -0.5, 8, 9, 1, 0.3, False),
    ('skirt_back', 2, 'cloth', 'back_panel', -4, 0, -0.5, 8, 9, 1, 0.3, False),
    ('hem_front', 2, 'trim', 'front_panel', -4, 8.4, -0.5, 8, 1, 1, 0.35, False),
    ('hem_back', 2, 'trim', 'back_panel', -4, 8.4, -0.5, 8, 1, 1, 0.35, False),
    ('skirt_side', 2, 'cloth', 'right_leg', -3.1, -0.5, -2.2, 1, 9, 4, 0.3, True),
    ('greave', 2, 'metal', 'right_leg', -2, 6, -2, 4, 6, 4, 0.55, True),
    ('knee', 2, 'metal', 'right_leg', -2, 5, -2.9, 4, 2, 1, 0.3, True),
    ('greave_band', 2, 'trim', 'right_leg', -2, 6, -2, 4, 1, 4, 0.7, True),
    # boots: plated sabatons with a pointed toe and an ankle band
    ('sabaton', 3, 'metal', 'right_leg', -2, 9, -2, 4, 3, 4, 1.0, True),
    ('toe', 3, 'metal', 'right_leg', -2, 10.5, -4.2, 4, 2, 2, 0.5, True),
    ('ankle', 3, 'trim', 'right_leg', -2, 8.5, -2, 4, 1, 4, 1.15, True),
]

KNIGHT = [
    # helmet: a great helm with a visor slab, a crest and a cloth plume, a trimmed brow band
    ('helm', 0, 'metal', 'head', -4, -8, -4, 8, 8, 8, 1.0, False),
    ('visor', 0, 'metal', 'head', -3.5, -6.5, -5.4, 7, 4, 1, 0.2, False),
    ('crest', 0, 'metal', 'head', -0.5, -10, -4.5, 1, 2, 9, 0.15, False),
    ('plume', 0, 'cloth', 'head', -0.5, -13, -3, 1, 4, 8, 0.3, False),
    ('brow', 0, 'trim', 'head', -4, -7, -4, 8, 1, 8, 1.15, False),
    # chestplate: breastplate with a ridge and gorget, big pauldrons with lames, vambraces over cloth sleeves, a
    # cloth tabard in front and a cape behind, belt, pauldron rims and cape clasps
    ('breastplate', 1, 'metal', 'body', -4, 0, -2, 8, 12, 4, 1.0, False),
    ('ridge', 1, 'metal', 'body', -1, 1, -3.4, 2, 8, 1, 0.1, False),
    ('gorget', 1, 'metal', 'body', -4.5, -1.5, -3, 9, 2, 6, 0.3, False),
    ('tabard', 1, 'cloth', 'body', -3, 0.5, -3.0, 6, 13, 1, 0.1, False),
    ('cape', 1, 'cloth', 'cape', -5, 0, 0, 10, 19, 1, 0.2, False),
    ('belt', 1, 'trim', 'body', -4, 9, -2, 8, 2, 4, 1.2, False),
    ('cape_clasp', 1, 'trim', 'body', -4, -0.5, 1.8, 2, 2, 1, 0.3, False),
    ('cape_clasp_l', 1, 'trim', 'body', 2, -0.5, 1.8, 2, 2, 1, 0.3, False),
    ('sleeve', 1, 'cloth', 'right_arm', -3, -2, -2, 4, 6, 4, 0.6, True),
    ('vambrace', 1, 'metal', 'right_arm', -3, 4, -2, 4, 8, 4, 0.8, True),
    ('pauldron', 1, 'metal', 'right_arm', -5, -3.5, -3.5, 6, 5, 7, 0.3, True),
    ('lame', 1, 'metal', 'right_arm', -4.5, 1.3, -3, 5, 2, 6, 0.3, True),
    ('pauldron_rim', 1, 'trim', 'right_arm', -5, 1.5, -3.5, 6, 1, 7, 0.35, True),
    # leggings: cuisses and greaves, knee cops, tassets over the thighs, a cloth fauld in front and a plated one behind
    ('cuisse', 2, 'metal', 'right_leg', -2, 0, -2, 4, 7, 4, 0.5, True),
    ('greave', 2, 'metal', 'right_leg', -2, 7, -2, 4, 5, 4, 0.55, True),
    ('knee', 2, 'metal', 'right_leg', -2.5, 5, -3.1, 5, 3, 1, 0.2, True),
    ('tasset', 2, 'metal', 'right_leg', -2.5, -1, -2.8, 5, 5, 1, 0.3, True),
    ('knee_rim', 2, 'trim', 'right_leg', -2.5, 5, -3.2, 5, 1, 1, 0.25, True),
    ('fauld_front', 2, 'cloth', 'front_panel', -3, 0, -0.4, 6, 6, 1, 0.2, False),
    ('fauld_back', 2, 'metal', 'back_panel', -4, 0, -0.5, 8, 5, 1, 0.3, False),
    # boots: heavy sabatons with a toe and a strap
    ('sabaton', 3, 'metal', 'right_leg', -2, 8, -2, 4, 4, 4, 1.0, True),
    ('toe', 3, 'metal', 'right_leg', -2, 10.5, -4.4, 4, 2, 2, 0.55, True),
    ('strap', 3, 'trim', 'right_leg', -2, 8, -2, 4, 1, 4, 1.15, True),
]

# pivots: their parent and place (model pixels), and how they swing (front/back follow the legs, the cape the walk)
PIVOTS = {
    'robed': {'front_panel': ('body', (0, 11.5, -2.6), 'front'), 'back_panel': ('body', (0, 11.5, 2.6), 'back')},
    'knight': {'front_panel': ('body', (0, 11.5, -3.1), 'front'), 'back_panel': ('body', (0, 11.5, 2.6), 'back'),
               'cape': ('body', (0, 0.2, 2.5), 'cape')},
}

GREY = {'metal': 196, 'cloth': 220, 'trim': 210}
# faces with an opening left clear (x0, y0, x1, y1 within the face): the hood's front shows the wearer's face
OPENINGS = {('hood', 'front'): (1, 2, 7, 8)}


def faces(u, v, w, h, d):
    """The six faces of a box's UV area: name -> (x, y, w, h). 'right' is the wearer's right (-x)."""
    return {'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h),
            'back': (u + 2 * d + w, v + d, w, h), 'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d)}


def pack(parts):
    """Shelf-packs each box's UV area (2d + 2w by d + h) on the sheet; returns name -> (u, v)."""
    order = sorted(parts, key=lambda p: (-(p[9] + p[8]), -(2 * p[9] + 2 * p[7])))
    uv, x, y, row = {}, 0, 0, 0
    for p in order:
        w, h, d = p[7], p[8], p[9]
        bw, bh = 2 * d + 2 * w, d + h
        if x + bw > W:
            x, y, row = 0, y + row, 0
        if y + bh > H:
            raise SystemExit(f'UV sheet full at {p[0]}')
        uv[p[0]] = (x, y)
        x += bw
        row = max(row, bh)
    return uv


def build(cut, parts):
    uv = pack(parts)
    out = {'texture': [W, H], 'pivots': {}, 'parts': []}
    for name, (parent, at, swing) in PIVOTS[cut].items():
        out['pivots'][name] = {'parent': parent, 'at': list(at), 'swing': swing}
    for (name, slot, layer, parent, x, y, z, w, h, d, inf, pair) in parts:
        u, v = uv[name]
        out['parts'].append({'name': name, 'slot': slot, 'layer': layer, 'parent': parent, 'box': [x, y, z, w, h, d],
                             'inflate': inf, 'uv': [u, v], 'mirror': False})
        if pair:
            out['parts'].append({'name': name + '_l', 'slot': slot, 'layer': layer, 'parent': MIRROR_PARENT[parent],
                                 'box': [-(x + w), y, z, w, h, d], 'inflate': inf, 'uv': [u, v], 'mirror': True})
    return out, uv


def placeholder(cut, parts, uv):
    """Each layer's sheet: its boxes' faces in flat greys, the top lightest and the bottom darkest, a dark edge."""
    shade = {'top': 1.12, 'front': 1.0, 'right': 0.9, 'left': 0.9, 'back': 0.86, 'bottom': 0.72}
    for layer in LAYERS:
        im = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        px = im.load()
        if layer in GREY:
            for p in parts:
                if p[2] != layer:
                    continue
                u, v = uv[p[0]]
                for face, (fx, fy, fw, fh) in faces(u, v, p[7], p[8], p[9]).items():
                    g = min(255, int(GREY[layer] * shade[face]))
                    opening = OPENINGS.get((p[0], face))
                    for yy in range(fy, fy + fh):
                        for xx in range(fx, fx + fw):
                            if opening and opening[0] <= xx - fx < opening[2] and opening[1] <= yy - fy < opening[3]:
                                continue  # left clear: the wearer's face shows through
                            edge = xx in (fx, fx + fw - 1) or yy in (fy, fy + fh - 1)
                            c = int(g * 0.62) if edge and fw > 1 and fh > 1 else g
                            px[xx, yy] = (c, c, c, 255)
        im.save(os.path.join(TEX, f'{cut}_{layer}.png'))


def guide(cut, parts, uv):
    """The UV guide: the sheet at x6, each face coloured by layer and labelled with its box and face."""
    k = 8
    colour = {'metal': (110, 130, 170), 'cloth': (170, 60, 66), 'trim': (200, 160, 60)}
    im = Image.new('RGB', (W * k, H * k + 60), (24, 24, 28))
    d = ImageDraw.Draw(im)
    try:
        font = ImageFont.truetype('C:/Windows/Fonts/arial.ttf', 9)
        big = ImageFont.truetype('C:/Windows/Fonts/arial.ttf', 16)
    except OSError:
        font = big = ImageFont.load_default()
    for x in range(0, W * k + 1, k * 8):
        d.line((x, 0, x, H * k), fill=(40, 40, 46))
    for y in range(0, H * k + 1, k * 8):
        d.line((0, y, W * k, y), fill=(40, 40, 46))
    for p in parts:
        u, v = uv[p[0]]
        c = colour[p[2]]
        for face, (fx, fy, fw, fh) in faces(u, v, p[7], p[8], p[9]).items():
            box = (fx * k, fy * k, (fx + fw) * k - 1, (fy + fh) * k - 1)
            tone = tuple(int(ch * (1.15 if face == 'front' else 0.85 if face == 'back' else 1.0)) for ch in c)
            d.rectangle(box, fill=tone, outline=(250, 250, 250))
            if fw * k >= 18 and fh * k >= 10:
                d.text((box[0] + 2, box[1] + 1), face, font=font, fill=(10, 10, 12))
        d.text((u * k + 2, v * k + 1), p[0], font=font, fill=(255, 255, 255))
    y0 = H * k + 6
    d.text((8, y0), f'{cut}: {W}x{H} sheet, x{k}. Faces: right = wearer\'s right (-x), front = -z. '
                    'Blue metal (plating tint), red cloth (lining tint), gold trim (fittings tint).', font=big,
           fill=(230, 230, 230))
    d.text((8, y0 + 24), 'Paired limb boxes (arms, legs) share their UV, mirrored on the left side. '
                         'A fourth sheet, <cut>_detail.png, is drawn untinted over all.', font=big,
           fill=(200, 200, 200))
    os.makedirs(DOCS, exist_ok=True)
    im.save(os.path.join(DOCS, f'uv-guide-{cut}.png'))


ICONS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures', 'items', 'forgecraft')


def cut_icons():
    """The Armour Cut patterns (16x16): a paper card, its edge dark, with a helm (Knight) or a hood (Robed) cut out."""
    paper = [(64, 52, 40, 255), (222, 210, 182, 255), (196, 182, 150, 255), (150, 132, 104, 255)]
    shapes = {'knight': ['..####..', '.######.', '.#....#.', '.#.##.#.', '.######.', '..####..', '...##...'],
              'robed': ['...##...', '..####..', '.##..##.', '.#....#.', '.#....#.', '##....##', '########']}
    for cut, rows in shapes.items():
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        px = im.load()
        for y in range(1, 15):
            for x in range(2, 14):
                edge = x in (2, 13) or y in (1, 14)
                px[x, y] = paper[0] if edge else (paper[2] if (x + y) % 5 == 0 else paper[1])
        for dy, row in enumerate(rows):
            for dx, c in enumerate(row):
                if c == '#':
                    px[4 + dx, 4 + dy] = paper[3]
        px[11, 2] = (142, 28, 38, 255)  # a crimson thread
        px[12, 3] = (142, 28, 38, 255)
        im.save(os.path.join(ICONS, f'armour_cut_{cut}.png'))


FINAL_ART = os.path.join(ROOT, 'tools', 'gen_armour_art.py')


def main():
    # the final art (tools/gen_armour_art.py) draws the sheets and cut icons once it exists; until then, placeholders
    final = os.path.exists(FINAL_ART)
    if not final:
        cut_icons()
    os.makedirs(MODELS, exist_ok=True)
    os.makedirs(TEX, exist_ok=True)
    for cut, parts in (('robed', ROBED), ('knight', KNIGHT)):
        model, uv = build(cut, parts)
        with open(os.path.join(MODELS, f'armour_{cut}.json'), 'w', encoding='utf-8', newline='\n') as f:
            json.dump(model, f, indent=1)
            f.write('\n')
        if not final:
            placeholder(cut, parts, uv)
        if '--no-guide' not in sys.argv:
            guide(cut, parts, uv)
        print(cut, len(model['parts']), 'boxes')


if __name__ == '__main__':
    main()
