"""Generate the Fairy Bower lessons. Stable keys preserve player progress."""
import json
import os

M = "valiermagic:"
# fairy species indices (FaeSpecies, append-only): the dust's damage value
SP = {k: i for i, k in enumerate([
    "sylvan", "meadow", "rime", "brine", "petal", "gloaming", "nocturne", "mire", "glint", "kindle", "argent", "prism",
    "cairn", "ember", "star", "verdant", "vital", "ley", "hedge", "elder", "rune", "eclipse"])}
ART = ["ember", "star", "verdant", "vital", "ley", "hedge"]
HIGH = ["elder", "rune", "eclipse"]
ANY = 32767
SOVEREIGN, HEIR, SPRITE = 0, 1, 2  # ItemFae castes (the mirror fairy: 0 Sprite, 1 Heir, 2 Sovereign)
START, STEAM, MV = "§a§l", "§c§l", "§b§l"


def item(name, damage=0, count=1):
    i = {"id": M + name, "damage": damage}
    if count != 1:
        i["count"] = count
    return i


def dust(species, count=1):
    return item("fairy_dust", SP[species], count)


def crafting(*items):
    return {"type": "crafting", "items": list(items)}


def retrieval(*items, any_one=False):
    t = {"type": "retrieval", "items": list(items), "consume": False}
    if any_one:
        t["anyOne"] = True
    return t


def checkbox():
    return {"type": "checkbox", "items": []}


def gift(*items):
    return {"type": "item", "items": list(items)}


def coins(n, kind="CoinDarkWizard"):
    return gift({"id": "dreamcraft:" + kind, "damage": 0, "count": n})


def bag(tier):
    return gift({"id": "enhancedlootbags:lootbag", "damage": tier})


def xp(levels):
    return {"type": "xp", "amount": levels, "levels": True}


# key, x, y, colour, name, goal, steps, codex entry, icon, task, rewards, requires, main
Q = [('fairies',
  0,
  0,
  '§a§l',
  'A Home for Fairies',
  'Start a breeding line indoors.',
  ['Build a Fairy Bower. Its quest supplies four starter pairs and enough magic for a first brood.',
   'The Heir becomes the working parent. A Sprite is its mate. You pick the species of their children.',
   'The Net and Hollow branches are optional sources of extra parents. No garden or special biome is needed '
   'at home.'],
  'Fairies',
  {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [0], 'B:11': [0]}}},
  {'type': 'checkbox', 'items': []},
  [{'type': 'item', 'items': [{'id': 'dreamcraft:CoinDarkWizard', 'damage': 0, 'count': 5}]},
   {'type': 'xp', 'amount': 2, 'levels': True}],
  [],
  True),
 ('net',
  0,
  48,
  '§a§l',
  'The Fairy Net',
  'Make the net that catches fairies.',
  ['Craft a Fairy Net: four string in a square, on a stick.',
   'It works at any age: you need nothing else to start.'],
  'Wild Fairies',
  {'id': 'valiermagic:fairy_net', 'damage': 0},
  {'type': 'crafting', 'items': [{'id': 'valiermagic:fairy_net', 'damage': 0}]},
  [{'type': 'xp', 'amount': 2, 'levels': True}],
  ['fairies'],
  False),
 ('wild',
  48,
  48,
  '§a§l',
  'Catch a Fairy',
  'Catch a wild fairy.',
  ['Wild fairies come out in the Overworld near you: a small group now and then, 10 to 28 blocks off, '
   'hovering just over open ground (never over water).',
   'Where you are says which kind: forests Sylvan, plains Meadow, snow Rime, shores Brine; dark woods, '
   'swamps, hot lands, hills, jungles, sand and peaks have their own.',
   'Day kinds come out by day, the others at dusk or night; fair-weather kinds stay in when it rains. A '
   'fairy fades after a few minutes, or once you go far.',
   'Right-click one with the net. It becomes an Heir or a Sprite in your bag. Hitting it only scares it off.',
   'Optional field trip. Confirm after trying it. You can breed the starter lines indoors.'],
  'Wild Fairies',
  {'id': 'valiermagic:fairy', 'damage': 2, 'nbt': {'FaeGenome:10': {'A:11': [3], 'B:11': [3]}}},
  {'type': 'checkbox', 'items': []},
  [{'type': 'xp', 'amount': 3, 'levels': True}],
  ['net'],
  False),
 ('hollows',
  48,
  96,
  '§a§l',
  'Fairy Hollows',
  'Find fairies at home.',
  ['Fairy Hollows are old stumps on the surface, about one chunk in thirty, in the same lands as the wild '
   'fairies.',
   'Break one to free an Heir and one to three Sprites of its kind. Fortune frees more Sprites.',
   'An Heir and a Sprite are all you need for a Bower: one hollow is a full start.',
   'Optional field trip. Confirm after trying it. You can breed the starter lines indoors.'],
  'Fairy Hollows',
  {'id': 'valiermagic:fairy_hollow', 'damage': 0},
  {'type': 'checkbox', 'items': []},
  [{'type': 'xp', 'amount': 3, 'levels': True}],
  ['net'],
  False),
 ('bower',
  48,
  0,
  '§c§l',
  'Your First Bower',
  'Craft a Fairy Bower and claim your starter pairs.',
  ['Use NEI for the recipe. The top centre takes glass. Dawnstone comes from mixing copper and gold.',
   'Claim the reward. Reserve one pair each of Sylvan, Meadow, Brine and Rime. Use the spare Meadow Heir and '
   'spare Sylvan Sprite for Petal.',
   'Set the Bower anywhere. Leave the nine right slots empty. Read the next quest before adding parents.'],
  'The Fairy Bower',
  {'id': 'valiermagic:fairy_bower', 'damage': 0},
  {'type': 'crafting', 'items': [{'id': 'valiermagic:fairy_bower', 'damage': 0}]},
  [{'type': 'item', 'items': [{'id': 'enhancedlootbags:lootbag', 'damage': 2}]},
   {'type': 'item', 'items': [{'id': 'dreamcraft:CoinDarkWizard', 'damage': 0, 'count': 10}]},
   {'type': 'item',
    'items': [{'id': 'valiermagic:shard_ember', 'damage': 0, 'count': 4},
              {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [0], 'B:11': [0]}}},
              {'id': 'valiermagic:fairy', 'damage': 2, 'nbt': {'FaeGenome:10': {'A:11': [0], 'B:11': [0]}}},
              {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [1], 'B:11': [1]}}},
              {'id': 'valiermagic:fairy', 'damage': 2, 'nbt': {'FaeGenome:10': {'A:11': [1], 'B:11': [1]}}},
              {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [2], 'B:11': [2]}}},
              {'id': 'valiermagic:fairy', 'damage': 2, 'nbt': {'FaeGenome:10': {'A:11': [2], 'B:11': [2]}}},
              {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [3], 'B:11': [3]}}},
              {'id': 'valiermagic:fairy', 'damage': 2, 'nbt': {'FaeGenome:10': {'A:11': [3], 'B:11': [3]}}},
              {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [1], 'B:11': [1]}}},
              {'id': 'valiermagic:fairy',
               'damage': 2,
               'nbt': {'FaeGenome:10': {'A:11': [0], 'B:11': [0]}}}]}],
  ['fairies'],
  True),
 ('dust',
  144,
  0,
  '§c§l',
  'Feed the Home',
  'Collect any Fairy Dust from a working Sovereign.',
  ['Put the four reward Ember Shards in the small slot below the arrow. One gives 8 working cycles. Primal '
   'shards also give 8. Ethereal Essence gives 16. A charged Mantle Jar spends 50 Ember per cycle.',
   'At default settings one cycle takes 27.5 seconds. The current parent can produce dust each cycle. An '
   'empty cycle is normal.',
   'If work stops, check fuel and empty outputs. Keep some starter dust. A Dawnstone nugget above matching '
   'Sylvan, Meadow, Rime or Brine dust restores an Heir. Beside it restores a Sprite.'],
  'Fairy Dust',
  {'id': 'valiermagic:fairy_dust', 'damage': 0},
  {'type': 'retrieval', 'items': [{'id': 'valiermagic:fairy_dust', 'damage': 32767}], 'consume': False},
  [{'type': 'xp', 'amount': 3, 'levels': True}],
  ['target'],
  False),
 ('lens',
  96,
  48,
  '§c§l',
  'The Fairy Lens',
  "Read a fairy's traits.",
  ['Craft a Fairy Lens: a Dawnstone nugget over bronze and a glass pane, on a stick.',
   'Use it in the air to read every fairy you carry: their ten traits then show on hover. Use it on a Bower '
   'to read its Sovereign.',
   'It runs on glimmer: refill it with glowstone dust or redstone (sneak-use it, or craft them together).'],
  'The Fairy Lens',
  {'id': 'valiermagic:fairy_lens', 'damage': 0},
  {'type': 'crafting', 'items': [{'id': 'valiermagic:fairy_lens', 'damage': 0}]},
  [{'type': 'xp', 'amount': 3, 'levels': True}],
  ['bower'],
  False),
 ('life',
  192,
  0,
  '§c§l',
  'Collect the Whole Brood',
  'Collect the first brood and confirm it here.',
  ['Let the life bar finish. A fresh Meadow parent normally takes 30 cycles, about 13 minutes 45 seconds at '
   'default speed. Keep the home supplied.',
   'Leave five empty slots for a native brood. A full output pauses delivery. Empty it and wait for the next '
   'check. No additional charge is needed for delivery.',
   'Take the new Heir and Sprites from the right. Save a pair and tick this lesson after collecting them. '
   'Starter spares do not count.'],
  "A Sovereign's Life",
  {'id': 'valiermagic:fairy', 'damage': 0, 'nbt': {'FaeGenome:10': {'A:11': [1], 'B:11': [1]}}},
  {'type': 'checkbox', 'items': []},
  [{'type': 'xp', 'amount': 3, 'levels': True}],
  ['dust'],
  False),
 ('mutation',
  240,
  0,
  '§c§l',
  'Choose Petal',
  'Produce Petal children, then collect Petal Dust.',
  ['Pair a Meadow Heir with a Sylvan Sprite. The reverse also works. The target cycles through Petal, Kindle '
   'and Keep. Stop on Petal and supply fuel.',
   'The working parent still makes its own dust. When life ends, every child is Petal. No moon, catalyst or '
   'retry is needed.',
   'Put the new Petal Heir and one Petal Sprite back in, check Keep and refuel. Take Petal Dust from the '
   'right. The quest checks the dust without consuming it.'],
  'Mutations',
  {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [4], 'B:11': [4]}}},
  {'type': 'retrieval', 'items': [{'id': 'valiermagic:fairy_dust', 'damage': 4}], 'consume': False},
  [{'type': 'item', 'items': [{'id': 'enhancedlootbags:lootbag', 'damage': 2}]},
   {'type': 'item', 'items': [{'id': 'valiermagic:fairy_dust', 'damage': 4, 'count': 4}]}],
  ['life'],
  True),
 ('commons',
  288,
  0,
  '§c§l',
  'Try Another Pair',
  'Collect any other common cross’s dust. Petal does not count.',
  ['Sylvan + Meadow → Kindle. Sylvan + Rime → Gloaming. Meadow + Rime → Glint.',
   'Meadow + Brine → Mire. Sylvan + Brine → Nocturne. Meadow + Rime → Cairn.',
   'Sylvan + Glint → Argent. Cairn + Glint → Prism.',
   'Select the child above the arrow. Then run the child with a matching Sprite to collect its dust. The '
   'task accepts one listed dust.'],
  'The Species Book',
  {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [9], 'B:11': [9]}}},
  {'type': 'retrieval',
   'items': [{'id': 'valiermagic:fairy_dust', 'damage': 5},
             {'id': 'valiermagic:fairy_dust', 'damage': 6},
             {'id': 'valiermagic:fairy_dust', 'damage': 7},
             {'id': 'valiermagic:fairy_dust', 'damage': 8},
             {'id': 'valiermagic:fairy_dust', 'damage': 9},
             {'id': 'valiermagic:fairy_dust', 'damage': 10},
             {'id': 'valiermagic:fairy_dust', 'damage': 11},
             {'id': 'valiermagic:fairy_dust', 'damage': 12}],
   'consume': False,
   'anyOne': True},
  [{'type': 'xp', 'amount': 5, 'levels': True}],
  ['mutation'],
  False),
 ('art',
  336,
  0,
  '§c§l',
  'The Six Arts',
  'Collect dust from any art fairy.',
  ['Sylvan + Petal → Verdant. Kindle + Cairn → Ember. Glint + Gloaming → Star.',
   'Petal + Nocturne → Vital. Mire + Cairn → Ley. Gloaming + Nocturne → Hedge.',
   'Select the child above the arrow. Then run the child with a matching Sprite to collect its dust. The '
   'task accepts one listed dust.'],
  'Art Fairies',
  {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [15], 'B:11': [15]}}},
  {'type': 'retrieval',
   'items': [{'id': 'valiermagic:fairy_dust', 'damage': 13},
             {'id': 'valiermagic:fairy_dust', 'damage': 14},
             {'id': 'valiermagic:fairy_dust', 'damage': 15},
             {'id': 'valiermagic:fairy_dust', 'damage': 16},
             {'id': 'valiermagic:fairy_dust', 'damage': 17},
             {'id': 'valiermagic:fairy_dust', 'damage': 18}],
   'consume': False,
   'anyOne': True},
  [{'type': 'item', 'items': [{'id': 'enhancedlootbags:lootbag', 'damage': 4}]},
   {'type': 'item', 'items': [{'id': 'dreamcraft:CoinDarkWizard', 'damage': 0, 'count': 15}]}],
  ['commons'],
  True),
 ('high',
  384,
  0,
  '§c§l',
  'The High Fairies',
  'Collect Elder, Rune or Eclipse dust.',
  ['Verdant + Vital → Elder. Ley + Cairn → Rune. Star + Hedge → Eclipse.',
   'Select the child above the arrow. Then run the child with a matching Sprite to collect its dust. The '
   'task accepts one listed dust.'],
  'Mutations',
  {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [21], 'B:11': [21]}}},
  {'type': 'retrieval',
   'items': [{'id': 'valiermagic:fairy_dust', 'damage': 19},
             {'id': 'valiermagic:fairy_dust', 'damage': 20},
             {'id': 'valiermagic:fairy_dust', 'damage': 21}],
   'consume': False,
   'anyOne': True},
  [{'type': 'item', 'items': [{'id': 'enhancedlootbags:lootbag', 'damage': 5}]},
   {'type': 'item', 'items': [{'id': 'dreamcraft:CoinDarkWizard', 'damage': 0, 'count': 25}]}],
  ['art'],
  True),
 ('glamour',
  144,
  96,
  '§c§l',
  'A Fairy for Every Bee',
  'Turn a bee into its fairy.',
  ["Every bee species in the pack has a fairy twin: Forestry's, Extra Bees', Magic Bees' and GregTech's, "
   'Copper and Diamond and Uranium alike.',
   "Craft any bee (a drone, princess or queen) with one Fairy Dust of any kind. It becomes that very bee's "
   'fairy, every gene kept: a drone becomes a Sprite, a princess an Heir, a queen a Sovereign.'],
  'Fairies for Every Bee',
  {'id': 'valiermagic:fairy_dust', 'damage': 0},
  {'type': 'retrieval', 'items': [{'id': 'valiermagic:mirror_fairy', 'damage': 32767}], 'consume': False},
  [{'type': 'item', 'items': [{'id': 'valiermagic:fairy_dust', 'damage': 0, 'count': 8}]},
   {'type': 'xp', 'amount': 3, 'levels': True}],
  ['dust'],
  True),
 ('bee_bower',
  192,
  96,
  '§c§l',
  'A Mirrored Home',
  'Run a pair of bee fairies.',
  ['Pair a mirrored Heir with a mirrored Sprite. Native and mirrored parents cannot cross. A converted queen '
   'already has a mate.',
   'Feed the same magic. You need no flowers, sky or climate setup. The home supplies the climate. Combs and '
   'specialties keep their production rules.',
   'Clear output regularly and process combs as usual.'],
  'Fairies for Every Bee',
  {'id': 'valiermagic:fairy_bower', 'damage': 0},
  {'type': 'checkbox', 'items': []},
  [{'type': 'xp', 'amount': 5, 'levels': True}],
  ['glamour'],
  False),
 ('bee_breed',
  240,
  96,
  '§c§l',
  'Select a Mirrored Cross',
  'Check a mirrored pair in NEI.',
  ['Find a mirrored species in NEI and press R. Convert both parents using Fairy Dust if needed.',
   'Choose the desired result on the target icon. Every paired Sovereign produces that brood. Keep retains '
   'the Heir species.',
   'If no cross appears, check the species and castes. Only registered combinations can be selected.'],
  'Fairies for Every Bee',
  {'id': 'valiermagic:fairy_lens', 'damage': 0},
  {'type': 'checkbox', 'items': []},
  [{'type': 'item', 'items': [{'id': 'enhancedlootbags:lootbag', 'damage': 4}]},
   {'type': 'item', 'items': [{'id': 'dreamcraft:CoinDarkWizard', 'damage': 0, 'count': 15}]}],
  ['bee_bower'],
  False),
 ('nodice',
  192,
  48,
  '§c§l',
  'What Is Guaranteed',
  'Tell the brood apart from production.',
  ['The guaranteed part is species. Every child also has two matching copies of each native trait. Dust, '
   'combs and specialties still have production rolls.',
   'Your current Sovereign controls how many Sprites arrive. Changing the target only changes the next '
   'generation.',
   'If you see only Keep, this pair has no new cross. Use NEI to find a different mate for the next '
   'generation.'],
  "A Sovereign's Life",
  {'id': 'valiermagic:fairy_lens', 'damage': 0},
  {'type': 'checkbox', 'items': []},
  [{'type': 'xp', 'amount': 3, 'levels': True}],
  ['life'],
  False),
 ('climb',
  240,
  48,
  '§c§l',
  'Improve a Line',
  'Compare parent and child with a Lens.',
  ['Higher lifespan, glamour, brood, reach and weather win. A tie improves that trait by one step by '
   'default, up to its cap.',
   'Try two equal parents on Keep. Compare the next generation. For faster breeding a shorter life can be '
   'useful. Long lives give more production cycles.',
   'Changing species takes the new species’ boon and wild traits. These traits never prevent work in the '
   'Bower.'],
  "A Sovereign's Life",
  {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [19], 'B:11': [19]}}},
  {'type': 'checkbox', 'items': []},
  [{'type': 'xp', 'amount': 5, 'levels': True}],
  ['nodice', 'lens'],
  False),
 ('target',
  96,
  0,
  '§c§l',
  'Pick the Brood',
  'Learn the selector before spending a starter line.',
  ['An ice diamond marks an Heir, a sprout marks a Sprite and a gold crown marks a Sovereign. Put a Meadow '
   'Heir in the upper left and a Meadow Sprite below. This uses one Sprite and crowns the Heir. Same species '
   'offers Keep only.',
   'The icon above the arrow shows every child’s species. With different parents, left-click for next and '
   'right-click for previous. The first shown choice also works.',
   'Keep produces the Heir’s species. For two scarce parents, save matching dust for recovery. The machine '
   'remembers its selection if available.'],
  'Mutations',
  {'id': 'valiermagic:fairy', 'damage': 2, 'nbt': {'FaeGenome:10': {'A:11': [1], 'B:11': [1]}}},
  {'type': 'checkbox', 'items': []},
  [{'type': 'xp', 'amount': 3, 'levels': True}],
  ['bower'],
  False),
 ('under',
  336,
  48,
  '§c§l',
  'Four-Jar Infusion',
  'Compare fuel options for a second home.',
  ['Arcane only. Put the Bower at the centre of a 3 by 3 square. Place one aspect jar on each corner at the '
   'same height. Leave the four side spaces clear.',
   'Fill at least one corner with a primal aspect. With no item fuel or adjacent supply, the ring uses one '
   'point per cycle by default. Empty corners still need a jar.',
   'The array is optional. An Electric Bower uses EU alone. All homes breed the same pairs without a block '
   'underneath.'],
  'Powered Bowers',
  {'id': 'valiermagic:fairy_bower_arcane', 'damage': 0},
  {'type': 'checkbox', 'items': []},
  [{'type': 'xp', 'amount': 5, 'levels': True}],
  ['arcane'],
  False),
 ('nei',
  144,
  48,
  '§c§l',
  'Read a Family Tree',
  'Use NEI to plan an Elder line.',
  ['Press R on a desired fairy. Look for the breeding page with an Heir, a Sprite and the result.',
   'Press U on either parent to see other choices. U on a Bower lists native mutations.',
   'Work backwards. Elder needs Verdant and Vital. Both routes start with Petal. Save extra Petal Sprites.'],
  'Mutations',
  {'id': 'valiermagic:fairy', 'damage': 1, 'nbt': {'FaeGenome:10': {'A:11': [16], 'B:11': [16]}}},
  {'type': 'checkbox', 'items': []},
  [{'type': 'item', 'items': [{'id': 'enhancedlootbags:lootbag', 'damage': 3}]},
   {'type': 'item', 'items': [{'id': 'dreamcraft:CoinDarkWizard', 'damage': 0, 'count': 10}]}],
  ['target'],
  False),
 ('arcane',
  288,
  48,
  '§c§l',
  'The Arcane Fairy Bower',
  'Craft the Arcane upgrade.',
  ['Upgrade a Fairy Bower with thaumium and Balanced Shards. Balanced Shards are a crafting ingredient. Use '
   'primal shards for fuel.',
   'To run on essentia, let item charges finish and empty the fuel slot. Put a jar with at least two of one '
   'primal touching a face.',
   'Each cycle normally draws two from one jar. Keep at least one jar able to supply the full cost.'],
  'Powered Bowers',
  {'id': 'valiermagic:fairy_bower_arcane', 'damage': 0},
  {'type': 'crafting', 'items': [{'id': 'valiermagic:fairy_bower_arcane', 'damage': 0}]},
  [{'type': 'item', 'items': [{'id': 'enhancedlootbags:lootbag', 'damage': 3}]},
   {'type': 'item', 'items': [{'id': 'dreamcraft:CoinDarkWizard', 'damage': 0, 'count': 15}]}],
  ['mutation'],
  False),
 ('electric',
  288,
  96,
  '§b§l',
  'The Electric Fairy Bower',
  'Craft the MV upgrade.',
  ['Use NEI for the MV hull, circuit, cable and plates. Feed the unit from an MV line, up to 128 V by '
   'default.',
   'The buffer pays a cycle at a time at a nominal 64 EU/t. Hover the power lamp to check charge. This model '
   'has no item fuel slot.'],
  'Powered Bowers',
  {'id': 'valiermagic:fairy_bower_electric', 'damage': 0},
  {'type': 'crafting', 'items': [{'id': 'valiermagic:fairy_bower_electric', 'damage': 0}]},
  [{'type': 'item', 'items': [{'id': 'enhancedlootbags:lootbag', 'damage': 4}]},
   {'type': 'item', 'items': [{'id': 'dreamcraft:CoinDarkWizard', 'damage': 0, 'count': 20}]}],
  ['mutation'],
  False)]


# why a lesson is worth doing, and what to look at when it goes wrong
WHY = {
    "fairies": ("Fairies make dust, and dust feeds magic, repairs lost lines and turns bees into fairies. A Bower does it alone while you build.", None),
    "net": ("A net is the cheap way to more parents, at any age.", None),
    "wild": ("Fresh blood costs nothing out there. The starter pairs are enough, so this is for the fun of it.",
        "None about: wait a little in open land, away from water, and try again at dusk."),
    "hollows": ("One stump is a whole pair without any chasing.",
        "Nothing found: look on the surface in untouched land, not in caves."),
    "bower": ("Everything after this happens in it: dust, children, new species.",
        "The recipe does not show: search NEI for Fairy Bower and press R."),
    "target": ("You choose the children, so no brood is ever wasted on chance.",
        "Only Keep on offer: both parents are one species, or that pair has no cross."),
    "dust": ("Dust is what you are here for, and it brings back a species you ran out of.",
        "The bar stands still: the fuel slot is empty, or the nine right slots are full."),
    "life": ("The children are worth more than the dust: they carry the line on.",
        "The brood does not come out: it is safe inside. Make room on the right."),
    "lens": ("A long life, a big brood and quick wings differ from fairy to fairy. Without a Lens you guess.",
        "It reads nothing: it is out of glimmer. Give it glowstone dust or redstone."),
    "mutation": ("Petal is the first species that no biome gives you, and Verdant and Vital both start from it.",
        "The child is not Petal: the target stood on Keep when life ended. Set it again on the next pair."),
    "commons": ("Each species has its own dust, and the high ones need several of these as parents.", 
        "No such choice above the arrow: check that you have the two parents named in that line."),
    "art": ("Each art has a fairy, and its dust serves that art's recipes.",
        "A parent is missing: go back one step and keep two Sprites of every species you make."),
    "high": ("These are the top of the native family. Their dust is the rarest.",
        "Short of parents: breed each side once on Keep first, so that you never spend the last pair."),
    "nei": ("A long line is only easy when you can see all of it. NEI knows every cross.",
        "No breeding page: point at the fairy itself, not at its dust."),
    "climb": ("Better parents mean more dust, more Sprites and shorter waits.",
        "Nothing got better: that trait is at its cap, or the target changed the species."),
    "nodice": ("It saves you from breeding again for something that was never a matter of luck.", None),
    "arcane": ("It runs from a jar on its own, so you need not refill it by hand.",
        "It will not drink: item fuel is used first, and the jar needs the full cost of one primal aspect."),
    "under": ("It halves the essentia of a cycle. Worth the four jars on a home that never rests.",
        "It still draws two: a corner is empty, too high or too low, or another jar touches a face."),
    "electric": ("One cable and it never asks for fuel again.",
        "The lamp is dark: the cable gives nothing, or more than 128 V. It takes power from any side, but only at MV or below."),
    "glamour": ("Any bee can then live in a Bower, with no flowers and no weather to care about.",
        "The grid gives nothing: use one bee and one dust, and nothing else."),
    "bee_bower": ("Bee combs without an apiary's demands.",
        "The two do not pair: one is native and the other mirrored, or both are the same caste."),
    "bee_breed": ("The bee crosses you know, without the odds.",
        "The cross is not offered: NEI shows which two species make it."),
}


def describe(goal, steps, codex, why):
    lines = ["§eGoal:§r " + goal, "", "§eWhy:§r " + why[0], ""]
    lines += ["%d. %s" % (i + 1, s) for i, s in enumerate(steps)]
    if why[1]:
        lines += ["", "§eIf it goes wrong:§r " + why[1]]
    lines += ["", "§9Codex:§r Fairies tab, " + codex]
    return "\n".join(lines)


quests = []
for key, x, y, colour, name, goal, steps, codex, icon, task, rewards, req, main in Q:
    quests.append({
        "key": "fae." + key,
        "name": colour + name,
        "desc": describe(goal, steps, codex, WHY[key]),
        "icon": dict(icon),
        "x": x,
        "y": y,
        "requires": ["fae." + r for r in req],
        "tasks": [task],
        "rewards": rewards,
        "main": main,
        "visibility": "NORMAL" if main or not req else "CHAIN",
    })

keys = {q["key"] for q in quests}
assert len(keys) == len(quests), "duplicate keys"
assert all(r in keys for q in quests for r in q["requires"]), "a quest needs one that isn't here"
assert all(SP[k] < 22 for k in SP) and len(SP) == 22
path = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "quests", "fae.json")
with open(path, "w", encoding="utf-8", newline="\n") as f:
    json.dump({"line": "valiermagic_fae", "quests": quests}, f, indent=2, ensure_ascii=False)
    f.write("\n")
print(len(quests), "quests ->", path)
