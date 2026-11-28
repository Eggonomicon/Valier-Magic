"""Copy the Embers Rekindled (MIT) assets Valier Embers uses into this project, and record where each came from.

Usage (from anywhere; nothing is run from the upstream folder, it is only read):
    python -I tools/import_upstream.py <upstream assets/embers folder> <upstream commit> [<project folder>]

Upstream: https://github.com/DaedalusGame/EmbersRekindled, branch rekindled. Fetch it with
    gh api repos/DaedalusGame/EmbersRekindled/tarball/<commit> > rekindled.tar.gz
and extract it somewhere outside this project. The script:
- copies textures (png + mcmeta), sounds (ogg) and the slice's block models;
- rewrites model texture names to 1.7.10 block-atlas names ("embers:blocks/x" -> "valierembers:x"; textures from other
  folders are copied under textures/blocks/<folder>/);
- converts sounds.json to the 1.7.10 format for the sound events listed below;
- writes lang/en_US.lang from the upstream names and Codex text listed below plus tools/lang_valier.lang (our text);
- writes ASSETS-PROVENANCE.md with every file's upstream path and SHA-256.
"""
import hashlib
import json
import os
import shutil
import sys

DOMAIN = 'valierembers'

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

# Upstream lang keys -> our keys (names). Codex pages are copied as valierembers.codex.page.<page>.*
NAMES = {
    'tile.ember_bore.name': 'tile.valierembers.ember_bore.name',
    'tile.ember_activator.name': 'tile.valierembers.ember_activator.name',
    'tile.ember_emitter.name': 'tile.valierembers.ember_emitter.name',
    'tile.ember_receiver.name': 'tile.valierembers.ember_receiver.name',
    'tile.copper_cell.name': 'tile.valierembers.copper_cell.name',
    'tile.ember_gauge.name': 'tile.valierembers.ember_dial.name',
    'tile.block_furnace.name': 'tile.valierembers.melter.name',
    'tile.stamper.name': 'tile.valierembers.stamper.name',
    'tile.stamp_base.name': 'tile.valierembers.stamp_base.name',
    'tile.mixer.name': 'tile.valierembers.mixer.name',
    'tile.bin.name': 'tile.valierembers.bin.name',
    'tile.mech_core.name': 'tile.valierembers.mech_core.name',
    'tile.archaic_bricks.name': 'tile.valierembers.archaic_bricks.name',
    'tile.archaic_edge.name': 'tile.valierembers.archaic_edge.name',
    'tile.archaic_light.name': 'tile.valierembers.archaic_light.name',
    'tile.ashen_tile.name': 'tile.valierembers.ashen_tile.name',
    'tile.ashen_brick.name': 'tile.valierembers.ashen_brick.name',
    'tile.block_caminite_brick.name': 'tile.valierembers.caminite_bricks.name',
    'item.ember_detector.name': 'item.valierembers.ember_detector.name',
    'item.tinker_hammer.name': 'item.valierembers.tinker_hammer.name',
    'item.stamp_bar.name': 'item.valierembers.stamp_bar.name',
    'item.stamp_plate.name': 'item.valierembers.stamp_plate.name',
    'item.stamp_flat.name': 'item.valierembers.stamp_flat.name',
    'item.stamp_bar_raw.name': 'item.valierembers.stamp_bar_raw.name',
    'item.stamp_plate_raw.name': 'item.valierembers.stamp_plate_raw.name',
    'item.stamp_flat_raw.name': 'item.valierembers.stamp_flat_raw.name',
    'item.dust_ember.name': 'item.valierembers.dust_ember.name',
    'item.shard_ember.name': 'item.valierembers.shard_ember.name',
    'item.crystal_ember.name': 'item.valierembers.crystal_ember.name',
    'item.blend_caminite.name': 'item.valierembers.blend_caminite.name',
    'item.brick_caminite.name': 'item.valierembers.brick_caminite.name',
    'item.plate_caminite.name': 'item.valierembers.plate_caminite.name',
    'item.plate_caminite_raw.name': 'item.valierembers.plate_caminite_raw.name',
    'item.brick_archaic.name': 'item.valierembers.brick_archaic.name',
    'item.ancient_motive_core.name': 'item.valierembers.ancient_motive_core.name',
    'item.codex.name': 'item.valierembers.codex.name',
    'entity.ancient_golem.name': 'entity.valierembers.ancient_golem.name',
}
CODEX_PAGES = ['ores', 'hammer', 'ancient_golem', 'caminite', 'activator', 'bore', 'emitters', 'receivers',
               'copper_cell', 'dials', 'melter', 'stamper', 'mixer', 'bin', 'archaic_brick', 'mechanical_core']


def sha(path):
    h = hashlib.sha256()
    with open(path, 'rb') as f:
        h.update(f.read())
    return h.hexdigest()


def main():
    up, commit = sys.argv[1], sys.argv[2]
    proj = sys.argv[3] if len(sys.argv) > 3 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    out = os.path.join(proj, 'src', 'main', 'resources', 'assets', DOMAIN)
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
        """'embers:blocks/x' -> ('valierembers:x', 'textures/blocks/x.png'); other folders go under blocks/<folder>/."""
        dom, _, path = ref.partition(':') if ':' in ref else ('minecraft', '', ref)
        if dom != 'embers':
            return ('minecraft:' + path.split('/', 1)[-1], None)
        folder, _, rest = path.partition('/')
        if folder == 'blocks':
            return (DOMAIN + ':' + rest, ('textures/blocks/' + rest + '.png', 'textures/blocks/' + rest + '.png'))
        return (DOMAIN + ':' + folder + '/' + rest,
                ('textures/' + folder + '/' + rest + '.png', 'textures/blocks/' + folder + '/' + rest + '.png'))

    # models
    copied = set()
    for ours, (theirs, overrides) in BLOCK_MODELS.items():
        src = os.path.join(up, 'models', 'block', theirs + '.json')
        with open(src, encoding='utf-8') as f:
            m = json.load(f)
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
                copy(files[0], files[1].replace('textures/', 'textures/', 1))
        model = {'textures': new_tex, 'elements': m.get('elements', [])}
        dst = os.path.join(out, 'models', 'block', ours + '.json')
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        with open(dst, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(model, f, indent=1)
        rows.append(('models/block/' + ours + '.json', 'models/block/' + theirs + '.json (texture names rewritten)',
                     sha(dst)))

    for t in BLOCK_TEXTURES:
        rel = 'textures/blocks/' + t + '.png'
        if rel not in copied:
            copied.add(rel)
            copy(rel, rel)
    for t in ITEM_TEXTURES:
        copy('textures/items/' + t + '.png', 'textures/items/' + t + '.png')
    for t in ENTITY_TEXTURES:
        copy('textures/entity/' + t + '.png', 'textures/entity/' + t + '.png')
    for t in GUI_TEXTURES:
        copy('textures/gui/' + t + '.png', 'textures/gui/' + t + '.png')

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
            copy('sounds/' + path + '.ogg', 'sounds/' + path + '.ogg')
            n = {'name': DOMAIN + ':' + path}
            for k in ('volume', 'pitch', 'weight', 'stream'):
                if k in o:
                    n[k] = o[k]
            lst.append(n if len(n) > 1 else n['name'])
        sounds[name] = {'category': cat, 'sounds': lst}
    with open(os.path.join(out, 'sounds.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(sounds, f, indent=1)
    rows.append(('sounds.json', 'sounds.json (converted to the 1.7.10 format, selected events)', sha(os.path.join(out, 'sounds.json'))))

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
            '# Generated by tools/import_upstream.py; edit tools/lang_valier.lang for Valier text instead.']
    for k, ours in NAMES.items():
        if k in lines:
            outl.append(ours + '=' + lines[k])
    for p in CODEX_PAGES:
        for suffix in ('', '.title', '.tags', '.desc'):
            k = 'embers.research.page.' + p + suffix
            if k in lines:
                outl.append('valierembers.codex.page.' + p + suffix + '=' + lines[k])
    ours_path = os.path.join(proj, 'tools', 'lang_valier.lang')
    if os.path.isfile(ours_path):
        outl.append('')
        outl.append('# Valier Embers text (tools/lang_valier.lang)')
        with open(ours_path, encoding='utf-8') as f:
            outl.extend(l.rstrip('\n').rstrip('\r') for l in f)
    lang = os.path.join(out, 'lang', 'en_US.lang')
    os.makedirs(os.path.dirname(lang), exist_ok=True)
    with open(lang, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(outl) + '\n')

    # provenance
    prov = os.path.join(proj, 'ASSETS-PROVENANCE.md')
    with open(prov, 'w', encoding='utf-8', newline='\n') as f:
        f.write('# Where Valier Embers\' assets come from\n\n')
        f.write('Every texture, model, sound and the English names and Codex text below are copied from **Embers '
                'Rekindled** (https://github.com/DaedalusGame/EmbersRekindled, branch `rekindled`, commit `' + commit +
                '`), which is MIT licensed (code and assets alike). Embers was created by Elucent; Embers Rekindled is '
                'by BordListian and contributors. The licence texts are in `LICENSE-EMBERS.txt`, shipped in the jar.\n\n')
        f.write('Changes: model texture names rewritten for Minecraft 1.7.10, textures from other folders moved under '
                '`textures/blocks/<folder>/`, sounds.json converted to the 1.7.10 format, lang keys renamed to '
                '`valierembers`. Nothing else is changed. Regenerate with `python -I tools/import_upstream.py '
                '<upstream assets/embers> ' + commit + '`.\n\n')
        f.write('| File in `assets/valierembers/` | Upstream `assets/embers/` | SHA-256 |\n|---|---|---|\n')
        for dst, src, h in rows:
            f.write('| `' + dst + '` | `' + src + '` | `' + h[:16] + '` |\n')
        f.write('| `lang/en_US.lang` | `lang/en_US.lang` (selected names and Codex pages, keys renamed) plus '
                '`tools/lang_valier.lang` | |\n')
    print('copied', len(rows), 'files; provenance in', prov)


if __name__ == '__main__':
    main()
