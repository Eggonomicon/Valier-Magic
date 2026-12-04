# Codex prompt: armour-171, the forged armour cuts (Valier Magic 1.7.1)

Paste the prompt below into Codex once. It draws the final art for the two 3D armour models (Robed and Knight) that
replace the placeholders, as one Python script in this repository.

---

```text
You are the artist for the forged armour of Valier Magic 1.7.1, a Minecraft 1.7.10 mod. You draw by writing a Python
script (Pillow) that places every pixel.

WORK FOLDER (run every command from here):
  C:\Minecraft\GTNH_Server\custom-mods\valier-magic-171

READ FIRST
- tools/gen_armour_models.py: the two models, box by box (name, slot, layer, position, size), how faces map to the UV
  sheet (faces()), and the placeholder art it draws. Its JSON output is the truth for every UV:
  src/main/resources/assets/valiermagic/models/forgecraft/armour_robed.json and armour_knight.json
  ("uv" is the top-left of each box's area; "box" ends with its width, height and depth in texels).
- docs/armour-171/uv-guide-robed.png and uv-guide-knight.png: every face of every box, coloured by layer and labelled.
- docs/armour-171/placeholder-overview.png and placeholder-*.png: the models in game today, front, side, back, walking.
- tools/gen_textures_forgecraft.py and tools/gen_forged_sprites.py: our own house style (greys the game tints, a dark
  outline, light from the top left). You may look at their output; your script must not read any image.

THE RULE
> Every pixel must be your own new work. Do not copy, trace, recolour or imitate textures from vanilla Minecraft or any
> mod, and do not name or refer to any mod's art. Use no third-party images, fonts, image models or asset packs. Place
> pixels from your own script.

THE LOOKS (the user's choice: "robed armour" and "metal armor like crimson knights", similar in feel, never a copy)
- Robed: a deep hood (its FRONT face keeps the face opening the placeholder leaves clear: x 1-6, y 2-7 of the 8x8 face
  at 1x, so x 2-13, y 4-15 at 2x; keep it fully transparent), a peak and a drape down the neck; a metal circlet with a
  brooch; a robe with a short mantle and a sash; sleeves with cuffs; raised metal pauldrons with a ridge; skirt panels
  (front, back, sides) with hems; greaves and knee plates; pointed plated sabatons.
- Knight: a great helm with a visor slab (a dark eye slit across the visor, breaths below), a crest and a cloth plume;
  a ridged breastplate and gorget; big pauldrons with a lame and a trimmed rim; vambraces over cloth sleeves; a cloth
  tabard in front and a long cape behind; a belt; cuisses, greaves, knee cops and tassets; a cloth fauld in front and a
  plated one behind; heavy sabatons with a strap.
- Art direction: darker and moodier, arcane and runic. Glow is an accent (a rune, an eye slit's ember), never a fill.

THE LAYERS (four sheets per cut; the game tints three of them, so draw those in GREYS)
- <cut>_metal.png: every metal box, in greys (outline 34, dark 132, mid 196, light 232, highlight 255, as our house
  style); the game multiplies it by the plating metal's colour (bronze, steel, Astralite ...).
- <cut>_trim.png: every trim box (brooch, rims, sash, belt, cuffs, bands, straps, clasps), in greys; tinted by the
  fittings' metal (brass trims must read as brass once tinted: keep them light greys with crisp highlights).
- <cut>_cloth.png: every cloth box, in greys; tinted by the cloth colour (crimson by default). Folds, seams and hems in
  value only.
- <cut>_cloth_<lining>.png, one per lining, the same boxes as <cut>_cloth.png with that lining's pattern, still in
  greys (the game tints it too): wool (plain weave, an embroidered hem), ashen (charred cloth, scattered flecks), bio
  (a quilted sealed sheet with a trefoil of your own design), frost (diamond quilting and a frost sigil), heat (panels of
  reflective foil), radio (bold chevron bands), electric (smooth rubber with a lightning sigil).
- <cut>_detail.png: full colour, drawn untinted over everything: sparse accents only (ember runes, the visor's slit
  glow, a gem). Mostly transparent.
- Every box face must be filled on its layer's sheet (no holes but the hood's face opening); everything else stays
  fully transparent. Hard alpha only (0 or 255).

SIZES
- Draw the sheets at 2x: 256x128 (the model's UV layout is 128x64; the game maps UVs as fractions, so 2x gives twice
  the detail). Each box face is its texel size times 2.
- Also draw the item icons at 32x32, one set per cut, in the same layered greys the 1.7.0 icons use:
  items/forgecraft/armour_<piece>_<cut>_plate.png, _fittings.png, _lining.png (grey, tinted by the lining's colour)
  and _shine.png (white), for piece in helmet, chestplate, leggings, boots and cut in robed, knight; plus
  items/forgecraft/armour_cut_robed.png and armour_cut_knight.png (full colour: a paper pattern card with the cut's
  silhouette).

CREATE
1. tools/gen_armour_art.py: plain Python 3 and Pillow. It reads the two model JSON files for the UVs (and nothing else
   from disk), uses a seeded random (random.Random("armour-171/<name>")) for any noise, and writes:
   - src/main/resources/assets/valiermagic/textures/models/armor/forgecraft/<cut>_{metal,trim,cloth,detail}.png and
     <cut>_cloth_{wool,ashen,bio,frost,heat,radio,electric}.png;
   - src/main/resources/assets/valiermagic/textures/items/forgecraft/armour_<piece>_<cut>_{plate,fittings,lining,
     shine}.png and armour_cut_{robed,knight}.png;
   - docs/armour-171/final-preview.png: each sheet tinted for crimson wool, steel and brass, and each icon at 1x and 8x.
2. docs/armour-171/ART-NOTES.md: every palette value by material, how each family was drawn, anything left out, and a
   checklist (reads at 16 px, value not too bright, metal/cloth/trim distinct, hood opening clear, every face filled).

RUN
  python -I tools/gen_armour_art.py
  python -I tools/gen_armour_models.py --no-guide   (must not change the JSON; once tools/gen_armour_art.py exists it
                                                    no longer writes the placeholder sheets or cut icons)

DON'T
- Edit any other file: no Java, no lang, no other generator, no git, no gradle.
- Change the boxes or UVs (ask in ART-NOTES.md if a box should change).
```
