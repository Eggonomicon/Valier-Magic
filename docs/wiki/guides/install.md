---
title: Installing Valier Magic 1.11.0
ages: [steam]
systems: [world]
---
Valier Magic is one jar for **GT New Horizons 2.9.2** (Minecraft 1.7.10, Forge 10.13.4.1614). It adds blocks and items,
so the server and every player need the same version: Forge turns away a player whose Valier Magic differs from the
server's.

The Valier server runs **1.11.0** since 1 January 2027.

**Download:** [valiermagic.jar](https://github.com/Eggonomicon/Valier-Magic/releases/latest/download/valiermagic.jar)
(always the newest release; the release page lists every version).

## Players

1. Download the jar above.
2. Put it in your GTNH instance's `mods` folder, next to the other mod jars. Keep only one `valiermagic` jar there. For
   the Valier server you also need
   [valiertweaks.jar](https://github.com/Eggonomicon/GTNH_Mods/releases/latest/download/valiertweaks.jar). Start the game.
3. In game, open the quest book's **Valier Magic** chapter, or read [Getting started](/guides/getting-started.html).
   From LV, the **Valier Magic: Confluence** chapter leads into [Confluence Circles](/pages/hybrid/confluence-circles.html).

## Server operators

1. Stop the server and back up the world.
2. Put the jar in the server's `mods` folder. It works with ServerUtilities (claims keep structures away),
   BetterQuesting (the quest line), NEI and WAILA (recipe pages, block info), Galacticraft and GalaxySpace (starlight
   and retro-gen in space) and Valier Tweaks (pipes, barrels, the Grid); none of them is required besides GregTech.
3. Start the server. The first start writes `config/valiermagic.cfg`; its defaults are the ones meant for a live server.
   - **Retro-gen** adds Valier Magic's ores and structures to land that existed before, once per chunk: as players load
     it, and through the [sweep](/pages/core/retrogen-sweep.html), which works through all the old land while the server
     is empty. It never builds in or near ServerUtilities claims, in land players have spent time in, near player blocks
     or in Personal Spaces.
   - **Quests:** the Valier Magic quest line is added to BetterQuesting at start and after `/bq_admin default load`,
     with a backup of the quest database first. See [The quest line](/guides/quests.html).
   - **Machines** run in one bounded loop, at most 1 ms a tick for all of them together. Confluence Circles run in it
     too.
   - **Other magic mods:** `confluence.crossMod = deep` (the default) makes some recipes from EV up use Thaumcraft,
     Botania, Blood Magic and Draconic Evolution materials, as GTNH does. `light` makes Valier Magic stand alone. A
     material whose mod is missing falls back to the light recipe by itself.
   - **Weather and time rites** reach the whole dimension, with server cooldowns of 20 and 30 minutes. Operators turn
     them on or off with `/vmagic rites weather|time on|off`.
4. Give the players the same jar.

**Upgrading from 1.0.x:** replace the jar. Everything built with 1.0 keeps working. Version 1.1 adds Confluence
Circles: new blocks and items, a second quest chapter (added at start, as the first one is), new research on the Codex's
Confluence tab, and summoned bosses. It changes no world generation, so there's no new retro-gen pass.

**1.11.0** (1 January 2027; replace the jar, players must update their client too):
- **Tidy quest pages:** every quest stands beside the one that leads to it, and far links show only while the mouse is on
  a quest. Nobody loses progress.
- **A sixth quest chapter,** Workshop, for alchemy, automata and combined gear. They stood in the Confluence chapter.
- **A fallen star says what it is** when you look at it: its name, how to take it while it is hot, and the minutes until it
  fades.

**1.10.0** (30 December 2026; replace the jar, players must update their client too):
- **[Regalia](/pages/hybrid/regalia.html):** 14 sets of looks and powers for forged armour, pickaxe, axe and sword, with
  hotkeys and quests.
- **[Regalia flight](/guides/regalia-flight.html):** a fuelled chestplate flies as in creative mode, in every dimension.
- **[Fairy Bower](/pages/fae/fairy-bower.html):** a new menu with parents, offspring and output. Any pair works in any
  place, on magic alone, and no block has to stand under a powered Bower any more.
- **The late ages:** the [UMV and UXV heartstones and the Last Light](/pages/hybrid/confluence-realm.html), an Athanor
  that pays its dearest recipes in instalments, the Asterwing cut, and field notes in the Codex.
- **New art** for the machines of every school.
- **A fifth quest chapter,** Fieldwork, and tutorial texts in the machine quests: 315 quests in all.

**1.9.1** (22 December): smooth fairy flight round a Bower, five quests on breeding, and NEI breeding pages.

**1.9.0** (21 December; players must update): fairy breeding without chance, and the
[Arcane and Electric Fairy Bowers](/pages/fae/powered-bowers.html).

**1.8.1** (21 December): more Rock Crystal, in new land and in land explored before, and the Fairies quest chapter.

**1.8.0** (20 December; players must update): [fairies](/guides/fairies.html), and
[a fairy for every bee](/pages/fae/bee-fairies.html).

**1.7.5** (20 December; players must update): six missing textures.

**1.7.4** (from 1.7.3, replace the jar; players must update their client too: Forge lets in only the server's exact
Valier Magic version; it goes live together with Valier Tweaks 2.5.0, which players also need):
- **The Confluence Engine's top** is now concentric bands round a lens. The old four-armed spiral read as a pinwheel
  when the blocks were laid side by side.
- **The Inferno Forge's Codex note** now says what the sockets allow: a host reaches the fifth level with an HV socket
  and a host tier of 4 or more, and the sixth with an EV socket and a host tier of 5 or more. It used to say an HV
  socket and host tier 4 reach both. The game itself already worked this way.

**1.7.3** (from 1.7.2, replace the jar; players should update their client too, for NEI to show the new recipes):
- **No more recipe clashes.** Dawnstone (copper and gold in a GT mixer) had no programmed circuit, so a mixer found it
  even with GTNH's circuit for Tumbaga, Rose Gold, Black Steel or Blue Steel in, and those couldn't be made. Every
  Valier Magic alloy now mixes with circuit 20 plus its number of dusts (Dawnstone 22). Socket Frames (circuit 23),
  Reinforcing Meshes (22) and Starlight Cores (21) get circuits too, so an assembler holding an upgrade's or a bigger
  recipe's parts can't make them instead. Sorcery's Marble Bricks are now two GregTech Marble on a diagonal (two by two
  was GregTech's own Marble Bricks).
- **A recipe scan** (`recipes.conflicts`) checks every Valier recipe against the whole pack: GregTech maps through
  GregTech's own lookup, crafting grids, the furnace and Valier Magic's own machines.

**1.7.2** (from 1.7.1, replace the jar; players must update their client too, as the fixes are in the client's half of
a click):
- **The Tinker's Hammer links emitters and receptors again.** A player's click on them never reached the server. The
  same fix brings back filling Ember Jars, Starforged and Transcendent Jars and the cartridges from a block, charging
  the Delving Wand from ember storage, and the Lattice Tuner on a node.
- **The Ember Activator's top takes items:** Valier pipes, hoppers and other mods' transport beside or above it now feed
  it, as a hand click on it always did (before, only the bottom took items).

**1.7.1** (from 1.7.0, replace the jar; players must update their client too, it adds 3D armour models):
- **Three cuts for forged armour:** Knight plate, Robed and Mage, each a 3D model coloured by its plating, fittings and lining,
  chosen with an Armour Cut pattern at the Dawnstone Anvil. The cut is only the look.
- **Layering (MV)** and cores in chestplates (ZPM, UHV, and the UXV Last Plate).
- **The late plates:** timeless Transcendent Sunsteel plates (UIV), and SpaceTime plates that count for Worldline
  (UMV).

**1.7.0** (from 1.6.x, replace the jar; players must update their client too, it adds items and blocks):
[Forgecraft](/pages/hybrid/forgecraft.html).
- **Pieces from parts:** [forged armour](/pages/hybrid/forged-armour.html), shields, bows and crossbows, a felling axe
  and a scythe.
- **Armour on GT's frame curve:** a full set takes off 60% at Steam, rising with the plating's age to 100% from UHV,
  never past GT's Mechanical Armor frames. From HV it needs Armour Braces that cost what GT's frames cost.
- **The Confluence Plate** moves onto the same curve and takes the same braces.
- **Metal traits and mastery:** a trait for every GT metal from its GT data, and mastery marks chosen at the Dawnstone
  Anvil.
- **The [Grand Forge](/pages/hybrid/grand-forge.html)** (HV), and sealed linings that answer GT's hazard check.
- **New:** a quest chapter (Valier Magic: Forgecraft) and a Codex tab. Config category `forgecraft`.

**1.6.0** (from 1.5.x, replace the jar; players must update their client too, it adds an item): the
[Delving Wand](/pages/hybrid/delving-wand.html), a mining wand with shapes (vein, line, tunnels, stairs, flat layer),
Steam to UXV. Every block it takes is broken as the player, so claims hold, and a use is dug over a few ticks within a
time budget. Config category `delving`.

**1.5.1** (from 1.5.0, replace the jar; players should update their client too): an NEI fix. The Athanor's NEI
pages work again, one tab per mode (Fusion, Calcination, Distillation, Conjunction). Before, NEI logged an error for the
Athanor on every recipe or usage lookup. Looking up the Luminous Crafting Table, Starlight Altar or Celestial Altar as a
catalyst no longer errors. Nothing else changes.

**1.5.0** (from 1.4.x, replace the jar): the late ages and the capstone. The Confluence Realm (UIV): a new dimension
of floating isles under an always-night sky, reached through a Realm Gate inside a Grand Ring, with wardens, Warden
Keys, the sealed Heart, the Gyre (UMV) and the Last Light (UXV), realm crystals, ember vents and arenas where the
earlier bosses wait. Worldbridge (UEV), Timeless Vigil (UIV), the Confluence Engine (UMV, one per team), Fallen Stars
(IV) with Starfall Cinder, and Ascension (UXV, once per player). Server operators: the realm takes dimension id -37 by
default (config `realm.dimension`; it stays shut if the id is taken) and generates only inside that dimension; nothing
changes in existing worlds.

**1.4.0** (from 1.3.x, replace the jar): automata. Spirit Lanterns from MV (twelve spirits, each from a star salt
and an ember salt and Anima: the Courier, Pourer, Stoker, Hand and Breaker, the Gatherer, Harvester, Grower, Sorter,
Herder, Lamplighter and Warden); the Lantern Companion, bound into a Companion Bell at a circle (five forms, a boon from
its star salt, sockets from HV); mobile automata from EV, built at the Automaton Bench from a body and a kindled
automaton anima: workers on Workplace Markers with a Dock (Vicio ferry, Evorsio digger, Armara guard, Aevitas fields)
and escorts beside you (Armara guardian, Discidia striker, Ulteria archer, Aevitas mender), one out at EV up to four
from UV. A fifth quest set and a new Codex row. No world generation changes.

**1.3.0** (from 1.2.x, replace the jar): combined gear. Confluence Plate armour, the blade, glaive and bow, each made
around a Kindled Core (its age and ember trait) and attuned with a lattice (its constellation's set and ability); the
Confluence Gauntlet with 168 plates (12 star Forms x 14 ember Forces) cut at the Rune Scribe; nine baubles (Baubles
Expanded slots, or the inventory without it) with grades; Homeward and Recall; area mining for Evorsio-attuned tools;
Reinforced and Eternal for every piece. A fourth quest set and new Codex rows. No world generation changes.

**1.2.0** (from 1.1.x, replace the jar): Confluence Alchemy. The Athanor (a 3x3x3 furnace multiblock, 5x5x5 Grand
from LuV) with its 13 coils, hatches and four modes (Fusion, Calcination, Distillation, Conjunction); 21 aspects and
their salts; 80 essences with the Confluence Ampoule, oils, the Conjoining Vessel and the Vapour Censer; infusions onto
gear and self-infusions; Anima, Kindled Cores, Emberglass and Attunement Lattices; the Star Retort and the Starlight
Lens Hatch; GT distillation of liquid ember and liquid starlight into fractions; six CropsNH crops and three storage
blocks; a third quest set and new Codex rows. Placed Valier Magic blocks with an EU side now connect the GT cables
touching them (GT6-style cables, Valier Tweaks 2.4.3). No world generation changes.

**1.1.1** (from 1.1.0, replace the jar): the Kindling Vigil also speeds Sorcery's starlight crafting machines (the
Luminous Crafting Table, the Starlight, Celestial and Attunement Altars, the Crystal Growth Pool), by the same 25% in
the same reach. Summoned Confluence bosses can no longer roll Infernal Mobs elite modifiers. A machine whose chunk was
unloaded and loaded again can never work twice.

Removing the mod later deletes its blocks and items from the world, as with any mod, so keep the backup.

## Licence

Valier Magic is free software under the GNU GPL v3. The Embers school is based on Embers and Embers Rekindled (MIT);
Sorcery is based on Astral Sorcery by HellFirePvP and wiiv. The jar carries the licences and the origin of every file.
