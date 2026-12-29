"""Writes quests/automata.json: automata (1.4, Embers' quests) on the Valier Magic: Confluence line.

    python -I tools/gen_quests_automata.py quests/automata.json

Sorcery adds its own (star spirits, the automaton anima at the Attunement Altar, star-led kinds) beside these.
Columns follow the line's ages: x = 216 + 168 for each age past LV; rows 624 to 720.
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
    return {'key': 'automata.' + key, 'name': name, 'desc': desc, 'icon': dict(icon, count=1), 'x': x, 'y': y,
            'requires': requires, 'tasks': tasks, 'rewards': rewards}


def get(*items):
    return {'type': 'retrieval', 'items': list(items), 'consume': False}


CHECK = {'type': 'checkbox'}
MAIN, SIDE = '§b§l', '§b'
MV, HV, EV, IV, UV = 2, 3, 4, 5, 8
quests = [
    q('lantern', MAIN + 'A Spirit in Glass', 'Make a Spirit Lantern.',
      ['Lanterns house one small spirit that works the blocks around them. They never walk and sleep when idle.',
       'Each age reaches further: 5 blocks at MV, up to 65 from UHV.'],
      'Spirit Lanterns', it('spirit_lantern'), col(MV), 624, ['alchemy.anima'],
      [get(it('spirit_lantern'))], [bag(3), coins('CoinDarkWizard', 10)]),
    q('courier', SIDE + 'Every Chest Its Own Filter', 'Bind a Courier.',
      ['Put a Vicio salt and a Copper salt in the lantern and use Anima on it.',
       'A chest under it feeds the chests in reach that already hold the same items.'],
      "Embers' Spirits", it('spirit_lantern'), col(MV, 1), 672, ['automata.lantern'],
      [CHECK], [coins('CoinDarkWizard', 7)]),
    q('stoker', SIDE + 'Keep the Fires', 'Bind a Stoker or a Pourer.',
      ['Fornax and Dawnstone feed furnaces in reach and take their smelting back; Octans and Copper fill tanks that '
       'hold the same fluid.'],
      "Embers' Spirits", it('spirit_lantern'), col(MV, 2), 672, ['automata.courier'],
      [CHECK], [coins('CoinDarkWizard', 7)]),
    q('hand', SIDE + 'A Helping Hand', 'Bind a Hand in an EV lantern.',
      ['Horologium and Iron: it uses the first item under the lantern on the block above, as you.'],
      "Embers' Spirits", it('spirit_lantern', 2), col(EV), 720, ['automata.stoker', 'confluence.heartstone_ev'],
      [get(it('spirit_lantern', 2))], [coins('CoinDarkWizardI', 4)]),
    q('bell', MAIN + 'A Bell for a Friend', 'Make a Companion Bell.',
      ['Dawnstone plates, Emberglass and a Quintessence crystal.'],
      'The Lantern Companion', it('companion_bell'), col(MV), 720, ['automata.lantern', 'confluence.heartstone_mv'],
      [get(it('companion_bell'))], [coins('CoinDarkWizard', 10)]),
    q('companion', SIDE + 'It Follows', 'Bind and call a Lantern Companion.',
      ['The bell on an MV circle\'s stone; Anima, a star salt and an ember salt on the plinths; stand on the stone.',
       'The ember salt picks its form, the star salt its boon. Ring the bell to call it.'],
      'The Lantern Companion', it('companion_bell'), col(MV, 1), 768, ['automata.bell'],
      [CHECK], [bag(3), coins('CoinDarkWizard', 10)]),
    q('companion_hv', SIDE + 'It Grows', 'Rebind your companion at an HV circle.',
      ['From HV it gathers dropped items for you, and its bell takes a socket.'],
      'The Lantern Companion', it('companion_bell'), col(HV), 768, ['automata.companion', 'confluence.ring_2'],
      [CHECK], [coins('CoinDarkWizardI', 2)]),
    q('kindle', MAIN + 'Wake the Anima', 'Kindle an automaton anima.',
      ['Attune a blank automaton anima to a constellation at the Attunement Altar.',
       'Use it on an Ember Kindler with an Anima and an ember salt in your pack: the salt shapes the body.'],
      'The Automaton Anima', it('automaton_anima'), col(EV), 624, ['confluence.heartstone_ev', 'starauto.anima'],
      [CHECK], [bag(5), coins('CoinDarkWizardI', 5)]),
    q('bench', SIDE + 'The Bench', 'Make an Automaton Bench.',
      ['A body and a kindled anima become an automaton on it, for 1000 ember for each age of the body.'],
      'The Automaton Bench', it('automaton_bench'), col(EV, 1), 624, ['automata.kindle'],
      [get(it('automaton_bench'))], [coins('CoinDarkWizardI', 4)]),
    q('body', SIDE + 'Sunsteel Bones', 'Make a Sunsteel Automaton Body.',
      ['Sunsteel plates, Emberglass and a data circuit.'],
      'The Automaton Bench', it('automaton_body'), col(EV, 1), 672, ['automata.kindle'],
      [get(it('automaton_body'))], [coins('CoinDarkWizardI', 4)]),
    q('automaton', MAIN + 'It Stands', 'Make an automaton.',
      ['You may have one out at EV, two at IV, three at LuV and four from UV, by your best body.'],
      'The Automaton Bench', it('automaton'), col(EV, 2), 648, ['automata.bench', 'automata.body'],
      [get(it('automaton'))], [bag(5), coins('CoinDarkWizardI', 6)]),
    q('workplace', SIDE + 'A Place to Work', 'Make a Workplace Marker and an Automaton Dock.',
      ['A worker stays in its marker\'s box; the Dock in the box keeps its ember and starlight up and holds what it '
       'carries.'],
      'Workplaces', it('workplace_marker'), col(IV), 624, ['automata.automaton'],
      [get(it('workplace_marker'), it('automaton_dock'))], [coins('CoinDarkWizardII', 2)]),
    q('digger', SIDE + 'Down It Goes', 'Set an Evorsio digger or a Vicio ferry to work.',
      ['Use the automaton on a Workplace Marker. The digger digs out the box below the marker, as you; the ferry '
       'carries items from the Dock to the chests that hold them.'],
      "Embers' Automata", it('automaton'), col(IV, 1), 672, ['automata.workplace'],
      [CHECK], [coins('CoinDarkWizardII', 3)]),
    q('eternal', SIDE + 'Never to Break', 'Make an Eventide Automaton Body.',
      ['Eventide and later bodies never break, and you may have four automata out.'],
      'Bodies That Never Break', it('automaton_body', 4), col(UV), 648,
      ['automata.digger', 'confluence.heartstone_uv'],
      [get(it('automaton_body', 4))], [coins('CoinDarkWizardIV', 2)]),
]
_how = {'__name__': 'tutorials_stars'}  # the machines' tutorial text
exec(open(__file__.replace('\\', '/').rsplit('/', 1)[0] + '/tutorials_stars.py', encoding='utf-8').read(), _how)
_how['apply'](quests)
with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
    json.dump({'line': 'valiermagic_confluence', 'quests': quests}, f, indent=1, ensure_ascii=False)
    f.write('\n')
print(len(quests), 'quests')
