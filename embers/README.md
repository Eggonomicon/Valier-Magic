# Valier Embers

The Embers school of **Valier Magic** for GTNH 2.9 (Minecraft 1.7.10). It is a rewrite of **Embers** (by Elucent) and
**Embers Rekindled** (by BordListian and contributors), MIT licensed. Needs the Valier Magic core (`../core`)
and GregTech. It is needed on the server and on every player's computer (it adds blocks), but it does not go live on its
own: only the finished, combined Valier Magic does.

## First slice
- **Ember:** the Ember Bore digs Ember Crystals, Shards and Grit at y ≤ 7, burning furnace fuel. The Ember Activator
  burns crystals (2400) and shards (400) into ember.
- **Transfer:** Ember Emitter and Receptor, linked with the Tinker's Hammer; fires while powered by redstone. Also the
  Copper Cell (24000) and the Ember Dial (reading and comparator).
- **Metal:** the Melter (GT ores and metal items to GT molten metal), Stamper + Stamp Base + Bin (bar, plate and flat
  stamps), and the Mixer Centrifuge (bronze; Dawnstone once the material exists).
- **GregTech power:** the Ember Dynamo (ember to EU) and the Ember Kindler (EU to ember), which Valier Grid Plugs and
  Points connect to.
- **World:** Small Ruins with an Ancient Golem, through the Valier Magic world-gen (GregTech's ore pass, retro-gen for
  old chunks, claim and player-block safety). Also the Atmospheric Gauge and the ember density field.
- **Ancient Codex:** Embers' text, with Valier notes where GTNH numbers differ.

Design choices and balance: `docs/DECISIONS.md`. Asset origins: `ASSETS-PROVENANCE.md` (regenerate with
`tools/import_upstream.py`). Licences: `LICENSE` (Valier code, MIT) and `LICENSE-EMBERS.txt` (upstream notices).

## Build and test
- Build the core first (`../core`), then this:
  `gradlew spotlessApply build -PgtnhInstance=C:/Minecraft/GTNH_Server/test-server` (JAVA_HOME jdk-25, VERSION env var).
- Copy both jars to `test-server/mods`.
- Boot with `-Dvaliermagic.selftest=true` and run `vmagic selftest embers.*` (or `all`).
- Steps: items, bore, activator, transfer, melter, stamper, mixer, dial, chain, ruins, golem, energy, vtpipes,
  vtbarrels, vtgrid (these three skip without Valier Tweaks), perf. They build in chunks x 700..760, z 600..660 of the
  test world.
