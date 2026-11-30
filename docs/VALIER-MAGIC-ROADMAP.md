# Valier Magic: hybrid content roadmap by GT age

28 Nov 2026. The live, commentable copy is the Claude Doc
"Valier Magic: hybrid content roadmap by GT age" (https://claude.ai/artifact/SngMTFM8H9QrurRLvZKQpJ); this file
mirrors it. Sorcery's detailed design for its half is in the side-session notes (valier-magic-hybrids-sorcery.md).

## Overview

Every GT age from LV up gets content that only exists when both schools work together: machines that burn starlight
in ember forges or heat altars with ember, alloys of Dawnstone and Starmetal, socketed gear and the sockets
themselves. Steam stays Embers-only, because the Sorcery school opens at LV.

What already exists in the one jar (main, 28 Nov):

- Dawnstone and Starmetal as real GT materials (all parts, molten fluid).
- The ember-starlight bridge: Starfire Hearth (1 starlight to 8 ember) and Ember Prism (32 ember to 1 starlight).
  Sorcery's starlight generator line will pay 64 EU per starlight, so the three rates leave no free loop.
- The socket framework: hosts take heat with use, are tempered to open sockets, and socketed augments get a GT-tier
  power factor. Two Embers augments: Superheater and Blasting Core.

Rules every new piece follows:

- **GT gates:** each item needs that age's GT parts (hull, circuit tier, plates, cables) and is made in that age's
  machines, so nothing lets a player skip GT progression. It sits beside the same age's Thaumcraft and Blood Magic
  content, not ahead of it.
- **Performance:** no tile entity ticks without work; machines run in the core's one bounded loop and sleep when
  idle; each new block gets a perf self-test well under 1 ms a tick.
- **Valier integration:** machines are plain inventories and fluid tanks, so Valier pipes, barrels and Barrel
  Controllers work; anything that makes or takes power is a GT energy block, so Valier Grid Plugs and Points connect.
  Each gets a self-test with Valier Tweaks loaded.
- **NEI:** every new recipe gets an NEI page, with the machine as its catalyst.
- **WAILA:** every block shows what it is doing under the crosshair (ember and starlight held and flowing, EU/t,
  progress, the next job and its cost); sneaking shows more. The server sends this only while a player looks at the
  block, and Valier Magic runs without WAILA.
- **Starmetal is MV:** its ingots need GT's EBF at 1800 K, so LV hybrids use Sorcery's crystals and gems, or Starmetal
  dust once liquid starlight exists, and Starmetal plates appear from MV.

## The user's decisions (28 Nov)

The user answered the open questions:

1. **Quests after a pack update:** the mod re-adds its own quest line at server start, behind the config option
   `quests.autoInstall` (on by default). It only adds or updates Valier Magic's own quests and line (fixed ids) and
   never touches anyone else's quests or players' progress. It writes nothing when they are already current, and
   backs up the quest database (`<world>/betterquesting/backup/valiermagic-<time>`) before any change. It runs on
   the server after BetterQuesting loads, and again after `/bq_admin default load`. `tools/install_quests.py` stays
   as the manual fallback. *Built.*
2. **Multi-constellation gems:** each constellation at 70% in a two-constellation gem, 60% in a three-constellation
   gem; such a gem counts toward the sets of every constellation it carries. *The socket core is built
   (`sockets.share2/3/4`); the stations that make the gems (constellation forging at ZPM, the Nova Crucible at UHV,
   the Constellation Forge Prime at UXV) come with those batches.*
3. **Above EV,** socketing happens only at the Celestial Socketing Altar; the Socketing Table stops at EV. *Built.*
4. **Forged tools reach 110% of the nearest GregTech tool:** a plain head gives 85%, two folds match the GT tool and
   four folds reach 110% (speed, damage and uses), since forging costs ember and starlight. The folds past the GT
   tool add no sockets. *Built.*
5. **Old books** (the Ancient Codex, the Astral Tome) turn into the Confluence Codex when used; creative mode keeps
   them. *Built.*
6. **UXV alloys** stay in the Plasma Forge.
7. **Starbore** vein mining breaks at most 12 extra ore blocks per break. *Built.*
8. The "Table only" doc comment is left for the user to resolve.

### Unbreakable forged tools (the user: "like Tinkers has")

The user decided: it lives on the whole tool, as in Tinkers, and full Unbreakable comes at UV.

- **Reinforced I, II and III** are woven into a forged tool at the Dawnstone Anvil: the tool, the Reinforcing Mesh of
  its next level beside it, and one strike of the Tinker's Hammer. Mesh I is made in a GregTech assembler at MV
  (aluminium, Duskmetal, an MV circuit), mesh II at HV (stainless steel, Starmetal, an HV circuit) and mesh III at EV
  (titanium, Sunsteel, an EV circuit). Each level cuts the tool's wear by a quarter, so Reinforced III wears a quarter
  as fast. The wear is counted exactly: the part of a use a tool owes carries over to the next use.
- **Eternal** is Valier Sorcery's step at UV on the Celestial Crafting Altar, with a UV circuit gate, for 32,000
  starlight and 16,000 ember. It takes a Reinforced III tool and makes it Eternal, mending it as it does. An Eternal
  tool never wears or breaks; its name and tooltip say "Unbreakable", and so does WAILA for it in a machine.
- **On the tool, not a part:** the Reinforced level and Eternal are kept in the tool's own data, so they stay through
  every part swap (head, binding, handle or core).
- **API for Sorcery:** `ForgedTools.reinforcement`, `withReinforcement`, `MAX_REINFORCED`, `withEternal` and
  `isUnbreakable`.
- **Other systems:** sockets still take heat and level with use. Starbore vein mining still breaks blocks as the
  player, so claims and protection still apply. GregTech's tools and their wear are untouched.
- **Tests:** `embers.forged.reinforced`.

## The expanded socket system

Sockets become the long thread through every age: each socket has a tier, opened at a station of that GT age, and a
socketable only fits a socket of its own tier or higher. So an IV gem never goes into gear whose owner hasn't reached
IV.

**How a host grows (built: heat, levels, grades):** a tool, weapon or armour piece learns to take heat, fills with
use, and is tempered to a new level; each level opens a socket, up to 1 + the host's own tier and the socket tier's
cap. Socketed items gain Xp with use and rise from grade I to V, and keep their grade when moved.

**Power (built):** power = 1.6^tier x grade (1.0 to 1.6) x host quality (1 + 0.1 per host tier), times a quality
factor for crystals (0.5 to 1.5 from size). Steam is 1.0, LV 1.6, MV 2.6, HV 4.1, EV 6.6, IV 10.5, UV about 43.

| Socket tier | Age | Opened at | Holds socketables up to | Sockets per host (cap) | Cost to open one socket |
| --- | --- | --- | --- | --- | --- |
| I Rough | Steam | crafting grid (Embers; built) | Steam | 2 | heat + Ember Crystals |
| II Fitted | LV | Socketing Table | LV | 3 | LV circuit, steel plate, ember + starlight |
| III Tuned | MV | Socketing Table, MV upgrade | MV | 4 | MV circuit, aluminium plate, Duskmetal foil |
| IV Resonant | HV | Socketing Table, HV upgrade | HV | 5 | HV circuit, stainless steel, Starmetal rod |
| V Celestial | EV | Celestial Socketing Altar | EV | 6 | EV circuit, titanium, Sunsteel foil |
| VI Astral | IV | Celestial Socketing Altar | IV | 6 | IV circuit, tungstensteel, Sunsteel |
| VII and up | LuV+ | assembly line upgrades | that tier | 7 (LuV, ZPM), 8 (UV and up) | that age's assembly-line parts |

**Families, from both schools:**

| Family | School | Kind | Made by | Tier comes from |
| --- | --- | --- | --- | --- |
| Augments | Embers | AUGMENT | crafted at Steam, raised a tier in GT assemblers | the assembler voltage (LV steel, MV Starmetal, ...) |
| Rock Crystal gems | Sorcery | GEM | cut and grown; size, purity, cut become strength, efficiency, growth | one GT step per age (autoclave in liquid starlight, laser engraver, ...) |
| Kindled crystals | both | GEM | a Rock Crystal fired with ember in a Starfire Hearth | its crystal step |
| Constellation gems | Sorcery | GEM | attuned at the Attunement Altar while that constellation is in the sky (HV+) | its crystal step |
| Runes | both | RUNE | cut from a GT plate at the Rune Scribe with ember heat and starlight | the plate's material: steel LV, aluminium MV, stainless HV, titanium EV, tungstensteel IV, HSS-G LuV, naquadah ZPM, neutronium UV |

**Sets:** two to four related socketables on one host add a set bonus (a core registry, so each school adds its own).
Embers sets pair augments, Sorcery sets pair constellations, and hybrid sets need one of each school: Hearthfire (LV),
then Forgefire, Starbore, Emberward, Comet and Kindled Growth (HV and up).

**The Socketing Table (LV, hybrid):** from LV on, anything above Steam tier is socketed here, and it costs both
energies. An emitter feeds it ember and any starlight store beside it gives starlight.

- Socketing costs 200 ember and 10 starlight x 1.6^tier; taking out costs half and keeps the grade, with no hammer
  wear.
- Opening or raising a socket takes that tier's parts plus both energies.
- Pipes can fill the host and socketable slots and empty the output, so it automates like any machine.
- **Decided (28 Nov): Table only.** Above Steam tier, socketing and taking out work only at the Socketing Table, for
  ember and starlight; the crafting grid handles Steam-tier socketables only, and a self-test checks it refuses
  anything higher.

## One mod, not two

The user's aim: Embers and Astral are one magic mod that looks made together, where the two halves complement each
other, as Thaumcraft and its add-ons feel in GTNH. Three pieces make that true: one identity, one research map, and
forged tools that need both arts.

### One identity (Embers leads)

- **The idea:** Valier Magic is one craft with two arts. **Ember** is the fire under the world: metal, heat and
  machines. **Starlight** is the light over it: crystals, constellations and altars. Where they meet is the
  **Confluence**, and the best things in the mod are made there. Books, item names and tooltips use this language.
- **One book:** the **Confluence Codex** replaces the Ancient Codex and the Astral Tome. Old copies turn into it when
  used, and both old recipes make it. It opens the research map.
- **One look:**
  - one palette: brass, copper and Dawnstone gold for ember; deep blue and starlight silver for the sky;
  - shared GUI frames (the codex's BookStyle) for every Valier Magic screen;
  - ember sparks and star motes as the two particle families, used together on Confluence blocks;
  - machines of either art get a trim in their art's colour, Confluence machines get both.
- **Each art needs the other from LV on:** every age's key item takes both energies or both arts' materials. Sorcery's
  altars already need Dawnstone; Embers' Starforge needs starlight; the Inferno Forge (HV) needs Starmetal.
- **Naming pass:** names that read as two separate mods are changed once, in batch 4 (EV). Registry names stay the same,
  so worlds keep their blocks.

### Research map (Sorcery builds the framework, Embers its tab and triggers)

- **A Thaumonomicon-style map:** research is shown as icons joined by lines to what it needs. Clicking an icon opens
  its pages.
  - **Tabs:** Basics, Ember, Starlight and Confluence (the hybrids, the bridge and forged tools).
  - **States:** done, available (dim icon with a hint) or locked ("?" when hidden). Lines are gold when done,
    starlight-blue when available and grey when locked, drawn constellation-style.
  - **Look:** star parchment for Starlight, a brass grid for Ember, a blend for Basics and Confluence.
- **Unlocks**, saved per player and synced:
  - crafting, picking up or holding an item, or reaching a GT tier;
  - pure gates (done when their requirements are);
  - named events each art fires where it fits, through one call, `Codex.event(player, key)`. An event fired before its
    requirements are done is remembered and lights the research later.
- **Starlight's events:** constellations discovered and attuned, the first look at the sky, Valier's tiers.
- **Ember's events** (agreed with Sorcery 28 Nov):

  | Key | Fired when |
  | --- | --- |
  | `embers.gauge.used`, `embers.lens.used` | the player first reads a machine with the Atmospheric Gauge or Tinker's Lens |
  | `embers.ruins.found`, `embers.golem.met` | the player enters a Small Ruin; hits or is hit by an Ancient Golem |
  | `embers.first.bore`, `embers.first.activator` | a Bore or Activator the player placed first makes ember |
  | `embers.first.emitter_network` | the player links an emitter to a receptor with the Tinker's Hammer |
  | `embers.ember.<n>` | ember made in the player's machines passes 1k, 10k, 100k, 1M |
  | `embers.tool.part.<kind>`, `embers.tool.made` | the player first makes a forged-tool part of that kind; first assembles a tool |

  Machines remember who placed them (one UUID each), so the events reach the right player, and only when that player
  is online. Each check runs only when the machine already does the work, so it costs nothing extra a tick.

### Forged tools (Embers builds; Sorcery's infusion plugs in)

Tools built from parts, with parts that can be swapped and specific parts that make the tool better. The idea follows
Tinkers' Construct; the code and art are Valier's own, and nothing is copied from it. GTNH already ships Tinkers'
Construct, so these are the magic route rather than a copy:
- every forged tool is a socket host;
- its parts decide its host tier, so better parts open more sockets;
- parts carry ember and starlight traits.

- **Parts:**
  - a **head**, which decides the tool kind and its mining level, speed and damage;
  - a **binding**, which adds durability and one trait slot;
  - a **handle**, a durability multiplier.
- **GT parts count:** a GregTech tool head is a head, a GT rod is a handle and a GT ring is a binding, each of its
  material. So any GT material works, and GT's own machines gate the high-tier parts. Stats come from GT's material
  data (durability, speed, tool quality), so they stay in line with GT tools.
- **Ember makes and improves parts:**
  - **Steam:** new head, binding and handle stamps for the Stamper. They cast parts from the Melter's molten copper,
    bronze, iron and Dawnstone (a head costs 2 ingots, a binding half an ingot, a handle one ingot).
  - **Assembly at the Dawnstone Anvil:** strike the parts together with the Tinker's Hammer. The anvil also swaps a part
    (the old part comes back worn) and repairs with the head's material.
  - **LV:** the Rune Scribe etches a rune into a part, which then holds the rune as a trait without using a socket.
  - **MV:** the Starforge folds a head, raising its quality one grade for ember and starlight.
- **Starlight infuses parts:** the Luminous Table and the altars infuse parts with starlight (starlit: faster at night)
  and, from HV, attune them to a constellation. Sorcery builds these on Embers' part API.
- **Material traits:**
  - Dawnstone: kindling, a smelting chance;
  - Starmetal: starlit;
  - Duskmetal: both, at half strength;
  - Sunsteel (EV): radiant.
  GT metals carry no traits; their GT stats are their strength.
- **Broken, not lost:** at zero durability a tool stops working but keeps its parts and sockets until it is repaired.
- **Balance:** a forged tool's mining stats never beat the same material's GT tool. Its edge is sockets and traits, and
  both cost ember or starlight to use.
- **Part API (agreed with Sorcery):**
  - part item `valiermagic:tool_part`, NBT `{Kind, Material, Traits[{Id, Level}]}`;
  - tool NBT `ValierMagic.Tool {Parts, Broken}`;
  - `ToolTraits.register(id, effect)`: traits use the socket effect hooks, so a trait and a socketable share one code
    path.
- **v1 (batch 4, EV):** pickaxe, axe, shovel and sword, Steam to EV parts (Sunsteel heads), the anvil, rune etching, folding, the three
  traits and Sorcery's starlit infusion. Later ages added the LuV hammer and excavator, tool cores,
  Reinforced levels and Eternal tools.
- **After 1.0.0:** forged armour from plates and forged bows. Both need new part kinds, models and balance work against
  GTNH's armour and bows, so they are left for a later release rather than rushed in.

### GTNH quests (BetterQuesting)

Valier Magic gets its own quest line in GTNH's quest book, built batch by batch with the content it covers.

- **Shape:** one "Valier Magic" tab beside Novice and Adept Thaumaturgy. It runs in columns by GT age, with Ember quests
  above, Starlight quests below and Confluence quests between. Later ages may split it into three tabs: Steam to MV,
  HV to EV, and IV on.
- **Tied to GTNH's own quests:** each age's first magic quest requires GTNH's milestone quest for that tier (Welcome to
  Steam, Welcome to LV, Tier 2 (MV), up to Tier 8 (UV)), so the magic line never runs ahead of the main progression.
  The first Ember quest also requires And So It Begins' early quest, as Novice Thaumaturgy does.
- **Quests follow the research map:** first ember from a Bore, the Activator, an emitter network, the Melter and
  Stamper, the Mixer and Dawnstone, the first starlight, the Luminous Table, the Socketing Table, Kindled Crystals, each
  age's station and generator, the hybrid sets.
- **Tasks and rewards in the GTNH style:** retrieval and crafting tasks on our items; rewards of GTNH loot bags of the
  matching tier and coins, plus Valier Magic items (Ember Shards, Star Charts, a rune stencil). Quest text is literal
  English with GTNH's colour per tier.
- **Quests and research:** completing a quest lights the matching research (Sorcery's BQ-to-Codex bridge, optional
  when BetterQuesting is loaded). The reverse needs no code, since a quest's task is the same item the research asks
  for.
- **Built and shipped:** a short spec per quest in the repo (`quests/`). A tool turns it into BetterQuesting's own
  DefaultQuests files with fixed ids, so updates replace quests cleanly and keep players' progress.
- **Tested on the test server:** it is installed into the test world, and a self-test checks that every quest is
  there, every prerequisite (ours and GTNH's) resolves, every item exists, and a test player completes a quest.
- **On Valier:** the main session backs up the world's quest database, runs the installer (it copies our line into
  DefaultQuests and adds it to the tab order), then runs `/bq_admin default load`. Progress is kept per quest id.
- **After a GTNH pack update,** which replaces DefaultQuests, the installer runs again before `default load`. That step
  goes into the main session's upgrade checklist. Valier Magic logs a warning at start when its quest line is missing.
- **Who:** Embers builds the spec, tools, installer and test, and writes the Ember and Confluence quests. Sorcery
  writes the Starlight quests and the BQ-to-Codex bridge. Each batch adds its age's quests.

## Steam

Steam is Embers alone: the machines that already exist, plus the start of the socket path, so a player reaches LV
with a heat-bearing tool and one or two augments.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Ember Bore, Activator, emitters, Melter, Stamper, Mixer | machines | Embers | built: ember from deep stone, GT metals melted and stamped, Dawnstone mixed | caminite, bronze and copper plates, GT hammer |
| Dawnstone Anvil | station | Embers | tempers heat-full hosts with Ember Crystals and the Tinker's Hammer, repairs tools with their own material, breaks items into parts; replaces the grid's tempering recipe | Dawnstone plates (Mixer), bronze, GT hammer |
| Superheater, Blasting Core | augments | Embers | built: cooked drops and burning hits; blasts that hurt monsters, never blocks | copper, iron, Ember Crystal, GT hammer |
| Caster Orb, Flame Barrier | augments | Embers | an ember bolt on a swing; a barrier that burns attackers | bronze plates, Ember Crystal |
| Ember Jar | item | Embers | carries ember; augments that need ember draw from it, as in Embers | glass, copper plates |
| Socket tier I | sockets | core | built: up to 2 sockets, Steam socketables, crafting grid | heat + Ember Crystals |

## LV

LV is where the schools meet: starlight arrives, and the first machines that need both energies appear, led by the
Socketing Table.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Socketing Table | machine | both | socket tier II; socketing and unsocketing cost ember and starlight; pipe-fed | LV hull, LV circuit, Dawnstone plates, a Rock Crystal |
| Starfire Hearth, Ember Prism | machines | both | built: starlight to ember (1:8) and ember to starlight (32:1) | Dawnstone plates, Rock Crystal or Aquamarine, LV circuit (moving off Starmetal, which is MV) |
| Kindled Crystal | socketable (GEM) | both | a Rock Crystal fired with ember in the Starfire Hearth: more heat from use, fire damage and a smelting chance, scaled by the crystal's size | Starfire Hearth, Rock Crystal |
| Rune Scribe | machine | both | cuts runes from GT plates: ember for the heat, starlight for the inscription | LV hull, LV circuit, Dawnstone |
| Steel runes: Mending, Haste, Warding | socketables (RUNE) | both | repair from an Ember Jar; mining speed; armour | steel plates, Rune Scribe |
| Rock Crystal gems | socketables (GEM) | Sorcery | size, purity and cut as strength, efficiency and growth | Luminous Table cut |
| Starlight Generator Mk I | generator | Sorcery | 32 EU/t at full night (64 EU per starlight), a GT source, so Grid Plugs connect | LV hull, LV circuit, tin cable |
| Dawnstone-framed lens | part | Sorcery | a lens that loses no starlight | Dawnstone plates |
| Hearthfire set | set | both | Superheater + Kindled Crystal: heat from use x1.5 and furnace XP from cooked drops | socket tier II |

## MV

MV brings Starmetal (EBF at 1800 K) and the first hybrid alloy, Duskmetal, which every later hybrid part is made from.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Liquid starlight, Starmetal source | fluid, ore step | Sorcery | iron ore soaked in liquid starlight becomes Starmetal ore for GT processing | MV, Starlight Crafting Altar |
| Duskmetal | GT material | both | Dawnstone + Starmetal alloy (BartWorks Werkstoff, Embers id range): foils, rods, frames for hybrid parts | MV mixer, EBF 1500 K |
| Starforge | station | both | tempers hosts to levels 3 and 4: ember heat, starlight quench; socket tier III | MV hull, MV circuit, Duskmetal frame |
| Starlight Crafting Altar | altar | Sorcery | Astral tier 2, built with Dawnstone plates and a Copper Cell | MV, Dawnstone |
| Ember-charged lens | part | both | a Sorcery lens charged with ember: pushes starlight further, burns what stands in the beam | Duskmetal, Ember Crystal |
| MV augments, aluminium runes | socketables | Embers, both | built: augments raised to MV with Starmetal plates; runes of Reach and Vigor | MV assembler, aluminium |
| Starlight Generator Mk II | generator | Sorcery | 128 EU/t at full night | MV hull, MV circuit |
| Duskmetal tools and armour | equipment | both | GT tools and armour from Duskmetal; good hosts (higher host tier) | GT tool parts, Duskmetal |

## HV

HV is where sockets turn into builds: constellation gems, the hybrid sets and the Inferno Forge for the top host
levels.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Attunement Altar | altar | both | attunes a tiered crystal to a constellation while it is in the sky; ember heats the altar so an attunement holds | HV hull, HV circuit, Duskmetal, Ember Receptor |
| 16 constellation gems | socketables (GEM) | Sorcery | regeneration, damage reduction, mining area, speed, ore yield, auto-smelt, reach and more | Attunement Altar, crystal step 3 (laser engraver, Starmetal lens) |
| Inferno Forge | multiblock | Embers | tempers hosts to levels 5 and 6 with ember and Ember Crystals; socket tier IV | HV hull, HV circuit, stainless steel, Duskmetal |
| Ember-fed rituals | ritual | Sorcery | a ritual pedestal fed ember doubles its range: growth, smelting field, drain, quarry | ember emitter into the pedestal |
| Hybrid sets | sets | both | Forgefire (Fornax + heat augment), Starbore (Evorsio + Blasting Core: area mining follows GT veins), Emberward, Comet, Kindled Growth | socket tier IV |
| Stainless runes | socketables (RUNE) | both | runes of Lumen and Tracking | stainless steel plates |
| Starlight Generator Mk III | generator | Sorcery | 512 EU/t at full night | HV hull, HV circuit |
| Socket tier IV (Resonant) | sockets | Embers | a tier-3 Socket Frame raises sockets to HV at the Socketing Table | HV circuit, stainless steel, Starmetal rod |
| HV augments | socketables | Embers | augments raised to HV; new Resonating Bell (finds nearby ores), Winding Gears (jump and fall), Rocket Booster (dash) | HV assembler |
| Ember Relay, Beam Splitter | transport | Embers | ember networks that bend and branch; the relay passes four times an emitter's burst (160) | stainless steel, Dawnstone |
| Heat Coil, Geologic Separator | machines | Embers | the Heat Coil smelts with ember; the Separator takes the Melter's byproduct fluids, as GT's ore lines do | HV hull, HV circuit |
| Ember Siphon | machine | Embers | pulls ember out of a Copper Cell network into items (jars, tools) | HV circuit |
| Looking Glass, Star Charts | items | Sorcery | discovers tonight's constellations one look at a time; charts reveal one (Small Ruins drop them) | MV, glass lens |
| Resonant crystal step, Starmetal lens | parts | Sorcery | crystal tier 2 to 3 at the altar; the HV laser engraver's lens | HV laser engraver |
| Ember tab and Confluence tab | research | Embers, both | every Embers entry on the research map, with its triggers; the hybrids, the bridge and the HV sets on Confluence | the map |

## EV

EV's centrepiece is the Astral Forge, built by both schools together, which makes Sunsteel for the celestial tier of
gear and sockets.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Astral Forge | multiblock | both | an ember heat chamber under a starlight lens array; smelts Sunsteel and forges celestial parts | EV hull, EV circuits, titanium, Duskmetal frames |
| Sunsteel | GT material | both | Dawnstone + Starmetal + titanium (BartWorks Werkstoff); hot ingots need GT's vacuum freezer | Astral Forge, vacuum freezer |
| Celestial Socketing Altar | station | both | socket tiers V and VI | EV hull, EV circuit, Sunsteel |
| Celestial Altar | altar | Sorcery | Astral tier 3 | EV, Sunsteel |
| Sunsteel armour and tools | equipment | both | best hosts so far; a full armour set with four matching hybrid sets gives a set-of-sets bonus | GT tool parts, Sunsteel |
| Titanium runes | socketables (RUNE) | both | runes of Flight Step and Stillness | titanium plates |
| Starlight Generator Mk IV | generator | Sorcery | 2048 EU/t at full night | EV hull, EV circuit |
| Forged tools v1 | equipment | Embers (+ Sorcery infusion) | pickaxe, axe, shovel and sword from parts, Steam to EV materials, Sunsteel heads; starlit and attuned parts | the Dawnstone Anvil, the Stamper's part stamps |
| Alchemy: Exchange Tablet and Alchemy Pedestals | multiblock | Embers | Embers' transmutation, fed ash of five aspects (iron, copper, lead, silver, Dawnstone); makes rare Embers parts, never GT materials | EV hull, Sunsteel |
| Crystal Cell, Ember Injector | machines | Embers | a growing ember store (millions of ember); the injector grows Ember Crystals from clusters | EV circuit, Sunsteel |
| Wildfire Core, Combustion Chamber, Catalytic Plug | parts | Embers | a stronger ember source; machine accelerators that burn fuel and catalyst for speed, with a cap and a running cost | EV parts |
| Ashen cloak, leggings and boots | equipment | Embers | ember-proof armour, each a host with its own set | Sunsteel, ash |
| Blazing Ray, Cinder Staff | weapons | Embers | ember weapons fed by Mantle Jars | Sunsteel |
| EV augments | socketables | Embers | Eldritch Insignia (repels monsters), Intelligent Apparatus (more XP), Focal Lens (beam range), Shifting Scales (damage shield) | EV assembler |
| Constellation mantles | equipment | Sorcery | a cape attuned to a constellation; a host for gems | Celestial Altar |
| Confluence Codex, naming and art pass | identity | Embers (art together) | the one book; one look for both arts | the map |

## Every age stronger and broader

The user's rule: the magic gets more powerful with each tier and brings more and more items and blocks, so the late
game is as broad and deep as Thaumcraft and its add-ons. Each age from HV on brings at least ten new items and blocks
across the two arts, and raises every measure below.

| Age | Socket tier, sockets per host | Power factor (1.6^tier) | Top hybrid material (host, tool parts) | Starlight generator at full night | Ember network (relay burst, top store) |
| --- | --- | --- | --- | --- | --- |
| Steam | I, 2 | 1.0 | Dawnstone | none | 40 a burst, Copper Cell 24k |
| LV | II, 3 | 1.6 | Dawnstone, steel | Mk I 32 EU/t | 40, 24k |
| MV | III, 4 | 2.6 | Duskmetal | Mk II 128 EU/t | 40, Mantle Jar 2k on the player |
| HV | IV, 5 | 4.1 | Duskmetal, stainless | Mk III 512 EU/t | relay 160, 24k cells chained |
| EV | V, 6 | 6.6 | Sunsteel | Mk IV 2,048 EU/t | 640, Crystal Cell 1M+ |
| IV | VI, 6 | 10.5 | Astralite (Starmetal, tungstensteel, liquid starlight) | Mk V 8,192 EU/t | 2,560, 4M |
| LuV | VII, 7 | 16.8 | Dawnforged steel (Dawnstone, HSS-G) | Mk VI 32,768 EU/t | 10,240, 16M |
| ZPM | VIII, 7 | 26.8 | Nova alloy (naquadah, Sunsteel) | Mk VII 131,072 EU/t | 40,960, 64M |
| UV | IX, 8 | 42.9 | Eventide (neutronium, Astralite) | Mk VIII 524,288 EU/t | 163,840, 256M |
| UHV | X, 8 | 68.7 | Cosmic Sunsteel (Sunsteel, cosmic neutronium) | Mk IX 2,097,152 EU/t | 655,360, Ember Singularity 1B |
| UEV | XI, 8 | 110 | Starforged Infinity (infinity, Eventide) | Mk X 8,388,608 EU/t | 2,621,440, 4B |
| UIV | XII, 8 | 281 | Transcendent Sunsteel (transcendent metal) | Mk XI 33,554,432 EU/t | 10,485,760, 16B |
| UMV | XIII, 8 | 450 | SpaceTime Astralite (spacetime) | Mk XII 134,217,728 EU/t | 41,943,040, 64B |
| UXV (the last tier) | XIV, 8 | 720 | Starmatter Eventide, then Confluent Magmatter (magmatter) | Mk XIII 536,870,912 EU/t | 167,772,160, the Eternal Store |

- **Power:** socket tier and its 1.6^tier factor, a better hybrid material for hosts and forged-tool parts (higher host
  tier, so more sockets), generators that follow GT's voltages, and ember networks that carry four times more each age.
- **Machines get faster and bigger:** every Embers machine gets a tiered successor or a multiblock (Melter to Heat Coil
  to the Inferno Forge's smeltery mode, cells to the Crystal Cell), and every Sorcery altar a higher tier.
- **Balance:** magic may make GT machines or players faster only with a cap and a running cost in ember or starlight,
  never as a replacement for GT parts or circuits. Each age's items need that age's GT parts.

## IV

IV opens the sky beyond the planet: starlight is stronger in space dimensions, and the gateway links the player's
places.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Astralite | GT material | both | Starmetal + tungstensteel quenched in liquid starlight: IV hosts and tool heads | IV EBF, Lightwell |
| Starlight Collectors and Relays | network | Sorcery | collectors gather starlight and relays carry it between them: the starlight network | IV hull and circuits, Astralite |
| Nebula collectors | collectors | both | starlight in space dimensions, stronger the further out | Galacticraft planets, IV hull |
| Iridescent Altar | altar | Sorcery | Astral tier 4: the last altar step, with constellation-focused recipes | IV, Astralite |
| Fountain | multiblock | Sorcery | a liquid-starlight fountain that augments a GT ore vein below it (more yield, never new ores) | IV hull, Astralite |
| Ember Turbine | multiblock | Embers | ember to EU at IV scale, a GT dynamo hatch output | IV hull, Astralite turbine parts |
| Archaic Geysers | world | Embers | ember vents in the Nether (retro-gen, guarded as all structures) that an Ember Siphon taps | worldgen |
| Grandhammer, Tyrfing | weapons | Embers | great weapons: area strikes; armour-piercing on the strong; both hosts | Astralite |
| Beam Cannon | machine | Embers | an ember beam turret against monsters (never players or blocks) | IV hull, Focal Lens |
| Socket tier VI, tungstensteel runes | sockets, runes | both | Celestial Socketing Altar tier VI; runes of Sight and Anchoring | tungstensteel |
| Starlight Generator Mk V | generator | Sorcery | 8,192 EU/t at full night | IV hull, IV circuit |
| Forged-tool Astralite parts | equipment | Embers | Astralite heads and bindings with the "astral" trait (stronger under open sky) | Astralite |

## LuV

LuV brings the assembly line: the first sockets made by machine, the Dawn reactor and the observatory.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Dawnforged steel | GT material | both | Dawnstone + HSS-G, forged in the Astral Forge: LuV hosts and parts | Astral Forge, LuV EBF |
| Dawn Reactor | multiblock | both | burns Ember Crystals in a starlight-cooled core: a late ember source at LuV scale | assembly line, LuV circuits |
| Observatory | multiblock | Sorcery | finds every constellation of the night and tracks the minor ones; raises attunement strength | LuV hull, Dawnforged steel |
| Spectral relays | transport | Sorcery | the starlight network's long links: wireless between relays in sight of each other | LuV circuit |
| Celestial crystal cultivation | machine | Sorcery | grows celestial crystals, the LuV crystal step | Lightwell, LuV |
| Socket tier VII | sockets | both | sockets raised by the assembly line, up to 7 per host | assembly line, HSS-G |
| HSS-G runes | runes | both | runes of Phasing and Rebirth | HSS-G plates |
| Ember Charger, Ember Cartridges | items | Embers | charges ember items fast; cartridges hold ten Mantle Jars' worth | LuV circuit |
| LuV augments | socketables | Embers | Cinder Jet (flight bursts), Inflictor Gem (chooses the damage type taken) | assembly line |
| Starlight Generator Mk VI | generator | Sorcery | 32,768 EU/t at full night | LuV hull, LuV circuit |
| Forged-tool Dawnforged parts, hammer and excavator | equipment | Embers | 3x3 and 5x5 tool kinds with Dawnforged heads | Dawnforged steel |

## ZPM

ZPM is constellation forging: two attunements in one gem, and starlit parts for Valier Magic's own machines.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Nova alloy | GT material | both | naquadah + Sunsteel: ZPM hosts and parts | ZPM EBF |
| Constellation forging | station | both | two constellations in one gem, at the Astral Forge's ZPM tier | ZPM circuits, Nova alloy |
| Starlit circuit parts | parts | both | parts for Valier Magic machines only (never replacing GT circuits) | ZPM circuit assembler |
| Ember Infusion Matrix | multiblock | Embers | infuses gear with ember traits at scale, the Embers alchemy's top machine | ZPM hull |
| Perk constellations | progression | Sorcery | Astral-style perk tree: each attunement unlocks perks; ZPM raises the level cap | Observatory |
| Socket tier VIII, naquadah runes | sockets, runes | both | runes of Storm and Stillwater | naquadah plates |
| Starlight Generator Mk VII | generator | Sorcery | 131,072 EU/t at full night | ZPM hull, ZPM circuit |
| Forged-tool Nova parts | equipment | Embers | Nova heads; a fourth part slot (an ember core) | Nova alloy |

## UV

From UV the schools follow GTNH to its endgame dimensions, where starlight is strongest.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Eventide | GT material | both | neutronium + Astralite: UV hosts and parts | UV EBF |
| Starfire Reactor | multiblock | both | ember and starlight fused: UV-scale EU with a running cost of both | UV circuits, Eventide |
| Cosmic sets | sets | both | sets of four across both arts, for the four-socket builds of late hosts | UV, socket tier IX |
| Astral Gateway | multiblock | Sorcery | links the player's own places (gateways and Personal Spaces) | UV circuits, Eventide |
| Endgame starlight | world | Sorcery | collectors and gems grow stronger in GTNH's endgame dimensions | Galacticraft endgame planets |
| Socket tier IX, neutronium runes | sockets, runes | both | runes of Eclipse and Nadir | neutronium plates |
| Ember Charger Mk II, Grand Cartridge | items | Embers | charges every ember item in the player's inventory at once | UV circuit |
| Starlight Generator Mk VIII | generator | Sorcery | 524,288 EU/t at full night | UV hull, UV circuit |
| Forged-tool Eventide parts | equipment | Embers | Eventide heads; the "nightfall" trait (stronger with each kill at night) | Eventide |

## UHV

UHV is the stellar age: gems of three attunements and an ember store the size of a hold.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Cosmic Sunsteel | GT material | both | Sunsteel + cosmic neutronium: UHV hosts and parts | UHV EBF, Astral Forge |
| Nova Crucible | multiblock | both | fuses three constellations into one stellar gem, heated by ember and sealed by starlight | UHV circuits, Cosmic Sunsteel |
| Stellar gems | socketables | Sorcery | the three-attunement gems the Crucible makes | Nova Crucible |
| Ember Singularity | multiblock | Embers | a Crystal Cell network compressed into one store of a billion ember | UHV hull, Cosmic Sunsteel |
| Celestial Array | multiblock | Sorcery | links several gateways' collectors into one starlight supply | UHV circuits |
| Constellation sets | sets | both | sets of five, across both arts | socket tier X |
| Socket tier X, cosmic runes | sockets, runes | both | runes of Aeon and Hollow | cosmic neutronium plates |
| Dawn Reactor Mk II | multiblock | both | the late ember source at UHV scale | UHV circuits |
| Starlight Generator Mk IX | generator | Sorcery | 2,097,152 EU/t at full night | UHV hull, UHV circuit |
| Forged-tool Cosmic parts | equipment | Embers | Cosmic heads; a fifth part slot (a starlight core) | Cosmic Sunsteel |

## UEV

UEV closes the long road for now: the Heart of the Forge, the gate that shares starlight between worlds, and Starforged
Infinity.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Starforged Infinity | GT material | both | infinity + Eventide, forged in the Nova Crucible: UEV hosts and parts | UEV EBF, Nova Crucible |
| Heart of the Forge | multiblock | Embers | the last ember source: an Ancient Motive Core reawakened in Starforged Infinity | UEV circuits |
| Gate of Worlds | multiblock | Sorcery | shares starlight between dimensions, and links gateways across them | UEV circuits, Starforged Infinity |
| The Confluence Crown | equipment | both | a crown host that takes one socket of every art and wakes when worn with four hybrid sets | Starforged Infinity |
| Socket tier XI, infinity runes | sockets, runes | both | runes of Genesis and Ending | infinity plates |
| Starlight Generator Mk X | generator | Sorcery | 8,388,608 EU/t at full night | UEV hull, UEV circuit |
| Forged-tool Starforged parts | equipment | Embers | Starforged heads; the Grandhammer of the Confluence | Starforged Infinity |

## UIV and UMV: the endgame ladder

Past UEV, Valier Magic follows GTNH's last ages through its endgame machines: each age's alloy is made in GTNH's own
endgame multiblocks (the Dimensionally Transcendent Plasma Forge, the Forge of the Gods) from GTNH's endgame materials,
so the magic never runs ahead of the main game.

| Age | Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- | --- |
| UIV | Transcendent Sunsteel | GT material | both | Sunsteel + transcendent metal, made in the Plasma Forge: UIV hosts and parts | DTPF |
| UIV | Ember Lattice | transport | Embers | wireless ember between stores in any dimension, as GT's wireless EU does for power | UIV circuits |
| UIV | Chrono Forge | multiblock | Embers | tempers hosts to their seventh and eighth levels | Transcendent Sunsteel |
| UIV | Astral Nexus | multiblock | Sorcery | lifts the perk tree's cap; attunements to minor constellations | UIV circuits |
| UIV | Socket tier XII, transcendent runes; Mk XI | sockets, generator | both | runes of Stillfall and Kindling; 33,554,432 EU/t at full night | UIV parts |
| UMV | SpaceTime Astralite | GT material | both | Astralite + spacetime, in the Plasma Forge: UMV hosts and parts | DTPF |
| UMV | Rift Bore | multiblock | Embers | digs ember from the void between dimensions | UMV circuits |
| UMV | Celestial Engine | multiblock | Sorcery | turns a night's starlight into a day's (starlight by day, at a cost) | UMV circuits |
| UMV | Set of sets | sets | both | a full armour set whose four hybrid sets wake a fifth bonus | socket tier XIII |
| UMV | Socket tier XIII, spacetime runes; Mk XII | sockets, generator | both | runes of Before and After; 134,217,728 EU/t at full night | UMV parts |
| both | Forged-tool parts per age | equipment | Embers | each age's alloy as heads and bindings, a trait each (timeless, starborn, ...) | that age's alloy |

## UXV: the Confluence ascendant (the endgame)

UXV is GTNH's last real tier (the user's words), so it is Valier Magic's true endgame: everything both arts have made
comes together in GTNH's last materials, made in the Forge of the Gods.

| Item | Kind | School | What it does | Gate |
| --- | --- | --- | --- | --- |
| Starmatter Eventide | GT material | both | Eventide + star matter, in the Forge of the Gods: UXV hosts and parts | Godforge |
| Confluent Magmatter | GT material | both | magmatter with every earlier hybrid alloy, in the Forge of the Gods: the last hosts and parts | Godforge, magmatter |
| Stellar Hearth | multiblock | both | ember and starlight fused at star scale, with a running cost of both | UXV circuits |
| Constellation Forge Prime | station | both | four attunements in one gem | Starmatter Eventide |
| The Eternal Forge | multiblock | Embers | the last ember source: never runs dry, holds the Eternal Store | UXV circuits, Confluent Magmatter |
| Throne of Stars | altar | Sorcery | the last altar: a mantle of all sixteen constellations | UXV circuits |
| Confluence Ascendant | equipment | both | the last armour: each piece takes a socket of every family, and the four together wake every hybrid set | Confluent Magmatter |
| The Last Hammer | equipment | Embers | the final forged tool, every trait in one | Confluent Magmatter |
| Socket tier XIV, star-matter and magmatter runes | sockets, runes | both | the last socket tier; runes of Nova, Hearth and Eternity | star matter, magmatter plates |
| Starlight Generator Mk XIII | generator | Sorcery | 536,870,912 EU/t at full night (UXV at one amp) | UXV hull, UXV circuit |
| Ascension | research, quest | both | the capstone of the research map and the quest line | everything above |

## Who builds what, and in what order

The Embers session leads and owns the socket core; each school builds its half of every hybrid; the Astral Forge and
the balance numbers are done together.

| Area | Owner |
| --- | --- |
| Socket core: tiers, sets registry, Socketing Table, rune framework and Rune Scribe | Embers |
| Augments, Dawnstone Anvil, Starforge, Inferno Forge, Kindled Crystal, Ember Jar, the bridge | Embers |
| Crystal and constellation gems, Sorcery sets, generator line, altars, rituals, lenses, liquid starlight | Sorcery |
| Duskmetal (Embers id range), Sunsteel (Sorcery id range) | Embers, Sorcery |
| Research map framework (model, unlocks, saving and sync, screens, page renderers), Basics and Starlight tabs | Sorcery |
| Ember tab and its triggers, forged tools and the part API, the identity and naming pass | Embers |
| Starlight infusion and attunement of parts, on the part API | Sorcery |
| Astral Forge, socket balance numbers, hybrid sets, the Confluence tab, the combined book's art | together |

Batches, each tested on the test server (self-tests, perf, Valier pipes, barrels and Grid) with NEI pages and
dev-client screenshots before it is merged:

1. **Steam and LV (done, main 5dd8911):** socket tiers I and II, sets registry, Socketing Table, Kindled Crystal and the Hearthfire set, Rune
   Scribe and three steel runes, Dawnstone Anvil, the bridge moved off Starmetal; Sorcery: crystal gems, Starlight
   Generator Mk I, Dawnstone-framed lens, Luminous Table NEI page.
2. **MV (done, main 585e503):** Duskmetal, Starforge, socket tier III, aluminium runes, Ember Jar and Caster Orb;
   Sorcery: liquid starlight and the Starmetal source, Starlight Crafting Altar, ember-charged lens, Mk II. Also WAILA
   for every block of both arts, and Sorcery's research map framework with the Basics and Starlight tabs.
3. **HV (next):** everything in the HV table:
   - Embers: Inferno Forge, socket tier IV, HV augments, relays and splitter, Heat Coil and Geologic Separator, Ember
     Siphon, stainless runes, the Ember and Confluence tabs with Ember's triggers, the hybrid sets;
   - Sorcery: Looking Glass and Star Charts, the Resonant step, Attunement Altar, the 16 constellation gems, rituals,
     Mk III;
   - both: the Valier Magic quest line from Steam to HV.
4. **EV (right after HV, the user's order):** everything in the EV table, with forged tools v1 (Steam to EV parts and
   Sunsteel heads; Sorcery's starlit and attuned infusion), the Confluence Codex and the naming and art pass, and the EV
   quests.
5. **IV**, then 6. **LuV**, 7. **ZPM**, 8. **UV**, 9. **UHV**, 10. **UEV**, 11. **UIV**, 12. **UMV** and 13. **UXV**, the
   last tier ("UXV is the last real tier": there is no MAX batch). One batch per age, each with its table above, its
   forged-tool material, its socket tier and its quests, merged into main when green.

The mod goes on Valier only when the user says so, as one tested jar, installed by the main session.

## User decisions (28 Nov 2026)

The user answered five open Sorcery questions (asked through the main session). Each took the recommended option.

1. **Throne of Stars (UXV): one per team.** A ServerUtilities team may raise one Throne in any dimension. A player
   without a team counts as a team of one. A second Throne for the same team, or one placed by no player, drops back
   as an item. Breaking a Throne frees its team's place. (Before: one per world.)
2. **Starlight quest rewards: GTNH's tier rewards at every age.** Each age's first quest gives that age's GTNH loot
   bag and coins on the step GTNH's own tier quests use, in Dark Wizard coins:
   - loot bags LV 4, MV 5, HV 6, EV 7, IV 8, LuV 41 (x2), ZPM 42 (x2), UV 43 (x2), UHV 44 (x2);
   - GTNH has no bag above UHV, so UEV, UIV, UMV and UXV give 3, 3, 4 and 5 UHV bags;
   - coins: Dark Wizard at LV-MV, I at HV, II at EV-IV, III at LuV-ZPM, IV from UV (1, 2, 3, 4, 5, then 8 at UXV).
   (Before: XP only from EV up.)
3. **Forged-tool infusion caps stay fixed for now.** The Attunement Altar attunes a part at level 4, the Astral
   Nexus at level 5, and the Crystal Growth Pool soaks starlit up to level 6. Revisit when forged tools reach IV and up.
4. **Gate of Worlds (UEV) stays as it is.** It links to any dimension, needs open sky on departure only, and costs
   8,000 starlight a trip.
5. **Age alloy tool stats keep doubling.** Durability doubles each age (5,120 at EV, about 2.6M at UXV), quality
   +1, speed +4.
6. **Unbreakable forged tools (like Tinkers' Reinforced).** Embers' reinforcement levels cut wear at earlier tiers.
   The last step, Eternal, makes the tool unbreakable:
   - it is Sorcery's, at UV: the Celestial Crafting Altar with a UV circuit gate, for 32,000 starlight and 16,000
     ember;
   - unbreakable belongs to the whole tool, not a part. The step works on a fully reinforced tool, and an Eternal tool
     stays unbreakable through any part swap.

## After 1.0: the dual-art set (1.1 to 1.5)

The user's plan after 1.0.0 is a set of combined systems that use both arts together, under the Confluence name. Every
age's advanced content runs on **Quintessence**, the fused resource. The full design is the proposal Doc
"Valier Magic: the dual-art set" (shared notes folder `valier-magic-dual-art-proposal.md`). The user answered every
question in it.

| Release | System | Status |
| --- | --- | --- |
| 1.1 | **Confluence Circles**: rings round a Confluence Stone (5x5 at LV to the 21x21 Grand Ring at UHV), heartstones LV to UXV, Quintessence and the Fusion Working, the Confluence Hatch, 16 Embers rites, Sorcery's sky rites and the eight summoned bosses (HV to UEV) whose trophies make the heartstones | in testing |
| 1.2 | **Confluence Alchemy**: the Athanor (13 coils), 21 aspects, elixirs, infusions; CropsNH crops | planned |
| 1.3 | **Combined gear**: the Confluence Gauntlet, armour, weapons, tools and baubles | planned |
| 1.4 | **Automata**: spirit lanterns, the Lantern Companion, capped mobile automata | planned |
| 1.5 | **The deep tiers**: the Confluence Realm, the Confluence Engine, Ascension, Fallen Stars | planned |

The rules that carry over:
- mild risk only;
- other magic mods' materials from EV up by default (`confluence.crossMod = deep`), with a light path that stands alone;
- GT parts in every recipe;
- fully automatable;
- claims respected everywhere;
- performance first (circles are scheduler workers; area work walks at most 64 blocks a second).

Ideas came from Thaumcraft, Blood Magic, Witchery and other GTNH magic mods; no code or art was taken from them. The 1.1
split between the schools is in `valier-magic-1.1-circles-boundary.md` (shared notes).
