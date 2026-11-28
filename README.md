# Valier Magic

A magic mod for **GregTech New Horizons 2.9** (Minecraft 1.7.10) made for the Valier server, with two schools that will
ship as one mod:

- **Valier Embers** (`embers/`): dwarven ember magic and metalworking, a rewrite of Embers (Elucent) and Embers
  Rekindled (BordListian and contributors). Opens in the Steam Age.
- **Valier Sorcery** (`sorcery/`, branch `sorcery`): starlight magic based on Astral Sorcery by HellFirePvP and wiiv
  (the GPLv3 versions up to 1.12.2-1.8.5). Opens at LV.
- **Core** (`core/`): what both share.
  - World generation that runs inside GregTech's own, plus a lazy once-per-chunk retro-gen for land that already
    exists (never in claimed land, near player builds or in Personal Spaces).
  - The self-test runner, the Ember API, a JSON model renderer, and later the journal, GT materials and sockets.

Status: in development. Nothing here is on Valier yet. It is installed there, and released here, only as one integrated
mod that is tested and fitted to GTNH's age progression.

## Licence
- Valier Magic as a whole is licensed under the **GNU GPL v3** (`LICENSE`), because Valier Sorcery is based on GPLv3
  Astral Sorcery.
- The core's and Valier Embers' own code is also available under the MIT licence (`core/LICENSE`, `embers/LICENSE`).
- Valier Embers' textures, models, sounds and Codex text come from Embers Rekindled under the MIT licence; their notices
  are in `embers/LICENSE-EMBERS.txt` and every file's origin is in `embers/ASSETS-PROVENANCE.md`.
- Valier Sorcery keeps Astral Sorcery's copyright notices and credit in `sorcery/`.

## Layout and building
Each folder is its own Gradle project (GTNH buildscript), built in this order:
1. `core/`
2. `embers/` and `sorcery/`, which compile against `core/build/libs/valiermagic-*-dev.jar`.

Build with
`gradlew spotlessApply build -PgtnhInstance=<a GTNH 2.9.2 server folder>`, with JDK 25 as JAVA_HOME and `VERSION` set
for the jar version.

## Tests
Self-tests run on a test server started with `-Dvaliermagic.selftest=true`:

`/vmagic selftest all`, or one step / a prefix such as `embers.*`

Each check logs `[ValierMagic SelfTest] PASS|FAIL`, each step a `SUMMARY` line, and the run ends with `RUN DONE`.

## Branches
- `main`: tested.
- `embers`: core and Valier Embers work.
- `sorcery`: Valier Sorcery work.

Work is merged into `main` after a passing test run.
