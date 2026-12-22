"""Writes quests/fae.json: the fairies' learning quest line ("Valier Magic: Fairies", 1.8.1; the user, 20 Dec 2026:
"fairies should have a guide and quests on how to do them, a learning quest line").

Four rows, left to right: finding fairies (net, wild fairies, hollows), keeping them (the Bower, dust, the Lens, a
Sovereign's life), breeding (a first mutation, the art fairies, the high fairies), and fairies for every bee (glamour,
a bee fairy at work, breeding bees as fairies). Each quest is a one-line goal, two to four short steps and the Codex
entry to read (Fairies tab). Tasks check real things: crafting for the tools, retrieval of fairies or of a species'
dust (the dust's damage is the species' index, so a dust proves the breeding), checkbox only for read-this quests.
Keys never change, so players keep their progress.

    python -I tools/gen_quests_fae.py
"""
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
Q = [
    # ---- finding fairies
    ("fairies", 0, 0, START, "Fairies", "Learn what fairies are and where this line leads.",
     ["Fairies are the small folk of the Overworld's woods, plains, snows and shores. Each kind leaves its own "
      "Fairy Dust, and every bee in the pack has a fairy twin that makes that bee's combs.",
      "A fairy is a §6Sovereign§r (the one who works), an §6Heir§r (a Sovereign to be) or a §6Sprite§r (a mate "
      "for an Heir), just as bees are queens, princesses and drones.",
      "This line walks you from your first catch to a Bower full of Copper or Diamond fairies. Your Valier Codex "
      "has a Fairies tab that says it all at more length; it fills in as you go."],
     "Fairies", item("fairy", HEIR), checkbox(), [coins(5), xp(2)], [], True),
    ("net", 48, 0, START, "The Fairy Net", "Make the net that catches fairies.",
     ["Craft a Fairy Net: four string in a square, on a stick.",
      "It works at any age: you need nothing else to start."],
     "Wild Fairies", item("fairy_net"), crafting(item("fairy_net")), [xp(2)], ["fairies"], False),
    ("wild", 96, 0, START, "Catch a Fairy", "Catch a wild fairy.",
     ["Wild fairies come out in the Overworld near you: a small group now and then, 10 to 28 blocks off, hovering "
      "just over open ground (never over water).",
      "Where you are says which kind: forests Sylvan, plains Meadow, snow Rime, shores Brine; dark woods, swamps, "
      "hot lands, hills, jungles, sand and peaks have their own.",
      "Day kinds come out by day, the others at dusk or night; fair-weather kinds stay in when it rains. A fairy "
      "fades after a few minutes, or once you go far.",
      "Right-click one with the net. It becomes an Heir or a Sprite in your bag. Hitting it only scares it off."],
     "Wild Fairies", item("fairy_net"), retrieval(item("fairy", HEIR), item("fairy", SPRITE), any_one=True),
     [xp(3)], ["net"], False),
    ("hollows", 96, 48, START, "Fairy Hollows", "Find fairies at home.",
     ["Fairy Hollows are old stumps on the surface, about one chunk in thirty, in the same lands as the wild "
      "fairies.",
      "Break one to free an Heir and one to three Sprites of its kind. Fortune frees more Sprites.",
      "An Heir and a Sprite are all you need for a Bower: one hollow is a full start."],
     "Fairy Hollows", item("fairy_hollow"), retrieval(item("fairy", HEIR)), [xp(3)], ["net"], False),
    # ---- keeping them
    ("bower", 144, 0, STEAM, "The Fairy Bower", "Build a home for a Sovereign.",
     ["You need §6Dawnstone§r, the Embers art's first alloy: the Mixer Centrifuge makes it from molten copper and "
      "gold (see the Valier Magic line).",
      "Craft the Bower: logs and leaves round two bronze ingots, a Dawnstone ingot and a plank.",
      "Put an Heir in the upper-left slot and a Sprite below it: the Heir is crowned a Sovereign and starts to "
      "work. The Bower never ticks, so build as many as you like."],
     "The Fairy Bower", item("fairy_bower"), crafting(item("fairy_bower")), [bag(2), coins(10)],
     ["wild", "hollows"], True),
    ("dust", 192, 0, STEAM, "Fairy Dust", "Collect your first Fairy Dust.",
     ["A working Sovereign leaves its kind's dust every cycle, about 27 seconds, into the Bower's nine output "
      "slots. Pipes may take it out from any side.",
      "The lamps on the left show what it needs: a land it likes, its fancy (a plant) within four blocks, its "
      "hours, its weather and room for its dust. A dark lamp means it waits, and it doesn't age while it waits.",
      "Each dust crafts into something simple (the tooltip says what), and a GregTech centrifuge spins it apart."],
     "Fairy Dust", item("fairy_dust", SP["sylvan"]),
     retrieval(item("fairy_dust", ANY)), [xp(3)], ["bower"], False),
    ("lens", 240, 0, STEAM, "The Fairy Lens", "Read a fairy's traits.",
     ["Craft a Fairy Lens: a Dawnstone nugget over bronze and a glass pane, on a stick.",
      "Use it in the air to read every fairy you carry: their ten traits then show on hover. Use it on a Bower to "
      "read its Sovereign.",
      "It runs on glimmer: refill it with glowstone dust or redstone (sneak-use it, or craft them together)."],
     "The Fairy Lens", item("fairy_lens"), crafting(item("fairy_lens")), [xp(3)], ["bower"], False),
    ("life", 240, 48, STEAM, "A Sovereign's Life", "See a Sovereign through to its young.",
     ["A Sovereign works for its lifespan's cycles. At its end it leaves an Heir and its brood of Sprites, if the "
      "output has room for them all.",
      "There are no dice: every young fairy of a brood is the same. Lifespan, glamour (more dust), brood, reach "
      "and weather come from the better parent, and one step better when both parents are the same.",
      "Haunt, hours, boon and fancy come from the Sovereign. Crown the young Heir with its own Sprites and each "
      "generation climbs a step, up to the best."],
     "A Sovereign's Life", item("fairy", SOVEREIGN), checkbox(), [xp(3)], ["dust"], False),
    # ---- breeding
    ("mutation", 288, 0, STEAM, "A New Kind", "Breed your first new kind of fairy: a Petal fairy.",
     ["Two kinds may give a third. Crown a Sylvan Heir with a Meadow Sprite (or the other way): the target icon "
      "above the Bower's arrow shows what the brood will be. Click it to choose Petal.",
      "Petal needs a plains or meadow land: the bar under the icon is green when the Bower stands in one.",
      "When the Sovereign's life ends, the whole brood is Petal. Crown a Petal Heir and collect its pink dust."],
     "Mutations", dust("petal"), retrieval(dust("petal")), [bag(2), gift(dust("petal", 4))], ["life", "lens"], True),
    ("commons", 336, 0, STEAM, "The Common Kinds", "Breed the other common kinds.",
     ["From the ordinary four: Sylvan and Rime give Gloaming at twilight; Sylvan and Brine give Nocturne at night; "
      "Meadow and Brine give Mire in a swamp; Meadow and Rime give Glint at night and Cairn in the hills.",
      "Sylvan and Meadow give Kindle in hot land; Sylvan and Glint give Argent at twilight; Cairn and Glint give "
      "Prism under a full moon.",
      "Where a pair gives two kinds, pick the one you want on the Bower's target icon. Any one of them will do for "
      "this quest; the Codex's Species Book has a page for each kind."],
     "The Species Book", dust("glint"),
     retrieval(*[dust(k) for k in ("gloaming", "nocturne", "mire", "glint", "kindle", "argent", "prism", "cairn")],
               any_one=True), [xp(5)], ["mutation"], False),
    ("art", 384, 0, STEAM, "The Art Fairies", "Breed an art fairy.",
     ["Art fairies are bred under the arts' own conditions: Sylvan and Petal give Verdant with an Enchanting "
      "Table within 12 blocks; Kindle and Cairn give Ember in hot land.",
      "Glint and Gloaming give Star at night with the Lucerna constellation up; Petal and Nocturne give Vital "
      "under a full moon; Gloaming and Nocturne give Hedge under a new moon; Mire and Cairn give Ley in a "
      "magical land.",
      "Their dust is richer: ember shards, glowstone, redstone, glistering melon."],
     "Art Fairies", dust("star"), retrieval(*[dust(k) for k in ART], any_one=True), [bag(4), coins(15)],
     ["commons"], True),
    ("high", 432, 0, STEAM, "The High Fairies", "Breed a high fairy.",
     ["Verdant and Vital give Elder with a Beacon near; Ley and Cairn give Rune in the hills; Star and Hedge give "
      "Eclipse under a new moon.",
      "Their dust crafts into bottles of enchanting, lapis and ender pearls."],
     "Mutations", dust("eclipse"), retrieval(*[dust(k) for k in HIGH], any_one=True), [bag(5), coins(25)],
     ["art"], True),
    # ---- fairies for every bee
    ("glamour", 192, 96, STEAM, "A Fairy for Every Bee", "Turn a bee into its fairy.",
     ["Every bee species in the pack has a fairy twin: Forestry's, Extra Bees', Magic Bees' and GregTech's, "
      "Copper and Diamond and Uranium alike.",
      "Craft any bee (a drone, princess or queen) with one Fairy Dust of any kind. It becomes that very bee's "
      "fairy, every gene kept: a drone becomes a Sprite, a princess an Heir, a queen a Sovereign."],
     "Fairies for Every Bee", dust("sylvan"), retrieval(item("mirror_fairy", ANY)),
     [gift(dust("sylvan", 8)), xp(3)], ["dust"], True),
    ("bee_bower", 240, 96, STEAM, "A Bee Fairy at Work", "Put a bee fairy to work in a Bower.",
     ["Crown a bee fairy's Heir with a Sprite in a Fairy Bower. The Sovereign gives its bee's own combs and "
      "specialties every cycle, more than an Apiary does, with no frames and no machine ticking.",
      "It keeps its bee's needs: climate, flowers, light, sky, rain, and any block below it. A dark lamp says "
      "which is missing; WAILA gives the bee's own words.",
      "Process the combs as you would a bee's."],
     "Fairies for Every Bee", item("fairy_bower"), checkbox(), [xp(5)], ["glamour", "bower"], False),
    ("bee_breed", 288, 96, STEAM, "Breeding Bees as Fairies", "Find any bee's fairy route in NEI.",
     ["Bee fairies mutate as their bees do, under the bee's own conditions, but with no dice: pick the target on "
      "the Bower's icon, and when its conditions hold the whole brood is that bee.",
      "Traits follow the fairy rule: the better parent, one step better when both are the same.",
      "In NEI, press R on a comb to see which fairies make it, and U on a fairy or a bee to see its produce and "
      "its breeding."],
     "Fairies for Every Bee", item("fairy_lens"), checkbox(), [bag(4), coins(15)], ["bee_bower"], False),
    # ---- breeding with no dice (1.9, like CropsNH; the user, 22 Dec: "the fairy quest line need to cover
    # deterministic breeding")
    ("nodice", 240, 144, STEAM, "No Dice", "Learn how a brood is decided.",
     ["Fairy breeding has no luck in it. When a Sovereign's life ends, every young of its brood is the same fairy, "
      "with both copies of every trait alike: nothing is hidden, and the Lens shows it all.",
      "Its kind: the Bower's target when that mutation's condition holds, else the Sovereign's own kind.",
      "Lifespan, glamour, brood, reach and weather: the better of the two parents. Haunt, hours, boon and fancy: "
      "the Sovereign's (or the new kind's own, after a mutation)."],
     "A Sovereign's Life", item("fairy_lens"), checkbox(), [xp(3)], ["life"], False),
    ("climb", 288, 144, STEAM, "Climbing a Step", "Breed a fairy up to its best.",
     ["When both parents share a trait's value, the young get it one step better: lifespan, glamour, brood, reach "
      "and weather all climb this way, up to the best.",
      "So crown the young Heir with one of its own Sprites: each generation is a step up, every time.",
      "Breed in a better fairy of the same kind and the young take the better value at once."],
     "A Sovereign's Life", item("fairy", HEIR), checkbox(), [xp(5)], ["nodice"], False),
    ("target", 336, 144, STEAM, "The Target", "Choose what a pair breeds.",
     ["The icon above the Bower's arrow is its target: every kind this pair can give, then the Sovereign's own "
      "(keep). Left-click it for the next, right-click for the one before.",
      "The bar under it is green while the target's condition holds, red while it doesn't, grey for keep. Hover "
      "it to read the condition.",
      "Choose keep to breed a kind on without mutating it. Bee fairies' Bowers have the same target."],
     "Mutations", item("fairy_bower"), checkbox(), [xp(3)], ["mutation"], False),
    ("under", 384, 144, STEAM, "Blocks Under a Powered Bower", "Mutate in a powered Bower.",
     ["A powered Bower ignores the land, the hours and the weather, so a mutation needs one block directly under "
      "it instead, as a crop does in CropsNH.",
      "Wildwood: a log. Meadow: grass. Fen: clay. Ember: netherrack. Frost: packed ice. Coast: sand. Highland: "
      "stone bricks. Arcane: a lapis block. Day: glowstone. Night: obsidian. Twilight: a redstone lamp.",
      "Full moon: a quartz block. New moon: a coal block. A constellation: a Rock Crystal block. A grove: a "
      "bookshelf. A heart: a Beacon.",
      "Bee fairies: the bee's own block if it asks for one, else a block for its climate or biome (NEI shows it)."],
     "Powered Bowers", item("fairy_bower_electric"), checkbox(), [xp(5)], ["arcane", "electric"], False),
    ("nei", 432, 144, STEAM, "Breeding in NEI", "Find any breeding route in NEI.",
     ["Press R on a fairy to see the pairs that breed it: the condition, and the block under a powered Bower.",
      "Press U on a fairy for what it can parent, U on a Fairy Bower for every mutation, and U on a block "
      "(glowstone, obsidian, grass...) for the mutations it unlocks under a powered Bower.",
      "Bee fairies show the same in NEI's Fairy Bower breeding pages."],
     "Mutations", item("fairy_bower"), checkbox(), [bag(3), coins(10)], ["target"], False),
    # ---- powered Bowers (1.9)
    ("arcane", 288, 48, STEAM, "The Arcane Fairy Bower", "Build a Bower that runs on primal magic.",
     ["Craft the Arcane Fairy Bower: a Fairy Bower with four thaumium ingots and four Balanced Shards round it.",
      "It ignores a fairy's wants (land, fancy, hours, weather) and burns one primal shard (Aer, Terra, Ignis, "
      "Aqua, Ordo or Perditio) every eight cycles, or two primal essentia a cycle from jars touching it.",
      "A mutation in it needs one block under the Bower instead of its condition: the target's tooltip and NEI "
      "say which (grass for a meadow, glowstone by day, a bookshelf for a grove...)."],
     "Powered Bowers", item("fairy_bower_arcane"), crafting(item("fairy_bower_arcane")), [bag(3), coins(15)],
     ["mutation"], False),
    ("electric", 336, 48, MV, "The Electric Fairy Bower", "Build a Bower that runs on EU.",
     ["Craft the Electric Fairy Bower: a Fairy Bower with aluminium plates, a good circuit, annealed copper cable "
      "and an MV machine hull.",
      "It takes 64 EU/t (MV, up to 128 V) while it works and ignores every want of its fairy, bee fairies' "
      "climate, flowers and sky too.",
      "As in the Arcane Bower, a mutation needs its block under the Bower; a bee mutation that asks for a block "
      "keeps its own."],
     "Powered Bowers", item("fairy_bower_electric"), crafting(item("fairy_bower_electric")), [bag(4), coins(20)],
     ["mutation"], False),
]


def describe(goal, steps, codex):
    lines = ["§eGoal:§r " + goal, ""]
    lines += ["%d. %s" % (i + 1, s) for i, s in enumerate(steps)]
    lines += ["", "§9Codex:§r Fairies tab, " + codex]
    return "\n".join(lines)


quests = []
for key, x, y, colour, name, goal, steps, codex, icon, task, rewards, req, main in Q:
    quests.append({
        "key": "fae." + key,
        "name": colour + name,
        "desc": describe(goal, steps, codex),
        "icon": {"id": icon["id"], "damage": icon["damage"]},
        "x": x,
        "y": y,
        "requires": ["fae." + r for r in req],
        "tasks": [task],
        "rewards": rewards,
        "main": main,
        "visibility": "NORMAL" if main or not req else "CHAIN",
    })
    if key in ("bower", "under"):
        quests[-1]["questLogic"] = "OR"  # bower: a caught fairy or a hollow's; under: either powered Bower

keys = {q["key"] for q in quests}
assert len(keys) == len(quests), "duplicate keys"
assert all(r in keys for q in quests for r in q["requires"]), "a quest needs one that isn't here"
assert all(SP[k] < 22 for k in SP) and len(SP) == 22
path = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "quests", "fae.json")
with open(path, "w", encoding="utf-8", newline="\n") as f:
    json.dump({"line": "valiermagic_fae", "quests": quests}, f, indent=2, ensure_ascii=False)
    f.write("\n")
print(len(quests), "quests ->", path)
