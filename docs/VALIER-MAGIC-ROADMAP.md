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
| VII and up | LuV+ | assembly line upgrades | that tier | 6 | that age's assembly-line parts |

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
- **Naming pass:** names that read as two separate mods are changed once, in batch 3. Registry names stay the same,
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
- **v1 (batch 3):** pickaxe, axe, shovel and sword, Steam to MV parts, the anvil, rune etching, folding, the three
  traits and Sorcery's starlit infusion. Hammers, armour from plates and bows come later.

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

## IV and beyond

From IV the schools follow GTNH into space and the assembly line: content gets rarer and bigger, and every step stays
behind that age's circuits.

| Age | Hybrid content | Gate |
| --- | --- | --- |
| IV | Celestial gateway (links to personal dimensions); nebula collectors (starlight in space dimensions, stronger there); tungstensteel runes; socket tier VI; Starlight Generator Mk V | IV hull and circuits, tungstensteel |
| LuV | Dawn reactor (a late ember source); socket tier VII by assembly line; Sunsteel upgrades; generator Mk VI | assembly line, LuV circuits, HSS-G runes |
| ZPM | Constellation forging (two attunements in one gem); starlit circuit parts for Valier Magic machines (never replacing GT circuits) | ZPM circuits, naquadah runes |
| UV and up | Cosmic sets and final gems; ties to GTNH's endgame dimensions, where starlight is strongest | UV circuits, neutronium runes |

One rule holds throughout: magic may make GT machines or players faster only with a cap and a running cost in ember or
starlight, never as a replacement for GT parts or circuits.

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
2. **MV:** Duskmetal, Starforge, socket tier III, aluminium runes, Ember Jar and Caster Orb; Sorcery: liquid starlight
   and the Starmetal source, Starlight Crafting Altar, ember-charged lens, Mk II. Also WAILA for every block of both
   arts, batch 1 included.
3. **One mod (new):**
   - the research map with all four tabs, every existing entry moved onto it;
   - the Confluence Codex and the naming and art pass;
   - Ember's triggers;
   - forged tools v1;
   - Sorcery: the map framework, the Starlight and Basics tabs, starlit infusion of parts.
4. **HV:** Inferno Forge, socket tier IV, the hybrid sets, constellation-attuned parts; Sorcery: Attunement Altar,
   constellation gems, rituals, Mk III.
5. **EV:** Astral Forge and Sunsteel (together), Celestial Socketing Altar, Sunsteel gear and radiant parts; Sorcery:
   Celestial Altar, Mk IV.
6. **IV and beyond:** one batch per age, planned when EV lands.

The mod goes on Valier only when the user says so, as one tested jar, installed by the main session.
