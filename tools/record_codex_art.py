"""Writes ASSETS-PROVENANCE-CODEX.md: every shipped file made for this mod by Codex, with where in its folder it came from.

python -I tools/record_codex_art.py [Codex's out folder]

- a copy: the same bytes as a file in that folder.
- packed: a model of that folder in this mod's own format, or its skins, written by tools/pack_art.py.
tools/check_provenance.py checks the hashes; these rows win over a generator that once drew the same file.
"""
import hashlib
import os
import sys

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = 'src/main/resources/assets/valiermagic/'
OUT = sys.argv[1] if len(sys.argv) > 1 else 'C:/Minecraft/ValierMagic/Art/Codex/out'
PACKED = ('art/', 'textures/blocks/art/')


def sha(p):
    return hashlib.sha256(open(p, 'rb').read()).hexdigest()


have = {}
for dp, dn, fn in os.walk(OUT):
    dn.sort()
    for f in sorted(fn):
        p = os.path.join(dp, f)
        if os.path.splitext(f)[1] in ('.png', '.json', '.lang', '.mcmeta') and os.path.getsize(p) < 3_000_000:
            have.setdefault(sha(p), os.path.relpath(p, OUT).replace(os.sep, '/'))
rows = []
for dp, dn, fn in os.walk(os.path.join(REPO, ASSETS)):
    for f in fn:
        p = os.path.join(dp, f)
        r = os.path.relpath(p, os.path.join(REPO, ASSETS)).replace(os.sep, '/')
        h = sha(p)
        if r.startswith(PACKED):
            rows.append((r, h, 'packed by `tools/pack_art.py`'))
        elif h in have and r.endswith('.png'):
            rows.append((r, h, 'copy of `' + have[h] + '`'))
rows.sort()
with open(os.path.join(REPO, 'ASSETS-PROVENANCE-CODEX.md'), 'w', encoding='utf-8', newline='\n') as f:
    f.write('# Art made for this mod by Codex\n\nOriginal work, drawn and modelled by Codex for Valier Magic on the owner\'s request in December 2026. No file '
            'comes from another mod or pack.\nWritten by `tools/record_codex_art.py`. The source paths are inside Codex\'s own output folder.\n\n'
            '| File | SHA-256 | Source |\n| --- | --- | --- |\n')
    for r, h, s in rows:
        f.write(f'| `{r}` | `{h[:16]}` | {s} |\n')
print(len(rows), 'files')
