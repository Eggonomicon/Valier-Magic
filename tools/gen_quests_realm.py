"""Writes quests/realm.json: the late ages (1.5, Embers' quests) on the Valier Magic: Confluence line.

    python -I tools/gen_quests_realm.py quests/realm.json

Sorcery adds its own (Fallen Stars, the realm's sky, the Dim warden, the Last Light, Timeless Vigil) beside these.
Columns follow the line's ages: x = 216 + 168 for each age past LV; rows 816 to 912.
"""
import json
import sys

OUT = sys.argv[1]


def it(name, dmg=0, n=1, mod='valiermagic'):
    d = {'id': mod + ':' + name, 'damage': dmg}
    if n != 1:
        d['count'] = n
    return d


def coins(kind, n):
    return {'type': 'item', 'items': [it(kind, 0, n, 'dreamcraft')]}


def bag(dmg):
    return {'type': 'item', 'items': [it('lootbag', dmg, 1, 'enhancedlootbags')]}


def col(age, k=0):
    return 216 + 168 * (age - 1) + 48 * k


def q(key, name, goal, steps, codex, icon, x, y, requires, tasks, rewards):
    desc = '§eGoal:§r ' + goal + '\n\n' + '\n'.join('%d. %s' % (i + 1, s) for i, s in enumerate(steps))
    desc += '\n\nCodex: ' + codex
    return {'key': 'realm.' + key, 'name': name, 'desc': desc, 'icon': dict(icon, count=1), 'x': x, 'y': y,
            'requires': requires, 'tasks': tasks, 'rewards': rewards}


def get(*items):
    return {'type': 'retrieval', 'items': list(items), 'consume': False}


CHECK = {'type': 'checkbox'}
MAIN, SIDE = '§b§l', '§b'
UEV, UIV, UMV, UXV = 10, 11, 12, 13
quests = [
    q('worldbridge', SIDE + 'Two Worlds, One Pool', 'Run a Worldbridge.',
      ['On a Grand Ring of UEV, lay a Link focus bound to another Grand Ring of UEV or later in another world.',
       'Rites at either ring pay from both; goods cross between them.'],
      'Worldbridge', it('rite_sigil', 16), col(UEV), 816, ['confluence.heartstone_uev'],
      [CHECK], [coins('CoinDarkWizardIV', 3)]),
    q('gate', MAIN + 'A Door in the Ring', 'Build a Realm Gate.',
      ["The Forge-Father's Hammerhead, Quintessence clusters and Transcendent Sunsteel plates."],
      'The Confluence Realm', it('realm_gate'), col(UIV), 816, ['confluence.heartstone_uiv'],
      [get(it('realm_gate'))], [bag(14), coins('CoinDarkWizardIV', 4)]),
    q('enter', MAIN + 'Always Midnight', 'Step into the Confluence Realm.',
      ['Build the gate inside an active Grand Ring of UIV or later; each trip costs 1000 mB of its Quintessence.',
       'The Return Gate on the Gate isle takes you home.'],
      'The Confluence Realm', it('realm_stone', 2), col(UIV, 1), 816, ['realm.gate'],
      [CHECK], [coins('CoinDarkWizardIV', 4)]),
    q('cinder_key', SIDE + 'Cinders', "Take the Warden of Cinders' key.",
      ['Offer a Quintessence cluster at the altar on the Cinder isle.'],
      'The Wardens and the Heart', it('warden_key', 0), col(UIV, 1), 864, ['realm.enter'],
      [get(it('warden_key', 0))], [bag(14), coins('CoinDarkWizardIV', 5)]),
    q('forge_key', SIDE + 'The Forge', "Take the Warden of the Forge's key.",
      ['Offer a Quintessence cluster at the altar on the Forge isle. Watch for the sparks where an anvil will fall.'],
      'The Wardens and the Heart', it('warden_key', 1), col(UIV, 2), 864, ['realm.enter'],
      [get(it('warden_key', 1))], [bag(14), coins('CoinDarkWizardIV', 5)]),
    q('heart', MAIN + 'The Heart Opens', 'Open the Heart isle for your team.',
      ['Set the three Warden Keys in the Heart Lock on the Heart isle\'s south edge.'],
      'The Wardens and the Heart', it('realm_altar', 4), col(UIV, 3), 840, ['realm.cinder_key', 'realm.forge_key', 'starrealm.dim_key'],
      [CHECK], [coins('CoinDarkWizardIV', 6)]),
    q('gyre', MAIN + 'Eye of the Storm', 'Take the Gyre Heart.',
      ['Offer a Quintessence cluster at the Altar of the Heart. The Gyre pulls you in; keep your footing.'],
      'The Gyre', it('gyre_heart'), col(UMV), 840, ['realm.heart'],
      [get(it('gyre_heart'))], [bag(14), coins('CoinDarkWizardIV', 8)]),
    q('engine', MAIN + 'The Engine', 'Build a Confluence Engine and set the Gyre Heart in it.',
      ['A 3x3x3 of Engine Casing with the controller on top. One for your team.',
       'It feeds your circles in that world, makes Quintessence at scale, holds the weather and paints your claims.'],
      'The Confluence Engine', it('confluence_engine'), col(UMV, 1), 840, ['realm.gyre'],
      [get(it('confluence_engine'))], [coins('CoinDarkWizardIV', 8)]),
    q('ascension', MAIN + 'Ascendant', 'Ascend.',
      ['On a Grand Ring with the UXV heartstone: the Sigil of Ascension, one of every token on the plinths, and you on the '
       'stone in a full set of UXV Confluence Plate.',
       'Once, for good: you fly at no cost, never take fall damage, and your circles run at half cost in your claims.'],
      'Ascension', it('rite_sigil', 17), col(UXV), 840, ['realm.engine', 'starrealm.last_light'],
      [CHECK], [coins('CoinDarkWizardIV', 16)]),
]
_how = {'__name__': 'tutorials_stars'}  # the machines' tutorial text
exec(open(__file__.replace('\\', '/').rsplit('/', 1)[0] + '/tutorials_stars.py', encoding='utf-8').read(), _how)
_how['apply'](quests)
_ages = json.load(open(__file__.replace('\\', '/').rsplit('/', 1)[0] + '/quests_ages.json', encoding='utf-8'))  # 1.10.0: Codex's
for q in quests:
    q.update(_ages.get(q['key'], {}))
with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
    json.dump({'line': 'valiermagic_confluence', 'quests': quests}, f, indent=1, ensure_ascii=False)
    f.write('\n')
print(len(quests), 'quests')
