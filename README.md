# Valier Magic

A magic mod for **GregTech New Horizons 2.9** (Minecraft 1.7.10), made for the Valier server: one mod, `valiermagic`,
with two schools that feed each other.

- **Embers** (`com.valier.magic.embers`): dwarven ember magic and metalworking, a rewrite of Embers (Elucent) and Embers
  Rekindled (BordListian and contributors). Opens in the Steam Age.
- **Sorcery** (`com.valier.magic.sorcery`): starlight magic based on Astral Sorcery by HellFirePvP and wiiv (the GPLv3
  versions up to 1.12.2-1.8.5). Opens at LV.
- **Confluence** (`com.valier.magic.confluence`, since 1.1): both arts together. Confluence Circles are rings of
  ember and star inlays round a Confluence Stone, from LV to UHV. They fuse Quintessence, the third resource, run
  Workings and rites, and summon the bosses whose trophies open each age's heartstone. They are fully automatable
  through the Confluence Hatch.
- **Core** (`com.valier.magic`): what all of them share.
  - World generation inside GregTech's own, plus a lazy once-per-chunk retro-gen for land that already exists (never in
    claimed land, near player builds or in Personal Spaces).
  - One bounded machine loop a tick (`perf`), the Ember and Starlight APIs, GT materials (Dawnstone, Starmetal), the
    journal, sockets, the self-test runner and a JSON model renderer.

**Download:** [valiermagic.jar](https://github.com/Eggonomicon/Valier-Magic/releases/latest/download/valiermagic.jar)
(always the newest release). **Wiki:** https://eggonomicon.github.io/Valier-Magic/ (every machine, guides, recipes,
research and quests).

## Install

Valier Magic needs **GTNH 2.9.2** (Minecraft 1.7.10, Forge 10.13.4.1614). It adds blocks and items, so the server and
every player need the same jar: Forge turns away a player whose Valier Magic version differs from the server's.

### Players
1. Download [valiermagic.jar](https://github.com/Eggonomicon/Valier-Magic/releases/latest/download/valiermagic.jar).
2. Put it in your GTNH instance's `mods` folder (next to the other mod jars) and start the game.
3. In game, open the quest book: the **Valier Magic** chapter starts in the Steam Age with **The Ancient Codex** (two
   Archaic Bricks around an Ancient Motive Core, both dropped by the Ancient Golem of a small ruin). The Codex is the
   research map for both schools; the Starlight side opens at LV with the Astral Tome.

### Server operators
1. Stop the server and back up the world.
2. Put the jar (`valiermagic.jar` from the download link above) in the server's `mods` folder. Optional mods it works with: ServerUtilities (claims keep
   structures away), BetterQuesting (the quest line), NEI and WAILA (recipe pages, block info), Galacticraft and
   GalaxySpace (starlight and retro-gen in space), Valier Tweaks (pipes, barrels, the Grid).
3. Start the server. The first start writes `config/valiermagic.cfg`. The defaults are the ones meant for a live
   server:
   - **Retro-gen** (`retrogen`) is on. Land that existed before the mod gets Valier Magic's ruins and ores once per
     chunk, as players load it. It never loads a chunk itself and spends at most 0.5 ms a tick on it (4 chunks a tick
     at most). It never builds in or within 4 chunks of a ServerUtilities claim, next to land players have spent more
     than 10 minutes in, near any player block or tile entity, or in a Personal Space. Overworld, Nether, End and space
     dimensions only. A chunk at the edge of the loaded land gets its ores at once; a ruin waits until the chunks
     around it are loaded too. `/vmagic retrogen status`, `pause` and `resume` (ops and console).
   - **Retro-gen sweep** (`retrogen_sweep.auto = whenEmpty`) fills in all the old land, not only what players visit.
     - It starts by itself and runs only while nobody is online: a player joining stops it at once, and an empty
       server starts it again, until every retro-gen dimension is done. That takes many nights for a large
       pregenerated Overworld.
     - It finds the chunks from the region files (never generating one), and loads only those still missing a marker,
       a few at a time, with the same guards. It saves and unloads them, waits while the mean tick is over 40 ms, and
       resumes after restarts.
     - `/vmagic retrogen sweep status|pause|resume|stop`, and `sweep [dim|all]` to start it by hand. `auto = always`
       also runs it with players on, more slowly; `off` leaves it to commands.
     - Details: `docs/wiki/pages/core/retrogen-sweep.md`.
   - **Quests** (`quests.autoInstall`) are on. At start and after `/bq_admin default load`, the Valier Magic quest line
     is added to BetterQuesting when it is missing or out of date. Only Valier Magic's own quests change, never
     anyone's progress, and the quest database is backed up to `<world>/betterquesting/backup/valiermagic-<time>`
     first. `/vmagic quests status`.
   - **Machines** run in one bounded loop: at most 1 ms a tick for all of them together (`performance.budgetMs`).
4. Hand the same jar to the players (see above).

Removing the mod later deletes its blocks and items from the world, as with any mod: keep the backup.

Self-tests build machines in the world, so they run only on a test copy started with `-Dvaliermagic.selftest=true`
(see Tests). Without that flag the command doesn't offer them.

## Licence
- Valier Magic is licensed under the **GNU GPL v3** (`LICENSE`), because Sorcery is based on GPLv3 Astral Sorcery.
- The Embers school's textures, models, sounds and Codex text come from Embers Rekindled under the MIT licence. Their
  notices are in `LICENSE-EMBERS.txt`, and each copied file is listed in `ASSETS-PROVENANCE-EMBERS.md`.
- Sorcery is based on Astral Sorcery by HellFirePvP and wiiv (`NOTICE-ASTRAL.txt`); its code and art are Valier's own.
- `ASSETS-PROVENANCE.md` gives the origin of every file the jar ships; `python -I tools/check_provenance.py` proves it.
- The jar carries `LICENSE`, `LICENSE-EMBERS.txt`, `NOTICE-ASTRAL.txt` and the provenance files.

## Layout
- One Gradle project (GTNH buildscript) at the root.
- **Names:**
  - Blocks and items are `valiermagic:<name>`, unique across the schools.
  - Assets sit in a school folder under `assets/valiermagic/` (`textures/blocks/embers/`, `models/block/embers/`,
    `sounds/embers/`, ...).
- **Lang and sounds** are kept in parts, `src/main/lang/<part>.lang` and `src/main/sounds/<school>.json`. The build
  merges them into `en_US.lang` and `sounds.json`, and fails on a key defined twice.
- **Schools** are `com.valier.magic.Module`s, called by `ValierMagic` in order. They share one config,
  `config/valiermagic.cfg` (categories `embers.*` and `sorcery.*`), and one GUI handler (ids 0-49 Embers, 50-99 Sorcery).
- **Asset import:** `tools/import_embers.py` re-imports the Embers Rekindled assets and writes their provenance.

Build with `gradlew spotlessApply build -PgtnhInstance=<a GTNH 2.9.2 server folder>` (default `../../test-server`). Use
JDK 25 as JAVA_HOME, and set `VERSION` for the jar version.

`gradlew runClient -PvalierDevClient -PforceEnableMixins=true` starts a scripted dev client with the pack's GregTech
(dev jars from the GTNH maven). It builds each school's scenes in a fresh flat world, saves screenshots to
`run/client/screenshots/` and quits (`client.dev.DevClient`; schools add `Shot`s).

## The codex (shared research map)
Package `com.valier.magic.codex`, channel `vm_codex`. The look is shared between the schools: a deep starry blue for
Sorcery, warm brass for Embers, blended on shared tabs. Textures come from `tools/gen_textures_codex.py`.
- **Map:**
  - Tabs: Basics, then one per school, then Confluence. Research sit at grid cells, joined to what they need by
    lines (gold when done, blue when available, grey while locked).
  - Drag to move, scroll to zoom; clicking known research opens its pages.
  - Pages are a two-page book spread: wrapped text, notes, items, recipes drawn by NEI's handler, multiblock layers,
    images.
- **Registering:** `Codex.tab(...)`, then `Codex.research(id, tab, col, row, icon, titleKey)` with
  `.requires(ids...)`, `.unlock(Unlock...)` and `.pages(Page...)`. Do it before loadComplete; `Codex.index()` runs
  there.
- **Unlocks:** `Unlock.crafted / pickedUp / seen` (an item or an ore name), `Unlock.gtTier(n)` (a circuit of that
  tier), `Unlock.event(key)` and `Unlock.auto()`.
  - Schools fire `Codex.event(player, key)` from their own mechanics, and `Codex.made(player, stack)` from machines
    that know their player.
  - An unlock fired before its requirements are done is remembered.
- **Saved per player:** persisted player NBT `ValierMagic.Research`. `/vmagic research grant|revoke|list|reset
  <player> [id|tab:<id>|all]` (ops).

## WAILA
Every block of both schools shows what it is doing under the crosshair: ember and starlight held and flowing, tanks
and contents, EU/t, progress, a machine's next job and its cost. Sneaking shows more. The server sends this data only
while a player looks at a block. Each school registers its provider by IMC only when WAILA is loaded, so Valier Magic
runs without it (`embers/compat`, `sorcery/compat`). Each school's provider can be switched off in WAILA's options.

## Tests
Self-tests run on a test server started with `-Dvaliermagic.selftest=true`:

`/vmagic selftest all`, or one step or a prefix such as `embers.*`

Each check logs `[ValierMagic SelfTest] PASS|FAIL`, each step a `SUMMARY` line, and the run ends with `RUN DONE`.
Results are in `docs/`.

## Release build
1. `VERSION=1.7.4 gradlew spotlessApply build` (JDK 25 as JAVA_HOME). The release jar is
   `build/libs/valiermagic-1.7.4.jar`; it leaves the dev client out (its screenshots, wiki dump and stand-in items),
   which only the `-dev` jar keeps for `runClient`.
2. `python -I tools/check_release_jar.py build/libs/valiermagic-1.7.4.jar`: no dev class, the licence and provenance
   files inside, the version in `mcmod.info`.
3. `python -I tools/check_provenance.py`: every shipped file has a recorded origin.
4. Run the self-tests on the test server with that same jar, then hand it over for installing.
5. Publish it on the GitHub release as `valiermagic.jar`: the README's and the wiki's download link,
   `releases/latest/download/valiermagic.jar`, finds it by that name.

## Wiki (GitHub Pages)
The wiki at https://eggonomicon.github.io/Valier-Magic/ is the `gh-pages` branch: the static site that
`python -I tools/build_wiki.py` writes to `docs/wiki/site/` (not committed), at the branch root with a `.nojekyll`.
Every link is relative, so it works under the `/Valier-Magic/` path. Quests, Codex texts, items and recipes come from the
mod's own files and the dev client's data dump, so they can't drift from the game.

- **Sources**, all in `docs/wiki/`: `pages/`, `guides/`, `home.md`, `theme/` (style and the light/dark button, shared
  with the Valier Tweaks wiki), `captions.json`, and the dev client's `data/`, `icons/` and `images/`. A page's header
  names its items (`items`, with a card and recipes each; `covers`, links only), Codex entry, quests and pictures.
- **To update:** set `VERSION` in `tools/build_wiki.py`; build the dev client from the *live* version with
  `-PvalierDevClient -PvalierWiki -PvalierShots=wiki-`; take its data and pictures with
  `python -I tools/build_wiki.py --collect run/client` (`--shots <run folder>` takes pictures alone).
- **To check:** `python -I tools/check_wiki.py`: every link, place and picture exists, nothing private is in it.
- **To publish:** copy the site over the `gh-pages` branch in a separate clone and push.

## Branches
- `main`: tested.
- `embers`: core and Embers work.
- `sorcery`: Sorcery work.

Work is merged into `main` after a passing test run.

## Valier Sorcery (starlight school)
Package `com.valier.magic.sorcery`, settings in `valiermagic.cfg` under `sorcery.*`, menus 50-99, channel `vm_sorcery`.
Credit and what came from where: `NOTICE-ASTRAL.txt`, `ASSETS-PROVENANCE-SORCERY.md`; more in `docs/sorcery/README.md`.

- **Starlight** falls at night where the sky is open: more at midnight, under a full moon and up high; less in rain.
  Some spots are better than others. It works in the Overworld, Personal Space and space dimensions (stronger in space),
  and in other dimensions by config.
- **Constellations:** 5 major every night, 7 weak chosen per night, 4 minor by moon phase. They are drawn in the night
  sky, and clients get a sky seed, never the world seed.
- **Ores and stone:**
  - Rock Crystal ore deep in solid stone (crystals with size, purity and cut);
  - Aquamarine sand ore beside water;
  - marble shapes cut from GregTech Marble, and sooty marble.
- **LV:**
  - Resonating Wand (nearby crystal ore shows through stone; hold right-click to see the starlight spread);
  - Astral Tome (opens the codex research map on the Sorcery tab);
  - Luminous Crafting Table: gathers starlight and crafts timed patterns. Pipes take the output from below and fill
    pattern cells from the top and sides. The table spreads each item over its cells, and emptied cells remember
    their item;
  - Starlight Generator Mk I (32 V, 64 EU per starlight), Dawnstone-framed lens, Starlit Crystal (socket gem).
- **MV:** liquid starlight and the Lightwell, Starmetal (chemical bath), Generator Mk II (128 V), Starlight Crafting
  Altar (tier-2 recipes), Ember-charged lens (fed ember), Looking Glass (discovers tonight's constellations), Star
  Charts.
- **HV:**
  - Generator Mk III (512 V) and the Starmetal Lens (laser engraver);
  - the Resonant crystal step (keeps size, purity and cut);
  - the Attunement Altar (ember-heated): attunes a Resonant crystal to a constellation in tonight's sky that you
    know;
  - 16 constellation gems (`sorcery.gem.<name>` socketables);
  - the Ritual Pedestal: 8 rituals, paid with starlight, reach doubled by ember. The quarry respects claims.
- **EV:** the Celestial Crafting Altar (tier 3, inside four Starmetal-capped pillars), tier-4 crystals and gems, four EV
  rituals (Tides, Frost, Plenty, the Herd).
- **IV to UXV (the last tier):**
  - IV: the starlight network (Collector and Relay share starlight with every user in reach, even under a roof);
  - LuV: the Crystal Growth Pool (crystals grow to twice the ground's size) and the Observatory (all of tonight's
    constellations at once; Star Charts from paper);
  - ZPM: player attunement (the Astral Sigil, five great perks, ten levels);
  - UV: the Astral Gateway (one owner's linked gateways);
  - UHV: the Celestial Array and the Ritual of Starfall;
  - UEV: the Gate of Worlds (gateways across dimensions);
  - UIV: the Astral Nexus (attunes any time);
  - UMV: the Celestial Engine (liquid starlight to UMV power) and the Firmament Ward (a full sky by day and
    underground);
  - UXV: the Throne of Stars, the endgame (one per team: doubled gathering, every great perk at its height).
  - The Starlight Generator line runs Mk I (LV) to Mk XIII (UXV) at GregTech's voltage of each age.
- **Forged-tool infusion** (`sorcery/socket/SorceryTraits`, on Embers' `ToolTraits` API):
  - `sorcery.starlit` (replaces Embers' fallback) works on Sorcery's sky: moon, weather and dimension, a Firmament
    Ward's full sky, doubled near a Throne.
  - The Attunement Altar attunes a forged part (or a GT rod or ring) to a constellation: trait `sorcery.gem.<name>`,
    the gem's effect, level 4 (the Astral Nexus gives level 5).
  - The Crystal Growth Pool soaks starlit into a part, one level per 250 mB, up to 6.
- **Quests:** `quests/starlight.json` (from `tools/gen_quests_starlight.py`), the Starlight chapter for Valier Embers'
  quest generator; each age hangs off GTNH's own tier quest. Completed quests can unlock research (codex QuestBridge).
- **Integrations:** Valier pipes, barrels and Grid; WAILA for every block; NEI pages (table, altar, attunement); codex
  research for everything, with constellation discovery as Astral's own route.
- **Core pieces from the Sorcery side:**
  - `material` (Dawnstone, Starmetal and Duskmetal as GT materials);
  - `energy.starlight` (IStarlightStorage / IStarlightHandler / StarlightApi);
  - `codex` (the shared research map, see "The codex"), with the BetterQuesting bridge.
- **Self-tests:** `/vmagic selftest sorcery.*`, `core.materials` and `core.codex`.
- **Dev-client screenshots:** `docs/sorcery/screenshots`, taken by the core harness (`gradlew runClient -PvalierDevClient -PforceEnableMixins=true`; Sorcery's shots are in `sorcery/client/SorceryDevShots`).
