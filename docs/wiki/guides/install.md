---
title: Installing Valier Magic 1.0.0
ages: [steam]
systems: [world]
---
Valier Magic is one jar for **GT New Horizons 2.9.2** (Minecraft 1.7.10, Forge 10.13.4.1614). It adds blocks and items,
so the server and every player need the same version: Forge turns away a player whose Valier Magic differs from the
server's.

**Download:** [valiermagic.jar](https://github.com/Eggonomicon/Valier-Magic/releases/latest/download/valiermagic.jar)
(always the newest release; the release page lists every version).

## Players

1. Download the jar above.
2. Put it in your GTNH instance's `mods` folder, next to the other mod jars, and start the game.
3. In game, open the quest book's **Valier Magic** chapter, or read [Getting started](/guides/getting-started.html).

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
   - **Machines** run in one bounded loop, at most 1 ms a tick for all of them together.
4. Give the players the same jar.

Removing the mod later deletes its blocks and items from the world, as with any mod, so keep the backup.

## Licence

Valier Magic is free software under the GNU GPL v3. The Embers school is based on Embers and Embers Rekindled (MIT);
Sorcery is based on Astral Sorcery by HellFirePvP and wiiv. The jar carries the licences and the origin of every file.
