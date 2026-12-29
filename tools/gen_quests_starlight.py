"""Writes quests/starlight.json: Valier Sorcery's quest chapter ("Starlight") in the Valier Magic quest line, in the
spec of quests/README.md (Valier Embers' tools/build_quests.py builds it into BetterQuesting files).

The chapter teaches the art step by step (valier-magic-wiki-spec.md, "Teaching quests"): each quest is a one-line goal,
two to four short steps, then the codex entry and the wiki page to read. One column per GT age, LV to UXV (the last
tier); Starlight rows in y 250-450. Each age's first quest needs GTNH's own tier quest and the age before it, and
gives that age's GTNH loot bag and Dark Wizard coins. Tasks check real actions: crafting for crafting-grid recipes,
retrieval for things found, built on the altars or made in GT machines, checkbox only for read-this quests. Keys stay
the same where a quest stays, so players keep their progress.

Run from anywhere: python -I tools/gen_quests_starlight.py
"""
import json
import os

# x of each age's column (24 px grid, 48 px between quests), name colour per tier, GTNH's tier quest, and the age's
# first-quest reward as GTNH gives it for that tier: (lootbag tier, bags) and (coin, count). GTNH's tier loot bags
# (config/EnhancedLootBags/LootBags.xml): LV 4, MV 5, HV 6, EV 7, IV 8, LuV 41, ZPM 42, UV 43, UHV 44, none above, so
# UEV to UXV give more UHV bags. Coins: the Dark Wizard line (the magic coins), on the steps GTNH's own tier quests use
# for Technician coins (I at LV-MV, II at HV-IV, III at LuV-ZPM, IV from UV).
AGES = {
    "lv": (216, "§2§l", 88, (4, 1), ("dreamcraft:CoinDarkWizard", 10)),
    "mv": (408, "§6§l", 1148, (5, 1), ("dreamcraft:CoinDarkWizard", 15)),
    "hv": (600, "§5§l", 160, (6, 1), ("dreamcraft:CoinDarkWizardI", 5)),
    "ev": (792, "§1§l", 176, (7, 1), ("dreamcraft:CoinDarkWizardII", 2)),
    "iv": (984, "§9§l", 213, (8, 1), ("dreamcraft:CoinDarkWizardII", 5)),
    "luv": (1176, "§d§l", 1493, (41, 2), ("dreamcraft:CoinDarkWizardIII", 1)),
    "zpm": (1368, "§c§l", 2610, (42, 2), ("dreamcraft:CoinDarkWizardIII", 3)),
    "uv": (1560, "§3§l", 2613, (43, 2), ("dreamcraft:CoinDarkWizardIV", 1)),
    "uhv": (1752, "§4§l", None, (44, 2), ("dreamcraft:CoinDarkWizardIV", 2)),
    "uev": (1944, "§a§l", None, (44, 3), ("dreamcraft:CoinDarkWizardIV", 3)),
    "uiv": (2136, "§2§l", None, (44, 3), ("dreamcraft:CoinDarkWizardIV", 4)),
    "umv": (2328, "§e§l", None, (44, 4), ("dreamcraft:CoinDarkWizardIV", 5)),
    "uxv": (2520, "§b§l", None, (44, 5), ("dreamcraft:CoinDarkWizardIV", 8)),
}
ROWS = [264, 300, 336, 372, 408, 444]
M = "valiermagic:"


def item(name, damage=0, count=1, ore=None):
    i = {"id": M + name, "damage": damage, "count": count}
    if ore:
        i["ore"] = ore
    return i


def crafting(*items):
    return {"type": "crafting", "items": list(items)}


def retrieval(*items, any_one=False):
    t = {"type": "retrieval", "items": list(items), "consume": False}
    if any_one:
        t["anyOne"] = True
    return t


def checkbox():
    return {"type": "checkbox", "items": []}


STARMETAL_INGOT = {"id": "bartworks:gt.bwMetaGeneratedingot", "damage": 31740, "count": 4, "ore": "ingotStarmetal"}
ANY_GEM = [item("gem_" + c, 3) for c in ("aevitas", "armara", "discidia", "evorsio", "vicio")]

# key, age, row, name, goal, steps, codex entry, wiki page, icon, task, extra rewards, requires
Q = [
    # ---- LV
    ("discovery", "lv", 0, "Discovery", "Open the Valier Codex on its Starlight tab.",
     ["Craft an Astral Tome: a book and an aquamarine.",
      "Right-click it. The codex opens on the Starlight tab: gold research is known, blue can be learned next.",
      "Research is learned by doing. Keep the codex at hand and watch it fill in."],
     "Discovery", "Your first starlight", item("astral_tome"), crafting(item("astral_tome")),
     [item("constellation_paper", 0)], []),
    ("wand", "lv", 1, "The Resonating Wand", "Craft the wand that finds crystal and good ground.",
     ["Craft a Resonating Wand: steel rods, aquamarine and an ender pearl.",
      "Hold it: Rock Crystal ore within 24 blocks shows through the rock.",
      "On a clear night, right-click under the open sky: the motes show how strongly starlight falls here."],
     "The Resonating Wand", "Starlight and the night sky", item("resonating_wand"),
     crafting(item("resonating_wand")), [], ["discovery"]),
    ("crystals", "lv", 2, "Crystal and Aquamarine", "Find the first stones of the art.",
     ["Aquamarine: in sand next to water, at y 48 to 66.",
      "Rock Crystal: deep in solid rock (stone or deepslate), at y 5 to 16, sealed away from caves. Follow the wand's glow.",
      "Every crystal is different: size, purity and cut. Crystals don't stack."],
     "Crystal and Aquamarine", "Rock Crystal, Aquamarine and Marble", item("rock_crystal"),
     retrieval(item("rock_crystal"), item("sorcery_component", 0, ore="gemAquamarine")), [], ["wand"]),
    ("table", "lv", 3, "The Luminous Crafting Table", "Build the first altar under the open sky.",
     ["Craft it: a crafting table, a rock crystal, aquamarine, steel plates, marble bricks and an LV circuit.",
      "Place it where the wand shows strong starlight, under the open sky. Higher ground helps.",
      "At night it fills with starlight, up to 1,000. WAILA shows how much it holds."],
     "The Luminous Crafting Table", "Luminous Crafting Table", item("luminous_table"),
     crafting(item("luminous_table")), [item("sorcery_component", 2, 4)], ["crystals"]),
    ("starlit_crystal", "lv", 4, "Crafting by Starlight", "Craft your first recipe by starlight: a Starlit Crystal.",
     ["Lay a Rock Crystal in the table's grid as NEI's Luminous Crafting Table page shows.",
      "Once the table holds the recipe's starlight it crafts over time into the output slot.",
      "The table remembers the pattern: pipes can refill the cells crafting empties."],
     "Crafting by Starlight", "Luminous Crafting Table", item("starlit_crystal", 1),
     retrieval(item("starlit_crystal", 1)), [], ["table"]),
    ("generator1", "lv", 5, "Starlight Generator", "Turn starlight into GregTech power.",
     ["Build a Starlight Generator Mk I under the open sky.",
      "It gathers twice what a table does and pays 64 EU per starlight, at most 32 EU/t (one amp of LV).",
      "Put a machine or a cable beside it. It works at night: bank power for the day."],
     "Starlight Generator", "Starlight Generators (Mk I to Mk XIII)", item("starlight_generator", 0),
     retrieval(item("starlight_generator", 0)), [], ["table"]),
    # ---- MV
    ("lightwell", "mv", 0, "The Lightwell", "Make liquid starlight.",
     ["Build a Lightwell under the open sky and give it a catalyst: a Rock Crystal or an Aquamarine.",
      "Starlight turns the catalyst's charge into liquid starlight, 20 mB per starlight, into an 8,000 mB tank.",
      "Take the fluid from any side with pipes or a bucket."],
     "The Lightwell", "Lightwell and liquid starlight", item("lightwell"), retrieval(item("lightwell")), [],
     ["table"]),
    ("starmetal", "mv", 1, "Starmetal", "Make star-touched iron.",
     ["Bathe iron dust in liquid starlight in a chemical bath: Starmetal dust.",
      "Smelt the dust in an MV electric blast furnace (1,800 K): Starmetal ingots."],
     "Starmetal", "Starmetal", item("starlight_generator", 1), retrieval(STARMETAL_INGOT), [], ["lightwell"]),
    ("looking_glass", "mv", 2, "The Looking Glass", "Learn your first constellation.",
     ["Craft a Looking Glass: a glass lens and an aquamarine eyepiece in Starmetal.",
      "On a clear night, hold it up to the open sky for a moment: you learn one of tonight's constellations.",
      "Look again on other nights. The five great ones are up every night; others come and go."],
     "The Looking Glass", "Constellations", item("looking_glass"), crafting(item("looking_glass")),
     [item("constellation_paper", 5)], ["starmetal"]),
    ("altar", "mv", 3, "The Starlight Crafting Altar", "Raise the table to the second altar.",
     ["Build a Starlight Crafting Altar: four times the table's starlight (4,000) and twice its gathering.",
      "It makes every table recipe and its own: NEI's Starlight Crafting Altar page lists them."],
     "The Starlight Crafting Altar", "Starlight Crafting Altar", item("starlight_altar"),
     retrieval(item("starlight_altar")), [], ["starmetal"]),
    ("ember_lens", "mv", 4, "The Ember-charged Lens", "Let the forge feed the sky.",
     ["Make an Ember-charged lens on the altar and set it above a table or generator.",
      "Feed it ember from an emitter (the Ember art): x2 starlight at night, and a little by day.",
      "Without ember it still works as a Dawnstone lens (x1.25)."],
     "The Ember-charged Lens", "Lenses", item("starlight_lens", 1), retrieval(item("starlight_lens", 1)), [],
     ["altar"]),
    # ---- HV
    ("attunement", "hv", 0, "The Attunement Altar", "Build the altar where the forge and the sky meet.",
     ["Build an Attunement Altar under the open night sky.",
      "Feed it ember from an emitter: it needs 4,000 ember and 2,000 starlight for each attunement.",
      "Next: a Resonant crystal to lay on it."],
     "The Attunement Altar", "Attunement Altar and Astral Nexus", item("attunement_altar", 0),
     retrieval(item("attunement_altar", 0)), [], ["altar"]),
    ("resonant", "hv", 1, "Resonant Crystals", "Raise a crystal the constellations will answer to.",
     ["Engrave a Starmetal lens in an HV laser engraver.",
      "On the Starlight Crafting Altar, a tier-2 Starlit Crystal under the Starmetal lens, in stainless steel and "
      "Duskmetal with advanced circuits, becomes a Resonant (tier 3) crystal.",
      "The altar keeps the crystal's size, purity and cut: they carry into the gem."],
     "Resonant Crystals", "Rock Crystal, Aquamarine and Marble", item("starlit_crystal", 3),
     retrieval(item("starlit_crystal", 3)), [], ["attunement"]),
    ("gem", "hv", 2, "A Constellation Gem", "Attune your first gem.",
     ["Lay the Resonant crystal on the Attunement Altar at night. It turns to a constellation you know in tonight's "
      "sky; sneak-right-click with an empty hand to choose another.",
      "A minute later the gem is ready. Keep the altar fed with ember or it slips back.",
      "Socket the gem at the Socketing Table. Each constellation has its own gift."],
     "Constellation Gems", "Constellation gems", item("gem_armara", 3), retrieval(*ANY_GEM, any_one=True), [],
     ["resonant"]),
    ("ritual", "hv", 3, "Rituals", "Let a constellation work the land.",
     ["Build a Ritual Pedestal under the open sky and set a gem on it.",
      "It works its ritual once a second for 2 starlight: Growth, Harvest, the Furnace, the Quarry and more.",
      "Feed it ember to double its reach. Put a chest beside it for what it gathers."],
     "Rituals", "Ritual Pedestal and rituals", item("ritual_pedestal"), retrieval(item("ritual_pedestal")), [],
     ["gem"]),
    ("part_attunement", "hv", 4, "Attuned Parts", "Lay a constellation into a forged tool part.",
     ["Lay a forged head, binding or handle on the Attunement Altar instead of a crystal.",
      "It takes the altar's constellation as a trait that acts like that gem, at level 4.",
      "A head holds one such trait, a binding two. Assemble the tool at the Dawnstone Anvil."],
     "Attuned Parts", "Part infusion: attuned and starlit tool parts", item("attunement_altar", 0), checkbox(), [],
     ["gem"]),
    # ---- EV
    ("celestial_altar", "ev", 0, "The Celestial Crafting Altar", "Raise the third altar inside its pillars.",
     ["Build the Celestial Crafting Altar.",
      "At each corner, two blocks out, stack two Marble Pillars and cap them with a block of Starmetal.",
      "Inside its pillars it holds 16,000 starlight and gathers four times what a table does."],
     "The Celestial Crafting Altar", "Celestial Crafting Altar", item("celestial_altar"),
     retrieval(item("celestial_altar")), [], ["ritual"]),
    ("generator4", "ev", 1, "Starlight Generator Mk IV", "Build the EV generator.",
     ["Make the Mk IV from the Mk III with an EV hull, data circuits, titanium and two Starmetal lenses.",
      "It sends 2,048 V at one amp and gathers twenty times the Mk I's sky."],
     "Starlight Generator Mk IV", "Starlight Generators (Mk I to Mk XIII)", item("starlight_generator", 3),
     retrieval(item("starlight_generator", 3)), [], ["celestial_altar"]),
    # ---- IV
    ("network", "iv", 0, "The Starlight Network", "Bring starlight indoors.",
     ["Put a Starlight Collector on your roof, under the open sky: it gathers 100 times a table.",
      "Once a second it shares with every starlight user within 8 blocks, even under a roof.",
      "Relays pass it on, 8 blocks at a time. The light flows one way: sky, relays, work."],
     "The Starlight Network", "Starlight Network: Collector, Relay, Celestial Array", item("starlight_node", 0),
     retrieval(item("starlight_node", 0)), [], ["celestial_altar"]),
    # ---- LuV
    ("pool", "luv", 0, "The Crystal Growth Pool", "Grow a crystal past what the ground allows.",
     ["Build a Crystal Growth Pool and fill it with liquid starlight.",
      "Lay in a crystal or a gem: each minute it drinks 250 mB and grows, twice as fast under the night sky.",
      "It grows to size 800, twice the ground's: a full-grown gem is two and a half times as strong."],
     "The Crystal Growth Pool", "Crystal Growth Pool", item("luv_machine", 0), retrieval(item("luv_machine", 0)),
     [], ["network"]),
    ("observatory", "luv", 1, "The Observatory", "See the whole night sky at once.",
     ["Build an Observatory and use it under the open night sky: every constellation in tonight's sky is yours.",
      "Feed it paper: it draws Star Charts of tonight's constellations, one every 30 seconds of night."],
     "The Observatory", "Observatory", item("luv_machine", 1), retrieval(item("luv_machine", 1)), [], ["network"]),
    ("starlit_infusion", "luv", 2, "Starlit Infusion", "Soak starlight into a forged tool part.",
     ["Lay a forged part in the Crystal Growth Pool instead of a crystal.",
      "Each 250 mB of liquid starlight soaks one starlit level into it, up to 6.",
      "A starlit tool mines faster and strikes harder by night."],
     "Starlit Infusion", "Part infusion: attuned and starlit tool parts", item("luv_machine", 0), checkbox(), [],
     ["pool"]),
    # ---- ZPM
    ("sigil", "zpm", 0, "Attunement of the Self", "Attune yourself to a great constellation.",
     ["Use the Astral Sigil at night: you attune to the next great constellation in tonight's sky.",
      "Each minute under the open night sky deepens it, up to level 10. Sneak-use the Sigil to see how deep.",
      "Aevitas mends, Armara shields, Discidia sharpens, Evorsio quickens the pick, Vicio the feet."],
     "Attunement of the Self", "Astral Sigil: attunement of the self", item("astral_sigil"),
     retrieval(item("astral_sigil")), [], ["observatory"]),
    # ---- UV
    ("gateway", "uv", 0, "The Astral Gateway", "Step from gateway to gateway.",
     ["Build two Astral Gateways and tune both with a Star Chart of the same constellation.",
      "Step onto one under the open sky and use it: you arrive at the next of your gateways, for 2,000 starlight.",
      "Only your own gateways link. Keep the space above the far one clear."],
     "The Astral Gateway", "Astral Gateway and Gate of Worlds", item("astral_gateway", 0),
     retrieval(item("astral_gateway", 0, 2)), [], ["sigil"]),
    ("eternal", "uv", 1, "Eternal Tools", "Make a forged tool unbreakable.",
     ["Weave a forged tool to Reinforced III at the Dawnstone Anvil (the Ember art's Reinforcing Mesh).",
      "On the Celestial altar, lay it in the middle, ringed by four UV circuits, two UV Field Generators and two "
      "Eventide plates.",
      "Feed the altar 32,000 starlight and 16,000 ember while it works. The tool comes out Eternal and mended, "
      "and stays unbreakable through any part swap."],
     "Eternal Tools", "Eternal tools (unbreakable)", item("celestial_altar"), checkbox(), [], ["gateway"]),
    # ---- UHV to UXV
    ("array", "uhv", 0, "The Celestial Array", "Eight collectors' worth, sixteen blocks of reach.",
     ["Join two Starlight Collectors round a celestial crystal in Neutronium.",
      "The Array gathers 800 times a table and shares with every starlight user within 16 blocks."],
     "The Celestial Array", "Starlight Network: Collector, Relay, Celestial Array", item("starlight_node", 2),
     retrieval(item("starlight_node", 2)), [], ["gateway"]),
    ("world_gate", "uev", 0, "The Gate of Worlds", "Gateways that cross into every world.",
     ["Bind two Astral Gateways round a Celestial Array into a Gate of Worlds.",
      "It links with every gate of yours tuned to the same constellation in any world, for 8,000 starlight.",
      "It needs the open sky on the side you leave from."],
     "The Gate of Worlds", "Astral Gateway and Gate of Worlds", item("astral_gateway", 1),
     retrieval(item("astral_gateway", 1)), [], ["array"]),
    ("nexus", "uiv", 0, "The Astral Nexus", "Attune to any constellation, day or night.",
     ["Build the Astral Nexus: an Attunement Altar that holds all sixteen constellations at once.",
      "It attunes to any constellation you know, by day or night, under a roof or not, four times as fast.",
      "Feed it starlight from the network and twice the ember."],
     "The Astral Nexus", "Attunement Altar and Astral Nexus", item("attunement_altar", 1),
     retrieval(item("attunement_altar", 1)), [], ["world_gate"]),
    ("engine", "umv", 0, "The Celestial Engine", "Burn liquid starlight for UMV power.",
     ["Build a Celestial Engine and pipe liquid starlight into it.",
      "It burns 100 mB a tick, day and night, and sends one amp of UMV to the machine beside it."],
     "The Celestial Engine", "Celestial Engine", item("endgame_machine", 0), retrieval(item("endgame_machine", 0)),
     [], ["nexus"]),
    ("ward", "umv", 1, "The Firmament Ward", "A night sky of your own.",
     ["Build a Firmament Ward and keep it warm with ember (50 a second).",
      "Every gatherer within 24 blocks drinks as under a full night sky: by day, under a roof, underground."],
     "The Firmament Ward", "Firmament Ward", item("endgame_machine", 1), retrieval(item("endgame_machine", 1)), [],
     ["engine"]),
    ("throne", "uxv", 0, "The Throne of Stars", "The end of the sky-craft, at the last age.",
     ["Raise the Throne of Stars and keep it lit with ember. Each team may raise one.",
      "Within 32 blocks every gatherer drinks twice as much, and every player carries all five great gifts at "
      "level 10."],
     "The Throne of Stars", "Throne of Stars", item("endgame_machine", 2), retrieval(item("endgame_machine", 2)), [],
     ["ward"]),
]


def describe(goal, steps, codex, wiki):
    lines = [goal, ""]
    lines += ["%d. %s" % (i + 1, s) for i, s in enumerate(steps)]
    lines += ["", "§9Codex:§r " + codex, "§9Wiki:§r " + wiki]
    return "\n".join(lines)


quests = []
for key, age, row, name, goal, steps, codex, wiki, icon, task, extra, req in Q:
    x, colour, gtnh, bag, coin = AGES[age]
    requires = ["starlight." + r for r in req]
    if row == 0 and gtnh:
        requires.append("gtnh:%d" % gtnh)
    items = list(extra)
    if row == 0:  # each age's first quest: that age's loot bag(s) and coins
        items.append({"id": "enhancedlootbags:lootbag", "damage": bag[0], "count": bag[1]})
        items.append({"id": coin[0], "damage": 0, "count": coin[1]})
    rewards = [{"type": "item", "items": items}] if items else []
    quests.append({
        "key": "starlight." + key,
        "name": colour + name,
        "desc": describe(goal, steps, codex, wiki),
        "icon": {"id": icon["id"], "damage": icon["damage"]},
        "x": x + (48 if row % 2 else 0),
        "y": ROWS[row],
        "requires": requires,
        "tasks": [task],
        "rewards": rewards,
        "main": row == 0,
        "visibility": "NORMAL" if row == 0 else "CHAIN",
    })

# self-checks: every age's first quest carries its loot bag and coins; every quest teaches (goal, steps, codex, wiki)
for q in quests:
    if q["main"]:
        age = next(a for a, v in AGES.items() if v[0] == q["x"])
        got = [i for r in q["rewards"] for i in r.get("items", [])]
        assert any(i["id"] == "enhancedlootbags:lootbag" and i["damage"] == AGES[age][3][0] for i in got), q["key"]
        assert any(i["id"] == AGES[age][4][0] for i in got), q["key"]
    assert "§9Codex:§r" in q["desc"] and "§9Wiki:§r" in q["desc"] and "\n1. " in q["desc"], q["key"]
assert all(any(q["main"] and q["x"] == v[0] for q in quests) for v in AGES.values()), "an age without a first quest"
assert len({q["key"] for q in quests}) == len(quests), "duplicate keys"
path = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'quests', 'starlight.json')
os.makedirs(os.path.dirname(path), exist_ok=True)
_how = {'__name__': 'tutorials_stars'}  # the machines' tutorial text
exec(open(__file__.replace('\\', '/').rsplit('/', 1)[0] + '/tutorials_stars.py', encoding='utf-8').read(), _how)
_how['apply'](quests)
with open(path, 'w', encoding='utf-8', newline='\n') as f:
    json.dump({"line": "valiermagic", "quests": quests}, f, indent=2, ensure_ascii=False)
    f.write("\n")
print(len(quests), 'quests ->', path)
