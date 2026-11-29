"""Copy the Embers Rekindled (MIT) assets the Embers school of Valier Magic uses into this repository, and record where
each came from.

Usage (from anywhere; nothing is run from the upstream folder, it is only read):
    python -I tools/import_embers.py <upstream assets/embers folder> <upstream commit> [<repository folder>]

Upstream: https://github.com/DaedalusGame/EmbersRekindled, branch rekindled. Fetch it with
    gh api repos/DaedalusGame/EmbersRekindled/tarball/<commit> > rekindled.tar.gz
and extract it somewhere outside this project. The script:
- copies textures (png + mcmeta), sounds (ogg) and the slice's block models;
- puts every file under an embers/ folder of assets/valiermagic (textures/blocks/embers/, models/block/embers/,
  sounds/embers/, ...), so the Sorcery school's assets never clash;
- rewrites model texture names to 1.7.10 block-atlas names ("embers:blocks/x" -> "valiermagic:embers/x"; textures from
  other folders are copied under textures/blocks/embers/<folder>/);
- converts sounds.json to the 1.7.10 format for the sound events listed below, as src/main/sounds/embers.json (events
  "embers.<event>"; the build merges it with the other schools' into assets/valiermagic/sounds.json);
- writes src/main/lang/embers.lang from the upstream names and Codex text listed below plus
  tools/lang_embers_valier.lang (our text); the build merges it into assets/valiermagic/lang/en_US.lang;
- writes ASSETS-PROVENANCE-EMBERS.md with every file's upstream path and SHA-256.
"""
import hashlib
import json
import os
import shutil
import sys

DOMAIN = 'valiermagic'
SCHOOL = 'embers'

# Block models: our name -> (upstream model, texture overrides from a forge blockstate)
BLOCK_MODELS = {
    'ember_bore_center': ('ember_bore_center', None),
    'mech_edge_straight': ('mech_edge_straight', None),
    'mech_edge_corner': ('mech_edge_corner', None),
    'activator_top': ('activator_top', None),
    'activator_bottom': ('activator_bottom', None),
    'ember_emitter': ('ember_emitter', None),
    'ember_receiver': ('ember_receiver', None),
    'copper_cell': ('copper_cell', None),
    'ember_dial': ('gauge', {'dial': 'embers:blocks/ember_gauge', 'particle': 'embers:blocks/ember_gauge'}),
    'melter_bottom': ('tile_furnace_bottom', None),
    'melter_top': ('tile_furnace_top', None),
    'stamper': ('stamper_top', None),
    'stamp_base': ('stamper_bottom', None),
    'mixer_bottom': ('mixer_base', None),
    'mixer_top': ('mixer_top', None),
    'bin': ('bin', None),
    'mech_core': ('mech_core', None),
    'archaic_edge': ('archaic_edge_straight', None),
    'ember_dynamo': ('stirling', None),
    'ember_kindler': ('charger', None),
    'starfire_hearth': ('crystal_grower', None),
    'ember_prism': ('beam_splitter_up', None),
    'socketing_table': ('alchemy_tablet', None),
    'rune_scribe': ('auto_hammer', None),
    'dawnstone_anvil': ('dawnstone_anvil', None),
    'starforge': ('reaction_chamber', None),
    # batch 3 (HV)
    'heat_coil': ('heat_coil', None),
    'inferno_forge': ('inferno_forge', None),
    'inferno_edge_straight': ('inferno_forge_edge', None),
    'inferno_edge_corner': ('inferno_forge_corner_top', None),
    'ember_relay': ('ember_relay', None),
    'beam_splitter': ('beam_splitter_down', None),
    'ember_siphon': ('ember_siphon', None),
    'geo_separator': ('geo_separator', None),
    # batch 4 (EV)
    'exchange_tablet': ('alchemy_tablet', {'0': 'embers:blocks/ashen_brick', '2': 'embers:blocks/tablet_parts',
                                           'particle': 'embers:blocks/tablet_parts'}),
    'alchemy_pedestal': ('alchemy_pedestal_base', None),
    'crystal_cell': ('crystal_base', None),
    'ember_injector': ('crystal_grower', {'brick': 'embers:blocks/ashen_brick'}),
    'combustion_chamber': ('combustor', None),
    'catalytic_plug': ('catalytic_plug_base', None),
    # batch 4 (EV), the Confluence pieces (Embers session)
    'astral_forge': ('field_chart_center', None),
    'astral_edge_straight': ('field_chart_edge', None),
    'astral_edge_corner': ('field_chart_corner', None),
    'celestial_socketing_altar': ('knowledge_table', None),
    # batch 5 (IV), Embers half; a tuple of upstream models is merged into one model (the beam cannon's base and gun)
    'ember_turbine': ('steam_engine', None),
    'turbine_edge_straight': ('advanced_edge', None),
    'turbine_edge_corner': ('advanced_corner', None),
    'archaic_geyser': ('archaic_geysir', None),
    'geyser_tap': ('ember_funnel', None),
    'beam_cannon': (('beam_cannon_base', 'beam_cannon_gun'), None),
    # ZPM (Embers): the Ember Infusion Matrix and its edges
    'ember_infusion_matrix': ('cinder_plinth', None),
    'matrix_edge_straight': ('advanced_edge', None),
    'matrix_edge_corner': ('advanced_corner', None),
    # UV age (Valier Embers, embers.uv)
    'starfire_reactor': ('refinery_combiner', {'brick': 'embers:blocks/ashen_brick'}),
    'starfire_edge_straight': ('advanced_edge', {'4': 'embers:blocks/ashen_brick'}),
    'starfire_edge_corner': ('advanced_corner', {'3': 'embers:blocks/ashen_brick'}),
    'ember_charger_mk2': ('charger', {'1': 'embers:blocks/silver_plating', '4': 'embers:blocks/dawnstone_bars'}),
    # UHV (Embers): the Ember Singularity and the Dawn Reactor Mk II, each a centre and two edge shapes
    'ember_singularity': ('mech_core', {'0': 'embers:blocks/archaic_edge', '1': 'embers:blocks/crystal_center_top',
                                        'particle': 'embers:blocks/crystal_center_top'}),
    'singularity_edge_straight': ('advanced_edge', {'4': 'embers:blocks/archaic_bricks'}),
    'singularity_edge_corner': ('advanced_corner', {'3': 'embers:blocks/archaic_bricks'}),
    'dawn_reactor_mk2': ('boiler_base', {'detail': 'embers:blocks/ashen_brick', 'particle': 'embers:blocks/ashen_brick'}),
    'dawn_reactor_edge_straight': ('inferno_forge_edge', {'front': 'embers:blocks/ashen_brick',
                                                           'particle': 'embers:blocks/ashen_brick'}),
    'dawn_reactor_edge_corner': ('inferno_forge_corner_top', {'dawnstone_main': 'embers:blocks/ashen_brick',
                                                              'particle': 'embers:blocks/ashen_brick'}),
    # batch 6 (LuV, Embers half)
    'dawn_reactor': ('cinder_plinth', None),
    'dawn_edge_straight': ('advanced_edge', None),
    'dawn_edge_corner': ('advanced_corner', None),
    'ember_charger': ('charger', {'4': 'embers:blocks/dawnstone_plate', 'particle': 'embers:blocks/dawnstone_plate'}),
    # UEV (Embers): the Heart of the Forge, a centre and two edge shapes, archaic stone round crystal
    'heart_of_the_forge': ('big_boiler_bottom', {'0': 'embers:blocks/archaic_tile', '2': 'embers:blocks/archaic_edge',
                                                 'particle': 'embers:blocks/archaic_tile'}),
    'heart_edge_straight': ('advanced_edge', {'2': 'embers:blocks/crystal_center_top',
                                              '4': 'embers:blocks/archaic_tile'}),
    'heart_edge_corner': ('advanced_corner', {'2': 'embers:blocks/crystal_center_top',
                                              '3': 'embers:blocks/archaic_tile'}),
    # UIV (Embers): the Lattice Node, and the Chrono Forge (an Inferno Forge in archaic stone, crystal and dawnstone)
    'lattice_node': ('catalyzer', {'brick': 'embers:blocks/archaic_bricks', 'particle': 'embers:blocks/archaic_bricks'}),
    'chrono_forge': ('inferno_forge', {'texture': 'embers:blocks/archaic_tile', 'coil': 'embers:blocks/crystal_center_top',
                                       'copper_side': 'embers:blocks/dawnstone_plate',
                                       'pipe': 'embers:blocks/dawnstone_bars',
                                       'particle': 'embers:blocks/archaic_tile'}),
    'chrono_edge_straight': ('inferno_forge_edge', {'front': 'embers:blocks/archaic_tile',
                                                    'top': 'embers:blocks/archaic_edge',
                                                    'coil': 'embers:blocks/dawnstone_plate',
                                                    'coil_top': 'embers:blocks/crystal_center_top',
                                                    'particle': 'embers:blocks/archaic_tile'}),
    'chrono_edge_corner': ('inferno_forge_corner_top', {'dawnstone_main': 'embers:blocks/archaic_tile',
                                                        'coil_top': 'embers:blocks/crystal_center_top',
                                                        'coil_side': 'embers:blocks/dawnstone_plate',
                                                        'particle': 'embers:blocks/archaic_tile'}),
    # UMV (Embers): the Rift Bore, a centre and two edge shapes
    'rift_bore': ('ember_bore_center', {'0': 'embers:blocks/archaic_bricks', '1': 'embers:blocks/archaic_edge',
                                        'particle': 'embers:blocks/archaic_bricks'}),
    'rift_edge_straight': ('mech_edge_straight', {'0': 'embers:blocks/archaic_bricks',
                                                  '1': 'embers:blocks/archaic_edge',
                                                  'particle': 'embers:blocks/archaic_bricks'}),
    'rift_edge_corner': ('mech_edge_corner', {'0': 'embers:blocks/archaic_bricks', '1': 'embers:blocks/archaic_edge',
                                              'particle': 'embers:blocks/archaic_bricks'}),
    # UXV (Embers): the Eternal Forge and the Stellar Hearth, each a centre and two edge shapes
    'eternal_forge': ('big_boiler_bottom', {'0': 'embers:blocks/dawnstone_plate', '2': 'embers:blocks/archaic_bricks',
                                            'particle': 'embers:blocks/dawnstone_plate'}),
    'eternal_edge_straight': ('inferno_forge_edge', {'front': 'embers:blocks/archaic_bricks',
                                                      'particle': 'embers:blocks/archaic_bricks'}),
    'eternal_edge_corner': ('inferno_forge_corner_bottom', {'brick': 'embers:blocks/archaic_bricks',
                                                             'particle': 'embers:blocks/archaic_bricks'}),
    'stellar_hearth': ('catalyzer', {'brick': 'embers:blocks/ashen_brick'}),
    'hearth_edge_straight': ('advanced_edge', {'2': 'embers:blocks/crystal_material',
                                               '4': 'embers:blocks/ashen_tile'}),
    'hearth_edge_corner': ('advanced_corner', {'2': 'embers:blocks/crystal_material',
                                               '3': 'embers:blocks/ashen_tile'}),
}

# Plain block textures (cubes, TESR parts, particles): upstream textures/blocks/<name>.png
BLOCK_TEXTURES = [
    'archaic_bricks', 'archaic_edge', 'archaic_light_side', 'archaic_light_top', 'archaic_tile', 'ashen_brick',
    'ashen_tile', 'ashen_stone', 'block_caminite_brick', 'block_caminite_large_brick', 'bore_blade', 'stamp_top',
    'ember_gauge', 'mnemonic_off', 'mnemonic_on',
]

ITEM_TEXTURES = [
    'dust_ember', 'shard_ember', 'crystal_ember', 'blend_caminite', 'brick_caminite', 'plate_caminite',
    'plate_caminite_raw', 'brick_archaic', 'ancient_motive_core', 'tinker_hammer', 'codex', 'ember_meter',
    'stamp_bar', 'stamp_plate', 'stamp_flat', 'bar_stamp_raw', 'plate_stamp_raw', 'flat_stamp_raw', 'golems_eye',
    'superheater', 'blasting_core', 'aspectus_dawnstone', 'archaic_circuit', 'ember_jar', 'caster_orb',
    'resonating_bell', 'winding_gears', 'rocket_booster', 'aspectus_iron',
    # batch 4 (EV)
    'aspectus_copper', 'aspectus_lead', 'aspectus_silver', 'eldritch_insignia', 'intelligent_apparatus', 'focal_lens',
    'shifting_scales', 'wildfire_core', 'ashen_cloak_chest', 'ashen_cloak_legs', 'ashen_cloak_boots',
    'ember_crystal_cluster', 'ashen_cloth',
    # batch 5 (IV)
    'tyrfing',
    # ZPM (Embers): the ember core and the starlit parts (tinted)
    'core_stone', 'spark_plug', 'crystal_lenses', 'glimmer_shard',
    # UV age
    'ember_cartridge', 'glimmer_shard',
    # batch 6 (LuV)
    'ember_cartridge', 'jet_augment', 'inflictor_gem',
    # UEV (Embers): the Confluence Crown, the UEV augments, the Heartfire Catalyst, the Reawakened Motive Core
    'radiant_crown', 'flame_shield', 'explosion_charm', 'alchemic_seed', 'sigil_sun',
    # UIV (Embers): Time Crystal, Lattice Tuner, Transcendent Ember Jar, Lattice Link, Chrono Charm, Lattice Shard
    'fulgurite', 'eyepiece', 'mantle_bulb', 'ember_ring', 'glimmer_charm', 'alchemic_shard',
]

ENTITY_TEXTURES = ['golem', 'golem_eye', 'particle_glow', 'particle_mote', 'particle_smoke',
                   'particle_star']
GUI_TEXTURES = ['codex_category', 'codex_index', 'codex_normal', 'codex_pageicons', 'codex_parts',
                'ember_meter_overlay', 'ember_meter_pointer']

# 1.12 sound event -> (1.7.10 name, category)
SOUNDS = {
    'block.generator.loop': ('block.generator.loop', 'block'),
    'block.activator.plume': ('block.activator.plume', 'block'),
    'block.stamper.down': ('block.stamper.down', 'block'),
    'block.stamper.up': ('block.stamper.up', 'block'),
    'block.bore.start': ('block.bore.start', 'block'),
    'block.bore.stop': ('block.bore.stop', 'block'),
    'block.bore.loop': ('block.bore.loop', 'block'),
    'block.bore.loop_mine': ('block.bore.loop_mine', 'block'),
    'block.melter.loop': ('block.melter.loop', 'block'),
    'block.mixer.loop': ('block.mixer.loop', 'block'),
    'block.ember_transfer.emit.small': ('block.ember_transfer.emit.small', 'block'),
    'block.ember_transfer.emit.big': ('block.ember_transfer.emit.big', 'block'),
    'block.ember_transfer.receive.small': ('block.ember_transfer.receive.small', 'block'),
    'block.ember_transfer.receive.big': ('block.ember_transfer.receive.big', 'block'),
    'item.codex.open': ('item.codex.open', 'player'),
    'item.codex.close': ('item.codex.close', 'player'),
    'item.codex.page.switch': ('item.codex.page.switch', 'player'),
    'item.codex.category.open': ('item.codex.category.open', 'player'),
    'item.codex.category.close': ('item.codex.category.close', 'player'),
    'entity.ancient_golem.death': ('entity.ancient_golem.death', 'hostile'),
    'entity.ancient_golem.hurt': ('entity.ancient_golem.hurt', 'hostile'),
    'entity.ancient_golem.punch': ('entity.ancient_golem.punch', 'hostile'),
    'entity.ancient_golem.step': ('entity.ancient_golem.step', 'hostile'),
}

# Upstream lang keys -> our keys (names). Codex pages are copied as valiermagic.embers.codex.page.<page>.*
NAMES = {
    'tile.ember_bore.name': 'tile.valiermagic.ember_bore.name',
    'tile.ember_activator.name': 'tile.valiermagic.ember_activator.name',
    'tile.ember_emitter.name': 'tile.valiermagic.ember_emitter.name',
    'tile.ember_receiver.name': 'tile.valiermagic.ember_receiver.name',
    'tile.copper_cell.name': 'tile.valiermagic.copper_cell.name',
    'tile.ember_gauge.name': 'tile.valiermagic.ember_dial.name',
    'tile.block_furnace.name': 'tile.valiermagic.melter.name',
    'tile.stamper.name': 'tile.valiermagic.stamper.name',
    'tile.stamp_base.name': 'tile.valiermagic.stamp_base.name',
    'tile.mixer.name': 'tile.valiermagic.mixer.name',
    'tile.bin.name': 'tile.valiermagic.bin.name',
    'tile.mech_core.name': 'tile.valiermagic.mech_core.name',
    'tile.archaic_bricks.name': 'tile.valiermagic.archaic_bricks.name',
    'tile.archaic_edge.name': 'tile.valiermagic.archaic_edge.name',
    'tile.archaic_light.name': 'tile.valiermagic.archaic_light.name',
    'tile.ashen_tile.name': 'tile.valiermagic.ashen_tile.name',
    'tile.ashen_brick.name': 'tile.valiermagic.ashen_brick.name',
    'tile.block_caminite_brick.name': 'tile.valiermagic.caminite_bricks.name',
    'item.ember_detector.name': 'item.valiermagic.ember_detector.name',
    'item.tinker_hammer.name': 'item.valiermagic.tinker_hammer.name',
    'item.stamp_bar.name': 'item.valiermagic.stamp_bar.name',
    'item.stamp_plate.name': 'item.valiermagic.stamp_plate.name',
    'item.stamp_flat.name': 'item.valiermagic.stamp_flat.name',
    'item.stamp_bar_raw.name': 'item.valiermagic.stamp_bar_raw.name',
    'item.stamp_plate_raw.name': 'item.valiermagic.stamp_plate_raw.name',
    'item.stamp_flat_raw.name': 'item.valiermagic.stamp_flat_raw.name',
    'item.dust_ember.name': 'item.valiermagic.dust_ember.name',
    'item.shard_ember.name': 'item.valiermagic.shard_ember.name',
    'item.crystal_ember.name': 'item.valiermagic.crystal_ember.name',
    'item.blend_caminite.name': 'item.valiermagic.blend_caminite.name',
    'item.brick_caminite.name': 'item.valiermagic.brick_caminite.name',
    'item.plate_caminite.name': 'item.valiermagic.plate_caminite.name',
    'item.plate_caminite_raw.name': 'item.valiermagic.plate_caminite_raw.name',
    'item.brick_archaic.name': 'item.valiermagic.brick_archaic.name',
    'item.ancient_motive_core.name': 'item.valiermagic.ancient_motive_core.name',
    'item.codex.name': 'item.valiermagic.codex.name',
    'item.superheater.name': 'item.valiermagic.superheater.name',
    'item.blasting_core.name': 'item.valiermagic.blasting_core.name',
    'tile.dawnstone_anvil.name': 'tile.valiermagic.dawnstone_anvil.name',
    'item.caster_orb.name': 'item.valiermagic.caster_orb.name',
    'item.ember_jar.name': 'item.valiermagic.ember_jar.name',
    'entity.ancient_golem.name': 'entity.valiermagic.ancient_golem.name',
}
CODEX_PAGES = ['ores', 'hammer', 'ancient_golem', 'caminite', 'activator', 'bore', 'emitters', 'receivers',
               'copper_cell', 'dials', 'melter', 'stamper', 'mixer', 'bin', 'archaic_brick', 'mechanical_core',
               'modifiers', 'heat', 'superheater', 'blasting_core', 'dawnstone_anvil', 'jars', 'caster_orb']


def sha(path):
    h = hashlib.sha256()
    with open(path, 'rb') as f:
        h.update(f.read())
    return h.hexdigest()


def main():
    up, commit = sys.argv[1], sys.argv[2]
    proj = sys.argv[3] if len(sys.argv) > 3 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    out = os.path.join(proj, 'src', 'main', 'resources', 'assets', DOMAIN)
    parts = os.path.join(proj, 'src', 'main')
    rows = []

    def copy(src_rel, dst_rel):
        src = os.path.join(up, src_rel)
        if not os.path.isfile(src):
            print('MISSING upstream', src_rel)
            return False
        if not (src_rel.endswith('.png') or src_rel.endswith('.ogg') or src_rel.endswith('.mcmeta')):
            raise SystemExit('refusing to copy a non-asset file: ' + src_rel)
        dst = os.path.join(out, dst_rel)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copyfile(src, dst)
        rows.append((dst_rel, src_rel, sha(dst)))
        meta = src + '.mcmeta'
        if src_rel.endswith('.png') and os.path.isfile(meta):
            shutil.copyfile(meta, dst + '.mcmeta')
            rows.append((dst_rel + '.mcmeta', src_rel + '.mcmeta', sha(dst + '.mcmeta')))
        return True

    def tex_name(ref):
        """'embers:blocks/x' -> ('valiermagic:embers/x', 'textures/blocks/embers/x.png'); other upstream folders go
        under blocks/embers/<folder>/."""
        dom, _, path = ref.partition(':') if ':' in ref else ('minecraft', '', ref)
        if dom != 'embers':
            return ('minecraft:' + path.split('/', 1)[-1], None)
        folder, _, rest = path.partition('/')
        if folder == 'blocks':
            return (DOMAIN + ':' + SCHOOL + '/' + rest,
                    ('textures/blocks/' + rest + '.png', 'textures/blocks/' + SCHOOL + '/' + rest + '.png'))
        return (DOMAIN + ':' + SCHOOL + '/' + folder + '/' + rest,
                ('textures/' + folder + '/' + rest + '.png',
                 'textures/blocks/' + SCHOOL + '/' + folder + '/' + rest + '.png'))

    # models
    copied = set()
    for ours, (theirs, overrides) in BLOCK_MODELS.items():
        pieces = theirs if isinstance(theirs, tuple) else (theirs,)
        m = {'textures': {}, 'elements': []}
        for part in pieces:  # merged: every part's elements, the first part's texture of a name wins
            with open(os.path.join(up, 'models', 'block', part + '.json'), encoding='utf-8') as f:
                pm = json.load(f)
            for var, ref in pm.get('textures', {}).items():
                m['textures'].setdefault(var, ref)
            m['elements'].extend(pm.get('elements', []))
        source = ' + '.join('models/block/' + part + '.json' for part in pieces)
        source += ' (merged, texture names rewritten)' if len(pieces) > 1 else ' (texture names rewritten)'
        textures = dict(m.get('textures', {}))
        if overrides:
            textures.update(overrides)
        new_tex = {}
        for var, ref in textures.items():
            if ref.startswith('#'):
                continue
            name, files = tex_name(ref)
            new_tex[var] = name
            if files and files[1] not in copied:
                copied.add(files[1])
                copy(files[0], files[1])
        model = {'textures': new_tex, 'elements': m.get('elements', [])}
        dst = os.path.join(out, 'models', 'block', SCHOOL, ours + '.json')
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        with open(dst, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(model, f, indent=1)
        rows.append(('models/block/' + SCHOOL + '/' + ours + '.json', source, sha(dst)))

    for t in BLOCK_TEXTURES:
        dst = 'textures/blocks/' + SCHOOL + '/' + t + '.png'
        if dst not in copied:
            copied.add(dst)
            copy('textures/blocks/' + t + '.png', dst)
    for folder, names in (('items', ITEM_TEXTURES), ('entity', ENTITY_TEXTURES), ('gui', GUI_TEXTURES)):
        for t in names:
            copy('textures/' + folder + '/' + t + '.png', 'textures/' + folder + '/' + SCHOOL + '/' + t + '.png')

    # sounds
    with open(os.path.join(up, 'sounds.json'), encoding='utf-8') as f:
        upsounds = json.load(f)
    sounds = {}
    for ev, (name, cat) in SOUNDS.items():
        entry = upsounds[ev]
        lst = []
        for s in entry['sounds']:
            o = {'name': s} if isinstance(s, str) else dict(s)
            path = o['name'].split(':', 1)[1]
            copy('sounds/' + path + '.ogg', 'sounds/' + SCHOOL + '/' + path + '.ogg')
            n = {'name': DOMAIN + ':' + SCHOOL + '/' + path}
            for k in ('volume', 'pitch', 'weight', 'stream'):
                if k in o:
                    n[k] = o[k]
            lst.append(n if len(n) > 1 else n['name'])
        sounds[SCHOOL + '.' + name] = {'category': cat, 'sounds': lst}
    sounds_part = os.path.join(parts, 'sounds', SCHOOL + '.json')
    os.makedirs(os.path.dirname(sounds_part), exist_ok=True)
    with open(sounds_part, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(sounds, f, indent=1)
    rows.append(('(src/main/sounds/' + SCHOOL + '.json)', 'sounds.json (converted to the 1.7.10 format, selected events)',
                 sha(sounds_part)))

    # lang
    lines = {}
    with open(os.path.join(up, 'lang', 'en_US.lang'), encoding='utf-8') as f:
        for raw in f:
            raw = raw.rstrip('\n').rstrip('\r')
            if '=' not in raw or raw.startswith('#'):
                continue
            k, v = raw.split('=', 1)
            lines[k] = v
    outl = ['# Names and Codex text from Embers Rekindled (MIT, see LICENSE-EMBERS.txt), commit ' + commit,
            '# Generated by tools/import_embers.py; edit tools/lang_embers_valier.lang for Valier text instead.']
    for k, ours in NAMES.items():
        if k in lines:
            outl.append(ours + '=' + lines[k])
    for p in CODEX_PAGES:
        for suffix in ('', '.title', '.tags', '.desc'):
            k = 'embers.research.page.' + p + suffix
            if k in lines:
                outl.append('valiermagic.embers.codex.page.' + p + suffix + '=' + lines[k])
    ours_path = os.path.join(proj, 'tools', 'lang_embers_valier.lang')
    if os.path.isfile(ours_path):
        outl.append('')
        outl.append('# Valier Magic text for the Embers school (tools/lang_embers_valier.lang)')
        with open(ours_path, encoding='utf-8') as f:
            outl.extend(l.rstrip('\n').rstrip('\r') for l in f)
    lang = os.path.join(parts, 'lang', SCHOOL + '.lang')
    os.makedirs(os.path.dirname(lang), exist_ok=True)
    with open(lang, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(outl) + '\n')

    # provenance
    prov = os.path.join(proj, 'ASSETS-PROVENANCE-EMBERS.md')
    with open(prov, 'w', encoding='utf-8', newline='\n') as f:
        f.write('# Where the Embers school\'s assets come from\n\n')
        f.write('Every texture, model, sound and the English names and Codex text below are copied from **Embers '
                'Rekindled** (https://github.com/DaedalusGame/EmbersRekindled, branch `rekindled`, commit `' + commit +
                '`), which is MIT licensed (code and assets alike). Embers was created by Elucent; Embers Rekindled is '
                'by BordListian and contributors. The licence texts are in `LICENSE-EMBERS.txt`, shipped in the jar.\n\n')
        f.write('Changes: files moved under `embers/` folders of `assets/valiermagic/`, model texture names rewritten '
                'for Minecraft 1.7.10, textures from other folders moved under `textures/blocks/embers/<folder>/`, '
                'sounds.json converted to the 1.7.10 format (`src/main/sounds/embers.json`, events renamed '
                '`embers.<event>`), lang keys renamed to `valiermagic` (`src/main/lang/embers.lang`). Nothing else is '
                'changed. Regenerate with `python -I tools/import_embers.py <upstream assets/embers> ' + commit +
                '`.\n\n')
        f.write('| File in `assets/valiermagic/` | Upstream `assets/embers/` | SHA-256 |\n|---|---|---|\n')
        for dst, src, h in rows:
            f.write('| `' + dst + '` | `' + src + '` | `' + h[:16] + '` |\n')
        f.write('| `(src/main/lang/embers.lang)` | `lang/en_US.lang` (selected names and Codex pages, keys renamed) '
                'plus `tools/lang_embers_valier.lang` | |\n')
    print('copied', len(rows), 'files; provenance in', prov)


if __name__ == '__main__':
    main()
