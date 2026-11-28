# Valier Magic: how Valier Embers and Valier Sorcery become one mod

Proposal, 28 Nov 2026. Written alongside the first Valier Embers slice; Valier Sorcery is being built in parallel.

## 1. Where things stand

| Piece | What it is | Licence | State |
|---|---|---|---|
| **Valier Magic core** (`valiermagic`) | Shared world-gen and retro-gen, self-test runner, config, Ember API, JSON model renderer; codex/journal, GT materials and Starlight API come from the Sorcery side | MIT | Built; core self-tests run on the test server |
| **Valier Embers** (`valierembers`) | Embers Rekindled 1.12 rewritten for 1.7.10/GTNH: Bore, Activator, emitters/receptors, Copper Cell, Dial, Melter, Stamper, Mixer, Bin, Small Ruins, Ancient Golem, Ancient Codex | MIT (upstream code and art are MIT) | First slice built and self-tested |
| **Valier Sorcery** (`valiersorcery`) | Astral Sorcery 1.12.2-1.8.5 port | GPLv3 (last GPL snapshot) | In progress |

The three jars stay separate until everything works. Only the combined Valier Magic goes live (user decision 12).

**Licence consequence:** the combined jar must be **GPLv3**, because Sorcery's code is GPLv3. MIT code (core, Embers) may be included in a GPLv3 work. The Embers MIT notices (`LICENSE-EMBERS.txt`) must still ship with it, and so must the source.

## 2. One progression through the GT ages

The two schools start one tier apart and then climb together. Each new tier is gated by GT materials and parts, so magic never skips GT progression, and each GT age offers something magical.

| GT age | Embers (fire, metal, machines) | Sorcery (stars, crystal, attunement) | Shared |
|---|---|---|---|
| **Steam** | Bore, Activator, emitter/receptor, Melter, Stamper, Mixer, Caminite, Dawnstone *(slice 1)* | (none) | Ancient Codex, Small Ruins, Ancient Golems |
| **LV** | Beam splitter, relay, Geologic Separator, Dawnstone Anvil (heat and the first sockets) | Rock Crystal, Aquamarine, Luminous Crafting Table, Resonating Wand, starlight wells | **Ember-starlight Prism** (the main tie), Ember Dynamo (ember→EU) |
| **MV** | Pressure Refinery (ember + water, uses GT steam), Ember Injector crystal growth, alchemy tablet | Starlight Crafting Altar, lenses and lens colours, Starmetal (GT material) | Socket tier 2, Astral Tome × Codex cross entries |
| **HV** | Inferno Forge (augment levelling), Catalytic Plug | Celestial Altar, constellation rituals, perk gems | Starlight generator (starlight→EU) |
| **EV** | Wildfire core, ember reactor (big ember to EU) | Attunement perk tree, Celestial Collector | Socket tier 3; runes from EV materials |
| **IV-LuV** | Dawnstone-alloy augments with GT field generators | Celestial Gateway (between dimensions with a sky) | Rune smithing with tiered GT circuits |
| **ZPM-UV** | Ember fusion with GT plasma | Starmetal from GT neutronium-line processing | Magic multiblocks that need GT machine casings |
| **UHV+** | Endgame augment families | Endgame constellations | Infinite-tier socket gems (GT Infinity, Cosmic Neutronium) |

The rule, as Thaumcraft and Blood Magic do it in GTNH: each tier's key ingredient comes out of that GT age, never earlier, and each tier gives something GT can't (sockets, rituals, travel, dimension-sky power).

## 3. Energy: ember, starlight and EU

All conversions lose energy, so no loop can make power from nothing. The round-trip product is always below 1.

| Converter | Direction | Rate (proposed) | Notes |
|---|---|---|---|
| Ember Dynamo | ember → EU | 1 ember → **4 EU** | The Bore makes ~960 ember per coal and GT steam ~4800 EU per coal, so ember→EU stays a little behind a boiler + turbine |
| Ember Kindler | EU → ember | **8 EU** → 1 ember | Lets GT power run Embers machines late, at a loss |
| Starlight Generator | starlight → EU | by sky and time of day | Only in dimensions with a sky (config list) |
| **Ember-starlight Prism** | both ways | 1 ember ↔ 1 starlight, **20% lost each way** | The main tie between the schools; needs an LV casing |

The constants live in the core config (`energy.*`), so balance changes need no code. Interfaces: `IEmberStorage` / `IEmberPacketTarget` (core, built), plus a Starlight API (Sorcery side). The Prism accepts ember bursts like a receptor, so existing Embers networks plug into it.

## 4. Shared world generation and retro-gen (built)

- **New chunks:** generation runs *inside GregTech's own world generation*, through an entry in `GregTechAPI.sWorldgenList`. Dimensions where GT generates no ores use the core's generator.
- **Old chunks:** a lazy once-per-chunk pass.
  - Marker `Level.ValierMagic {feature: version}` in the chunk, so a feature never runs twice; raising a feature's version re-runs only that feature.
  - Queued on chunk load and worked off at the end of server ticks: 0.5 ms budget, at most 4 chunks a tick.
  - A chunk is only touched while it and every neighbour it writes into is already loaded; it never loads a chunk.
  - Measured: 256 chunks in 64 ticks, 0.24 ms a tick on average, 0.37 ms at worst.
- **Where:** Overworld, Nether, End and space dimensions by default. Never Personal Spaces.
- **Structures** are refused, and the refusal is recorded so the site is never tried again, when any of these is true:
  - a ServerUtilities claim within 4 chunks;
  - players spent more than 10 minutes in a chunk under or next to it;
  - any non-natural block or tile entity within 3 blocks.
- **Ores:** `OreHelper` places GT-family ores (GT `Materials`, BartWorks `Werkstoff`, GT++) through GT's own `OreManager`, only into fully natural stone. A Werkstoff ore (e.g. Starmetal) therefore looks and processes like any GT ore.
- Both schools register `Feature`s with school-prefixed ids (`embers.small_ruin`, `sorcery.rock_crystal`).

## 5. One journal

- **Engine:** one journal framework in the core (Sorcery side): chapters, pages, per-player knowledge saved on the server and synced.
- **Two books on it**, for fidelity: the **Ancient Codex** (Embers' art) and the **Astral Tome** (Sorcery's look).
- **Combined index:** with both books in the inventory a "Valier Magic" index page links them. Cross-school entries (the Prism, sockets, converters) appear in both.
- **Embers today:** the slice ships its own simple Codex screen over the same page data (`CodexPages`), ready to move onto the shared framework.

## 6. Shared art style

- **Embers keeps its upstream art (MIT):** warm palette, orange ember glow, caminite brick, dawnstone gold, dark iron.
- **Sorcery:** its own Valier-made art (its licence route forbids copying the 2018+ art), in a cool palette: starlight blue, marble white, aquamarine.
- **Shared rules:**
  - 16x16 textures with the same pixel density;
  - particles of one family (soft round glow, tinted per school);
  - one GUI frame style for the journal and any machine screens;
  - shared-tier items (Prism, socket hosts, runes) blend both palettes, with gold-orange rims around blue cores.
- Every texture's origin is logged in each project's `ASSETS-PROVENANCE.md`.

## 7. Sockets, augments and a power factor that scales through the ages

The user asked for gems, crystals and runes in equipment sockets, growing in power through the GT ages, with Thaumcraft-like breadth.

**Base (from Embers Rekindled's augments):**
- Any equipment (tools, armour, wands, later baubles) gains **heat** as it is used.
- At full heat it can be levelled: at the **Dawnstone Anvil** (Embers) or an **attunement altar** (Sorcery).
- Each level opens a socket. The host's own material tier caps how many it can have.

**Socketables, one framework (`com.valier.magic.socket.ISocketable`, NBT `ValierMagic.Sockets`, reserved in the core now):**
- Embers augments: Superheater, Blasting Core, Caster Orb, Flame Barrier, Eldritch Insignia, Intelligent Apparatus and more.
- Astral crystals and perk gems: power from crystal size and purity, as Astral's crystal tools do.
- **Valier runes:** new, cut from GT materials.

**Power factor** (the structure agreed with Valier Sorcery):
```
power = tierBase(GT tier of the socketable) x gradeMult(its grade I-V) x hostMult(the host)
tier bands widen ~1.6x a GT tier: Steam 1.0, LV 1.6, MV 2.6, HV 4.1, EV 6.6 ... UV ~40
```
- A socketable's tier comes from its GT material: e.g. a rune of Aluminium is LV, Titanium EV, Neutronium UV.
- It can be **upgraded a tier** with GT parts of the next voltage (assembler/autoclave), so a Steam gem can become an
  IV gem.
- Each socketed gem gains its own grade with use and keeps it when moved.
- Better hosts (higher-tier GT and Tinkers gear) multiply it.
- Slot kinds: GEM (Sorcery), AUGMENT (Embers), RUNE (both).
- So gear stays useful from Steam to late game, and GT progression feeds magic.

**Breadth, as Thaumcraft does it:**

| Content family | Embers | Sorcery | Shared |
|---|---|---|---|
| **Tools and weapons** | Augmented GT tools | Crystal tools | |
| **Armour** | Ashen cloak | Constellation armour | |
| **Baubles** | Ember rings and amulets | Constellation charms | |
| **Automation** | Ember-powered GT helpers | Starlight infusions | |
| **Travel** | | Celestial gateway | Personal-space sky beacon |
| **World** | Ruins and golems | Shrines and constellations | Structures through the shared guard |
| **Mobs** | Ancient golems | Star-touched mobs later | |
| **Power** | Ember to EU | Starlight to EU | Prism |

## 8. Recommended next steps

1. **Embers slice 2 (LV):** beam splitter and relay; Geologic Separator (byproducts at GT's 11% Steam Age rate); Dawnstone Anvil with heat, the first host of the socket framework; machine loop sounds.
2. **Dawnstone as a real GT material:** through the core material registrar (Sorcery side; BartWorks Werkstoff, own ID range). Then the Mixer's Dawnstone recipe switches on by itself (it only needs `molten.dawnstone`).
3. **Ember-starlight Prism and Ember Dynamo:** once Sorcery's Starlight API exists.
4. **Journal:** move the Codex onto the shared framework when it lands.
5. **Real-client check:** models, particles and the Codex screen have only been built, not seen in a game client here. One look in a dev client, or by the user, before the next slice.
6. **Merge:** fold the three projects into one `valier-magic` GPLv3 jar when both schools are done. Then the combined mod goes live.
