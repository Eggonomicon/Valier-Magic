"""Checks that every file Valier Magic ships has a recorded origin (see ASSETS-PROVENANCE.md).

A shipped file is anything under src/main/resources plus the lang and sounds parts the build merges
(src/main/lang/*.lang, src/main/sounds/*.json). Each one must have exactly one origin:

- upstream: a row of ASSETS-PROVENANCE-EMBERS.md (copied from Embers Rekindled, MIT). Its SHA-256 prefix must match.
- generated: written by one of the GENERATORS below. They are run on a copy of the repo, and the committed file must be
  byte-identical to what the script writes, so the script really is the source.
- Codex: a row of ASSETS-PROVENANCE-CODEX.md (tools/record_codex_art.py). Its SHA-256 prefix must match. It wins over a
  generator or an upstream file it replaced.
- listed: a row of the "Files without a script" tables in ASSETS-PROVENANCE.md (original art kept as made, the texts,
  the build's own files).

Usage: python -I tools/check_provenance.py [--write]
--write refreshes the per-script file lists in ASSETS-PROVENANCE.md (between the generated markers). Without it the
check fails when those lists are out of date. Exit code 0 means every file is accounted for.
"""

import hashlib
import os
import re
import shutil
import subprocess
import sys
import tempfile

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = 'src/main/resources/assets/valiermagic/'
INDEX = os.path.join(REPO, 'ASSETS-PROVENANCE.md')
CODEX = os.path.join(REPO, 'ASSETS-PROVENANCE-CODEX.md')
EMBERS = os.path.join(REPO, 'ASSETS-PROVENANCE-EMBERS.md')
BEGIN, END = '<!-- generated:begin (tools/check_provenance.py --write) -->', '<!-- generated:end -->'

# script -> what it draws (one line for the index)
GENERATORS = {
    'gen_forged_sprites.py': 'Embers: forged tool parts and overlays (heads, bindings, handles, shine, reinforcement, '
                             'sockets, starlit sparks, cores)',
    'gen_textures_embers_iv.py': 'Embers: IV items',
    'gen_textures_embers_uxv.py': 'Embers: UXV blocks and items',
    'gen_textures_codex.py': 'Core: the Codex screens (frame, widgets, book)',
    'gen_textures_delving.py': 'Confluence 1.6: the Delving Wand (shaft and gem, and the claw the tier tints)',
    'gen_armour_models.py': 'Forgecraft 1.7.1: the Knight, Robed and Mage armour models (boxes and UVs as JSON); its '
                            'first-pass sheets and icons gave way to the final art below',
    'gen_armour_art.py': 'Forgecraft 1.7.1: the final armour art, drawn by Codex from code (Pillow) for these models: the '
                         'Knight and Robed layer sheets (metal, cloth, trim, detail, glow), a cloth sheet per lining, the '
                         'per-cut armour icons (plate, fittings, lining, shine) and the Armour Cut pattern cards. It reads '
                         'only the model JSON files',
    'gen_textures_sorcery.py': 'Sorcery: every block, item, GUI and sky texture of the starlight school',
    'gen_textures_sorcery_models.py': 'Sorcery: the textures its block models use',
    'gen_textures_sorcery_confluence.py': 'Sorcery 1.1: star inlays, Calling foci, boss trophies and the bosses',
    'gen_models_sorcery.py': 'Sorcery: the JSON block models',
    'gen_textures_confluence.py': 'Confluence Circles: every block, item and fluid texture (stone, inlays, joints, '
                                  'plinth, hatch, Quintessence, heartstones, sigils, foci)',
    'gen_textures_alchemy.py': 'Confluence Alchemy: the Athanor (casing, controller, 13 coils, six hatches), Conjoining '
                               'Vessel, Vapour Censer, essence and Muddied Essence fluids, Anima, Emberglass, Kindled '
                               "Cores, aspect salts, Ampoule and Essence Oil; Embers' crops (Dawnstone Oreberry, "
                               "Emberina, Quintessence Bloom), their produce and the Block of Ember Crystal",
    'gen_textures_gear.py': 'Combined gear: Confluence Plate armour (icons and armour layers), the blade, glaive and bow, '
                            'the Confluence Gauntlet, gauntlet plates, glyphs, the Invocation Stencil and the Waymark '
                            'Stone',
    'gen_textures_automata.py': 'Automata (1.4): the Spirit Lantern for each age, the Companion Bell and the five '
                                "Lantern Companion forms",
    'gen_textures_realm.py': 'The Confluence Realm (1.5): realm stone, soil, turf, riverbed, bricks and the two gates',
    'gen_textures_forgecraft.py': 'Forgecraft (1.7): the felling axe and scythe heads (with their shine and starlit '
                                  'overlays), the new tool parts and their stamps, the forged armour (layered icons and '
                                  'the armour layers with their brass overlay), shield, bow, crossbow, arrow and bolt, '
                                  'the seven linings, the four braces, the forge patterns and the Grand Forge blocks',
    'gen_textures_175.py': 'Fix 1.7.5: the six textures 1.7.4 asked for but never shipped (the arena altar, Confluence '
                           'Signet, Quintessence Vial, Orrery Belt, Kindled Charm and Rune Charm)',
    'gen_bower_powered_art.py': 'Fairies (1.9): the Arcane and Electric Bowers',
    'gen_bower_menu.py': 'Fairies (1.10): the Bower menu sheets, light and dark',
    'gen_bow_art.py': 'Forgecraft 1.10: the bows and the Confluence Bow, drawn on the diagonal as the game holds them',
}
# drawn over by a later script, which is then the origin
REDRAWN = 'gen_bow_art.py'


def rel(p):
    return p.replace(os.sep, '/')


def shipped(root):
    out = []
    for base in ('src/main/resources', 'src/main/lang', 'src/main/sounds'):
        for dp, dn, fn in os.walk(os.path.join(root, base)):
            for f in fn:
                out.append(rel(os.path.relpath(os.path.join(dp, f), root)))
    return sorted(out)


def table_paths(path, header_hint=None):
    """Backticked first-column paths of markdown table rows; assets-relative unless they start with src/."""
    rows = {}
    if not os.path.exists(path):
        return rows
    section = ''
    for line in open(path, encoding='utf-8'):
        if line.startswith('## '):
            section = line  # the H2 section; the tables sit in H3 parts of it
        m = re.match(r'\| `([^`]+)` \|(.*)', line)
        if not m or (header_hint and header_hint not in section):
            continue
        p = m.group(1)
        if p.startswith('('):
            continue
        rows[p if p.startswith('src/') else ASSETS + p] = m.group(2)
    return rows


def run_generators():
    """Runs each generator on a copy of the repo; returns {script: [files it writes]} and the copy's root."""
    tmp = tempfile.mkdtemp(prefix='vm-prov-')
    copy = os.path.join(tmp, 'repo')
    for d in ('tools', 'src/main'):
        shutil.copytree(os.path.join(REPO, d), os.path.join(copy, d),
                        ignore=shutil.ignore_patterns('__pycache__'))

    def snap():
        s = {}
        for dp, dn, fn in os.walk(os.path.join(copy, 'src')):
            for f in fn:
                p = os.path.join(dp, f)
                s[rel(os.path.relpath(p, copy))] = os.stat(p).st_mtime_ns
        return s

    made = {}
    for g in GENERATORS:
        before = snap()
        r = subprocess.run([sys.executable, '-I', os.path.join(copy, 'tools', g)], cwd=copy, capture_output=True,
                           text=True)
        if r.returncode:
            sys.exit(f'{g} failed:\n{r.stderr[-2000:]}')
        after = snap()
        made[g] = sorted(p for p in after if p not in before or after[p] != before[p])
    return made, copy, tmp


def index_section(made):
    lines = [BEGIN, '']
    for g, files in made.items():
        lines.append(f'### `tools/{g}` ({len(files)} files)')
        lines.append(GENERATORS[g] + '.')
        lines.append('')
        for p in files:
            lines.append(f'- `{p[len(ASSETS):] if p.startswith(ASSETS) else p}`')
        lines.append('')
    lines.append(END)
    return '\n'.join(lines)


def main():
    write = '--write' in sys.argv
    made, copy, tmp = run_generators()
    try:
        problems = []
        origin = {}
        codex = table_paths(CODEX)
        for p, rest in codex.items():
            origin[p] = ['Codex']
            fp = os.path.join(REPO, p)
            if not os.path.exists(fp):
                problems.append(f'{p}: listed in ASSETS-PROVENANCE-CODEX.md but missing')
            elif hashlib.sha256(open(fp, 'rb').read()).hexdigest()[:16] != re.search(r'`([0-9a-f]{16})`', rest).group(1):
                problems.append(f'{p}: changed since Codex made it (SHA-256 differs; run tools/record_codex_art.py)')
        for g, files in made.items():
            for p in files:
                if p in codex or g != REDRAWN and p in made[REDRAWN]:
                    continue
                origin.setdefault(p, []).append('generated by ' + g)
                if not os.path.exists(os.path.join(REPO, p)):
                    problems.append(f'{p}: {g} writes it, but it is not committed')
                elif open(os.path.join(REPO, p), 'rb').read() != open(os.path.join(copy, p), 'rb').read():
                    problems.append(f'{p}: differs from what {g} writes (run the script, or record the change)')
        for p, rest in table_paths(EMBERS).items():
            if p in codex:
                continue
            origin.setdefault(p, []).append('Embers Rekindled')
            m = re.search(r'`([0-9a-f]{16})`', rest)
            fp = os.path.join(REPO, p)
            if not os.path.exists(fp):
                problems.append(f'{p}: listed in ASSETS-PROVENANCE-EMBERS.md but missing')
            elif m and hashlib.sha256(open(fp, 'rb').read()).hexdigest()[:16] != m.group(1):
                problems.append(f'{p}: changed since it was copied from Embers Rekindled (SHA-256 differs)')
        for p in table_paths(INDEX, 'without a script'):
            if p in codex:
                continue
            origin.setdefault(p, []).append('listed in ASSETS-PROVENANCE.md')
            if not os.path.exists(os.path.join(REPO, p)):
                problems.append(f'{p}: listed in ASSETS-PROVENANCE.md but missing')
        files = shipped(REPO)
        for p in files:
            o = origin.get(p)
            if not o:
                problems.append(f'{p}: no recorded origin')
            elif len(o) > 1:
                problems.append(f'{p}: more than one origin: {", ".join(o)}')

        text = open(INDEX, encoding='utf-8').read()
        section = index_section(made)
        if BEGIN in text and END in text:
            new = text[:text.index(BEGIN)] + section + text[text.index(END) + len(END):]
        else:
            new = text.rstrip('\n') + '\n\n' + section + '\n'
        if new != text:
            if write:
                open(INDEX, 'w', encoding='utf-8', newline='\n').write(new)
                print('ASSETS-PROVENANCE.md: per-script lists refreshed')
            else:
                problems.append('ASSETS-PROVENANCE.md: per-script lists are out of date (run with --write)')

        counts = {}
        for p in files:
            for o in origin.get(p, ['none']):
                k = o.split(' by ')[0] if o.startswith('generated') else o
                counts[k] = counts.get(k, 0) + 1
        print(f'{len(files)} shipped files: ' + ', '.join(f'{v} {k}' for k, v in sorted(counts.items())))
        for p in problems:
            print('PROBLEM', p)
        print('OK' if not problems else f'{len(problems)} problems')
        return 1 if problems else 0
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


if __name__ == '__main__':
    sys.exit(main())
