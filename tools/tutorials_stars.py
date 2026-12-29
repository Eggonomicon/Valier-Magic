"""The how-to text of every machine quest of the Starlight, Confluence, alchemy, automata and Grand Forge chapters.
Each entry: why, build, set up, use, better, if it stops. apply(quests) puts it between the quest's goal line and its
Codex lines; the chapters' generators and the two hand-written chapters (run this file) both use it."""
import json
import os

HEADS = ("Why", "Build", "Set up", "Use", "Better", "If it stops")
T = {}


def t(key, *parts):
    assert len(parts) == len(HEADS), key
    T[key] = parts


# ---- gathering and crafting by starlight
t("starlight.table",
  "Your first starlight machine. It makes parchment, glass lenses, runed marble and the first lens.",
  "Crafting table, marble bricks, aquamarine, a rock crystal, steel plates, an LV circuit.",
  "Open sky above, on ground the Resonating Wand shows as strong. No power needed. It holds 1,000 starlight.",
  "1. Wait for night and watch the gauge fill.\n2. Lay a pattern in the grid. It crafts by itself.\n3. First job: Starlit Parchment, four paper around an aquamarine.",
  "A lens on top gathers a quarter more. Pipes on top or sides refill the pattern; take results from below. A comparator reads the starlight.",
  "Gauge not rising: it is day, raining, or something covers the sky. Nothing crafts: no matching recipe, or too little starlight yet.")
t("starlight.generator1",
  "GregTech power from the night sky, with no fuel.",
  "Assembled around an LV hull. Later marks are each built from the one before.",
  "Put it under open sky. It sends one amp of LV from any side to the machine or cable touching it. 64 EU per starlight.",
  "1. Place it outside next to your battery buffer.\n2. At night it gathers, banks and sends power.\nWAILA shows what it sends.",
  "A lens on top, high ground and a good spot gather more. A neighbour such as an Ember Prism can also top up its bank.",
  "Idle by day once the bank is empty. No sky, rain: less or nothing. Nothing beside it takes power: it keeps banking until full.")
t("starlight.generator4",
  "The EV mark: far more sky and 2,048 volts.",
  "A Mk III, an EV hull, data circuits, titanium plates and two Starmetal lenses in an assembler.",
  "Open sky; one amp of EV out of any side. 64 EU per starlight.",
  "Place it beside an EV cable or buffer. Every later mark works the same, one voltage step up, up to Mk XIII at UXV.",
  "A Starlight Collector or Celestial Array nearby feeds it even indoors. A Firmament Ward keeps it gathering by day.",
  "Sends nothing: the bank is empty (day, roof, rain) or nothing beside it accepts EV. Lower cables will burn: match the voltage.")
t("starlight.lightwell",
  "Turns starlight into liquid starlight, which starmetal, the pool and the engine need.",
  "Luminous altar recipe: glass lens, marble pillars and bricks, aluminium plates, aquamarine, a good circuit.",
  "Open sky (or a lens or neighbour's starlight). Tank 8,000 mB. No power.",
  "1. Put a rock crystal or aquamarine in as the catalyst. Bigger crystals last longer.\n2. At night it makes 20 mB per starlight.\n3. Take it out by pipe, cell or bucket.",
  "A lens above and a Starlight Collector nearby speed it up. Pipe crystals in from the top or sides.",
  "WAILA says 'No catalyst': add one. No starlight: wait for night or clear the sky. Tank full: draw it off.")
t("starlight.altar",
  "The table grown up: four times the store, twice the gathering, and recipes no table can make.",
  "On a Luminous Table: a Luminous Crafting Table, marble pillars, Duskmetal and aluminium plates, a good circuit, a bucket of liquid starlight.",
  "Open sky. No power. It holds 4,000 starlight.",
  "Lay a recipe in its grid and wait while it holds enough. First job: the Ember-charged Lens or the Ritual Pedestal parts.",
  "A lens on top or a collector nearby fills it faster. A Kindling rite on a circle makes it work a quarter faster.",
  "No crafting: the recipe needs more starlight than it holds yet, or it is a Celestial altar recipe.")
t("starlight.ember_lens",
  "Lenses make a gatherer under them stronger. The Dawnstone one adds a quarter; the ember one doubles.",
  "Dawnstone Lens: Dawnstone plates round a glass lens (table). Ember-charged: Duskmetal plates, ember crystals, good circuits round a Dawnstone lens (Starlight altar).",
  "Set it directly on top of a table, altar, generator, collector or Lightwell. The ember one needs an ember emitter aimed at it.",
  "Feed the ember lens ember, leave the sky above it clear. It doubles starlight at night and catches a little by day.",
  "Put your best lens on the gatherer that matters most. One lens per gatherer.",
  "No bonus: the ember lens is out of ember, or the sky above the lens is covered. WAILA on the lens shows its ember.")
t("starlight.attunement",
  "Gives a Resonant crystal a constellation: the gems with real powers.",
  "Assembler (HV): Starlight altar, HV hull, advanced circuits, Duskmetal plates, an Ember Receptor, a Starmetal lens.",
  "Open night sky. Ember from an emitter: 4,000 per attunement, and 2,000 starlight.",
  "1. Lay a Resonant crystal on it.\n2. Sneak-right-click empty-handed to choose a constellation you know that is up tonight.\n3. It takes a minute of night. Take the gem.",
  "Pipes feed crystals from top and sides and take gems below. An Astrolabe Circlet or Kindling speeds it. It also attunes forged parts.",
  "Waits: it is day, the constellation is not up or not known, or ember is out (progress then slips back). WAILA says which.")
t("starlight.ritual",
  "A constellation gem works the land for you while you do other things.",
  "Starlight altar: marble pillars, runed marble, a Starmetal lens, Duskmetal and stainless plates, an advanced circuit.",
  "Open sky, starlight from the sky or a collector. A chest or barrel beside it takes what it gathers. Ember is optional.",
  "1. Set a constellation gem on it.\n2. It works once a breath: e.g. Aevitas grows crops, Pelotrum harvests and replants, Fornax smelts dropped items.",
  "Feed ember from an emitter to double reach and pace. A higher-tier gem reaches two blocks further per tier above HV.",
  "Nothing happens: no starlight (day with an empty store), no gem, or the land in reach belongs to someone else.")
t("starlight.celestial_altar",
  "The third altar: EV crystals and gems, the Mk IV parts and every later starlight machine.",
  "Starlight altar recipe: Starlight altar, titanium and Duskmetal plates, data circuits, a Starmetal lens, liquid starlight.\nStructure: two blocks out on each diagonal corner (2 east, 2 north and so on), two Marble Pillars capped by a block of Starmetal.",
  "Open sky. Holds 16,000 starlight. Without all four pillars it is only stone.",
  "Raise the pillars; when the last cap goes in it changes its look and starts gathering. Craft in its grid as before.",
  "Keep a Starlight Collector or Array within reach for long recipes. Kindling speeds it a quarter.",
  "WAILA says 'Its four pillars are not complete': check height, position and caps. Otherwise it is waiting for starlight.")
t("starlight.network",
  "Gather on the roof, work indoors.",
  "Collector (Celestial altar): tungstensteel plates, elite circuits, an EV crystal, a lens, a Starmetal lens.\nRelay (two): tungstensteel plates, elite circuits, Starmetal lenses.",
  "Collector under open sky. No power. It shares with every starlight user within 8 blocks, roofed or not.",
  "1. Place a collector on the roof.\n2. Put machines within 8 blocks.\n3. Further away, add a relay: it passes light to its own 8 blocks.",
  "Several collectors may feed one spot. Light flows one way: collectors never feed collectors, relays never feed relays.",
  "Machines stay empty: they are more than 8 blocks away, or the collector's sky is covered or it is day. WAILA shows how many users it serves.")
t("starlight.array",
  "Eight collectors' worth of starlight in one block.",
  "Celestial altar: two Starlight Collectors, an EV crystal, Neutronium plates, infinite circuits.",
  "Open sky. No power. Reach 16 blocks.",
  "Put it above the middle of your workshop. Everything in reach that uses starlight is fed.",
  "Relays extend it. A Firmament Ward lets it gather by day and underground.",
  "Nothing fed: covered sky, day with no Ward, or users beyond 16 blocks.")
t("starlight.pool",
  "Grows crystals and gems past anything found in the ground, and soaks starlight into forged parts.",
  "Celestial altar: a Lightwell, HSS-G plates, master circuits, an EV crystal, liquid starlight.",
  "Pipe in liquid starlight (16,000 mB tank). Open night sky doubles its pace.",
  "1. Lay a Rock Crystal, Starlit Crystal or gem in it.\n2. Each minute it drinks 250 mB and raises size, purity and cut, up to twice natural size.",
  "Fully grown crystals can be piped out from below, so feed new ones from above. Kindling speeds it.",
  "No growth: empty tank, or the crystal is already full grown (WAILA shows size, purity, cut).")
t("starlight.observatory",
  "Learn every constellation in the sky at once, and print Star Charts.",
  "Celestial altar: Looking Glass, a Starlight Collector, HSS-G plates, master circuits, a Starmetal lens.",
  "Open night sky. It needs starlight (1,000 a look, 500 a chart) and paper for charts.",
  "1. Use it at night: tonight's constellations are yours.\n2. Feed it paper by hand or pipe: one Star Chart every 30 seconds of night.\n3. Charts come out below.",
  "Charts tune gateways and can be traded or given to your team.",
  "No chart: no paper, no starlight, or it is day. Learning fails under a roof.")
t("starlight.gateway",
  "Instant travel between your own bases.",
  "Celestial altar, makes two: an Observatory, a Relay, an EV crystal, osmium plates, superconductor circuits.",
  "Open sky or a collector's light. Tune each with a Star Chart; same constellation = linked. 2,000 starlight a jump.",
  "1. Right-click both with the same chart.\n2. Stand on one and use it: you arrive at the next of yours.",
  "Three or more form a ring you step round. A Gate of Worlds later crosses dimensions.",
  "Untuned or alone: no jump. Not enough starlight: wait for night. The far end needs clear space above it.")
t("starlight.world_gate",
  "Gateways that reach the Nether, the End and space.",
  "Celestial altar: two Astral Gateways, a Celestial Array, Neutronium plates, bio circuits.",
  "Tune with a Star Chart. 8,000 starlight a jump. Open sky on the side you leave from.",
  "Place one at each end, tune both to one constellation, stand on it and use it.",
  "It links with your gates of the same constellation in any world. A Ward or Array keeps it charged.",
  "No jump: no sky here, too little starlight, no other tuned gate, or the far one is blocked.")
t("starlight.nexus",
  "Attune to any constellation you know, at any hour, four times as fast.",
  "Celestial altar: an Attunement Altar, a Celestial Array, an Observatory, Neutronium plates, optical circuits.",
  "Starlight from a collector or Array, and ember from emitters (twice the altar's cost). No sky needed.",
  "Lay the crystal or part on it, sneak-right-click to pick the constellation, collect the result.",
  "Automate with pipes: in from top and sides, out below.",
  "Waits: constellation unknown, ember low, or no starlight reaching it.")
t("starlight.engine",
  "UMV power from liquid starlight, day and night.",
  "Celestial altar: a Crystal Pool, a Mk XII Generator, a Lightwell, Neutronium plates, exotic circuits.",
  "Pipe liquid starlight in on any side (100 mB a tick). One amp of UMV out to the machine beside it.",
  "Set it against your UMV line or buffer, then feed it from a bank of Lightwells.",
  "Lightwells under a Ward and Throne make its fuel fastest.",
  "Stops: tank empty, or nothing beside it takes UMV.")
t("starlight.ward",
  "A night sky wherever you like: by day, under a roof, underground.",
  "Celestial altar: two Celestial Arrays, an Observatory, Neutronium plates, exotic circuits.",
  "Ember emitters aimed at it: 50 ember a second.",
  "Place it in the middle of your starlight works. Every gatherer within 24 blocks drinks as under a full night sky.",
  "Pair it with the Array and lenses; add the Throne later.",
  "Field fades: out of ember. Gatherers beyond 24 blocks get nothing from it.")
t("starlight.throne",
  "The last starlight machine: double gathering and all five great gifts.",
  "Celestial altar: a Firmament Ward, Astral Nexus, Celestial Engine, Gate of Worlds, Astral Sigil, cosmic circuits.",
  "Ember to stay lit. One Throne per team.",
  "Set it at the heart of your base. Within 32 blocks gatherers drink twice as much and players carry all five gifts at level 10.",
  "Keep its ember supply automated.",
  "Dark: out of ember. A second one for the same team does nothing.")

# ---- the Confluence Circle and its parts
t("confluence.meeting_stone",
  "Where ember and starlight work together: fusion, rites, upgrades.",
  "Confluence Stone: archaic bricks, Dawnstone and steel plates, LV circuits, a Kindled Crystal.\nRing I, level with the stone, 5x5 with the stone in the middle: ember inlays and star inlays in eight alternating arcs, a Focus Plinth due north, east, south and west. The Codex draws it.",
  "Ember from an emitter into the stone. Starlight from star inlays that see the night sky. Set a heartstone in it (LV first).",
  "1. Lay a rite's items on the stone and plinths.\n2. Sneak-use the stone with an empty hand.\n3. First job: the Sigil of Fusion, which makes Quintessence.",
  "A Confluence Hatch automates it; bigger rings take better heartstones. A redstone signal starts and stops a Vigil; a comparator gives 15 while a rite runs.",
  "Use the stone's WAILA: ring incomplete, heartstone too low, or short of ember, starlight or Quintessence. Only your team may work it, one circle per chunk.")
t("confluence.hatch",
  "Run circle recipes without clicking, by pipe or AE2.",
  "Four steel plates, two small steel pipes, two LV circuits round a chest.",
  "Place it touching the stone (beside or below). It needs no power of its own.",
  "1. Pipe a Working's items into it.\n2. When all are there and the stone is free, it lays them out and begins.\n3. Results come back out of it.",
  "Pipe Quintessence or crystals into it to fill the stone. An AE2 pattern can drive it.",
  "Nothing starts: an item of the recipe is missing, the stone is busy or short of energy. WAILA says 'Set it against a Confluence Stone' if it is not touching one.")
t("confluence.under_one_sky",
  "Half of every ring is starlight, and these inlays are what gather it.",
  "Six from glass panes, a rock crystal and steel plates. Starmetal ones (ring III up) from panes, a Starmetal plate and stainless plates.",
  "Lay them in the ring's star arcs, at the stone's height, with open sky above.",
  "At night each inlay that sees the sky gathers starlight for the stone. WAILA on the stone counts them.",
  "Keep roofs off the ring. Lenses and the Starlight Network can top up the stone too.",
  "Stone gets no starlight: day, rain, or the inlays are covered.")
for key, name, size, what in (
        ("confluence.ring_2", "ring II", "9x9", "Second band round ring I: eight more plinths and a Starmetal joint at each arc's end. Any first-grade inlays. Holds up to an EV heartstone."),
        ("confluence.ring_3", "ring III", "13x13", "Third band: Kindled ember inlays, second-grade star inlays, Astralite joints. Holds up to a LuV heartstone."),
        ("confluence.ring_4", "ring IV", "17x17", "Fourth band with Nova joints. Holds up to a UV heartstone."),
        ("confluence.grand_ring", "the Grand Ring", "21x21", "Fifth band with Cosmic Sunsteel joints. Holds every heartstone.")):
    t(key,
      "A bigger ring lets the circle carry a stronger heartstone and harder rites.",
      name[0].upper() + name[1:] + " (" + size + "), level with the stone. " + what + "\nA hologram or the Codex page shows each cell.",
      "Every inner ring must stay whole. Keep the sky open over the star inlays and ember flowing into the stone.",
      "Lay the band, set the better heartstone, start the rite as usual.",
      "More of your team standing in the ring takes a tenth off the costs each.",
      "WAILA on the stone gives the largest whole ring: one missing or wrong block drops it back.")

# ---- alchemy
t("alchemy.athanor",
  "The big alchemy furnace: fusion, calcination, distillation and conjunction, fed by pipes.",
  "3x3x3, front facing you. Bottom: casings with the controller front middle. Middle: eight coils round an empty centre. Top: nine casings.\nAny casing may be a hatch: item in/out, fluid in/out, ember, Kindling (EU to ember), Starlight Lens.\nLV coils come from an assembler; casings and controller at a crafting table.",
  "All coils of one age. Programmed circuit in an input bus: 1 Fusion, 2 Calcination, 3 Distillation, 4 Conjunction. Ember via hatch; starlight via lens hatch.",
  "1. Build it; it becomes one piece when right.\n2. Add circuit 2 and four iron dusts.\n3. Take Iron salt from the output bus.",
  "Better coils: harder recipes and more parallels (doubling every second age). AE2 patterns and GT covers work on the hatches.",
  "WAILA names it: not formed, no circuit, coils too low, no matching inputs, output full, or short of ember/starlight. A cut Fusion run is lost.")
t("alchemy.fusion",
  "Quintessence in bulk without tending a circle.",
  "The Athanor you already built, with fluid and item hatches.",
  "Circuit 1. Ember hatch and starlight: 16 ember and 1 starlight per mB.",
  "144 mB per parallel every five seconds. Pipe it out of a fluid output hatch.",
  "Better coils cut the cost to as little as half and add parallels. A Fluid Solidifier makes crystals.",
  "'Fusion vented': power ran short and the run was lost. Keep both energies steady.")
t("alchemy.essences",
  "Essences are elixirs for your team: one star salt for the effect, one ember salt for how.",
  "Conjoining Vessel: steel plates, glass, LV circuits, a cauldron, a Dawnstone plate. Or make them in the Athanor (Conjunction).",
  "Vessel: water (1,000 mB), two salts, 2 ember a tick from an emitter. Makes 500 mB in 10 seconds.",
  "1. Add water and both salts.\n2. Keep ember flowing.\n3. Fill a Confluence Ampoule (four doses): drink, or sneak-use to splash your team.",
  "The Athanor makes 1,000 mB from two salts, salt dust and 25 mB Quintessence. Iron lasts longer, Copper spreads wider, Silver is stronger.",
  "Ember ran out: the brew spoils to Muddied Essence (calcine it back into salts). No brew: missing water or a matching salt pair.")
t("alchemy.censer",
  "Keeps an essence on your team while you work.",
  "Stainless plates, glass, advanced circuits, an HV hull, a Dawnstone plate.",
  "Pipe an essence in and feed it ember from an emitter.",
  "Every 20 seconds, if a team member is within 8 blocks, it spends 50 mB and 100 ember and gives the effect for 45 seconds.",
  "A Copper essence doubles the reach to 16. Keep the essence piped from a tank.",
  "Nothing: nobody of your team in reach (then it spends nothing), no essence, or under 100 ember. WAILA shows the last pulse.")
t("alchemy.coils",
  "Coil age decides what the Athanor can do.",
  "Each coil after LV is made in the Athanor from the one below plus its age's plates, alloy and circuit.",
  "Swap all eight together: mixed coils do not form.",
  "Break the old coils, set the new ones, and the Athanor forms again.",
  "Parallels double every second age; thirteen ages in all. A hologram projector builds it: stack size 1-13 picks the coil age.",
  "Not formed: a coil of another age is left in the ring. 'Needs better coils': this recipe is above your age.")
t("alchemy.grand_athanor",
  "Four times the parallels for late ages.",
  "5x5x5: casings floor and roof, three layers of sixteen coils round an empty 3x3 heart. Controller front middle of the floor. LuV coils or better.",
  "48 coils of one age. Hatches replace any casing, as on the small one.",
  "Set circuit and inputs as before. A hologram projector builds it: stack size 14 to 21 = LuV to UXV.",
  "Give it more than one input bus and a steady ember and starlight supply: it eats four times as fast.",
  "Not formed: something sits in the empty 3x3 heart, or a coil differs. Otherwise the same messages as the small Athanor.")
t("alchemy.star_retort",
  "Your first way to star salts, with no multiblock.",
  "Glass blocks, a glass lens, a glass bottle, steel plates, LV circuits.",
  "Open night sky (or a collector's starlight). A Constellation Paper names the salt; it is not used up.",
  "1. Put in the paper.\n2. Feed Rock Crystals.\n3. While that constellation is up, one salt every 20 seconds. Major five only.",
  "Pipes in from top and sides, salts out below. Star fraction by pipe gives four times as much. A Realm Lens on top works any hour.",
  "Waiting: day, its constellation not in tonight's sky, no paper, no crystal or output full. WAILA says which.")
t("alchemy.lens_hatch",
  "Gives the Athanor its starlight and lets it distil all sixteen constellations.",
  "A glass lens, steel plates, an LV circuit and an Athanor casing.",
  "Use it in place of a casing where the sky is open above, usually the roof.",
  "Set circuit 3, a Constellation Paper and Rock Crystal; salts come at night while that constellation is up.",
  "It also drinks the Starlight Network. A Realm Lens on it lifts the night and sky conditions.",
  "No starlight: covered sky, day, or no collector in reach. The salt also needs coils of the aspect's age.")

# ---- automata
t("automata.lantern",
  "A spirit that works the blocks around it and never walks off.",
  "Plates of its age, glass and circuits round a lantern (crafting table). Better tiers reach further: 5 blocks at MV up to 65 from UHV.",
  "Ember from an emitter, starlight from lenses, Quintessence by pipe from EV.",
  "1. Put a star salt and an ember salt in it.\n2. Use Anima on it: a spirit wakes.\n3. First job: a Courier (Vicio and Copper) sorts items from the chest below into chests that already hold them.",
  "Put one per job. A later lantern reaches further. It sleeps when there is nothing to do.",
  "No spirit: the pair matched none (the Anima is spent) or needs a later age. Idle: no ember, nothing in reach, or claims forbid it.")
t("automata.bench",
  "Turns a kindled anima and a body into a walking worker.",
  "Sunsteel plates, data circuits and a crafting table.",
  "Ember from an emitter: 1,000 for each age of the body.",
  "1. Put in an automaton body.\n2. Put in a kindled anima.\n3. The automaton stands up, folded in an item. Use it to set it down.",
  "Better bodies have more health and sockets and keep bigger workplaces. You may have 1 out at EV, 2 at IV, 3 at LuV, 4 from UV.",
  "It says why: needs a body and a kindled anima, or more ember. Kindle the anima at an Ember Kindler first.")
t("automata.workplace",
  "A worker needs a box to work in and a place to fill up and unload.",
  "Workplace Marker: plate and circuit of its size with glass. Dock: Sunsteel plates, data circuits, glass, a chest.",
  "Marker sizes: 17, 33 or 65 blocks across (never more than the body keeps). Feed the Dock ember and starlight.",
  "1. Place the marker in the middle of the job.\n2. Place a Dock inside the box.\n3. Use the automaton on the marker.",
  "The Dock's 27 slots are where workers take from and deliver to. Several workers can share one Dock.",
  "Idle: nothing to do in the box, no path (retries in 10 seconds), Dock empty of energy, or claims forbid it.")

# ---- the Grand Forge
t("forge.grand",
  "Builds, repairs and upgrades forged gear without hand hammering, several at once.",
  "3x3x3: casings round a Forge Anvil Core in the centre, the controller front middle of the bottom layer. Any casing may be an Athanor hatch: item buses, ember or Kindling, Starlight Lens.\nCasing and controller come from an HV assembler; cores from HV upward.",
  "A Forge Pattern in an input bus picks the job. Ember through a hatch; folding also needs starlight.",
  "1. Build and check WAILA says Formed.\n2. Add a pattern: assemble, swap, repair, reinforce or fold.\n3. Feed the parts to the input bus.",
  "A better Anvil Core does more at once. Automate it through the buses.",
  "Not formed: wrong block or a block missing around the core. Waiting: no pattern, parts missing, output full or out of ember.")

# ---- the realm
t("realm.gate",
  "The way into the Confluence Realm and its Wardens.",
  "Transcendent Sunsteel plates, Quintessence clusters and the Forge-Father's trophy.",
  "Place it inside an active Grand Ring of UIV or later. Each trip in costs 1,000 mB of the ring's Quintessence.",
  "Use it: you arrive on the Gate isle. The Return Gate there brings you back.",
  "Keep the ring's tank piped full. Claims work there; nobody respawns in the realm.",
  "No trip: the Grand Ring is not whole or not active, the heartstone is below UIV, too little Quintessence, or it is not your team's ring.")
t("realm.engine",
  "A deep store that feeds all your team's circles and makes Quintessence by the bucketful.",
  "3x3x3 of Engine Casing with the controller on top in the middle (the centre block may be anything).\nCasing: realm bricks round a plate. Controller: plates, exotic circuits, clusters, a brick.",
  "Set the Gyre Heart in it. Feed ember and starlight. One per team.",
  "1. Build and set the heart.\n2. Your circles in that world draw from it when short.\n3. It makes 100,000 mB of Quintessence a second from 16 ember and 1 starlight each.",
  "Sneak with an empty hand to set the weather; a bound Biome Focus paints your claims. A Celestial Regulator beside it calls more night.",
  "Does nothing: a casing is missing, no Gyre Heart, or no ember and starlight.")
t("starrealm.lens",
  "Distil any aspect at any hour, roofed or not.",
  "Eight Realm Shards around a Starmetal lens.",
  "Set it on top of a Star Retort or an Athanor's Starlight Lens Hatch.",
  "Run Distillation as before with the paper you want: the lens gives the machine the realm's sky.",
  "One lens per retort or hatch; no power.",
  "No effect: it must sit directly on the retort or lens hatch. Inputs and starlight are still needed.")
t("starrealm.regulator",
  "More night, so more starlight.",
  "Assembler (UMV tier): SpaceTime Astralite plates, late circuits, clocks and Realm Lenses.",
  "Needs a redstone signal and your team's running Confluence Engine in the same world.",
  "Leave it powered: at daybreak it calls dusk again, within the server's time rules.",
  "Put it on a lever or clock so you can stop it.",
  "WAILA says why: unpowered, no running Engine, or waiting on the time cooldown.")


def apply(quests):
    for q in quests:
        parts = T.get(q["key"])
        if not parts:
            continue
        lines = q["desc"].split("\n")
        goal = lines[0]
        tail = [l for l in lines[1:] if "Codex:" in l or "Wiki:" in l]
        body = "\n\n".join("\u00a7e%s\u00a7r\n%s" % (h, p) for h, p in zip(HEADS, parts))
        q["desc"] = goal + "\n\n" + body + ("\n\n" + "\n".join(tail) if tail else "")


if __name__ == "__main__":  # the two chapters no generator writes
    here = os.path.dirname(os.path.abspath(__file__))
    for name in ("confluence", "forgecraft"):
        path = os.path.join(here, "..", "quests", name + ".json")
        with open(path, encoding="utf-8", newline="") as f:
            raw = f.read()
        data = json.loads(raw)
        apply(data["quests"])
        out = json.dumps(data, indent=2, ensure_ascii=False) + "\n"
        with open(path, "w", encoding="utf-8", newline="\r\n" if "\r\n" in raw else "\n") as f:
            f.write(out)
