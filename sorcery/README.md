# Valier Sorcery

The starlight school of **Valier Magic** for the Valier GTNH 2.9.2 server (Minecraft 1.7.10, Forge 10.13.4.1614).
A GTNH-tuned remake of [Astral Sorcery](https://github.com/HellFirePvP/AstralSorcery) by HellFirePvP and wiiv; see
`NOTICE.md`. GPLv3.

Not released: nothing reaches players until Valier Magic is finished as one mod.

## First slice: Discovery
- **Starlight**:
  - falls at night where the sky is open: more at midnight, at full moon and up high; less in rain;
  - some spots are better than others;
  - Overworld, Personal Space and space dimensions (more in space); others by config.
- **Constellations**:
  - 5 major ones every night;
  - 7 weak ones changing from night to night;
  - 4 minor ones on their moon phases;
  - drawn in the night sky on clients (Overworld and personal dimensions).
- **Rock Crystal ore**:
  - deep in solid stone (y 2-8);
  - each crystal has size, purity and cut;
  - iron pickaxe.
- **Aquamarine sand ore**: sand beside water (y 48-66), dug with a shovel.
- **Marble**: bricks, pillar, arch, chiseled, engraved, runed, stairs and slab, all cut from **GregTech Marble**; sooty
  marble too.
- **Resonating Wand**: held, nearby Rock Crystal ore glows through stone; hold right-click to see where starlight is
  best.
- **Luminous Crafting Table**:
  - gathers starlight at night and crafts its recipes with it (Starlit Parchment, Glass Lens, Runed Marble);
  - output can be piped out from below.
- **Astral Tome**: the journal. Discovery opens on first use; Luminous Crafting opens on your first table craft.
- **GTNH**:
  - the table needs steel plates and an LV circuit;
  - the macerator processes both ores;
  - no `ore*` oredict names, so GregTech and the Matter Manipulator leave the ores alone.
- **Old chunks**:
  - ores are added to chunks generated before the mod, once per chunk (`Level.ValierMagic` in the chunk save);
  - only while the chunk is loaded anyway, within 0.3 ms a tick;
  - never loads chunks;
  - surface ores skip claimed and visited chunks.

## Commands (ops)
- `/vsorcery sky`: tonight's constellations and the starlight where you stand.
- `/vsorcery retrogen status|pause|resume`
- `/vsorcery selftest <step>|all`: only with `-Dvaliersorcery.selftest=true`, on a test server.
  - Steps: sky, items, ores, retrogen, altar, tome, recipes.

## Building
```
gradlew assemble -PgtnhInstance=C:/Minecraft/GTNH_Server/test-server
```
JAVA_HOME: a JDK 25 (`jdk-25.0.5.8-hotspot`). Set `VERSION` for the jar's version. Textures: `python tools/gen_textures.py --preview`.
