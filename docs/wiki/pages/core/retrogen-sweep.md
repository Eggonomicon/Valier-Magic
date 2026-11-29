---
title: Retro-gen and the sweep (server operators)
school: core
ages: [steam]
systems: [world]
items: []
shots: []
---
Valier Magic adds ores (Rock Crystal, Aquamarine) and structures (Small Ruins, Archaic Geysers) to the world. New land
gets them as it is generated. Land that already existed when the mod was installed gets them through **retro-gen**,
once per chunk and feature version. A marker in each chunk's save (`Level.ValierMagic`) records what it already has.

## On its own: as players load the land

By default retro-gen only works on chunks that are loaded anyway, as players travel. It never loads a chunk itself,
and it spends at most 0.5 ms a tick on it (`retrogen.budgetMs`, 4 chunks a tick). Land nobody visits stays as it was.

Ores only touch their own chunk, so a chunk gets them as soon as it is loaded. A structure also checks the chunks
around it, so it waits until those are loaded too. At the edge of the land players have explored, a chunk gets its
ores now and its structure once the land next to it has been generated.

## The sweep: all the old land, once

The sweep fills in all the already-generated land without waiting for visitors.

- **By itself (the default, `retrogen_sweep.auto = whenEmpty`):** at server start it queues every retro-gen dimension
  not done yet.
  - It runs only while nobody is online. The moment a player joins it lets go of its chunks and waits; when the
    server is empty again it carries on.
  - So it works mostly at night, over as many nights and restarts as it needs, until every dimension is done.
  - Players are never slowed down by it.
- **Other `auto` settings:**
  - `always`: it also runs with players online, at a smaller budget (`budgetWithPlayersMs`).
  - `off`: it only starts by command, and then still runs only while the server is empty.
- **Commands (ops and the console):** they work in every mode. A `stop` holds, over restarts too, until an op starts it
  again.

| Command | What it does |
|---|---|
| `/vmagic retrogen sweep` or `sweep all` | Queues every retro-gen dimension not swept yet and starts. |
| `/vmagic retrogen sweep <dim>` | Queues one dimension (for example `-1`, the Nether). A dimension already done gets a new, quick pass that only loads chunks still missing a marker. |
| `/vmagic retrogen sweep status` | Done / total chunks per dimension, chunks that needed a feature, features placed and refused by the guards, rate and time left, memory. |
| `/vmagic retrogen sweep pause` / `resume` | Holds the sweep (its chunks are unloaded) and carries on. |
| `/vmagic retrogen sweep stop` | Ends it. Each dimension keeps its place; a later `sweep` carries on from there. |

### How it works

- **Finding chunks:** it reads the region files' headers on disk. It never generates a chunk.
- **Order:** it walks each dimension's regions in a fixed order, a tile of 8 x 8 chunks at a time.
- **Reading before loading:** for each tile it reads every chunk's save straight from disk.
  - Chunks that already have every marker are skipped without loading.
  - So are chunks that were never populated, and chunks whose save can't be read (the game would replace an
    unreadable chunk with a new one).
- **Working a tile:** the chunks that still need a feature are loaded, with their neighbours, because a structure
  checks a few blocks around itself.
  - A neighbour that was never generated is never loaded. The chunk next to it gets its ores, and its structure later,
    once players explore that far (status: "waiting at the edge of the land").
  - Every chunk the tile needs stays loaded until the tile is done, including ones something else had loaded already
    (a mob's path search, a machine, a portal). If anything unloads one, the sweep loads it again.
  - The normal retro-gen works them, with all its guards: nothing in or within 4 chunks of a ServerUtilities claim,
    nothing next to land players have spent more than 10 minutes in, nothing near player blocks or tile entities, and
    never in a Personal Space.
  - Then the tile's chunks are unloaded, which saves them.
  - At most a few tiles' chunks (a few hundred) are loaded at once, so memory stays flat.
- **Health:**
  - Its own work is held to 15 ms a tick (`retrogen_sweep.budgetMs`), on an otherwise empty server.
  - It waits 5 s at a time while the server's mean tick is over 40 ms (`maxMeanTickMs`).
  - On an empty server retro-gen may use up to 10 ms and 64 chunks a tick for it (`retrogenBudgetMs`,
    `retrogenChunksPerTick`).
- **Players online:** with `auto = whenEmpty` (the default) or `off`, it waits whenever anyone is online, so players
  are never slowed by it. With `auto = always` it keeps going with 2 ms a tick (`budgetWithPlayersMs`) and retro-gen's
  normal 0.5 ms. Chunks near a player are never unloaded by the sweep.
- **Restarts:** progress is saved with the world (`data/valiermagic_sweep.dat`). After a restart it carries on by
  itself from the tile it was on.
- **Finished dimensions:** a finished dimension stays finished. If a new Valier Magic version raises a feature's
  version (a ruin is redesigned, say), `sweep` sees it and does that dimension again, loading only the chunks that
  still lack the new marker.

### What to expect

- **It starts by itself** after installing or updating Valier Magic (with `auto = whenEmpty`). To hold it, use
  `/vmagic retrogen sweep pause` or `stop`.
- **Make a backup before installing.** The sweep only places what retro-gen would place when players visit, but it
  does so everywhere.
- **Keep an eye on it at the start:** use `/vmagic retrogen sweep status`. On a copy of Valier's world (29 Nov 2026,
  12 GB heap, nobody online):
  - It went through the Nether's 3,172 chunks in about 20 seconds of work (Valier Magic 1.0.1; 1.0.0 needed about
    75 s, waiting on a few chunks something else had loaded).
  - In the Overworld it worked through about 160 to 175 chunks a second.
  - The server's mean tick stayed at about 6.5 ms (95th percentile 17 ms; about 1 tick in 900 over 50 ms).
  - The heap left after garbage collection stayed flat at about 3.6 GB over a 45-minute run of 128,000 chunks.
- **Expect it to take a while:** Valier's pregenerated Overworld has about 4.9 million chunks, so at that pace it
  needs about 8 to 9 hours of empty-server time: a night or two. It carries on over restarts until
  it is done.
- **Dimensions:** the Nether and End are small and finish quickly. Space dimensions have retro-gen on, but no Valier
  Magic feature belongs there today, so they are marked done at once.

Retro-gen and the sweep are configured in `config/valiermagic.cfg`, categories `retrogen` and `retrogen_sweep`.
