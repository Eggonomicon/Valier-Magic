"""Writes quests/gear.json: combined gear (1.3) on the Valier Magic: Confluence line."""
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


def q(key, name, goal, steps, codex, icon, x, y, requires, tasks, rewards):
    desc = '§eGoal:§r ' + goal + '\n\n' + '\n'.join('%d. %s' % (i + 1, s) for i, s in enumerate(steps))
    desc += '\n\nCodex: ' + codex
    return {'key': 'gear.' + key, 'name': name, 'desc': desc, 'icon': dict(icon, count=1), 'x': x, 'y': y,
            'requires': requires, 'tasks': tasks, 'rewards': rewards}


def get(*items):
    return {'type': 'retrieval', 'items': list(items), 'consume': False}


CHECK = {'type': 'checkbox'}
MAIN, SIDE = '§b§l', '§b'
quests = [
    q('plate', MAIN + 'Plate Around a Heart', 'Make a piece of Confluence Plate.',
      ['Lay plates of an age\'s alloy round a Kindled Core of that age. The piece takes the core\'s age and ember aspect.',
       'A full set takes off 56% of damage at LV, up to 80% at UXV.'],
      'Confluence Plate', it('confluence_plate_chestplate'), 216, 480, ['alchemy.kindled_core'],
      [get(it('confluence_plate_chestplate'))], [bag(4), coins('CoinDarkWizard', 15)]),
    q('weapons', SIDE + 'Edge and Arc', 'Make a Confluence weapon.',
      ['The blade, the sweeping glaive or the bow, each around a Kindled Core.'],
      'Confluence Weapons', it('confluence_blade'), 264, 528, ['gear.plate'],
      [get(it('confluence_blade'))], [coins('CoinDarkWizard', 7)]),
    q('gauntlet', MAIN + 'The Casting Hand', 'Make a Confluence Gauntlet.',
      ['It holds plates: one at LV, six from LuV. Use it to cast, sneak-use to choose a plate.'],
      'The Confluence Gauntlet', it('confluence_gauntlet'), 312, 480, ['gear.plate'],
      [get(it('confluence_gauntlet'))], [coins('CoinDarkWizard', 12)]),
    q('first_plate', SIDE + 'Cut in Light', 'Cut a Gauntlet Plate at the Rune Scribe.',
      ['Make a Form glyph and a Force glyph, and join them with paper into an Invocation Stencil.',
       'The Rune Scribe keeps the stencil and cuts a plate from two plates of a rune metal.'],
      'The Confluence Gauntlet', it('gauntlet_plate'), 360, 528, ['gear.gauntlet'],
      [get(it('gauntlet_plate'))], [coins('CoinDarkWizard', 12)]),
    q('vessel', SIDE + 'Bottled Night', 'Make a Star Vessel.',
      ['It holds 16,000 starlight and fills under the night sky. Star abilities draw on it.'],
      'Star Baubles', it('star_vessel'), 216, 576, ['gear.plate'],
      [get(it('star_vessel'))], [coins('CoinDarkWizard', 7)]),
    q('signet', SIDE + 'Balance of Fires', 'Make a Confluence Signet.',
      ['Worn, it turns Mantle Jar ember into starlight in a low Star Vessel.'],
      'Ember Baubles', it('confluence_signet'), 408, 480, ['gear.vessel', 'confluence.heartstone_mv'],
      [get(it('confluence_signet'))], [coins('CoinDarkWizard', 12)]),
    q('set', SIDE + 'Under One Sign', 'Wear four Confluence Plate pieces attuned to one constellation.',
      ['Attune each piece at the Attunement Altar with an Attunement Lattice, under its constellation.',
       'Four of one constellation wake its set; cores of one age make it a level stronger.'],
      'Constellation Sets', it('confluence_plate_helmet'), 576, 480, ['gear.plate', 'alchemy.lattice', 'confluence.ring_2'],
      [CHECK], [bag(6), coins('CoinDarkWizardI', 5)]),
    q('vial', SIDE + 'A Belt of Light', 'Make a Quintessence Vial.',
      ['It holds 4,000 mB. From ZPM, Gauntlet casts draw Quintessence from it.'],
      'Ember Baubles', it('quintessence_vial'), 624, 480, ['gear.signet'],
      [get(it('quintessence_vial'))], [coins('CoinDarkWizardI', 2)]),
    q('orrery', SIDE + 'Drink at Need', 'Make an Orrery Belt.',
      ['Carry Ampoules: it drinks Aevitas when you are hurt, Fornax when you burn, Octans when you drown.'],
      'Ember Baubles', it('orrery_belt'), 624, 528, ['gear.signet', 'alchemy.essences'],
      [get(it('orrery_belt'))], [coins('CoinDarkWizardI', 2)]),
    q('homeward', SIDE + 'Homeward', 'Bind a Waymark.',
      ['Lay a Waymark Stone on an EV circle\'s stone and stand on it: the circle becomes your Waymark.',
       'A Recall plate in the Gauntlet takes you back.'],
      'Homeward', it('waymark_stone'), 720, 480, ['confluence.heartstone_ev', 'gear.gauntlet'],
      [get(it('waymark_stone'))], [coins('CoinDarkWizardI', 5)]),
    q('charm', SIDE + 'A Warm Charm', 'Make a Kindled Charm.',
      ['Worn, it makes every Gauntlet cast a fifth cheaper.'],
      'Ember Baubles', it('kindled_charm'), 768, 480, ['gear.homeward'],
      [get(it('kindled_charm'))], [coins('CoinDarkWizardI', 5)]),
    q('cloak', SIDE + 'Wrapped in Stars', 'Make a Confluence Cloak.',
      ['Slow fall, and your Star Vessels fill at night.'],
      'Star Baubles', it('confluence_cloak'), 768, 528, ['gear.homeward'],
      [get(it('confluence_cloak'))], [coins('CoinDarkWizardI', 5)]),
    q('circlet', SIDE + 'Reading the Sky', 'Make an Astrolabe Circlet.',
      ["Tonight's constellations on your HUD; Star Retorts and Attunement Altars near you work twice as fast."],
      'Star Baubles', it('astrolabe_circlet'), 864, 480, ['gear.cloak', 'confluence.ring_3'],
      [get(it('astrolabe_circlet'))], [coins('CoinDarkWizardII', 5)]),
    q('locket', SIDE + 'Not Tonight', 'Make an Eventide Locket.',
      ['Once a day it turns a killing blow aside and blinks you to your bed.'],
      'Star Baubles', it('eventide_locket'), 1296, 480, ['gear.circlet', 'confluence.heartstone_uv'],
      [get(it('eventide_locket'))], [coins('CoinDarkWizardIV', 2)]),
    q('eternal', SIDE + 'Never to Wear', 'Make a Confluence piece Eternal.',
      ['Reinforce it three times at the Dawnstone Anvil, then take it to the Celestial Altar.'],
      'Eternal Gear', it('confluence_blade'), 1344, 528, ['gear.locket'],
      [CHECK], [coins('CoinDarkWizardIV', 5)]),
]
with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
    json.dump({'line': 'valiermagic_confluence', 'quests': quests}, f, indent=1, ensure_ascii=False)
    f.write('\n')
print(len(quests), 'quests')
