"""Writes quests/starlight.json: Valier Sorcery's quest chapter ("Starlight") in the Valier Magic quest line, in the
spec of quests/README.md (Valier Embers' tools/build_quests.py builds it into BetterQuesting files). One column per GT
age, LV to UXV (the last tier); Starlight rows in y 250-450. Each age's first quest needs GTNH's own tier quest where
there is one, and the age before it. Run from anywhere: python -I tools/gen_quests_starlight.py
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
ROWS = [264, 312, 360, 408]
M = "valiermagic:"


def item(name, damage=0, count=1, ore=None):
    i = {"id": M + name, "damage": damage, "count": count}
    if ore:
        i["ore"] = ore
    return i


STARMETAL_INGOT = {"id": "bartworks:gt.bwMetaGeneratedingot", "damage": 31740, "count": 4, "ore": "ingotStarmetal"}

# (key, age, row, name, desc, icon, retrieve, extra rewards, requires)
Q = [
    ("discovery", "lv", 0, "Discovery", "The Astral Tome opens the codex's Starlight tab: the night sky, starlight and the constellations.\n[note]Hold it and right-click.[/note]",
     item("astral_tome"), [item("astral_tome")], [item("constellation_paper", 0)], []),
    ("crystals", "lv", 1, "Crystal and Aquamarine", "Find a Rock Crystal deep in solid stone, and Aquamarine in the sand beside water.",
     item("rock_crystal"), [item("rock_crystal"), item("sorcery_component", 0, ore="gemAquamarine")], [], ["discovery"]),
    ("table", "lv", 2, "The Luminous Crafting Table", "Build a Luminous Crafting Table under the open sky. It gathers starlight and crafts while it has enough.",
     item("luminous_table"), [item("luminous_table")], [item("sorcery_component", 2, 4)], ["crystals"]),
    ("generator1", "lv", 3, "Starlight Generator", "Turn starlight into GregTech power at night: 64 EU for each starlight.",
     item("starlight_generator", 0), [item("starlight_generator", 0)], [], ["table"]),
    ("lightwell", "mv", 0, "The Lightwell", "Liquid starlight from a crystal and the night sky.", item("lightwell"), [item("lightwell")], [], ["table"]),
    ("starmetal", "mv", 1, "Starmetal", "Bathe iron dust in liquid starlight in a chemical bath, then smelt it in an electric blast furnace.",
     item("starlight_generator", 1), [STARMETAL_INGOT], [], ["lightwell"]),
    ("looking_glass", "mv", 2, "The Looking Glass", "Hold it up to the open night sky: one of tonight's constellations, each time you look.",
     item("looking_glass"), [item("looking_glass")], [item("constellation_paper", 5)], ["starmetal"]),
    ("altar", "mv", 3, "The Starlight Crafting Altar", "The table grown up: four times the starlight, twice the gathering, and its own recipes.",
     item("starlight_altar"), [item("starlight_altar")], [], ["starmetal"]),
    ("attunement", "hv", 0, "The Attunement Altar", "Attune a Resonant crystal to a constellation in tonight's sky. It needs ember to stay warm.",
     item("attunement_altar", 0), [item("attunement_altar", 0)], [], ["altar"]),
    ("gem", "hv", 1, "A Constellation Gem", "Attune your first gem and socket it at the Socketing Table.",
     item("gem_armara", 3), [item("gem_armara", 3, ore="gemConstellation")], [], ["attunement"]),
    ("ritual", "hv", 2, "Rituals", "Set a gem on a Ritual Pedestal and let its constellation work the land around it.",
     item("ritual_pedestal"), [item("ritual_pedestal")], [], ["gem"]),
    ("celestial_altar", "ev", 0, "The Celestial Crafting Altar", "The third altar, standing inside its four pillars.",
     item("celestial_altar"), [item("celestial_altar")], [], ["ritual"]),
    ("generator4", "ev", 1, "Starlight Generator Mk IV", "2,048 volts from the sky.", item("starlight_generator", 3), [item("starlight_generator", 3)], [], ["celestial_altar"]),
    ("network", "iv", 0, "The Starlight Network", "A Starlight Collector on the roof feeds the workshop below.",
     item("starlight_node", 0), [item("starlight_node", 0)], [], ["celestial_altar"]),
    ("pool", "luv", 0, "The Crystal Growth Pool", "Grow a crystal past what the ground allows.", item("luv_machine", 0), [item("luv_machine", 0)], [], ["network"]),
    ("observatory", "luv", 1, "The Observatory", "Every constellation in tonight's sky at once, and Star Charts for your team.",
     item("luv_machine", 1), [item("luv_machine", 1)], [], ["network"]),
    ("sigil", "zpm", 0, "Attunement of the Self", "Attune yourself to a great constellation with the Astral Sigil.", item("astral_sigil"), [item("astral_sigil")], [], ["observatory"]),
    ("gateway", "uv", 0, "The Astral Gateway", "Step from gateway to gateway under the open sky.", item("astral_gateway", 0), [item("astral_gateway", 0, 2)], [], ["sigil"]),
    ("array", "uhv", 0, "The Celestial Array", "Eight collectors' worth, sixteen blocks of reach.", item("starlight_node", 2), [item("starlight_node", 2)], [], ["gateway"]),
    ("world_gate", "uev", 0, "The Gate of Worlds", "Gateways that cross into every world.", item("astral_gateway", 1), [item("astral_gateway", 1)], [], ["array"]),
    ("nexus", "uiv", 0, "The Astral Nexus", "Attune to any constellation you know, by day or night.", item("attunement_altar", 1), [item("attunement_altar", 1)], [], ["world_gate"]),
    ("engine", "umv", 0, "The Celestial Engine", "UMV power from liquid starlight.", item("endgame_machine", 0), [item("endgame_machine", 0)], [], ["nexus"]),
    ("ward", "umv", 1, "The Firmament Ward", "A night sky of your own, by day and underground.", item("endgame_machine", 1), [item("endgame_machine", 1)], [], ["engine"]),
    ("throne", "uxv", 0, "The Throne of Stars", "The end of the sky-craft, at the last age. One per team.", item("endgame_machine", 2), [item("endgame_machine", 2)], [], ["ward"]),
]

quests = []
firsts = {}
for key, age, row, name, desc, icon, retrieve, extra, req in Q:
    x, colour, gtnh, bag, coin = AGES[age]
    requires = ["starlight." + r for r in req]
    if row == 0 and gtnh:
        requires.append("gtnh:%d" % gtnh)
    rewards = []
    items = list(extra)
    if row == 0:  # each age's first quest: that age's loot bag(s) and coins
        items.append({"id": "enhancedlootbags:lootbag", "damage": bag[0], "count": bag[1]})
        items.append({"id": coin[0], "damage": 0, "count": coin[1]})
    if items:
        rewards.append({"type": "item", "items": items})
    quests.append({
        "key": "starlight." + key,
        "name": colour + name,
        "desc": desc,
        "icon": {"id": icon["id"], "damage": icon["damage"]},
        "x": x + (48 if row % 2 else 0),
        "y": ROWS[row],
        "requires": requires,
        "tasks": [{"type": "retrieval", "items": retrieve, "consume": False}],
        "rewards": rewards,
        "main": row == 0,
        "visibility": "NORMAL" if row == 0 else "CHAIN",
    })
for q in quests:
    if q["main"]:
        age = next(a for a, v in AGES.items() if v[0] == q["x"])
        got = [i for r in q["rewards"] for i in r.get("items", [])]
        assert any(i["id"] == "enhancedlootbags:lootbag" and i["damage"] == AGES[age][3][0] for i in got), q["key"]
        assert any(i["id"] == AGES[age][4][0] for i in got), q["key"]
assert all(any(q["main"] and q["x"] == v[0] for q in quests) for v in AGES.values()), "an age without a first quest"
path = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'quests', 'starlight.json')
os.makedirs(os.path.dirname(path), exist_ok=True)
with open(path, 'w', encoding='utf-8', newline='\n') as f:
    json.dump({"line": "valiermagic", "quests": quests}, f, indent=2, ensure_ascii=False)
    f.write("\n")
print(len(quests), 'quests ->', path)
