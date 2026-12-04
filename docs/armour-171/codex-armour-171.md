# Codex prompt: armour-171, the forged armour cuts (Valier Magic 1.7.1)

Paste the prompt below into Codex once. It draws the final art for the three 3D armour cuts (Knight, Robed, Mage) over
the first-pass textures, as one Python script in this repository.

---

```text
You are the artist for the forged armour of Valier Magic 1.7.1, a Minecraft 1.7.10 mod. You draw by writing a Python
script (Pillow) that places every pixel.

WORK FOLDER (run every command from here):
  C:\Minecraft\GTNH_Server\custom-mods\valier-magic-171

READ FIRST
- tools/gen_armour_models.py: the models, box by box (name, slot, material, position, size, fixed rotations), how
  faces map to the UV sheet (faces()), and the first-pass painter (fill(), trim(), deco()) whose rules you keep and
  improve on. Its JSON output is the truth for every UV:
  src/main/resources/assets/valiermagic/models/forgecraft/armour_knight.json, armour_robed.json, armour_mage.json
  ("uv" is the top-left of each box's area; "box" ends with its width, height and depth in texels; "layer" is the box's
  material; Mage draws from Robed's sheets: "sheet": "robed").
- docs/armour-171/uv-guide-knight.png and uv-guide-robed.png: every face of every box, coloured by material, labelled.
- docs/armour-171/firstpass-*.png: the models in game with the first-pass art, front, side, back, walking, in four
  colourways. The user approved this look before you were asked to draw.
- tools/gen_textures_forgecraft.py and tools/gen_forged_sprites.py: our own house style (greys the game tints, a dark
  outline, light from the top left). You may look at their output; your script must not read any image.

THE RULE
> Every pixel must be your own new work. Do not copy, trace, recolour or imitate textures from vanilla Minecraft or any
> mod or resource pack, and do not name or refer to any mod's art in the files. Use no third-party images, fonts, image
> models or asset packs. Place pixels from your own script.

THE STYLE (the user's direction: the feel of a classic magic mod's crimson-order knight plate and hooded robes, as
close in feel as we safely can, never a copy; the robes' cloth keeps a bright hem from a dark, bulky "3D armour" look)
- Dark iron: plate is dark metal (greys about 50-100 before the tint), so a steel plate reads near black and a gold
  plate dark gold. A faint diagonal grain on big plates.
- Plate edges are bevelled, not outlined: a lit edge at the top and left, a dark edge at the bottom and right, and on
  segmented plates (cuisses, greaves, vambraces) a dark seam with a lit edge under it every few pixels. Every plate
  of every cut is drawn this way, the robes' pauldron lames and greaves too.
- Gold (the trim layer, tinted by the fittings) is for accents only: the visor's cross, the sigil on tabard and cape,
  the buckle, the cape clasps, rivets and studs, the gem settings. On the robes, the cloth also carries a one-pixel
  trim line along its hems; the Knight's cloth has none (it darkens at its edges instead).
- Cloth carries the colour: folds and seams in value only, darker toward the hem.
- Arcane, never bright or vibrant: glow is an accent (an ember rune, the glints in the visor's eye slits), never a
  fill. Runes and the sigil are our own glyphs (see RUNES and SIGIL in the generator; you may draw new ones of your
  own, never one from another game).
- Leather (belts, straps, the pouch) is untinted dark brown on the detail layer, with stitches.
- Brass must read as brass once tinted: keep trim greys light (about 160-215) with a crisp highlight, never a flat fill.

THE LOOKS
- Knight: a closed, flat-topped great helm with a raised top plate, a gold cross on the visor (a brow bar and an
  upright flared at both ends), dark eye slits either side of the upright with an ember glint in each, pin breaths
  on the cheeks, a flared neck guard; a breastplate and gorget; a cloth tabard on the chest with the gold sigil and a
  lower tabard swinging with the legs; a long cape with the sigil on its back and gold clasps; a leather belt with a
  gold buckle; cloth sleeves with a leather strap under four layered dark pauldron lames; segmented vambraces with a
  wrist strap, cuffs; segmented cuisses, knee cops with a gold rivet, greaves, two tassets splayed over each thigh
  and one at the side, a plated fauld behind; heavy sabatons with a stepped toe and a leather strap with a gold stud.
- Robed: a rounded cowl that steps in over the crown to a slight peak at the back, a raised cloth lip framing the
  face opening, which stays deep shadow (the generator paints it on the detail layer, open at the bottom, the cloth
  darkening into it), a collar at the neck and a drape behind falling onto the shoulders; a robe with a dark breast
  plate and a rune, a mantle with a gem brooch, cloth drapes over each shoulder, a drape down the back with a diamond,
  a leather belt and pouch; sleeves widening to bell cuffs; three dark pauldron lames per shoulder; skirt panels
  (front, back, sides) with hems and a front strip with a rune; greaves; pointed sabatons with an ankle band.
- Mage: Robed's body under a wide-brimmed hat with a banded crown, a gem set in the band, and a tall point bending back
  (the face shows).

THE LAYERS (five sheets per sheet name: knight, robed; every layer draws every box, so paint each pixel on ONE layer
and leave it fully transparent on the others; hard alpha only, 0 or 255)
- <sheet>_metal.png: greys, tinted by the plating's metal (bronze, steel, Astralite ...).
- <sheet>_cloth.png: greys, tinted by the cloth colour (the lining's, or a dye).
- <sheet>_cloth_<lining>.png, one per lining, the cloth pixels of <sheet>_cloth.png with that lining's pattern, still in
  greys (the game tints it too; the generator's linings() draws a first pass you replace): wool (plain weave, an embroidered hem), ashen (charred cloth, scattered flecks), bio
  (a quilted sealed sheet with a trefoil of your own design), frost (diamond quilting and a frost sigil), heat (panels of
  reflective foil), radio (bold chevron bands), electric (smooth rubber with a lightning sigil).
- <sheet>_trim.png: greys, tinted by the fittings' metal: every outline, hem, rim, rivet, buckle, clasp, setting.
- <sheet>_detail.png: full colour, untinted: leather, the hood's dark opening, the visor's slits, a gem.
- <sheet>_glow.png: full colour, untinted, drawn at full brightness: ember runes and the eye-slit glints only. Sparse.
- Every face of every box must be filled on exactly one layer per pixel.

SIZES
- Draw the sheets at 2x: 256x128 (the UV layout is 128x64; the game maps UVs as fractions, so 2x gives twice the
  detail). Each box face is its texel size times 2.
- Also draw the item icons at 32x32, one set per cut, in the same layered greys the 1.7.0 icons use:
  items/forgecraft/armour_<piece>_<cut>_plate.png, _fittings.png, _lining.png (grey, tinted by the lining's colour)
  and _shine.png (white), for piece in helmet, chestplate, leggings, boots and cut in knight, robed, mage; plus
  items/forgecraft/armour_cut_knight.png, armour_cut_robed.png and armour_cut_mage.png (full colour, 16x16: a paper
  pattern card with the cut's outline: a helm, a hood, a wide hat).

CREATE
1. tools/gen_armour_art.py: plain Python 3 and Pillow. It reads the model JSON files for the UVs (and nothing else from
   disk), uses a seeded random (random.Random("armour-171/<sheet>/<box>")) for any noise, and writes:
   - src/main/resources/assets/valiermagic/textures/models/armor/forgecraft/<sheet>_{metal,cloth,trim,detail,glow}.png
     and <sheet>_cloth_{wool,ashen,bio,frost,heat,radio,electric}.png, for sheet in knight, robed;
   - src/main/resources/assets/valiermagic/textures/items/forgecraft/armour_<piece>_<cut>_{plate,fittings,lining,
     shine}.png and armour_cut_{knight,robed,mage}.png;
   - docs/armour-171/final-preview.png: each sheet tinted for crimson cloth, steel plate and gold trim (and navy,
     Dawnstone; black, silver; moss, bronze), and each icon at 1x and 8x.
2. docs/armour-171/ART-NOTES.md: every palette value by material, how each family was drawn, anything left out, and a
   checklist (reads at 16 px, dark iron, bevelled plate edges, gold only as accents, metal/cloth/trim distinct, hood
   opening dark, each pixel on one layer, every face filled).

RUN
  python -I tools/gen_armour_art.py
  python -I tools/gen_armour_models.py --no-guide   (must not change the JSON; once tools/gen_armour_art.py exists it
                                                    no longer writes the first-pass sheets or cut icons)

DON'T
- Edit any other file: no Java, no lang, no other generator, no git, no gradle.
- Change the boxes or UVs (ask in ART-NOTES.md if a box should change).
```
