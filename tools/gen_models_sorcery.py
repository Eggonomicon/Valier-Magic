"""Writes the Starlight machines' 3D models (1.12-style block JSON, drawn by the core's JsonModels) from boxes:
assets/valiermagic/models/block/sorcery/<name>.json. UVs follow each box's own faces, so the 16 x 16 materials from
tools/gen_textures_sorcery_models.py tile like real block textures. Floating crystals, beams and constellations are
drawn live by the client renderers, not here. Run from anywhere:

    python tools/gen_models_sorcery.py
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiermagic', 'models', 'block', 'sorcery')
TEX = 'valiermagic:sorcery/model/'
FACES = ('down', 'up', 'north', 'south', 'west', 'east')


def uv(face, f, t):
    x0, y0, z0 = f
    x1, y1, z1 = t
    if face in ('up', 'down'):
        return [x0, z0, x1, z1]
    if face == 'north':
        return [16 - x1, 16 - y1, 16 - x0, 16 - y0]
    if face == 'south':
        return [x0, 16 - y1, x1, 16 - y0]
    if face == 'west':
        return [z0, 16 - y1, z1, 16 - y0]
    return [16 - z1, 16 - y1, 16 - z0, 16 - y0]


def box(f, t, tex, top=None, skip=()):
    faces = {}
    for face in FACES:
        if face in skip:
            continue
        faces[face] = {'texture': '#' + (top if face == 'up' and top else tex),
                       'uv': [round(min(16.0, max(0.0, v)), 3) for v in uv(face, f, t)]}
    return {'from': list(f), 'to': list(t), 'faces': faces}


def ring(y0, y1, inset, tex, w=1.0):
    """A square band (four bars) round the block at height y0..y1, `inset` from the edge, `w` thick."""
    a, b = inset, 16 - inset
    return [box((a, y0, a), (b, y1, a + w), tex), box((a, y0, b - w), (b, y1, b), tex),
            box((a, y0, a + w), (a + w, y1, b - w), tex), box((b - w, y0, a + w), (b, y1, b - w), tex)]


def corners(y0, y1, size, tex, inset=0.0):
    out = []
    for x in (inset, 16 - inset - size):
        for z in (inset, 16 - inset - size):
            out.append(box((x, y0, z), (x + size, y1, z + size), tex))
    return out


def write(name, textures, elements):
    os.makedirs(OUT, exist_ok=True)
    tex = {k: TEX + v for k, v in textures.items()}
    tex['particle'] = TEX + textures[sorted(textures)[0]]
    with open(os.path.join(OUT, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump({'textures': tex, 'elements': elements}, f, indent=1)


M = {'marble': 'marble', 'dark': 'marble_dark', 'brass': 'brass', 'gold': 'gold', 'copper': 'copper',
     'star': 'starmetal', 'neut': 'neutronium', 'inlay': 'inlay', 'cinlay': 'inlay_celestial', 'glass': 'glass',
     'eglass': 'glass_ember', 'ember': 'ember'}

# ---- the three crafting altars: each grander than the last

write('luminous_table', M, [
    box((2, 0, 2), (14, 2, 14), 'dark'),
    box((5, 2, 5), (11, 10, 11), 'marble'),
    *ring(4, 5, 4.5, 'brass'), *ring(8, 9, 4.5, 'brass'),
    box((0, 10, 0), (16, 13, 16), 'marble'),
    box((3, 13, 3), (13, 13.5, 13), 'inlay'),
    *ring(13, 14, 0, 'brass'),
    *corners(14, 15, 2, 'gold'),
])

write('starlight_altar', M, [
    box((0, 0, 0), (16, 3, 16), 'dark'),
    *ring(3, 4, 0.5, 'brass'),
    box((2, 4, 2), (14, 10, 14), 'marble'),
    box((1.5, 5, 4), (2, 9, 12), 'star'), box((14, 5, 4), (14.5, 9, 12), 'star'),
    box((4, 5, 1.5), (12, 9, 2), 'star'), box((4, 5, 14), (12, 9, 14.5), 'star'),
    box((0, 10, 0), (16, 13, 16), 'marble'),
    box((2, 13, 2), (14, 13.5, 14), 'inlay'),
    *ring(13, 14, 0, 'brass'),
    *corners(13, 16, 2, 'star'),
    *corners(16, 16.5, 2, 'gold'),
])

write('celestial_altar', M, [
    box((0, 0, 0), (16, 2, 16), 'dark'),
    box((1, 2, 1), (15, 4, 15), 'dark'),
    *ring(4, 5, 1, 'gold'),
    box((3, 5, 3), (13, 10, 13), 'star'),
    *ring(6.5, 7.5, 2.5, 'gold', 0.5),
    box((1, 10, 1), (15, 12, 15), 'marble'),
    box((0, 12, 0), (16, 13, 16), 'marble'),
    box((2, 13, 2), (14, 13.5, 14), 'cinlay'),
    *ring(13, 14, 0, 'gold'),
    *corners(13, 17, 1.5, 'gold', 0.25),
])

# ---- lenses: a frame round a pane of glass, three pixels high (the block's own height)

write('dawnstone_lens', M, [
    *ring(0, 3, 1, 'brass'),
    box((2, 1, 2), (14, 2, 14), 'glass'),
    *corners(3, 3.5, 2, 'gold', 0.5),
])

write('ember_lens', M, [
    *ring(0, 3, 1, 'copper'),
    box((2, 1, 2), (14, 2, 14), 'eglass'),
    *corners(2.5, 4, 2, 'ember', 0.5),
])

# ---- the Starlight Network: cradles for the floating crystals the renderer draws

write('starlight_collector', M, [
    box((3, 0, 3), (13, 2, 13), 'star'),
    box((4, 2, 4), (12, 4, 12), 'marble'),
    *ring(4, 4.5, 4, 'brass', 0.5),
    box((6, 4, 6), (10, 7, 10), 'brass'),
    *corners(7, 10, 1, 'brass', 4.5),
])

write('starlight_relay', M, [
    box((5, 0, 5), (11, 1.5, 11), 'marble'),
    box((7, 1.5, 7), (9, 7, 9), 'brass'),
    *corners(7, 9, 1, 'brass', 6),
])

write('celestial_array', M, [
    box((1, 0, 1), (15, 3, 15), 'neut'),
    *ring(3, 4, 1, 'gold'),
    box((4, 4, 4), (12, 6, 12), 'star'),
    *corners(6, 11, 1, 'gold', 3),
    *corners(0, 5, 2, 'neut', 0),
])
# ---- batch (b): attunement, rituals, liquid starlight, the LuV machines

write('attunement_altar', M, [
    box((0, 0, 0), (16, 2, 16), 'dark'),
    box((2, 2, 2), (14, 9, 14), 'marble'),
    box((1.5, 4, 6), (2, 7, 10), 'ember'), box((14, 4, 6), (14.5, 7, 10), 'ember'),
    box((6, 4, 1.5), (10, 7, 2), 'ember'), box((6, 4, 14), (10, 7, 14.5), 'ember'),
    *ring(3, 3.5, 1.5, 'copper', 0.5),
    box((1, 9, 1), (15, 11, 15), 'brass'),
    box((3, 11, 3), (13, 11.5, 13), 'inlay'),
    *corners(11, 15, 1.5, 'brass', 1),
    *corners(15, 15.5, 1.5, 'gold', 1),
])

write('astral_nexus', M, [
    box((0, 0, 0), (16, 2, 16), 'neut'),
    *ring(2, 3, 0.5, 'gold'),
    box((2, 3, 2), (14, 9, 14), 'star'),
    box((1.5, 4, 6), (2, 8, 10), 'ember'), box((14, 4, 6), (14.5, 8, 10), 'ember'),
    box((6, 4, 1.5), (10, 8, 2), 'ember'), box((6, 4, 14), (10, 8, 14.5), 'ember'),
    box((1, 9, 1), (15, 11, 15), 'gold'),
    box((3, 11, 3), (13, 11.5, 13), 'cinlay'),
    *corners(11, 16, 1.5, 'gold', 0.5),
    *corners(16, 16.5, 1.5, 'star', 0.5),
])

write('ritual_pedestal', M, [
    box((2, 0, 2), (14, 2, 14), 'dark'),
    box((3, 2, 3), (13, 3, 13), 'marble'),
    box((5, 3, 5), (11, 11, 11), 'marble'),
    *ring(5, 6, 4.5, 'brass'), *ring(9, 10, 4.5, 'brass'),
    box((3, 11, 3), (13, 13, 13), 'marble'),
    *ring(13, 14, 3, 'brass'),
    box((5, 13, 5), (11, 13.5, 11), 'inlay'),
])

write('lightwell', M, [
    box((1, 0, 1), (15, 2, 15), 'dark'),
    *ring(2, 9, 1, 'marble', 1.5),
    *ring(9, 10, 0.5, 'brass', 1.5),
    box((2.5, 2, 2.5), (13.5, 2.5, 13.5), 'inlay'),
    *corners(2, 11, 2, 'brass', 0),
    *corners(11, 11.5, 2, 'gold', 0),
])

write('crystal_pool', M, [
    box((0, 0, 0), (16, 2, 16), 'dark'),
    *ring(2, 7, 0, 'star', 1.5),
    *ring(7, 8, 0, 'gold', 1.5),
    box((1.5, 2, 1.5), (14.5, 2.5, 14.5), 'cinlay'),
    *corners(7, 9, 2, 'gold', 0),
])

write('observatory', M, [
    box((2, 0, 2), (14, 2, 14), 'dark'),
    box((5, 2, 5), (11, 7, 11), 'star'),
    *ring(6, 7, 4.5, 'gold'),
    box((7, 7, 6), (9, 9, 10), 'brass'),
    box((6.5, 9, 1.5), (9.5, 12, 14.5), 'brass'),
    *ring(9, 12, 6.5, 'gold', 0.5)[:0],
    box((6, 8.5, 14.5), (10, 12.5, 15.5), 'glass'),
    box((7, 9.5, 0.5), (9, 11, 1.5), 'copper'),
    box((6.3, 8.8, 4), (9.7, 12.2, 5), 'gold'), box((6.3, 8.8, 11), (9.7, 12.2, 12), 'gold'),
])
# ---- batch (c): the generator line (four grades, grander with the ages), gateways, the endgame

GRADES = [  # (body, trim, panel, cap): LV-HV, EV-LuV, ZPM-UHV, UEV-UXV
    ('marble', 'brass', 'copper', 'brass'),
    ('star', 'gold', 'glass', 'gold'),
    ('neut', 'gold', 'star', 'star'),
    ('star', 'gold', 'cinlay', 'gold'),
]
for g, (body, trim, panel, cap) in enumerate(GRADES):
    els = [
        box((0, 0, 0), (16, 2, 16), 'dark' if g < 2 else 'neut'),
        box((2, 2, 2), (14, 11, 14), body),
        box((1.5, 4, 5), (2, 9, 11), panel), box((14, 4, 5), (14.5, 9, 11), panel),
        box((5, 4, 1.5), (11, 9, 2), panel), box((5, 4, 14), (11, 9, 14.5), panel),
        *corners(2, 11, 2, trim, 0.5),
        *ring(6, 7, 1.5, 'copper' if g == 0 else trim, 0.5),
        box((1, 11, 1), (15, 13, 15), trim),
        box((4, 13, 4), (12, 13.5, 12), 'inlay' if g < 3 else 'cinlay'),
    ]
    if g >= 1:
        els += corners(13, 14 + g, 1.5, cap, 1)
    if g >= 2:
        els += ring(13, 13.5, 3, 'gold', 0.5)
    write('starlight_generator_%d' % (g + 1), M, els)

write('astral_gateway', M, [
    box((0, 0, 0), (16, 11, 16), 'dark'),
    *ring(4, 5, 0, 'brass', 0.5),
    box((1, 11, 1), (15, 13, 15), 'marble'),
    box((3, 13, 3), (13, 13.5, 13), 'inlay'),
    *ring(13, 14, 1, 'brass'),
    *corners(13, 16, 2, 'star', 0),
])

write('world_gate', M, [
    box((0, 0, 0), (16, 11, 16), 'neut'),
    *ring(4, 5, 0, 'gold', 0.5), *ring(8, 9, 0, 'gold', 0.5),
    box((1, 11, 1), (15, 13, 15), 'star'),
    box((2.5, 13, 2.5), (13.5, 13.5, 13.5), 'cinlay'),
    *ring(13, 14, 0.5, 'gold'),
    *corners(13, 16, 2, 'gold', 0),
    *corners(16, 16.5, 2, 'star', 0),
])

write('celestial_engine', M, [
    box((0, 0, 0), (16, 3, 16), 'neut'),
    *corners(3, 13, 2.5, 'star', 1),  # an open window: the renderer's liquid starlight turns inside
    *ring(5, 6, 1, 'gold', 0.5), *ring(10, 11, 1, 'gold', 0.5),
    box((1, 13, 1), (15, 16, 15), 'neut'),
    *ring(13, 14, 0.5, 'gold'),
])

write('firmament_ward', M, [
    box((2, 0, 2), (14, 3, 14), 'star'),
    *ring(3, 3.5, 2, 'gold', 0.5),
    box((6, 3, 6), (10, 9, 10), 'gold'),
    box((5, 9, 5), (11, 10, 11), 'star'),
    box((5.5, 10, 5.5), (10.5, 10.3, 10.5), 'cinlay'),
])

write('throne_of_stars', M, [
    box((1, 0, 1), (15, 2, 15), 'neut'),
    *ring(2, 2.5, 1, 'gold', 0.5),
    box((2, 2, 2), (14, 7, 13), 'star'),
    box((3, 7, 3), (13, 8, 12), 'cinlay'),
    box((2, 7, 12), (14, 16, 14), 'star'),
    box((3.5, 9, 11.7), (12.5, 15, 12), 'cinlay'),
    box((1, 7, 2), (3, 10, 12), 'gold'), box((13, 7, 2), (15, 10, 12), 'gold'),
    box((1.5, 15, 11.5), (14.5, 16.5, 14.5), 'gold'),
    box((7, 16.5, 12), (9, 18, 14), 'gold'),
])
print('models ->', OUT)
