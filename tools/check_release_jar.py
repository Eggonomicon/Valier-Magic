"""Checks a built Valier Magic jar before it goes anywhere.

Usage: python -I tools/check_release_jar.py build/libs/valiermagic-<version>.jar

- No dev-client class (client.dev, *DevShots): they are for screenshots in a dev client only.
- The licence and provenance files are inside: LICENSE, LICENSE-EMBERS.txt, NOTICE-ASTRAL.txt, ASSETS-PROVENANCE*.md.
- mcmod.info carries the jar's version, and the jar holds the merged en_US.lang and sounds.json.
- Every class that still names a left-out class does so only behind the dev-client flag: the check lists them, and
  fails on any it does not expect (a new one has to be looked at, since loading it in play would crash).
Exit code 0 means the jar passes.
"""

import json
import re
import struct
import sys
import zipfile

DEV = re.compile(r'^com/valier/magic/(client/dev/|.*DevShots(\$.*)?\.class$)')
REQUIRED = ['LICENSE', 'LICENSE-EMBERS.txt', 'NOTICE-ASTRAL.txt', 'ASSETS-PROVENANCE.md', 'ASSETS-PROVENANCE-EMBERS.md',
            'ASSETS-PROVENANCE-SORCERY.md', 'mcmod.info', 'assets/valiermagic/lang/en_US.lang',
            'assets/valiermagic/sounds.json']
# Classes allowed to name a dev class: each reaches it only when -Dvaliermagic.devclient=true (the proxies) or from a
# dev shot itself (EmbersTier.devShots(), called by EmbersDevShots only).
ALLOWED = re.compile(r'^com/valier/magic/(client/ClientProxy|embers/client/ClientProxy|sorcery/client/ClientProxy'
                     r'|embers/(\w+/)?\w+Tier|embers/confluence/ConfluenceTier)\.class$')


def class_refs(data):
    """Class names a class file's constant pool names (CONSTANT_Class entries and descriptors)."""
    if data[:4] != b'\xca\xfe\xba\xbe':
        return set()
    n = struct.unpack('>H', data[8:10])[0]
    i, k, utf, classes = 10, 1, {}, []
    while k < n:
        tag = data[i]
        if tag == 1:
            ln = struct.unpack('>H', data[i + 1:i + 3])[0]
            utf[k] = data[i + 3:i + 3 + ln].decode('utf-8', 'replace')
            i += 3 + ln
        elif tag == 7:
            classes.append(struct.unpack('>H', data[i + 1:i + 3])[0])
            i += 3
        elif tag in (8, 16, 19, 20):
            i += 3
        elif tag == 15:
            i += 4
        elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
            i += 5
        elif tag in (5, 6):
            i += 9
            k += 1
        else:
            return set()
        k += 1
    out = {utf.get(c, '') for c in classes}
    for s in utf.values():  # descriptors and signatures: Lcom/valier/...;
        out.update(re.findall(r'L(com/valier/magic/[\w/$]+);', s))
    return out


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    jar = sys.argv[1]
    problems = []
    z = zipfile.ZipFile(jar)
    names = z.namelist()
    dev = [n for n in names if DEV.match(n)]
    for n in dev:
        problems.append(f'dev-client class in the jar: {n}')
    for r in REQUIRED:
        if r not in names:
            problems.append(f'missing: {r}')
    if 'mcmod.info' in names:
        info = json.loads(z.read('mcmod.info'))
        v = info[0].get('version', '')
        m = re.search(r'valiermagic-([^/\\]+?)\.jar$', jar)
        if '$' in v or (m and m.group(1) != v):
            problems.append(f'mcmod.info version is {v!r}, the jar is {jar}')
        print('mcmod.info version', v)
    refs = []
    for n in names:
        if not n.endswith('.class') or not n.startswith('com/valier/magic/'):
            continue
        hits = sorted(r for r in class_refs(z.read(n)) if DEV.match(r + '.class'))
        if hits:
            refs.append(n)
            if not ALLOWED.match(n):
                problems.append(f'{n} names a left-out dev class: {", ".join(hits)}')
    classes = sum(1 for n in names if n.endswith('.class'))
    print(f'{jar}: {len(names)} entries, {classes} classes, {len(dev)} dev classes')
    print(f'classes naming a left-out dev class behind the flag ({len(refs)}): ' + ', '.join(
        r.split('/')[-1][:-6] for r in refs))
    for p in problems:
        print('PROBLEM', p)
    print('OK' if not problems else f'{len(problems)} problems')
    return 1 if problems else 0


if __name__ == '__main__':
    sys.exit(main())
