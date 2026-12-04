"""Forgecraft's armour cuts (Valier Magic 1.7.1), Knight, Robed and Mage, as custom 3D armour models: the boxes, their UVs,
first-pass textures and a UV guide, all from this script. No image is read as input.

Style: in the feel of the hooded robes and crimson-order knight plate of the classic magic mods (dark iron, gold only
as accents), with the dark, bulky "3D armour" look in the robes' cloth (a bright trim along the hems, chunky layered
pauldrons). Thaumcraft 4's
robe and plate armour were looked at in game as a style reference for silhouette and proportion only; no model code,
box list or texture of theirs (or of any pack) was read, copied, traced or sampled. Every box and pixel is Valier's own.

    python -I tools/gen_armour_models.py [--no-guide]

Writes:
- src/main/resources/assets/valiermagic/models/forgecraft/armour_<cut>.json: every box (slot, material, parent,
  position, size, inflation, UV, mirrored, an optional fixed rotation about a pivot) and the swinging pivots (skirt
  panels, cape). The game reads this file; it is the model. Mage shares Robed's sheets ("sheet": "robed").
- src/main/resources/assets/valiermagic/textures/models/armor/forgecraft/<sheet>_<layer>.png, first-pass art at 2x
  (the UV layout is W x H texels; the sheets are 2W x 2H pixels). Every layer draws every box; a pixel belongs to one
  layer only. The game tints three of them: metal by the plating's metal, cloth by the lining (or a dye), trim by the
  fittings' metal; detail is drawn untinted (leather, the dark of a visor or hood) and glow untinted at full brightness
  (an ember rune, an eye slit). Each lining also gets its own cloth sheet, <sheet>_cloth_<lining>.png: the cloth with that
  lining's pattern (weave, char flecks, quilting, foil panels, chevrons, smooth rubber), still grey. Once tools/gen_armour_art.py (the final art) exists, this script leaves the sheets and
  the cut icons to it.
- docs/armour-171/uv-guide-<sheet>.png (x8): each face of each box, coloured by material and labelled.

Slots: 0 helmet, 1 chestplate, 2 leggings, 3 boots. Parents: the biped parts (head, body, right_arm, left_arm,
right_leg, left_leg) or a pivot. Coordinates are model pixels, as ModelRenderer.addBox takes them (y down, -x the
wearer's right, -z the front). A box marked pair=True also gets a mirrored copy on the other limb, sharing its UV.
rot=(x, y, z) degrees turns a box about pivot=(x, y, z) (in its parent's space).
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFont

sys.dont_write_bytecode = True
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODELS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'models', 'forgecraft')
TEX = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures', 'models', 'armor', 'forgecraft')
DOCS = os.path.join(ROOT, 'docs', 'armour-171')
ICONS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'textures', 'items', 'forgecraft')
FINAL_ART = os.path.join(ROOT, 'tools', 'gen_armour_art.py')
W = 128
K = 2  # the sheets' scale over the UV layout
LAYERS = ['metal', 'cloth', 'trim', 'detail', 'glow']
MIRROR_PARENT = {'right_arm': 'left_arm', 'right_leg': 'left_leg'}


def P(name, slot, mat, parent, box, inflate=0.0, pair=False, trim='edge', rot=None, pivot=None, deco=None, cuts=None):
    """A box. mat: metal, cloth, trim (a solid fittings piece), leather or dark. trim: edge (a bright outline round every
    face), hem (a band along the bottom of the sides), band (top and bottom rims of the sides), front (an outline on the
    front face only), plate (no trim: bevelled metal edges), shade (no trim: cloth darkening at its edges), none. deco: face -> motifs. cuts: the cuts that use it (None: all that use this part list)."""
    return {'name': name, 'slot': slot, 'mat': mat, 'parent': parent, 'box': box, 'inflate': inflate, 'pair': pair,
            'trim': trim, 'rot': rot, 'pivot': pivot, 'deco': deco or {}, 'cuts': cuts}


def pauldron(prefix, slot, n, top, step, droop, spread, size, first_rot=8, inflate=0.18, trim='edge'):
    """Layered shoulder lames on the right arm (mirrored onto the left): n plates stacked down from `top`, each wider
    out and turned further down at its outer end than the one above."""
    w, h, d = size
    out = []
    for i in range(n):
        y = top + i * step
        x = -4.6 - i * spread
        out.append(P(f'{prefix}{i + 1}', slot, 'metal', 'right_arm', [x, y, -d / 2, w, h, d], inflate, True,
                     trim=trim, rot=(0, 0, -(first_rot + i * droop)), pivot=(x + w, y + h / 2, 0)))
    return out


# --- Robed (and Mage: the same robe under a wide hat) --------------------------------------------------------------
ROBED = [
    # helmet (Robed): a rounded cowl, stepping in over the crown to a slight peak at the back; the face deep in shadow
    # behind a raised lip; a collar and a drape falling onto the shoulders
    P('hood', 0, 'cloth', 'head', [-4, -8, -4, 8, 8, 8], 1.1, trim='none', deco={'front': ['void']}, cuts={'robed'}),
    P('hood_round', 0, 'cloth', 'head', [-3.5, -10.2, -3.2, 7, 2, 8], 0.4, trim='none', cuts={'robed'}),
    P('hood_peak', 0, 'cloth', 'head', [-2, -11.4, 0.6, 4, 2, 4], 0.3, trim='none', rot=(-22, 0, 0),
      pivot=(0, -9.6, 2.6), cuts={'robed'}),
    P('lip_top', 0, 'cloth', 'head', [-4, -8.7, -5.6, 8, 1, 1], 0.35, trim='none', cuts={'robed'}),
    P('lip_side', 0, 'cloth', 'head', [-4.7, -8, -5.6, 1, 8, 1], 0.35, trim='none', cuts={'robed'}),
    P('lip_side_l', 0, 'cloth', 'head', [3.7, -8, -5.6, 1, 8, 1], 0.35, trim='none', cuts={'robed'}),
    P('hood_collar', 0, 'cloth', 'head', [-4.5, -1.2, -4.5, 9, 2, 9], 0.5, trim='hem', cuts={'robed'}),
    P('hood_drape', 0, 'cloth', 'head', [-4, -5, 4.6, 8, 6, 2], 0.55, trim='hem', rot=(8, 0, 0), pivot=(0, -5, 5),
      cuts={'robed'}),
    # helmet (Mage): a wide brim, a banded crown with a gem, and a tall crooked point
    P('hat_brim', 0, 'cloth', 'head', [-8, -7.4, -8, 16, 1, 16], 0.0, cuts={'mage'}),
    P('hat_band', 0, 'cloth', 'head', [-4.5, -9.6, -4.5, 9, 3, 9], 0.25, trim='band', deco={'front': ['gem']},
      cuts={'mage'}),
    P('hat_cone1', 0, 'cloth', 'head', [-3.5, -12.4, -3.5, 7, 3, 7], 0.15, trim='none', cuts={'mage'}),
    P('hat_cone2', 0, 'cloth', 'head', [-2.5, -15, -2.2, 5, 3, 5], 0.1, trim='none', rot=(-12, 0, 0),
      pivot=(0, -12.4, 0), cuts={'mage'}),
    P('hat_cone3', 0, 'cloth', 'head', [-1.5, -17.2, -0.6, 3, 3, 3], 0.05, trim='none', rot=(-24, 0, 0),
      pivot=(0, -12.4, 0), cuts={'mage'}),
    P('hat_tip', 0, 'cloth', 'head', [-0.5, -19.2, 0.8, 1, 2, 1], 0.05, trim='none', rot=(-36, 0, 0),
      pivot=(0, -12.4, 0), cuts={'mage'}),
    # chestplate: the robe and a raised breast plate with a rune, a mantle over the shoulders and a drape down the back,
    # a leather belt and pouch, sleeves widening to bell cuffs, layered pauldrons
    P('robe', 1, 'cloth', 'body', [-4, 0, -2, 8, 12, 4], 1.0, trim='hem'),
    P('breast', 1, 'metal', 'body', [-3, 1, -3.7, 6, 6, 1], 0.2, trim='plate', deco={'front': ['rune']}),
    P('breast_rim_r', 1, 'metal', 'body', [-3.9, 0.7, -4.0, 1, 6, 1], 0.12, trim='plate'),
    P('breast_rim_l', 1, 'metal', 'body', [2.9, 0.7, -4.0, 1, 6, 1], 0.12, trim='plate'),
    P('mantle', 1, 'cloth', 'body', [-5, -0.6, -3.2, 10, 4, 6], 0.55, trim='hem'),
    P('brooch', 1, 'trim', 'body', [-1, 0.2, -4.4, 2, 2, 1], 0.2, trim='none', deco={'front': ['gem']}),
    P('mantle_back', 1, 'cloth', 'body', [-4.5, 2.2, 2.7, 9, 9, 1], 0.3, trim='hem', rot=(7, 0, 0),
      pivot=(0, 2.2, 3.2), deco={'back': ['diamond']}),
    P('belt', 1, 'leather', 'body', [-4, 9.4, -2, 8, 2, 4], 1.25, trim='none', deco={'front': ['buckle']}),
    P('pouch', 1, 'leather', 'body', [4.3, 9.8, -1.5, 2, 3, 3], 0.2, trim='band'),
    P('sleeve', 1, 'cloth', 'right_arm', [-3, -2, -2, 4, 8, 4], 0.6, True, trim='none'),
    P('shoulder_drape', 1, 'cloth', 'right_arm', [-3.5, -2.6, -2.5, 5, 4, 5], 0.7, True, trim='hem'),
    P('bell', 1, 'cloth', 'right_arm', [-3.5, 5.6, -2.5, 5, 5, 5], 0.45, True, trim='hem'),
] + pauldron('lame', 1, 3, -3.6, 1.6, 5, 0.2, (6, 2, 7), first_rot=4, inflate=0.2, trim='plate') + [
    # leggings: skirt panels (front and back swing with the legs, the sides ride them), a front strip with a rune,
    # greaves showing below
    P('skirt_front', 2, 'cloth', 'front_panel', [-4, 0, -0.5, 8, 9, 1], 0.3, trim='hem'),
    P('skirt_strip', 2, 'cloth', 'front_panel', [-1.5, 0, -1.2, 3, 10, 1], 0.15, deco={'front': ['rune3']}),
    P('skirt_back', 2, 'cloth', 'back_panel', [-4, 0, -0.5, 8, 9, 1], 0.3, trim='hem'),
    P('skirt_side', 2, 'cloth', 'right_leg', [-3.3, -0.5, -2.5, 1, 9, 5], 0.25, True, trim='hem'),
    P('greave', 2, 'metal', 'right_leg', [-2, 5, -2, 4, 7, 4], 0.6, True, trim='plate'),
    # boots: plated sabatons with a stepped point and an ankle band
    P('sabaton', 3, 'metal', 'right_leg', [-2, 9, -2, 4, 3, 4], 1.0, True, trim='plate'),
    P('toe', 3, 'metal', 'right_leg', [-2, 10.5, -4.6, 4, 2, 2], 0.5, True, trim='plate'),
    P('toe_tip', 3, 'metal', 'right_leg', [-1, 11.2, -5.9, 2, 1, 1], 0.25, True, trim='plate'),
    P('ankle', 3, 'metal', 'right_leg', [-2, 8.4, -2, 4, 1, 4], 1.12, True, trim='plate'),
    # side depth: a raised plate along each sabaton's outer side
    P('sabaton_side', 3, 'metal', 'right_leg', [-3.5, 10.0, -2.5, 1, 2, 5], 0.15, True, trim='plate'),
]

# --- Knight ----------------------------------------------------------------------------------------------------------
def KP(*a, **k):
    """A Knight box: dark iron with bevelled edges; gold only as accents (visor cross, sigil, buckle, clasps, rivets)."""
    k.setdefault('trim', 'plate')
    return P(*a, **k)


KNIGHT = [
    # helmet: a closed, flat-topped great helm with a raised top plate, a gold cross on the visor (eye slits either
    # side of its bar, ember glints in them, pin breaths below), a flared neck guard
    KP('helm', 0, 'metal', 'head', [-4, -8, -4, 8, 8, 8], 1.05, deco={'front': ['cross']}),
    KP('helm_top', 0, 'metal', 'head', [-3.5, -9.7, -3.5, 7, 1, 7], 0.55),
    KP('neck_guard', 0, 'metal', 'head', [-4, -2.6, 3.4, 8, 3, 2], 0.55, rot=(18, 0, 0), pivot=(0, -2.6, 4.4)),
    # side depth: raised cheek plates in lames, a gold boss where the visor hinges, a raised plate over the back
    KP('cheek_r', 0, 'metal', 'head', [-5.7, -6.2, -4.3, 1, 6, 7], 0.3, deco={'right': ['segments']}),
    KP('cheek_l', 0, 'metal', 'head', [4.7, -6.2, -4.3, 1, 6, 7], 0.3, deco={'left': ['segments']}),
    P('boss_r', 0, 'trim', 'head', [-6.4, -6.6, -1.2, 1, 2, 2], 0.1, trim='none'),
    P('boss_l', 0, 'trim', 'head', [5.4, -6.6, -1.2, 1, 2, 2], 0.1, trim='none'),
    KP('helm_back', 0, 'metal', 'head', [-3.5, -8.4, 4.5, 7, 5, 1], 0.3),
    # chestplate: breastplate and gorget, a crimson tabard with a gold sigil (upper on the chest, lower swinging with
    # the legs), a long cape with gold clasps and the sigil, a leather belt with a gold buckle, crimson sleeves under
    # four layered pauldron lames, strapped vambraces and cuffs
    KP('breastplate', 1, 'metal', 'body', [-4, 0, -2, 8, 12, 4], 1.0),
    KP('gorget', 1, 'metal', 'body', [-4.5, -1.7, -3.2, 9, 2, 6], 0.45),
    KP('rim_r', 1, 'metal', 'body', [-5.3, 0.4, -3.4, 1, 9, 1], 0.15),  # raised edges down the breastplate's sides
    KP('rim_l', 1, 'metal', 'body', [4.3, 0.4, -3.4, 1, 9, 1], 0.15),
    P('tabard', 1, 'cloth', 'body', [-3, 1.2, -3.6, 6, 10, 1], 0.1, trim='shade', deco={'front': ['sigil']}),
    P('tabard_low', 1, 'cloth', 'front_panel', [-3, 0, -0.5, 6, 9, 1], 0.1, trim='shade'),
    P('cape', 1, 'cloth', 'cape', [-5, 0, 0, 10, 20, 1], 0.2, trim='shade', deco={'back': ['sigil']}),
    P('clasp_r', 1, 'trim', 'body', [-4.6, -0.6, 2.4, 2, 2, 1], 0.3, trim='none'),
    P('clasp_l', 1, 'trim', 'body', [2.6, -0.6, 2.4, 2, 2, 1], 0.3, trim='none'),
    P('belt', 1, 'leather', 'body', [-4, 9.4, -2, 8, 2, 4], 1.8, trim='none', deco={'front': ['buckle']}),
    P('sleeve', 1, 'cloth', 'right_arm', [-3, -2, -2, 4, 7, 4], 0.6, True, trim='shade'),
    P('arm_strap', 1, 'leather', 'right_arm', [-3, 3, -2, 4, 1, 4], 0.72, True, trim='none'),
    KP('vambrace', 1, 'metal', 'right_arm', [-3, 5, -2, 4, 5, 4], 0.75, True, deco={'front': ['segments']}),
    P('wrist_strap', 1, 'leather', 'right_arm', [-3, 7.2, -2, 4, 1, 4], 0.86, True, trim='none'),
    KP('cuff', 1, 'metal', 'right_arm', [-3.5, 9, -2.5, 5, 2, 5], 0.4, True),
    # side depth: an elbow cop with a gold rivet, a raised plate along the vambrace's outer side
    KP('couter', 1, 'metal', 'right_arm', [-4.3, 3.6, -1.5, 1, 3, 3], 0.25, True, deco={'right': ['rivet']}),
    KP('vambrace_side', 1, 'metal', 'right_arm', [-4.2, 6.6, -1.5, 1, 3, 3], 0.15, True),
] + pauldron('lame', 1, 4, -3.9, 1.5, 5, 0.25, (6, 2, 7), first_rot=6, inflate=0.25, trim='plate') + [
    # leggings: segmented cuisses, knee cops with a gold rivet, greaves, two tassets splaying over each thigh and one at
    # the side, a plated fauld behind
    KP('cuisse', 2, 'metal', 'right_leg', [-2, 0, -2, 4, 6, 4], 0.55, True,
       deco={'front': ['segments'], 'right': ['segments']}),
    KP('knee', 2, 'metal', 'right_leg', [-2.5, 5, -3.3, 5, 3, 2], 0.25, True, deco={'front': ['rivet']}),
    KP('greave', 2, 'metal', 'right_leg', [-2, 7, -2, 4, 5, 4], 0.6, True, deco={'front': ['segments']}),
    KP('tasset1', 2, 'metal', 'right_leg', [-2.5, -1, -3.1, 5, 3, 1], 0.3, True, rot=(0, 0, 6), pivot=(0, -1, 0)),
    KP('tasset2', 2, 'metal', 'right_leg', [-2.7, 1.5, -3.25, 5, 3, 1], 0.3, True, rot=(0, 0, 9), pivot=(0, -1, 0)),
    KP('tasset_side', 2, 'metal', 'right_leg', [-3.4, -1, -2.5, 1, 4, 5], 0.3, True, rot=(0, 0, 7),
       pivot=(-2.4, -1, 0)),
    KP('fauld_back', 2, 'metal', 'back_panel', [-4, 0, -0.5, 8, 4, 1], 0.3),
    # side depth: a second side tasset under the first, a fan on the knee's outer side
    KP('tasset_side2', 2, 'metal', 'right_leg', [-3.3, 2.4, -2.3, 1, 3, 5], 0.25, True, rot=(0, 0, 5),
       pivot=(-2.3, 2.4, 0)),
    KP('knee_wing', 2, 'metal', 'right_leg', [-3.5, 5.3, -2.6, 1, 3, 3], 0.2, True, deco={'right': ['rivet']}),
    # boots: heavy sabatons, a squared toe with a step, a leather strap with a gold stud
    KP('sabaton', 3, 'metal', 'right_leg', [-2, 8, -2, 4, 4, 4], 1.0, True),
    KP('toe', 3, 'metal', 'right_leg', [-2, 10.4, -4.7, 4, 2, 2], 0.6, True),
    KP('toe_tip', 3, 'metal', 'right_leg', [-1.5, 11.1, -6.0, 3, 1, 1], 0.3, True),
    P('strap', 3, 'leather', 'right_leg', [-2, 9.4, -2, 4, 1, 4], 1.15, True, trim='none', deco={'front': ['stud']}),
    # side depth: a cuff flaring out over the ankle, a raised plate along the outer side, a heel plate
    KP('sabaton_flare', 3, 'metal', 'right_leg', [-3.4, 7.2, -2.4, 1, 2, 5], 0.15, True, rot=(0, 0, -8),
       pivot=(-2.4, 9.2, 0)),
    KP('sabaton_side', 3, 'metal', 'right_leg', [-3.5, 10.2, -2.6, 1, 2, 5], 0.15, True),
    KP('heel', 3, 'metal', 'right_leg', [-1.5, 10.0, 2.6, 3, 2, 1], 0.2, True),
]

# pivots: their parent and place (model pixels), and how they swing (front/back follow the legs, the cape the walk)
PIVOTS = {
    'robed': {'front_panel': ('body', (0, 11.6, -2.6), 'front'), 'back_panel': ('body', (0, 11.6, 2.6), 'back')},
    'knight': {'front_panel': ('body', (0, 11.6, -3.3), 'front'), 'back_panel': ('body', (0, 11.6, 2.6), 'back'),
               'cape': ('body', (0, 0.2, 3.1), 'cape')},
}
# model file -> (part list, the sheet it draws from, its pivots)
CUTS = {'knight': (KNIGHT, 'knight', 'knight'), 'robed': (ROBED, 'robed', 'robed'), 'mage': (ROBED, 'robed', 'robed')}


def faces(u, v, w, h, d):
    """The six faces of a box's UV area: name -> (x, y, w, h). 'right' is the wearer's right (-x)."""
    return {'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h),
            'back': (u + 2 * d + w, v + d, w, h), 'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d)}


def dims(p):
    return p['box'][3], p['box'][4], p['box'][5]


def pack(parts):
    """Shelf-packs each box's UV area (2d + 2w by d + h); returns (name -> (u, v), sheet height)."""
    for H in (64, 128):
        order = sorted(parts, key=lambda p: (-(dims(p)[2] + dims(p)[1]), -(2 * dims(p)[2] + 2 * dims(p)[0])))
        uv, x, y, row, ok = {}, 0, 0, 0, True
        for p in order:
            w, h, d = dims(p)
            bw, bh = 2 * d + 2 * w, d + h
            if x + bw > W:
                x, y, row = 0, y + row, 0
            if y + bh > H:
                ok = False
                break
            uv[p['name']] = (x, y)
            x += bw
            row = max(row, bh)
        if ok:
            return uv, H
    raise SystemExit('UV sheet full')


def build(cut, parts, uv, H):
    sheet, piv = CUTS[cut][1], CUTS[cut][2]
    out = {'texture': [W, H], 'sheet': sheet, 'pivots': {}, 'parts': []}
    for name, (parent, at, swing) in PIVOTS[piv].items():
        out['pivots'][name] = {'parent': parent, 'at': list(at), 'swing': swing}
    for p in parts:
        if p['cuts'] is not None and cut not in p['cuts']:
            continue
        x, y, z, w, h, d = p['box']
        u, v = uv[p['name']]
        e = {'name': p['name'], 'slot': p['slot'], 'layer': p['mat'], 'parent': p['parent'], 'box': [x, y, z, w, h, d],
             'inflate': p['inflate'], 'uv': [u, v], 'mirror': False}
        if p['rot']:
            e['rot'], e['pivot'] = list(p['rot']), list(p['pivot'])
        out['parts'].append(e)
        if p['pair']:
            m = dict(e, name=p['name'] + '_l', parent=MIRROR_PARENT[p['parent']], box=[-(x + w), y, z, w, h, d],
                     mirror=True)
            if p['rot']:
                rx, ry, rz = p['rot']
                m['rot'], m['pivot'] = [rx, -ry, -rz], [-p['pivot'][0], p['pivot'][1], p['pivot'][2]]
            out['parts'].append(m)
    return out


# --- first-pass painting ---------------------------------------------------------------------------------------------
SHADE = {'top': 18, 'front': 0, 'right': -8, 'left': -8, 'back': -12, 'bottom': -26}
RUNES = {
    'rune': ['...#...', '..###..', '.#.#.#.', '...#...', '.#.#.#.', '..###..', '...#...'],
    'rune2': ['..###..', '.#...#.', '.#.#.#.', '..###..', '...#...', '.#####.', '...#...'],
    'rune3': ['.###.', '#...#', '#.#.#', '.###.', '..#..', '#####', '..#..'],
}
EMBER, EMBER_DIM = (255, 150, 60, 255), (196, 82, 28, 255)
SIGIL = ['....#....', '...###...', '..##.##..', '...#.#...', '#########', '.#.....#.', '..#...#..', '...#.#...',
         '....#....']


class Sheet:
    def __init__(self, H):
        self.im = {l: Image.new('RGBA', (W * K, H * K), (0, 0, 0, 0)) for l in LAYERS}
        self.px = {l: self.im[l].load() for l in LAYERS}

    def put(self, layer, x, y, c):
        if isinstance(c, int):
            c = max(0, min(255, c))
            c = (c, c, c, 255)
        for l in LAYERS:
            self.px[l][x, y] = c if l == layer else (0, 0, 0, 0)

    def save(self, sheet):
        for l in LAYERS:
            self.im[l].save(os.path.join(TEX, f'{sheet}_{l}.png'))


def fill(sh, p, face, rect, rnd):
    """A face's base: dark metal with a diagonal grain, cloth with folds, leather, a solid trim piece, or dark."""
    x0, y0, pw, ph = rect
    s = SHADE[face]
    mat = p['mat']
    period, phase = rnd.randint(6, 9), rnd.randint(0, 8)
    for yy in range(ph):
        for xx in range(pw):
            x, y = x0 + xx, y0 + yy
            n = rnd.randint(-4, 4)
            if mat == 'metal':
                g = (x - y) % 7 if ph >= 8 else 3  # a diagonal grain, on faces big enough to carry it
                v = 72 + s + n + (9 if g == 0 else 4 if g == 1 else 0)
                sh.put('metal', x, y, v)
            elif mat == 'cloth':
                fold = 0
                if face in ('front', 'back', 'right', 'left'):
                    t = ((xx + phase) % period) / period
                    fold = int(12 * math.cos(t * 2 * math.pi))
                    fold -= int(16 * yy / max(1, ph))
                v = 162 + s + fold + n // 2 + (3 if (x + y) % 2 == 0 else 0)
                sh.put('cloth', x, y, v)
            elif mat == 'trim':
                v = 206 + s + n // 2
                if yy == 0 or xx == 0:
                    v = 244
                elif yy == ph - 1 or xx == pw - 1:
                    v = 150
                sh.put('trim', x, y, v)
            elif mat == 'leather':
                c = (72 + s // 2 + n, 50 + s // 2 + n, 36 + s // 3 + n, 255)
                if yy in (0, ph - 1) or xx in (0, pw - 1):
                    c = (44, 30, 22, 255)
                elif pw > ph and yy == ph // 2 and xx % 3 == 1:
                    c = (122, 92, 62, 255)  # stitches
                sh.put('detail', x, y, c)
            else:
                sh.put('detail', x, y, (14, 12, 16, 255))


def trim(sh, p, face, rect):
    """The bright outline (on the trim layer), a dark line inside it and a bevel (on the base layer). Lines are one
    pixel of the 2x sheet; a face two texels thin or less only gets a bright cap along its top."""
    x0, y0, pw, ph = rect
    mode, mat = p['trim'], p['mat']
    if mode == 'none' or mat in ('trim', 'leather', 'dark'):
        return
    base = 'metal' if mat == 'metal' else 'cloth'
    if mode in ('plate', 'shade'):
        edge_shade(sh, base, face, rect, mode)
        return
    side = face in ('front', 'back', 'right', 'left')
    if mode == 'front' and face != 'front' or mode in ('hem', 'band') and not side:
        return
    if min(pw, ph) <= 4:
        if side and mode in ('edge', 'band'):
            for xx in range(pw):
                sh.put('trim', x0 + xx, y0, 208)
        return
    edges = {'top': mode in ('edge', 'band', 'front'), 'bottom': mode in ('edge', 'band', 'hem', 'front'),
             'left': mode in ('edge', 'front'), 'right': mode in ('edge', 'front')}
    hem = 2 if mode == 'hem' and ph >= 16 else 1  # a heavier hem on long cloth (robe, cape)
    for yy in range(ph):
        for xx in range(pw):
            v = None
            if edges['top'] and yy == 0:
                v = 208
            elif edges['bottom'] and yy >= ph - hem:
                v = 164 if yy == ph - 1 else 200
            elif edges['left'] and xx == 0:
                v = 198
            elif edges['right'] and xx == pw - 1:
                v = 164
            if v is not None:
                sh.put('trim', x0 + xx, y0 + yy, v)
    if min(pw, ph) < 8:
        return
    # the dark line just inside the trim, then a bevel: light at the top and left, shadow at the bottom and right
    t, b = (1 if edges['top'] else 0), (hem if edges['bottom'] else 0)
    lft, rgt = (1 if edges['left'] else 0), (1 if edges['right'] else 0)
    dark = 26 if base == 'metal' else 46
    for yy in range(t, ph - b):
        for xx in range(lft, pw - rgt):
            x, y = x0 + xx, y0 + yy
            line = (edges['top'] and yy == t) or (edges['bottom'] and yy == ph - b - 1) or \
                   (edges['left'] and xx == lft) or (edges['right'] and xx == pw - rgt - 1)
            if line:
                sh.put(base, x, y, dark)
            elif base == 'metal' and ((edges['top'] and yy == t + 1) or (edges['left'] and xx == lft + 1)):
                sh.put(base, x, y, sh.px[base][x, y][0] + 28)
            elif base == 'metal' and ((edges['bottom'] and yy == ph - b - 2) or (edges['right'] and xx == pw - rgt - 2)):
                sh.put(base, x, y, sh.px[base][x, y][0] - 18)


def edge_shade(sh, base, face, rect, mode):
    """No trim line: plate edges catch the light at the top and left and fall dark at the bottom and right (plate), or
    cloth darkens at its sides and hem (shade)."""
    x0, y0, pw, ph = rect
    side = face in ('front', 'back', 'right', 'left')
    for yy in range(ph):
        for xx in range(pw):
            x, y = x0 + xx, y0 + yy
            v = sh.px[base][x, y][0]
            if mode == 'plate':
                if yy == 0 or (xx == 0 and pw > 4):
                    v += 32
                elif yy == ph - 1 or (xx == pw - 1 and pw > 4):
                    v = 26
                elif min(pw, ph) >= 10 and (yy == 1 or xx == 1):
                    v += 14
            elif side and (xx in (0, pw - 1) or yy == ph - 1):
                v -= 46
            elif side and yy == ph - 3 and ph >= 12:
                v -= 24  # a fold above the hem
            sh.put(base, x, y, v)


def glyph(sh, rect, rows, layer, colour, dim=None):
    x0, y0, pw, ph = rect
    gx, gy = x0 + (pw - len(rows[0])) // 2, y0 + (ph - len(rows)) // 2
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch == '#' and x0 <= gx + dx < x0 + pw and y0 <= gy + dy < y0 + ph:
                c = colour if dim is None or dy < len(rows) - 2 else dim
                sh.put(layer, gx + dx, gy + dy, c)


def deco(sh, p, face, rect):
    x0, y0, pw, ph = rect
    for m in p['deco'].get(face, []):
        cx, cy = x0 + pw // 2, y0 + ph // 2
        if m == 'void':  # the hood's opening: deep shadow, open at the bottom, the cloth round it darkening into it
            for yy in range(1, ph):
                for xx in range(1, pw - 1):
                    if 2 <= xx < pw - 2 and yy >= 3:
                        rim = xx in (2, pw - 3) or yy == 3
                        sh.put('detail', x0 + xx, y0 + yy, (22, 18, 24, 255) if rim else (8, 6, 10, 255))
                    elif p['mat'] == 'cloth':
                        sh.put('cloth', x0 + xx, y0 + yy, sh.px['cloth'][x0 + xx, y0 + yy][0] - 50)
        elif m == 'tvisor':  # a T of dark slits, ember glints deep in the eye slit, breaths on the cheeks
            for xx in range(3, pw - 3):
                for yy in (5, 6):
                    sh.put('detail', x0 + xx, y0 + yy, (8, 6, 10, 255))
            for yy in range(7, ph - 4):
                for xx in (pw // 2 - 1, pw // 2):
                    sh.put('detail', x0 + xx, y0 + yy, (8, 6, 10, 255))
            for xx in range(3, pw - 3):  # the brow over the slit catches the light
                sh.put('trim', x0 + xx, y0 + 4, 214)
            sh.put('glow', x0 + 5, y0 + 6, EMBER_DIM)
            sh.put('glow', x0 + pw - 6, y0 + 6, EMBER_DIM)
            for yy in (9, 11, 13):  # breaths: a column of pin holes on each cheek
                for xx in (4, pw - 5):
                    sh.put('detail', x0 + xx, y0 + yy, (12, 10, 14, 255))
        elif m == 'cross':  # a gold cross on the visor: a brow bar and a flared upright, eye slits either side
            gold = []
            for xx in range(2, pw - 2):
                gold += [(xx, 4, 208), (xx, 5, 176)]
            for yy in range(2, ph - 2):
                gold += [(pw // 2 - 1, yy, 200), (pw // 2, yy, 172)]
            for xx in (pw // 2 - 2, pw // 2 + 1):
                gold += [(xx, 2, 200), (xx, ph - 3, 176), (xx, ph - 4, 176)]
            for yy in (6, 7):  # the eye slits, under the brow bar
                for xx in list(range(3, pw // 2 - 2)) + list(range(pw // 2 + 2, pw - 3)):
                    sh.put('detail', x0 + xx, y0 + yy, (8, 6, 10, 255))
            for (xx, yy, v) in gold:
                sh.put('trim', x0 + xx, y0 + yy, v)
            sh.put('glow', x0 + 4, y0 + 7, EMBER_DIM)
            sh.put('glow', x0 + pw - 5, y0 + 7, EMBER_DIM)
            for yy in (9, 11):  # pin breaths on the cheeks
                for xx in (3, 5, pw - 6, pw - 4):
                    sh.put('detail', x0 + xx, y0 + yy, (12, 10, 14, 255))
        elif m == 'sigil':  # the order's gold sigil, high on the cloth: a flame over a bar over a point
            gx = x0 + (pw - len(SIGIL[0])) // 2
            gy = y0 + max(2, min(ph // 4 - 2, ph - len(SIGIL) - 2))
            for dy, row in enumerate(SIGIL):
                for dx, ch in enumerate(row):
                    if ch == '#' and x0 <= gx + dx < x0 + pw and y0 <= gy + dy < y0 + ph:
                        sh.put('trim', gx + dx, gy + dy, 214 if dy < 5 else 178)
        elif m == 'segments':  # plate lames: a dark seam with a lit edge under it every few pixels
            for yy in range(4, ph - 3, 4):
                for xx in range(1, pw - 1):
                    sh.put('metal', x0 + xx, y0 + yy, 30)
                    sh.put('metal', x0 + xx, y0 + yy + 1, sh.px['metal'][x0 + xx, y0 + yy + 1][0] + 30)
        elif m == 'stud':
            for (ox, oy, v) in ((-1, -1, 230), (0, -1, 200), (-1, 0, 200), (0, 0, 150)):
                sh.put('trim', cx + ox, cy + oy, v)
        elif m in RUNES:
            glyph(sh, rect, RUNES[m], 'glow', EMBER, EMBER_DIM)
        elif m == 'diamond':  # a lozenge in trim with a rune at its heart
            s = max(3, min(pw, ph) // 2 - 2)
            for yy in range(-s, s + 1):
                for xx in range(-s, s + 1):
                    if abs(xx) + abs(yy) == s or (s > 5 and abs(xx) + abs(yy) == s - 1):
                        sh.put('trim', cx + xx, cy + yy, 240 if yy < 0 else 200)
            if s >= 6:
                glyph(sh, rect, RUNES['rune'], 'glow', EMBER, EMBER_DIM)
        elif m == 'buckle':
            for yy in range(-2, 2):
                for xx in range(-2, 2):
                    inner = xx in (-1, 0) and yy in (-1, 0)
                    sh.put('detail' if inner else 'trim', cx + xx, cy + yy, (30, 22, 18, 255) if inner else
                           (246 if yy < 0 else 180))
        elif m == 'gem':  # a deep violet gem set in trim
            for yy in range(-2, 2):
                for xx in range(-2, 2):
                    if xx in (-2, 1) or yy in (-2, 1):
                        sh.put('trim', cx + xx, cy + yy, 240)
                    else:
                        sh.put('detail', cx + xx, cy + yy, (176, 120, 230, 255) if (xx, yy) == (-1, -1) else
                               (92, 40, 148, 255))
        elif m in ('rivet', 'rivets'):
            pts = [(cx - 1, cy - 1)] if m == 'rivet' else [(x0 + 3, y0 + 3), (x0 + pw - 5, y0 + 3),
                                                             (x0 + 3, y0 + ph - 5), (x0 + pw - 5, y0 + ph - 5)]
            for (qx, qy) in pts:
                sh.put('trim', qx, qy, 255)
                sh.put('trim', qx + 1, qy, 230)
                sh.put('trim', qx, qy + 1, 230)
                sh.put('trim', qx + 1, qy + 1, 140)


LININGS = ['wool', 'ashen', 'bio', 'frost', 'heat', 'radio', 'electric']
MARKS = {  # our own marks for the sealed linings, on big cloth faces
    'bio': ['...#...', '..###..', '...#...', '.#...#.', '###.###', '.#...#.'],
    'frost': ['#..#..#', '.#.#.#.', '..###..', '#######', '..###..', '.#.#.#.', '#..#..#'],
    'electric': ['...##', '..##.', '.####', '..##.', '.##..', '##...'],
}


def lining_value(lining, v, xx, yy, pw, ph, side, rnd):
    """A cloth pixel's grey under a lining's pattern (face-local xx, yy)."""
    if lining == 'wool':  # a plain weave, an embroidered line above the hem
        v += 5 if (xx + yy) % 2 == 0 else -3
        if side and ph >= 12 and yy == ph - 5 and xx % 2 == 0:
            v += 38
    elif lining == 'ashen':  # charred cloth: dark flecks, ash flecks, a burnt hem
        r = rnd.random()
        v += -62 if r < 0.06 else 36 if r < 0.09 else 0
        if side and yy >= ph - 2:
            v -= 34
    elif lining == 'bio':  # a quilted sealed sheet
        if (xx + yy) % 8 == 0 or (xx - yy) % 8 == 0:
            v -= 26
    elif lining == 'frost':  # diamond quilting with light seams
        if (xx + yy) % 6 == 0 or (xx - yy) % 6 == 0:
            v += 24
    elif lining == 'heat':  # panels of reflective foil
        panel = (xx // 6) % 2
        v = 150 + (v - 150) // 2 + (30 if panel else -8)
        if xx % 6 == 0:
            v += 46
    elif lining == 'radio':  # bold chevron bands pointing up
        if side and ((yy + abs(xx - pw // 2)) // 4) % 2 == 0:
            v -= 52
    elif lining == 'electric':  # smooth rubber
        v = 140 + (v - 140) // 3
    return v


def linings(sheet, parts, uv, sh):
    """Each lining's cloth sheet: the cloth layer with that lining's pattern, still grey (the game tints it)."""
    for lining in LININGS:
        im = sh.im['cloth'].copy()
        px = im.load()
        for p in parts:
            rnd = random.Random(f'armour-171/{sheet}/{p["name"]}/{lining}')
            u, v0 = uv[p['name']]
            for face, (fx, fy, fw, fh) in faces(u, v0, *dims(p)).items():
                x0, y0, pw, ph = fx * K, fy * K, fw * K, fh * K
                side = face in ('front', 'back', 'right', 'left')
                for yy in range(ph):
                    for xx in range(pw):
                        c = px[x0 + xx, y0 + yy]
                        if c[3]:
                            g = max(0, min(255, lining_value(lining, c[0], xx, yy, pw, ph, side, rnd)))
                            px[x0 + xx, y0 + yy] = (g, g, g, 255)
                mark = MARKS.get(lining)
                if mark and face in ('front', 'back') and pw >= 12 and ph >= 14:
                    gx, gy = x0 + (pw - len(mark[0])) // 2, y0 + ph // 2 - len(mark) // 2
                    for dy, row in enumerate(mark):
                        for dx, ch in enumerate(row):
                            if ch == '#' and px[gx + dx, gy + dy][3]:
                                g = 60 if lining == 'bio' else 236
                                px[gx + dx, gy + dy] = (g, g, g, 255)
        im.save(os.path.join(TEX, f'{sheet}_cloth_{lining}.png'))


def paint(sheet, parts, uv, H):
    sh = Sheet(H)
    for p in parts:
        rnd = random.Random(f'armour-171/{sheet}/{p["name"]}')
        u, v = uv[p['name']]
        for face, (fx, fy, fw, fh) in faces(u, v, *dims(p)).items():
            rect = (fx * K, fy * K, fw * K, fh * K)
            fill(sh, p, face, rect, rnd)
            trim(sh, p, face, rect)
            deco(sh, p, face, rect)
    sh.save(sheet)
    linings(sheet, parts, uv, sh)


def guide(sheet, parts, uv, H):
    """The UV guide: the sheet at x8, each face coloured by material and labelled with its box and face."""
    k = 8
    colour = {'metal': (110, 130, 170), 'cloth': (170, 60, 66), 'trim': (200, 160, 60), 'leather': (120, 84, 56),
              'dark': (60, 60, 64)}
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
        u, v = uv[p['name']]
        c = colour[p['mat']]
        for face, (fx, fy, fw, fh) in faces(u, v, *dims(p)).items():
            box = (fx * k, fy * k, (fx + fw) * k - 1, (fy + fh) * k - 1)
            tone = tuple(int(ch * (1.15 if face == 'front' else 0.85 if face == 'back' else 1.0)) for ch in c)
            d.rectangle(box, fill=tone, outline=(250, 250, 250))
            if fw * k >= 18 and fh * k >= 10:
                d.text((box[0] + 2, box[1] + 1), face, font=font, fill=(10, 10, 12))
        d.text((u * k + 2, v * k + 1), p['name'], font=font, fill=(255, 255, 255))
    y0 = H * k + 6
    d.text((8, y0), f'{sheet}: {W}x{H} layout (sheets drawn at {W * K}x{H * K}), x{k}. Faces: right = wearer\'s right '
                    '(-x), front = -z. Box material: blue metal, red cloth, gold trim, brown leather.', font=big,
           fill=(230, 230, 230))
    d.text((8, y0 + 24), 'Every layer draws every box: paint each pixel on one layer. Paired limb boxes share their UV, '
                         'mirrored on the left side.', font=big, fill=(200, 200, 200))
    os.makedirs(DOCS, exist_ok=True)
    im.save(os.path.join(DOCS, f'uv-guide-{sheet}.png'))


def cut_icons():
    """The Armour Cut patterns (16x16): a paper card, its edge dark, with the cut's outline drawn on it."""
    paper = [(64, 52, 40, 255), (222, 210, 182, 255), (196, 182, 150, 255), (150, 132, 104, 255)]
    shapes = {'knight': ['..####..', '.######.', '.#....#.', '.#.##.#.', '.######.', '..####..', '...##...'],
              'robed': ['...##...', '..####..', '.##..##.', '.#....#.', '.#....#.', '##....##', '########'],
              'mage': ['......#.', '.....##.', '....###.', '...####.', '..#####.', '########', '........']}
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


def main():
    # the final art (tools/gen_armour_art.py) draws the sheets and cut icons once it exists; until then, the first pass
    final = os.path.exists(FINAL_ART)
    if not final:
        cut_icons()
    os.makedirs(MODELS, exist_ok=True)
    os.makedirs(TEX, exist_ok=True)
    sheets = {}
    for cut, (parts, sheet, _) in CUTS.items():
        if sheet not in sheets:
            sheets[sheet] = (parts,) + pack(parts)
        parts, uv, H = sheets[sheet]
        model = build(cut, parts, uv, H)
        with open(os.path.join(MODELS, f'armour_{cut}.json'), 'w', encoding='utf-8', newline='\n') as f:
            json.dump(model, f, indent=1)
            f.write('\n')
        print(cut, len(model['parts']), 'boxes', f'{W}x{H}')
    for sheet, (parts, uv, H) in sheets.items():
        if not final:
            paint(sheet, parts, uv, H)
        if '--no-guide' not in sys.argv:
            guide(sheet, parts, uv, H)


if __name__ == '__main__':
    main()
