"""Writes quests/realm_sorcery.json: Sorcery's deep-tier quests (1.5) on the Valier Magic: Confluence line, beside
Embers' quests/realm.json.

    python -I tools/gen_quests_realm_sorcery.py quests/realm_sorcery.json

Fallen Stars (IV), Timeless Vigil, the realm's sky and the Realm Lens (UIV), the Warden of the Dim Isle, the Celestial
Regulator (UMV) and the Last Light (UXV). Columns follow the line's ages: x = 216 + 168 for each age past LV; rows 864
to 912, in places Embers' realm quests leave free.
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


def col(age, k=0):
    return 216 + 168 * (age - 1) + 48 * k


def q(key, name, goal, steps, codex, icon, x, y, requires, tasks, rewards):
    desc = '§eGoal:§r ' + goal + '\n\n' + '\n'.join('%d. %s' % (i + 1, s) for i, s in enumerate(steps))
    desc += '\n\nCodex: ' + codex
    return {'key': 'starrealm.' + key, 'name': name, 'desc': desc, 'icon': dict(icon, count=1), 'x': x, 'y': y,
            'requires': requires, 'tasks': tasks, 'rewards': rewards}


def get(*items):
    return {'type': 'retrieval', 'items': list(items), 'consume': False}


CHECK = {'type': 'checkbox'}
MAIN, SIDE = '§b§l', '§b'
IV, UIV, UMV, UXV = 5, 11, 12, 13
quests = [
    q('fallen_star', SIDE + 'A Star Too Hot to Hold', 'Take Starfall Cinder from a fallen star.',
      ['Some nights a star falls near a player under the open sky. It glows for ten minutes, then fades.',
       'Drink a Fornax elixir for Fire Resistance, or cast Quench on it, then take it by hand. Starfall Cinder makes IV '
       'and later Workings and Athanor runs cheaper.'],
      'Fallen Stars', it('starfall_cinder'), col(IV), 912, ['confluence.ring_3'],
      [get(it('starfall_cinder'))], [coins('CoinDarkWizardII', 3)]),
    q('timeless', SIDE + 'Four Days in One', 'Hold a Timeless Vigil.',
      ['The Timeless Vigil Focus on a Grand Ring\'s stone (UIV): plants in reach grow as if four times the time had '
       'passed.'],
      'Timeless Vigil', it('rite_focus', 15), col(UIV), 912, ['confluence.heartstone_uiv', 'confluence.ring_4'],
      [CHECK], [coins('CoinDarkWizardIV', 2)]),
    q('shard', SIDE + 'A Piece of the Sky', 'Take a Realm Shard from a realm crystal.',
      ['Realm crystals grow on the realm\'s turf. A charged one gives a shard and grows another in about twenty minutes.'],
      'The Realm\'s Sky', it('realm_shard'), col(UIV, 1), 912, ['realm.enter'],
      [get(it('realm_shard'))], [coins('CoinDarkWizardIV', 2)]),
    q('lens', SIDE + 'Night Under Glass', 'Make a Realm Lens.',
      ['Eight Realm Shards around a Starmetal Lens.',
       'Set on a Star Retort or an Athanor lens hatch, it gives them the realm\'s sky: any aspect, any hour.'],
      'The Realm\'s Sky', it('realm_lens'), col(UIV, 2), 912, ['starrealm.shard'],
      [get(it('realm_lens'))], [coins('CoinDarkWizardIV', 3)]),
    q('dim_key', MAIN + 'The Duellist of the Dim Isle', 'Defeat the Warden of the Dim Isle.',
      ['It blinks behind you and parries your blows: strike between its guards, or from range.',
       'It drops the Warden Key of the Dim Isle, one of the three that open the Heart isle.'],
      'The Realm\'s Sky', it('warden_key', 2), col(UIV, 2) + 24, 888, ['realm.enter'],
      [get(it('warden_key', 2))], [coins('CoinDarkWizardIV', 4)]),
    q('regulator', SIDE + 'Longer Nights', 'Make a Celestial Regulator.',
      ['Powered by redstone while your team\'s Confluence Engine runs in that world, it calls dusk at daybreak, under '
       'the server\'s time rules.'],
      'The Realm\'s Sky', it('celestial_regulator'), col(UMV), 888, ['realm.engine'],
      [get(it('celestial_regulator'))], [coins('CoinDarkWizardIV', 4)]),
    q('last_light', MAIN + 'The Last Light', 'Defeat the Last Light.',
      ['It wards against one art at a time: change your art. When it flares, keep moving; when it dims, close in, or it '
       'mends itself.',
       'Its drop, the Last Light, is Ascension\'s final token.'],
      'The Last Light', it('boss_trophy', 8), col(UXV), 888, ['realm.heart'],
      [get(it('boss_trophy', 8))], [coins('CoinDarkWizardIV', 6)]),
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
