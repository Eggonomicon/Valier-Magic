# Where Valier Sorcery's art and texts come from (Valier Magic, Sorcery school)

Every texture in the `sorcery/` folders under `src/main/resources/assets/valiermagic/textures/` is drawn by
`tools/gen_textures_sorcery.py`, from code.
No image is used as input, and nothing is copied or traced from Astral Sorcery, vanilla Minecraft, GregTech or any
other mod. Run `python tools/gen_textures_sorcery.py --preview` to draw them again. `docs/sorcery/textures-preview.png` shows the
block and item textures side by side.

| Texture | What it is |
|---|---|
| `blocks/marble_{bricks,pillar,pillar_top,arch,chiseled,engraved,runed}.png` | White marble with soft grey veins: offset bricks, a fluted column and its ringed capital, a curved arch band, a sunken square with a diamond, a framed four-pointed star, rows of small cut runes with one blue glint |
| `blocks/sooty_marble_*.png` | The same shapes in dark grey marble with pale veins, plus a plain raw face; the rune glint is violet |
| `blocks/rock_crystal_ore.png` | Grey stone with three pale blue-white crystal spikes |
| `blocks/aquamarine_ore.png` | Sand with small teal gem specks |
| `blocks/luminous_table_{top,side,bottom}.png` | Marble with a deep blue starry inlay on top; table legs and a small blue window on the sides |
| `items/aquamarine.png` | A cut teal gem |
| `items/glass_lens.png` | A round pale lens in a brass ring |
| `items/parchment.png` | A sheet of paper with a small blue star |
| `items/rock_crystal.png` | A clear crystal with a smaller one beside it |
| `items/resonating_wand.png` | A steel rod with an aquamarine tip |
| `items/astral_tome.png` | A deep blue book with a gold star pattern |
| `environment/star.png`, `environment/line.png` | A soft white dot with faint spikes, and a soft white line, both tinted at run time for the constellations |
| `gui/luminous_table.png` | The table's menu: grid, output, starlight gauge, arrow, inventory |
| `gui/astral_tome.png` | An open book on a blue cover |

**Texts:** `src/main/lang/sorcery.lang` is Valier's own wording. The constellation names (Aevitas, Armara, Discidia, Evorsio,
Vicio, Lucerna, Mineralis, Horologium, Octans, Bootes, Fornax, Pelotrum, Gelu, Ulteria, Alcara, Vorux) follow Astral
Sorcery's. The star patterns in `sorcery/sky/Constellations.java` are Valier's own.

**Rule:** a new texture goes into the script. A hand-drawn one, or any file taken from elsewhere, must be logged here
with its source, author and license.
