"""Writes quests/automata_sorcery.json: Sorcery's automata quests (1.4) on the Valier Magic: Confluence line, beside
Embers' quests/automata.json.

    python -I tools/gen_quests_automata_sorcery.py quests/automata_sorcery.json

Star spirits in lanterns, the automaton anima at the Attunement Altar, and the star-led kinds (Armara, Aevitas, Discidia,
Ulteria). Columns follow the line's ages: x = 216 + 168 for each age past LV; rows 624 to 768, in places Embers' quests
leave free.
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
    return {'key': 'starauto.' + key, 'name': name, 'desc': desc, 'icon': dict(icon, count=1), 'x': x, 'y': y,
            'requires': requires, 'tasks': tasks, 'rewards': rewards}


def get(*items):
    return {'type': 'retrieval', 'items': list(items), 'consume': False}


CHECK = {'type': 'checkbox'}
MAIN, SIDE = '§b§l', '§b'
HV, EV, IV, LUV = 3, 4, 5, 6
quests = [
    q('reaper', SIDE + 'Reap and Sow Again', 'Bind a Harvester or a Gatherer in an HV lantern.',
      ['Pelotrum and Iron reap ripe crops in reach and replant them, crop sticks too; the harvest goes into a chest '
       'beside the lantern.',
       'Alcara and Iron pick up what lies on the ground and gather experience into one orb on the lantern.'],
      'Star Spirits', it('spirit_lantern', 1), col(HV), 672, ['automata.lantern'],
      [CHECK], [coins('CoinDarkWizard', 8)]),
    q('grower', SIDE + 'Everything Grows', 'Bind a Grower or a Sorter.',
      ['Aevitas and Silver give crops and saplings in reach extra growth.',
       'Mineralis and Silver sort the chest under the lantern into the chests in reach that already hold each kind.'],
      'Star Spirits', it('spirit_lantern', 1), col(HV, 1), 720, ['starauto.reaper'],
      [CHECK], [coins('CoinDarkWizard', 8)]),
    q('lamplighter', SIDE + 'No Dark Corners', 'Bind a Lamplighter or a Herder in an EV lantern.',
      ['Lucerna and Dawnstone leave Starlit Motes wherever the floor is dark, a few blocks apart.',
       'Bootes and Lead shear the flock and breed pairs on food from the chest under the lantern, up to sixteen of a '
       'kind.'],
      'Star Spirits', it('spirit_lantern', 2), col(EV), 672, ['starauto.grower', 'confluence.heartstone_ev'],
      [CHECK], [coins('CoinDarkWizardI', 3)]),
    q('warden', SIDE + 'A Watch on the Ground', 'Bind a Warden in an IV lantern.',
      ['Armara and Iron strike the monsters in reach. Never a player, a pet or a boss.'],
      'Star Spirits', it('spirit_lantern', 3), col(IV), 720, ['starauto.lamplighter'],
      [CHECK], [coins('CoinDarkWizardII', 2)]),
    q('anima', MAIN + 'A Purpose in Crystal', 'Make an automaton anima and attune it.',
      ['An EV Starlit Crystal set in Sunsteel with a lens makes a blank anima.',
       'At an Attunement Altar, under a constellation you know, it takes that constellation as its kind: Vicio, '
       'Armara, Aevitas, Evorsio, Discidia or Ulteria. Then wake it at an Ember Kindler.'],
      'The Automaton Anima', it('automaton_anima'), col(HV, 2), 624, ['confluence.heartstone_ev', 'alchemy.lattice'],
      [get(it('automaton_anima'))], [coins('CoinDarkWizardI', 4)]),
    q('fields', SIDE + 'Fields That Tend Themselves', 'Set an Aevitas automaton to work.',
      ['Use it on a Workplace Marker: it plants its Dock\'s seeds on empty farmland, tends what grows and reaps what is '
       'ripe into the Dock. An Armara worker guards its workplace instead.'],
      'Star Automata', it('automaton'), col(IV, 2), 720, ['automata.workplace'],
      [CHECK], [coins('CoinDarkWizardII', 3)]),
    q('escort', SIDE + 'At Your Side', 'Take an escort of the stars out.',
      ['Use a Discidia, Ulteria, Armara or Aevitas automaton away from any marker: it follows you. Discidia strikes, '
       'Ulteria shoots, Armara draws monsters onto itself, Aevitas mends you.',
       'Escorts draw their starlight from your Star Vessels.'],
      'Star Automata', it('automaton'), col(LUV), 672, ['automata.automaton', 'confluence.heartstone_luv'],
      [CHECK], [coins('CoinDarkWizardIII', 2)]),
]
with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
    json.dump({'line': 'valiermagic_confluence', 'quests': quests}, f, indent=1, ensure_ascii=False)
    f.write('\n')
print(len(quests), 'quests')
