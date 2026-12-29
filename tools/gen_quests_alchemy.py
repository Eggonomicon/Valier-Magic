"""Writes quests/alchemy.json: Confluence Alchemy (1.2) on the Valier Magic: Confluence line."""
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
    return {'key': 'alchemy.' + key, 'name': name, 'desc': desc, 'icon': dict(icon, count=1), 'x': x, 'y': y,
            'requires': requires, 'tasks': tasks, 'rewards': rewards}


def get(*items, any_one=False):
    t = {'type': 'retrieval', 'items': list(items), 'consume': False}
    if any_one:
        t['anyOne'] = True
    return t


CHECK = {'type': 'checkbox'}
MAIN, SIDE = '§6§l', '§6'
quests = [
    q('athanor', MAIN + "The Alchemist's Furnace",
      'Build an Athanor.',
      ['Make the LV Athanor Coil in a GT assembler (steel and Dawnstone plates, an LV circuit). You need eight.',
       'Craft the controller and casings. Behind the controller: a floor of casings, a ring of eight coils round an '
       'empty heart, a roof of casings. The Codex page shows it layer by layer, and a hologram projector builds it.',
       'Swap casings for hatches: an input bus, an output bus, and an Ember Receptor or Kindling Hatch for power.'],
      'The Athanor', it('athanor'), 216, 288, ['confluence.first_quintessence'],
      [get(it('athanor'), it('athanor_coil', 0, 8), it('athanor_casing', 0, 10))],
      [bag(4), coins('CoinDarkWizard', 15)]),
    q('calcination', SIDE + 'Salt of the Earth',
      'Calcine a metal into its ember aspect.',
      ['Put programmed circuit 2 in an input bus: the Athanor calcines.',
       'Four iron, copper, lead, silver or Dawnstone dusts make one salt of that aspect.'],
      'Calcination', it('aspect_salt', 0), 264, 336, ['alchemy.athanor'],
      [get(*[it('aspect_salt', m) for m in range(5)], any_one=True)],
      [coins('CoinDarkWizard', 7)]),
    q('fusion', SIDE + 'Fusion at Scale',
      'Run Fusion in the Athanor.',
      ['Programmed circuit 1: the Athanor makes 144 mB of Quintessence a parallel every five seconds.',
       'Keep its ember and starlight steady: a Fusion run cut short is lost as sparks.'],
      'Fusion in the Athanor', it('quintessence_crystal'), 312, 288, ['alchemy.athanor'],
      [CHECK], [coins('CoinDarkWizard', 7)]),
    q('emberglass', MAIN + 'Glass of Embers',
      'Make Emberglass by Conjunction.',
      ['Programmed circuit 4: the Athanor joins aspects with Quintessence.',
       'Four glass, a Dawnstone salt and 50 mB of Quintessence make four Emberglass.'],
      'Conjunction', it('emberglass'), 408, 288, ['alchemy.calcination', 'confluence.heartstone_mv'],
      [get(it('emberglass', 0, 4))],
      [bag(5), coins('CoinDarkWizard', 25)]),
    q('coils', SIDE + 'A Second Coil',
      'Join eight Duskmetal Athanor Coils.',
      ['Each coil is the one below it, joined with its age\'s plates, alloy and circuit.',
       'All of an Athanor\'s coils must be of one age; better coils open recipes and more parallels.'],
      'Athanor Coils', it('athanor_coil', 1), 456, 336, ['alchemy.emberglass'],
      [get(it('athanor_coil', 1, 8))],
      [coins('CoinDarkWizard', 12)]),
    q('essences', SIDE + 'The First Essence',
      'Brew an essence.',
      ['Distil a star salt (Sorcery\'s Distillation) and calcine an ember salt.',
       'The Conjoining Vessel brews them with water into 500 mB of essence; the Athanor makes 1,000 mB with salt '
       'dust and Quintessence.',
       'Fill a Confluence Ampoule and drink. Sneak and use it to splash your team.'],
      'Essences', it('confluence_ampoule'), 456, 288, ['alchemy.emberglass'],
      [get(it('conjoining_vessel'), it('confluence_ampoule'))],
      [coins('CoinDarkWizard', 12)]),
    q('kindled_core', SIDE + 'A Kindled Heart',
      'Join a Kindled Core.',
      ['Four plates of an age\'s alloy and two salts of one ember aspect, by Conjunction.'],
      'Conjunction', it('kindled_core', 0), 504, 336, ['alchemy.emberglass'],
      [get(it('kindled_core', 0))],
      [coins('CoinDarkWizard', 12)]),
    q('oils', SIDE + 'Oiled Blades',
      'Make Essence Oils.',
      ['Join 250 mB of an essence with Emberglass: four oils.',
       'Use an oil from your hotbar to oil the weapon in the slot to its right: 64 hits carry its star aspect.'],
      'Essences', it('essence_oil'), 504, 288, ['alchemy.essences'],
      [get(it('essence_oil'))],
      [coins('CoinDarkWizard', 12)]),
    q('anima', MAIN + 'Anima',
      'Join Anima.',
      ['On HV coils, an Aevitas salt and a Silver salt make two Anima.'],
      'Anima', it('anima'), 576, 288, ['confluence.ring_2', 'alchemy.kindled_core'],
      [get(it('anima'))],
      [bag(6), coins('CoinDarkWizardI', 5)]),
    q('censer', SIDE + 'Sweet Smoke',
      'Build a Vapour Censer.',
      ['Pipe an essence in and feed it ember. Every 20 seconds it gives the essence to your team within 8 blocks.',
       'With nobody near, it spends nothing.'],
      'The Vapour Censer', it('vapour_censer'), 576, 336, ['alchemy.essences', 'confluence.ring_2'],
      [get(it('vapour_censer'))],
      [coins('CoinDarkWizardI', 2)]),
    q('infusion', SIDE + 'Written in the Steel',
      'Infuse a tool, weapon or armour.',
      ['Lay it on the stone of a ring II circle, two aspect salts on the plinths, and run the Infusion Working.',
       'Two of one ember salt: Iron Sturdy, Copper Conductive, Lead Heavy, Silver Hallowed, Dawnstone Kindling.',
       'Four Lead salts unbind the last infusion.'],
      'Infusion', it('aspect_salt', 3), 624, 288, ['alchemy.anima'],
      [CHECK], [coins('CoinDarkWizardI', 2)]),
    q('self_infusion', SIDE + 'Emberblood',
      'Take a self-infusion.',
      ['Anima on the stone, two salts on the plinths, and you standing on the stone alone.',
       'Two Dawnstone salts: Emberblood, fire and lava can\'t hurt you. One slot per age from HV.'],
      'Self-infusion', it('anima'), 624, 336, ['alchemy.infusion'],
      [CHECK], [coins('CoinDarkWizardI', 2)]),
    q('grand_athanor', MAIN + 'The Grand Athanor',
      'Build a Grand Athanor.',
      ['Forty-eight LuV coils: three rings of sixteen round an empty 3x3 heart, casings above and below.',
       'It runs four times the parallels. A hologram projector builds it from stack size 14.'],
      'The Grand Athanor', it('athanor_coil', 5), 1008, 288, ['confluence.heartstone_luv', 'alchemy.coils'],
      [get(it('athanor_coil', 5, 48))],
      [bag(41), coins('CoinDarkWizardIII', 5)]),
    q('dawnstone_oreberry', SIDE + 'Berries of Dawn',
      'Grow a Dawnstone Oreberry.',
      ['Breed a Copper Oreberry with a Gold Oreberry on crop sticks.',
       'It grows over a block of Dawnstone. Each berry smelts into a Dawnstone nugget.'],
      'Ember Crops', it('dawnstone_oreberry'), 456, 384, ['alchemy.calcination'],
      [get(it('dawnstone_oreberry'))],
      [coins('CoinDarkWizard', 12)]),
    q('quintessence_bloom', SIDE + 'A Garden of Both Arts',
      'Grow a Quintessence Bloom.',
      ['Breed Emberina with the Starmetal Oreberry.',
       'It grows over a Quintessence Cluster under the open sky. A fluid extractor draws 16 mB from each petal.'],
      'The Quintessence Bloom', it('quintessence_petal'), 624, 384, ['alchemy.dawnstone_oreberry', 'alchemy.sky_berries', 'confluence.ring_2'],
      [get(it('quintessence_petal'))],
      [coins('CoinDarkWizardI', 2)]),
    q('star_retort', SIDE + 'A Flask of Stars',
      'Build a Star Retort.',
      ['Put a Constellation Paper in it to name the constellation, and a Rock Crystal or a star fraction.',
       "Under that constellation's sky it distils one salt every 20 seconds (the major five only)."],
      'The Star Retort', it('star_retort'), 216, 336, ['alchemy.athanor'],
      [get(it('star_retort'))],
      [coins('CoinDarkWizard', 7)]),
    q('lens_hatch', SIDE + "The Athanor's Eye",
      'Make a Starlight Lens Hatch.',
      ['Swap it for a casing on top of the Athanor, where it sees the sky.',
       'Programmed circuit 3 and a Constellation Paper in an input bus: Distillation, only under that constellation.'],
      'Distillation', it('starlight_lens_hatch'), 312, 336, ['alchemy.athanor'],
      [get(it('starlight_lens_hatch'))],
      [coins('CoinDarkWizard', 7)]),
    q('lattice', SIDE + 'A Lattice of Stars',
      'Join an Attunement Lattice.',
      ["Four plates of an age's alloy, two salts of one star aspect and Quintessence, by Conjunction."],
      'Attunement Lattices', it('attunement_lattice', 0), 408, 336, ['alchemy.emberglass', 'alchemy.lens_hatch'],
      [get(it('attunement_lattice', 0))],
      [coins('CoinDarkWizard', 12)]),
    q('crystal_garden', SIDE + 'Crystal Garden',
      'Grow Aquamarina.',
      ['Breed Sapphirum with Glowing Coral over a Block of Aquamarine.'],
      'Sky Crops', it('sorcery_component', 5), 264, 432, ['alchemy.calcination'],
      [get(it('sorcery_component', 5))],
      [coins('CoinDarkWizard', 7)]),
    q('sky_berries', SIDE + 'Sky Metal Berries',
      'Grow a Starmetal Oreberry.',
      ['Breed an Iron Oreberry with Shimmerleaf over a block of Starmetal. Each berry smelts into a Starmetal nugget.'],
      'Sky Crops', it('sorcery_component', 4), 408, 432, ['alchemy.crystal_garden'],
      [get(it('sorcery_component', 4))],
      [coins('CoinDarkWizard', 12)]),
]
_how = {'__name__': 'tutorials_stars'}  # the machines' tutorial text
exec(open(__file__.replace('\\', '/').rsplit('/', 1)[0] + '/tutorials_stars.py', encoding='utf-8').read(), _how)
_how['apply'](quests)
with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
    json.dump({'line': 'valiermagic_confluence', 'quests': quests}, f, indent=1, ensure_ascii=False)
    f.write('\n')
print(len(quests), 'quests')
