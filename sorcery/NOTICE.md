# Valier Sorcery: notice

Valier Sorcery is the starlight school of Valier Magic, made for the Valier GTNH 2.9.2 server (Minecraft 1.7.10).

**It is based on Astral Sorcery** by HellFirePvP (code) and wiiv (models and textures):
https://github.com/HellFirePvP/AstralSorcery. Valier Sorcery is not made, endorsed or supported by them. Please don't
report Valier Sorcery problems to them.

## What comes from where
- **Code:**
  - Written from scratch for Forge 1.7.10 by Valier.
  - It recreates Astral Sorcery's gameplay: starlight at night, the constellations, the Resonating Wand, the
    Luminous Crafting Table, Rock Crystals, Aquamarine, marble and the Astral Tome.
  - Astral Sorcery 1.12.2-1.8.5 (commit `2006ca5ce7`, 24 January 2018, the last version released under the GNU GPL
    v3) was studied for how things work. No source file was copied.
- **Textures:** drawn by `tools/gen_textures.py` from code. No Astral Sorcery image is included; see
  `ASSETS-PROVENANCE.md`.
- **Texts:** the Astral Tome pages and item names are Valier's own words. The constellation names follow Astral
  Sorcery's; their star patterns are Valier's own.

## Changes from Astral Sorcery (first slice)
- 1.7.10 instead of 1.12.2.
- Recipes tuned for GTNH. The Luminous Crafting Table needs steel plates and an LV circuit. Marble is cut from
  GregTech Marble, and no marble is generated. GregTech's macerator processes the ores.
- Ores are also added to chunks generated before the mod was installed: once per chunk, only while the chunk is
  loaded anyway, never in claimed or visited land for surface ores.
- Starlight in the Overworld, Personal Space dimensions and Galacticraft/GalaxySpace dimensions (stronger in space).
- Constellation visibility rules, star patterns and the starlight formula are Valier's own.

## License
Valier Sorcery is licensed under the GNU General Public License, version 3 (`LICENSE`). Astral Sorcery's versions up to
1.12.2-1.8.5 were released under the same license; later Astral Sorcery versions are all rights reserved, and nothing
from them is used here.
