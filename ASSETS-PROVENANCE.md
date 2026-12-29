# Where every file in Valier Magic comes from

This is the index for everything the jar ships: textures, models, sounds, texts and data under `src/main/resources`,
plus the lang and sounds parts that the build merges into `en_US.lang` and `sounds.json`. Each file has exactly one of
three origins. `python -I tools/check_provenance.py` proves it: it fails when a file has no origin, when an Embers
Rekindled copy has changed, or when a script no longer writes the committed file byte for byte.

| Origin | Where it is recorded | Licence |
|---|---|---|
| Copied from **Embers Rekindled** (textures, block models, sounds, names and Codex text) | `ASSETS-PROVENANCE-EMBERS.md`: one row per file, with upstream path, commit and SHA-256 | MIT (`LICENSE-EMBERS.txt`) |
| **Drawn from code** by a script in `tools/` | the per-script lists at the end of this file | GPLv3, like the rest of Valier Magic |
| **Made here without a kept script**: a few pieces of original art, the texts, the build's own files | the tables under "Files without a script" | GPLv3, except where a row says otherwise |

Paths in the tables are relative to `src/main/resources/assets/valiermagic/` unless they start with `src/`.

Nothing from Astral Sorcery, Tinkers' Construct, Thaumcraft, GregTech or vanilla Minecraft is copied or traced. Sorcery
recreates Astral Sorcery's gameplay from scratch (`NOTICE-ASTRAL.txt`); its art is drawn from code
(`ASSETS-PROVENANCE-SORCERY.md` describes it). Pictures of other mods used while designing (Tinkers' tools for
comparison, Thaumonomicon pages for the Codex layout) were reference only and are not in this repository. The wiki
screenshots in `docs/wiki/` show the game, so they include GregTech and vanilla art; they are documentation and are not
in the jar.

The forged armour cuts of 1.7.1 (`tools/gen_armour_models.py`: Knight, Robed, Mage) are in the feel the user asked
for: a magic order's hooded robes and a crimson-order knight's plate, as Thaumcraft 4's are, blended with the dark,
bulky look of the "3D Dark Armor" resource pack (a dark base, a bright trim on every edge, chunky layered pauldrons).
Both were looked at as a style reference only: Thaumcraft 4's robe and plate armour on players in the dev client, for
silhouette and proportion (those screenshots were scratch and are not in this repository), a screenshot of the same
armour from the user's own game (kept outside the repository), and the pack's preview image on its download page. No model code, box list, UV layout or texture of either was read, copied, traced or
sampled: the boxes, their sizes and places, the UV layout and every pixel are this script's own, and no image was read
to make them. Thaumcraft's art is all rights reserved.

The final art for those models is `tools/gen_armour_art.py`, written by Codex (4 Dec 2026) from the written brief in
`docs/armour-171/codex-armour-171.md`, which names no other mod's art and forbids copying, tracing or imitating any. The
script places every pixel itself: it reads only the three model JSON files, loads no image, font, asset pack or other
painter, and seeds its noise per sheet and box, so a rerun is byte-identical. Its notes (palette, method, checks) are in
`docs/armour-171/ART-NOTES.md`.

**Rule:** a new texture goes into a script. A file made any other way gets a row below, with what it is and where it
came from, before it is committed.

## Files without a script

### Original art

Pixel art made for Valier Magic in the commits named, drawn from code by one-off scripts that were not kept. It is
Valier Magic's own work under the GPLv3.

| File | What it is | Made in |
|---|---|---|
| `textures/blocks/embers/starforged_frame.png` | Violet starmetal frame with a crossed lattice and a white core (Starforged Frame) | 9a1cb02 (UEV) |
| `textures/models/armor/embers/confluence_crown_layer_1.png` | Gold circlet armour layer (Confluence Crown) | 9a1cb02 (UEV) |
| `textures/items/embers/blazing_ray.png` | Iron ray gun with a brass band and an ember muzzle (Blazing Ray) | efa1f75 (EV) |
| `textures/items/embers/cinder_staff.png` | Dark wooden staff with a burning tip (Cinder Staff) | efa1f75 (EV) |
| `textures/models/armor/embers/ashen_layer_1.png` | Ashen armour, layer 1: grey cloth with ember-orange trim | efa1f75 (EV) |
| `textures/models/armor/embers/ashen_layer_2.png` | Ashen armour, layer 2 (leggings) | efa1f75 (EV) |
| `textures/items/embers/forged/part_core_starlight.png` | White starlight core for forged tools | 72f645c (UHV) |
| `textures/items/embers/forged/stamp_binding.png` | Fired Stamper stamp with a binding cross | 7976db4 (forged tools v1) |
| `textures/items/embers/forged/stamp_binding_raw.png` | The same stamp, raw (pale clay) | 7976db4 |
| `textures/items/embers/forged/stamp_handle.png` | Fired stamp with a handle groove | 7976db4 |
| `textures/items/embers/forged/stamp_handle_raw.png` | The same stamp, raw | 7976db4 |
| `textures/items/embers/forged/stamp_head_axe.png` | Fired stamp with an axe-head hollow | 7976db4 |
| `textures/items/embers/forged/stamp_head_axe_raw.png` | The same stamp, raw | 7976db4 |
| `textures/items/embers/forged/stamp_head_pickaxe.png` | Fired stamp with a pickaxe-head hollow | 7976db4 |
| `textures/items/embers/forged/stamp_head_pickaxe_raw.png` | The same stamp, raw | 7976db4 |
| `textures/items/embers/forged/stamp_head_shovel.png` | Fired stamp with a shovel-head hollow | 7976db4 |
| `textures/items/embers/forged/stamp_head_shovel_raw.png` | The same stamp, raw | 7976db4 |
| `textures/items/embers/forged/stamp_head_sword.png` | Fired stamp with a blade groove | 7976db4 |
| `textures/items/embers/forged/stamp_head_sword_raw.png` | The same stamp, raw | 7976db4 |
| `textures/items/embers/spacetime_helm.png` | Spacetime helm: deep violet, starry, glowing trim | fc33dd2 (UMV) |
| `textures/items/embers/spacetime_coat.png` | Spacetime coat with a cyan heart stone | fc33dd2 |
| `textures/items/embers/spacetime_greaves.png` | Spacetime greaves | fc33dd2 |
| `textures/items/embers/spacetime_boots.png` | Spacetime boots | fc33dd2 |
| `textures/models/armor/embers/spacetime_layer_1.png` | Spacetime armour, layer 1 | fc33dd2 |
| `textures/models/armor/embers/spacetime_layer_2.png` | Spacetime armour, layer 2 (greaves) | fc33dd2 |

### Fairy art (ported from Valier Magic 2.x)

The fairy module (1.8.0 port of the 2.x bee remake) ships the 2.x fairy art unchanged, all original to Valier Magic:
the entity skins and gear sheets were drawn from code in 2.x by `art/claude-32/fairy-skins-01/gen_fairy_skins.py`
(Claude, 4 Dec 2026) and redrawn by Codex's batches `fairy-03` and `fairy-04` (`art/codex-32/fairy-03/gen_fairy-03.py`,
`art/codex-32/fairy-04/gen_fairy-04.py`; scripts that place every pixel, no images or other mods' art read); the block
faces, item parts and the Bower menu come from the 2.x texture generators of the same batches. Those scripts and
their art toolkit live in the 2.x repository, not here (they need its `tools/art` provenance toolkit), so the files
are listed as made without a kept script; the Valier GPLv3 covers them.

| File | What it is | Made in |
|---|---|---|
| `textures/blocks/fairy/bower_bottom.png` | Fairy Bower or Hollow block face | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/blocks/fairy/bower_front.png` | Fairy Bower or Hollow block face | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/blocks/fairy/bower_front_active.png` | Fairy Bower or Hollow block face | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/blocks/fairy/bower_side.png` | Fairy Bower or Hollow block face | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/blocks/fairy/bower_top.png` | Fairy Bower or Hollow block face | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/blocks/fairy/hollow_side.png` | Fairy Bower or Hollow block face | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/blocks/fairy/hollow_top.png` | Fairy Bower or Hollow block face | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/argent.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/brine.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/cairn.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/eclipse.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/elder.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/ember.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/glint.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/gloaming.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/hedge.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/kindle.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/ley.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/meadow.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/mire.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/nocturne.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/petal.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/prism.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/rime.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/rune.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/star.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/sylvan.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/verdant.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/chibi/vital.png` | Chibi fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/argent.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/brine.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/cairn.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/eclipse.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/elder.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/ember.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/glint.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/gloaming.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/hedge.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/kindle.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/ley.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/meadow.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/mire.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/nocturne.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/petal.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/prism.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/rime.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/rune.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/star.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/sylvan.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/verdant.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/gear/vital.png` | Fairy gear sheet: wings, headpiece and prop of one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/argent.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/brine.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/cairn.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/eclipse.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/elder.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/ember.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/glint.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/gloaming.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/hedge.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/kindle.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/ley.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/meadow.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/mire.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/nocturne.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/petal.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/prism.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/rime.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/rune.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/star.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/sylvan.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/verdant.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/entity/fairy/slim/vital.png` | Slim fairy skin, one species | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/gui/fairy/bower.png` | Fairy Bower menu sheet | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/gui/fairy/bower_dark.png` | Fairy Bower menu sheet | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/gui/fairy/bower_light.png` | Fairy Bower menu sheet | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/gui/nei_parts_dark.png` | Shared NEI parts atlas (slot wells, arrow) in the light or dark menu look | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/gui/nei_parts_light.png` | Shared NEI parts atlas (slot wells, arrow) in the light or dark menu look | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/body_moth.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/body_slender.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/body_stout.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/dust.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/dust_glint.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/lens.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/mark_heir.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/mark_sovereign.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/mark_sprite.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/net.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/wings_banded.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/wings_eyed.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/wings_tattered.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |
| `textures/items/fairy/wings_veined.png` | Fairy item part (neutral template, tinted per species) or the Lens, Net | Valier Magic 2.x, `fairy` branch (see above) |

### Derived art

| File | What it is | Made from |
|---|---|---|
| `textures/items/confluence_codex.png` | The Confluence Codex: the two schools' books joined at a gold spine | Left half: Embers Rekindled `textures/items/codex.png` (MIT, as copied to `textures/items/embers/codex.png`). Right half: Sorcery's `textures/items/sorcery/astral_tome.png` (drawn by `tools/gen_textures_sorcery.py`). Made in 1785c1b. The MIT notice in `LICENSE-EMBERS.txt` covers the left half. |

### Texts and data

| File | What it is | Origin |
|---|---|---|
| `src/main/lang/embers.lang` | Embers names and Codex pages | Embers Rekindled `lang/en_US.lang` (MIT, selected entries, keys renamed; see `ASSETS-PROVENANCE-EMBERS.md`) merged with Valier's numbers and notes from `tools/lang_embers_valier.lang`, by `tools/import_embers.py` |
| `src/main/sounds/embers.json` | Embers sound events | Embers Rekindled `sounds.json` (MIT), converted to the 1.7.10 format by `tools/import_embers.py` |
| `src/main/lang/fairy.lang` | The fairies: names, traits, species, messages, Codex pages | Valier's own words (ported from 2.x, Verdance lines rewritten) |
| `src/main/lang/fairy_mirror.lang` | Mirrored fairies: the item's name and castes, tooltips, NEI pages | Valier's own words (1.8) |
| `src/main/lang/core.lang` | Shared names: the creative tab, sockets | Valier's own words |
| `src/main/lang/codex.lang` | The Codex screens, hints, tabs and the Basics and Sorcery research | Valier's own words |
| `src/main/lang/sorcery.lang` | The starlight school's names, tooltips and pages | Valier's own words (constellation names follow Astral Sorcery; see `NOTICE-ASTRAL.txt`) |
| `src/main/lang/sorcery_confluence.lang` | Sorcery's 1.1 Confluence pieces: star inlays, rite foci, sky rites, Callings, bosses and trophies | Valier's own words |
| `src/main/lang/embers_codex.lang` | Embers Codex additions | Valier's own words |
| `src/main/lang/embers_confluence.lang` | Confluence (both schools) names and research | Valier's own words |
| `src/main/lang/confluence.lang` | Confluence Circles: names, messages, WAILA, NEI and the Confluence-tab research | Valier's own words |
| `src/main/lang/alchemy.lang` | Confluence Alchemy (1.2): the Athanor, aspects and salts, essences, elixir machines and infusions | Valier's own words |
| `src/main/lang/gear.lang` | Combined gear (1.3, Embers' part): Confluence Plate, the weapons, the Gauntlet, plates, Invocation and its research | Valier's own words |
| `src/main/lang/automata.lang` | Automata (1.4, Embers' part): the Spirit Lantern, spirits, the Lantern Companion and mobile automata | Valier's own words |
| `src/main/lang/realm.lang` | The Confluence Realm (1.5, Embers' part): realm blocks, the gates, the realm's messages | Valier's own words |
| `src/main/lang/delving.lang` | The Delving Wand (1.6): its name, shapes, messages, tooltip, HUD and research | Valier's own words |
| `src/main/lang/forgecraft.lang` | Forgecraft (1.7): the creative tab, Codex tab, forged armour, weapons, parts and the Grand Forge | Valier's own words |
| `src/main/lang/embers_forged.lang` | Forged tools, parts and traits | Valier's own words |
| `src/main/lang/embers_ev.lang` | Embers, EV age | Valier's own words |
| `src/main/lang/embers_iv.lang` | Embers, IV age | Valier's own words |
| `src/main/lang/embers_luv.lang` | Embers, LuV age | Valier's own words |
| `src/main/lang/embers_zpm.lang` | Embers, ZPM age | Valier's own words |
| `src/main/lang/embers_uv.lang` | Embers, UV age | Valier's own words |
| `src/main/lang/embers_uhv.lang` | Embers, UHV age | Valier's own words |
| `src/main/lang/embers_uev.lang` | Embers, UEV age | Valier's own words |
| `src/main/lang/embers_uiv.lang` | Embers, UIV age | Valier's own words |
| `src/main/lang/embers_umv.lang` | Embers, UMV age | Valier's own words |
| `src/main/lang/embers_uxv.lang` | Embers, UXV age | Valier's own words |
| `quests/bundle.json` | The Valier Magic quest line in BetterQuesting's database form | Written by `tools/build_quests.py` from `quests/` (Valier's own quests; GTNH quests are referenced by id only) |
| `src/main/resources/mcmod.info` | Mod description for Forge | Valier's own words; the build fills in the version |

## Drawn from code

Each script draws its files from code alone: no image is read as input, so nothing is copied or traced. Run a script to
draw its files again; the check above proves the committed files are its output.

One layout note: `textures/entity/sorcery/cinder_warden.png` and `textures/entity/sorcery/hollow_colossus.png` (drawn by
`tools/gen_textures_sorcery_confluence.py`) are laid out for Embers' Ancient Golem model, `RenderGolem.Model`, a port of
Embers Rekindled's ModelGolem (MIT, `LICENSE-EMBERS.txt`). The two bosses are drawn with that model at 1.6x and 2.6x;
only its UV layout is followed, and no golem texture is used.

<!-- generated:begin (tools/check_provenance.py --write) -->

### `tools/gen_forged_sprites.py` (68 files)
Embers: forged tool parts and overlays (heads, bindings, handles, shine, reinforcement, sockets, starlit sparks, cores).

- `textures/items/embers/forged/overlay_blank.png`
- `textures/items/embers/forged/overlay_core.png`
- `textures/items/embers/forged/overlay_reinforced_1.png`
- `textures/items/embers/forged/overlay_reinforced_2.png`
- `textures/items/embers/forged/overlay_reinforced_3.png`
- `textures/items/embers/forged/overlay_shine_axe.png`
- `textures/items/embers/forged/overlay_shine_axe_broken.png`
- `textures/items/embers/forged/overlay_shine_excavator.png`
- `textures/items/embers/forged/overlay_shine_excavator_broken.png`
- `textures/items/embers/forged/overlay_shine_hammer.png`
- `textures/items/embers/forged/overlay_shine_hammer_broken.png`
- `textures/items/embers/forged/overlay_shine_pickaxe.png`
- `textures/items/embers/forged/overlay_shine_pickaxe_broken.png`
- `textures/items/embers/forged/overlay_shine_shovel.png`
- `textures/items/embers/forged/overlay_shine_shovel_broken.png`
- `textures/items/embers/forged/overlay_shine_sword.png`
- `textures/items/embers/forged/overlay_shine_sword_broken.png`
- `textures/items/embers/forged/overlay_sockets_1.png`
- `textures/items/embers/forged/overlay_sockets_2.png`
- `textures/items/embers/forged/overlay_sockets_3.png`
- `textures/items/embers/forged/overlay_sockets_4.png`
- `textures/items/embers/forged/overlay_sockets_5.png`
- `textures/items/embers/forged/overlay_sockets_6.png`
- `textures/items/embers/forged/overlay_sockets_7.png`
- `textures/items/embers/forged/overlay_sockets_8.png`
- `textures/items/embers/forged/overlay_starlit.png`
- `textures/items/embers/forged/overlay_starlit_axe.png`
- `textures/items/embers/forged/overlay_starlit_excavator.png`
- `textures/items/embers/forged/overlay_starlit_hammer.png`
- `textures/items/embers/forged/overlay_starlit_pickaxe.png`
- `textures/items/embers/forged/overlay_starlit_shovel.png`
- `textures/items/embers/forged/overlay_starlit_sword.png`
- `textures/items/embers/forged/overlay_sword_core.png`
- `textures/items/embers/forged/overlay_sword_reinforced_1.png`
- `textures/items/embers/forged/overlay_sword_reinforced_2.png`
- `textures/items/embers/forged/overlay_sword_reinforced_3.png`
- `textures/items/embers/forged/overlay_sword_sockets_1.png`
- `textures/items/embers/forged/overlay_sword_sockets_2.png`
- `textures/items/embers/forged/overlay_sword_sockets_3.png`
- `textures/items/embers/forged/overlay_sword_sockets_4.png`
- `textures/items/embers/forged/overlay_sword_sockets_5.png`
- `textures/items/embers/forged/overlay_sword_sockets_6.png`
- `textures/items/embers/forged/overlay_sword_sockets_7.png`
- `textures/items/embers/forged/overlay_sword_sockets_8.png`
- `textures/items/embers/forged/part_binding.png`
- `textures/items/embers/forged/part_handle.png`
- `textures/items/embers/forged/part_head_axe.png`
- `textures/items/embers/forged/part_head_excavator.png`
- `textures/items/embers/forged/part_head_hammer.png`
- `textures/items/embers/forged/part_head_pickaxe.png`
- `textures/items/embers/forged/part_head_shovel.png`
- `textures/items/embers/forged/part_head_sword.png`
- `textures/items/embers/forged/tool_axe_head.png`
- `textures/items/embers/forged/tool_axe_head_broken.png`
- `textures/items/embers/forged/tool_binding.png`
- `textures/items/embers/forged/tool_excavator_head.png`
- `textures/items/embers/forged/tool_excavator_head_broken.png`
- `textures/items/embers/forged/tool_hammer_head.png`
- `textures/items/embers/forged/tool_hammer_head_broken.png`
- `textures/items/embers/forged/tool_handle.png`
- `textures/items/embers/forged/tool_pickaxe_head.png`
- `textures/items/embers/forged/tool_pickaxe_head_broken.png`
- `textures/items/embers/forged/tool_shovel_head.png`
- `textures/items/embers/forged/tool_shovel_head_broken.png`
- `textures/items/embers/forged/tool_sword_blade.png`
- `textures/items/embers/forged/tool_sword_blade_broken.png`
- `textures/items/embers/forged/tool_sword_grip.png`
- `textures/items/embers/forged/tool_sword_guard.png`

### `tools/gen_textures_embers_iv.py` (2 files)
Embers: IV items.

- `textures/items/embers/astralite_rotor.png`
- `textures/items/embers/grandhammer.png`

### `tools/gen_textures_embers_uxv.py` (9 files)
Embers: UXV blocks and items.

- `textures/items/embers/confluence_boots.png`
- `textures/items/embers/confluence_chest.png`
- `textures/items/embers/confluence_helm.png`
- `textures/items/embers/confluence_legs.png`
- `textures/items/embers/eternal_spark.png`
- `textures/items/embers/forged/part_core_confluence.png`
- `textures/items/embers/stellar_heart.png`
- `textures/models/armor/embers/confluence_layer_1.png`
- `textures/models/armor/embers/confluence_layer_2.png`

### `tools/gen_textures_codex.py` (5 files)
Core: the Codex screens (frame, widgets, book).

- `textures/gui/codex/book.png`
- `textures/gui/codex/map_embers.png`
- `textures/gui/codex/map_shared.png`
- `textures/gui/codex/map_sorcery.png`
- `textures/gui/codex/widgets.png`

### `tools/gen_textures_delving.py` (2 files)
Confluence 1.6: the Delving Wand (shaft and gem, and the claw the tier tints).

- `textures/items/confluence/delving_wand.png`
- `textures/items/confluence/delving_wand_head.png`

### `tools/gen_armour_models.py` (3 files)
Forgecraft 1.7.1: the Knight, Robed and Mage armour models (boxes and UVs as JSON); its first-pass sheets and icons gave way to the final art below.

- `models/forgecraft/armour_knight.json`
- `models/forgecraft/armour_mage.json`
- `models/forgecraft/armour_robed.json`

### `tools/gen_armour_art.py` (75 files)
Forgecraft 1.7.1: the final armour art, drawn by Codex from code (Pillow) for these models: the Knight and Robed layer sheets (metal, cloth, trim, detail, glow), a cloth sheet per lining, the per-cut armour icons (plate, fittings, lining, shine) and the Armour Cut pattern cards. It reads only the model JSON files.

- `textures/items/forgecraft/armour_boots_knight_fittings.png`
- `textures/items/forgecraft/armour_boots_knight_lining.png`
- `textures/items/forgecraft/armour_boots_knight_plate.png`
- `textures/items/forgecraft/armour_boots_knight_shine.png`
- `textures/items/forgecraft/armour_boots_mage_fittings.png`
- `textures/items/forgecraft/armour_boots_mage_lining.png`
- `textures/items/forgecraft/armour_boots_mage_plate.png`
- `textures/items/forgecraft/armour_boots_mage_shine.png`
- `textures/items/forgecraft/armour_boots_robed_fittings.png`
- `textures/items/forgecraft/armour_boots_robed_lining.png`
- `textures/items/forgecraft/armour_boots_robed_plate.png`
- `textures/items/forgecraft/armour_boots_robed_shine.png`
- `textures/items/forgecraft/armour_chestplate_knight_fittings.png`
- `textures/items/forgecraft/armour_chestplate_knight_lining.png`
- `textures/items/forgecraft/armour_chestplate_knight_plate.png`
- `textures/items/forgecraft/armour_chestplate_knight_shine.png`
- `textures/items/forgecraft/armour_chestplate_mage_fittings.png`
- `textures/items/forgecraft/armour_chestplate_mage_lining.png`
- `textures/items/forgecraft/armour_chestplate_mage_plate.png`
- `textures/items/forgecraft/armour_chestplate_mage_shine.png`
- `textures/items/forgecraft/armour_chestplate_robed_fittings.png`
- `textures/items/forgecraft/armour_chestplate_robed_lining.png`
- `textures/items/forgecraft/armour_chestplate_robed_plate.png`
- `textures/items/forgecraft/armour_chestplate_robed_shine.png`
- `textures/items/forgecraft/armour_cut_knight.png`
- `textures/items/forgecraft/armour_cut_mage.png`
- `textures/items/forgecraft/armour_cut_robed.png`
- `textures/items/forgecraft/armour_helmet_knight_fittings.png`
- `textures/items/forgecraft/armour_helmet_knight_lining.png`
- `textures/items/forgecraft/armour_helmet_knight_plate.png`
- `textures/items/forgecraft/armour_helmet_knight_shine.png`
- `textures/items/forgecraft/armour_helmet_mage_fittings.png`
- `textures/items/forgecraft/armour_helmet_mage_lining.png`
- `textures/items/forgecraft/armour_helmet_mage_plate.png`
- `textures/items/forgecraft/armour_helmet_mage_shine.png`
- `textures/items/forgecraft/armour_helmet_robed_fittings.png`
- `textures/items/forgecraft/armour_helmet_robed_lining.png`
- `textures/items/forgecraft/armour_helmet_robed_plate.png`
- `textures/items/forgecraft/armour_helmet_robed_shine.png`
- `textures/items/forgecraft/armour_leggings_knight_fittings.png`
- `textures/items/forgecraft/armour_leggings_knight_lining.png`
- `textures/items/forgecraft/armour_leggings_knight_plate.png`
- `textures/items/forgecraft/armour_leggings_knight_shine.png`
- `textures/items/forgecraft/armour_leggings_mage_fittings.png`
- `textures/items/forgecraft/armour_leggings_mage_lining.png`
- `textures/items/forgecraft/armour_leggings_mage_plate.png`
- `textures/items/forgecraft/armour_leggings_mage_shine.png`
- `textures/items/forgecraft/armour_leggings_robed_fittings.png`
- `textures/items/forgecraft/armour_leggings_robed_lining.png`
- `textures/items/forgecraft/armour_leggings_robed_plate.png`
- `textures/items/forgecraft/armour_leggings_robed_shine.png`
- `textures/models/armor/forgecraft/knight_cloth.png`
- `textures/models/armor/forgecraft/knight_cloth_ashen.png`
- `textures/models/armor/forgecraft/knight_cloth_bio.png`
- `textures/models/armor/forgecraft/knight_cloth_electric.png`
- `textures/models/armor/forgecraft/knight_cloth_frost.png`
- `textures/models/armor/forgecraft/knight_cloth_heat.png`
- `textures/models/armor/forgecraft/knight_cloth_radio.png`
- `textures/models/armor/forgecraft/knight_cloth_wool.png`
- `textures/models/armor/forgecraft/knight_detail.png`
- `textures/models/armor/forgecraft/knight_glow.png`
- `textures/models/armor/forgecraft/knight_metal.png`
- `textures/models/armor/forgecraft/knight_trim.png`
- `textures/models/armor/forgecraft/robed_cloth.png`
- `textures/models/armor/forgecraft/robed_cloth_ashen.png`
- `textures/models/armor/forgecraft/robed_cloth_bio.png`
- `textures/models/armor/forgecraft/robed_cloth_electric.png`
- `textures/models/armor/forgecraft/robed_cloth_frost.png`
- `textures/models/armor/forgecraft/robed_cloth_heat.png`
- `textures/models/armor/forgecraft/robed_cloth_radio.png`
- `textures/models/armor/forgecraft/robed_cloth_wool.png`
- `textures/models/armor/forgecraft/robed_detail.png`
- `textures/models/armor/forgecraft/robed_glow.png`
- `textures/models/armor/forgecraft/robed_metal.png`
- `textures/models/armor/forgecraft/robed_trim.png`

### `tools/gen_textures_sorcery.py` (179 files)
Sorcery: every block, item, GUI and sky texture of the starlight school.

- `textures/blocks/sorcery/aquamarine_block.png`
- `textures/blocks/sorcery/aquamarine_ore.png`
- `textures/blocks/sorcery/astral_gateway_side.png`
- `textures/blocks/sorcery/astral_gateway_top.png`
- `textures/blocks/sorcery/astral_nexus_side.png`
- `textures/blocks/sorcery/astral_nexus_top.png`
- `textures/blocks/sorcery/attunement_altar_bottom.png`
- `textures/blocks/sorcery/attunement_altar_side.png`
- `textures/blocks/sorcery/attunement_altar_top.png`
- `textures/blocks/sorcery/celestial_altar_bottom.png`
- `textures/blocks/sorcery/celestial_altar_side.png`
- `textures/blocks/sorcery/celestial_altar_top.png`
- `textures/blocks/sorcery/celestial_array_side.png`
- `textures/blocks/sorcery/celestial_array_top.png`
- `textures/blocks/sorcery/celestial_engine_side.png`
- `textures/blocks/sorcery/celestial_engine_top.png`
- `textures/blocks/sorcery/celestial_regulator_side.png`
- `textures/blocks/sorcery/celestial_regulator_top.png`
- `textures/blocks/sorcery/crops/aquamarina/1.png`
- `textures/blocks/sorcery/crops/aquamarina/2.png`
- `textures/blocks/sorcery/crops/aquamarina/3.png`
- `textures/blocks/sorcery/crops/aquamarina/4.png`
- `textures/blocks/sorcery/crops/petrastra/1.png`
- `textures/blocks/sorcery/crops/petrastra/2.png`
- `textures/blocks/sorcery/crops/petrastra/3.png`
- `textures/blocks/sorcery/crops/petrastra/4.png`
- `textures/blocks/sorcery/crops/starmetal_oreberry/1.png`
- `textures/blocks/sorcery/crops/starmetal_oreberry/2.png`
- `textures/blocks/sorcery/crops/starmetal_oreberry/3.png`
- `textures/blocks/sorcery/crops/starmetal_oreberry/4.png`
- `textures/blocks/sorcery/crystal_pool_bottom.png`
- `textures/blocks/sorcery/crystal_pool_side.png`
- `textures/blocks/sorcery/crystal_pool_top.png`
- `textures/blocks/sorcery/dawnfraction_flow.png`
- `textures/blocks/sorcery/dawnfraction_still.png`
- `textures/blocks/sorcery/dawnstone_lens_side.png`
- `textures/blocks/sorcery/dawnstone_lens_top.png`
- `textures/blocks/sorcery/duskfraction_flow.png`
- `textures/blocks/sorcery/duskfraction_still.png`
- `textures/blocks/sorcery/ember_lens_side.png`
- `textures/blocks/sorcery/ember_lens_top.png`
- `textures/blocks/sorcery/fallen_star.png`
- `textures/blocks/sorcery/firmament_ward_side.png`
- `textures/blocks/sorcery/firmament_ward_top.png`
- `textures/blocks/sorcery/lens_hatch_side.png`
- `textures/blocks/sorcery/lens_hatch_top.png`
- `textures/blocks/sorcery/lightwell_bottom.png`
- `textures/blocks/sorcery/lightwell_side.png`
- `textures/blocks/sorcery/lightwell_top.png`
- `textures/blocks/sorcery/liquid_starlight_flow.png`
- `textures/blocks/sorcery/liquid_starlight_still.png`
- `textures/blocks/sorcery/luminous_table_bottom.png`
- `textures/blocks/sorcery/luminous_table_side.png`
- `textures/blocks/sorcery/luminous_table_top.png`
- `textures/blocks/sorcery/marble_arch.png`
- `textures/blocks/sorcery/marble_bricks.png`
- `textures/blocks/sorcery/marble_chiseled.png`
- `textures/blocks/sorcery/marble_engraved.png`
- `textures/blocks/sorcery/marble_pillar.png`
- `textures/blocks/sorcery/marble_pillar_top.png`
- `textures/blocks/sorcery/marble_runed.png`
- `textures/blocks/sorcery/midnightfraction_flow.png`
- `textures/blocks/sorcery/midnightfraction_still.png`
- `textures/blocks/sorcery/observatory_bottom.png`
- `textures/blocks/sorcery/observatory_side.png`
- `textures/blocks/sorcery/observatory_top.png`
- `textures/blocks/sorcery/realm_crystal.png`
- `textures/blocks/sorcery/realm_crystal_spent.png`
- `textures/blocks/sorcery/realm_lens.png`
- `textures/blocks/sorcery/ritual_pedestal_bottom.png`
- `textures/blocks/sorcery/ritual_pedestal_side.png`
- `textures/blocks/sorcery/ritual_pedestal_top.png`
- `textures/blocks/sorcery/rock_crystal_block.png`
- `textures/blocks/sorcery/rock_crystal_ore.png`
- `textures/blocks/sorcery/sooty_marble_arch.png`
- `textures/blocks/sorcery/sooty_marble_bricks.png`
- `textures/blocks/sorcery/sooty_marble_chiseled.png`
- `textures/blocks/sorcery/sooty_marble_engraved.png`
- `textures/blocks/sorcery/sooty_marble_pillar.png`
- `textures/blocks/sorcery/sooty_marble_pillar_top.png`
- `textures/blocks/sorcery/sooty_marble_raw.png`
- `textures/blocks/sorcery/sooty_marble_runed.png`
- `textures/blocks/sorcery/star_retort_bottom.png`
- `textures/blocks/sorcery/star_retort_side.png`
- `textures/blocks/sorcery/star_retort_top.png`
- `textures/blocks/sorcery/starlight_altar_bottom.png`
- `textures/blocks/sorcery/starlight_altar_side.png`
- `textures/blocks/sorcery/starlight_altar_top.png`
- `textures/blocks/sorcery/starlight_collector_side.png`
- `textures/blocks/sorcery/starlight_collector_top.png`
- `textures/blocks/sorcery/starlight_generator_bottom.png`
- `textures/blocks/sorcery/starlight_generator_side.png`
- `textures/blocks/sorcery/starlight_generator_top.png`
- `textures/blocks/sorcery/starlight_relay_side.png`
- `textures/blocks/sorcery/starlight_relay_top.png`
- `textures/blocks/sorcery/starlit_mote.png`
- `textures/blocks/sorcery/throne_of_stars_side.png`
- `textures/blocks/sorcery/throne_of_stars_top.png`
- `textures/blocks/sorcery/world_gate_side.png`
- `textures/blocks/sorcery/world_gate_top.png`
- `textures/boons/sorcery_creature_sight.png`
- `textures/boons/sorcery_foe_glow.png`
- `textures/boons/sorcery_frost_ward.png`
- `textures/boons/sorcery_hearty.png`
- `textures/boons/sorcery_herd_calm.png`
- `textures/boons/sorcery_long_reach.png`
- `textures/boons/sorcery_ore_sense.png`
- `textures/boons/sorcery_quick_rests.png`
- `textures/boons/sorcery_quiet_step.png`
- `textures/boons/sorcery_swift_swim.png`
- `textures/environment/sorcery/line.png`
- `textures/environment/sorcery/star.png`
- `textures/gui/sorcery/luminous_table.png`
- `textures/items/confluence/lattice_astralite.png`
- `textures/items/confluence/lattice_confluent.png`
- `textures/items/confluence/lattice_cosmic_sunsteel.png`
- `textures/items/confluence/lattice_dawnforged.png`
- `textures/items/confluence/lattice_dawnstone.png`
- `textures/items/confluence/lattice_duskmetal.png`
- `textures/items/confluence/lattice_eventide.png`
- `textures/items/confluence/lattice_nova.png`
- `textures/items/confluence/lattice_spacetime.png`
- `textures/items/confluence/lattice_starforged.png`
- `textures/items/confluence/lattice_starmetal.png`
- `textures/items/confluence/lattice_sunsteel.png`
- `textures/items/confluence/lattice_transcendent.png`
- `textures/items/sorcery/aquamarine.png`
- `textures/items/sorcery/aquamarine_sliver.png`
- `textures/items/sorcery/astral_sigil.png`
- `textures/items/sorcery/astral_tome.png`
- `textures/items/sorcery/astrolabe_circlet.png`
- `textures/items/sorcery/automaton_anima.png`
- `textures/items/sorcery/confluence_cloak.png`
- `textures/items/sorcery/constellation_aevitas.png`
- `textures/items/sorcery/constellation_alcara.png`
- `textures/items/sorcery/constellation_armara.png`
- `textures/items/sorcery/constellation_bootes.png`
- `textures/items/sorcery/constellation_discidia.png`
- `textures/items/sorcery/constellation_evorsio.png`
- `textures/items/sorcery/constellation_fornax.png`
- `textures/items/sorcery/constellation_gelu.png`
- `textures/items/sorcery/constellation_horologium.png`
- `textures/items/sorcery/constellation_lucerna.png`
- `textures/items/sorcery/constellation_mineralis.png`
- `textures/items/sorcery/constellation_octans.png`
- `textures/items/sorcery/constellation_pelotrum.png`
- `textures/items/sorcery/constellation_ulteria.png`
- `textures/items/sorcery/constellation_vicio.png`
- `textures/items/sorcery/constellation_vorux.png`
- `textures/items/sorcery/eventide_locket.png`
- `textures/items/sorcery/gem_aevitas.png`
- `textures/items/sorcery/gem_alcara.png`
- `textures/items/sorcery/gem_armara.png`
- `textures/items/sorcery/gem_bootes.png`
- `textures/items/sorcery/gem_discidia.png`
- `textures/items/sorcery/gem_evorsio.png`
- `textures/items/sorcery/gem_fornax.png`
- `textures/items/sorcery/gem_gelu.png`
- `textures/items/sorcery/gem_horologium.png`
- `textures/items/sorcery/gem_lucerna.png`
- `textures/items/sorcery/gem_mineralis.png`
- `textures/items/sorcery/gem_octans.png`
- `textures/items/sorcery/gem_pelotrum.png`
- `textures/items/sorcery/gem_ulteria.png`
- `textures/items/sorcery/gem_vicio.png`
- `textures/items/sorcery/gem_vorux.png`
- `textures/items/sorcery/glass_lens.png`
- `textures/items/sorcery/looking_glass.png`
- `textures/items/sorcery/parchment.png`
- `textures/items/sorcery/realm_shard.png`
- `textures/items/sorcery/resonating_wand.png`
- `textures/items/sorcery/rock_crystal.png`
- `textures/items/sorcery/star_vessel.png`
- `textures/items/sorcery/stardust.png`
- `textures/items/sorcery/starfall_cinder.png`
- `textures/items/sorcery/starlight_bucket.png`
- `textures/items/sorcery/starlit_crystal.png`
- `textures/items/sorcery/starmetal_lens.png`
- `textures/items/sorcery/starmetal_oreberry.png`

### `tools/gen_textures_sorcery_models.py` (15 files)
Sorcery: the textures its block models use.

- `textures/blocks/sorcery/model/brass.png`
- `textures/blocks/sorcery/model/copper.png`
- `textures/blocks/sorcery/model/ember.png`
- `textures/blocks/sorcery/model/glass.png`
- `textures/blocks/sorcery/model/glass_ember.png`
- `textures/blocks/sorcery/model/gold.png`
- `textures/blocks/sorcery/model/inlay.png`
- `textures/blocks/sorcery/model/inlay_celestial.png`
- `textures/blocks/sorcery/model/marble.png`
- `textures/blocks/sorcery/model/marble_dark.png`
- `textures/blocks/sorcery/model/neutronium.png`
- `textures/blocks/sorcery/model/starmetal.png`
- `textures/models/sorcery/crystal.png`
- `textures/models/sorcery/crystal_celestial.png`
- `textures/models/sorcery/glow.png`

### `tools/gen_textures_sorcery_confluence.py` (39 files)
Sorcery 1.1: star inlays, Calling foci, boss trophies and the bosses.

- `textures/blocks/sorcery/confluence/star_inlay_rock_crystal.png`
- `textures/blocks/sorcery/confluence/star_inlay_side.png`
- `textures/blocks/sorcery/confluence/star_inlay_starmetal.png`
- `textures/entity/sorcery/aurora_serpent.png`
- `textures/entity/sorcery/cinder_warden.png`
- `textures/entity/sorcery/dim_warden.png`
- `textures/entity/sorcery/dissonant.png`
- `textures/entity/sorcery/forge_father.png`
- `textures/entity/sorcery/hollow_colossus.png`
- `textures/entity/sorcery/last_light.png`
- `textures/entity/sorcery/starfallen_knight.png`
- `textures/entity/sorcery/starless.png`
- `textures/entity/sorcery/twin_ember.png`
- `textures/entity/sorcery/twin_star.png`
- `textures/items/sorcery/confluence/focus_aurora_focus.png`
- `textures/items/sorcery/confluence/focus_broken_automaton_core.png`
- `textures/items/sorcery/confluence/focus_celestial_focus.png`
- `textures/items/sorcery/confluence/focus_clearsky_focus.png`
- `textures/items/sorcery/confluence/focus_dawn_focus.png`
- `textures/items/sorcery/confluence/focus_dusk_focus.png`
- `textures/items/sorcery/confluence/focus_ember_focus.png`
- `textures/items/sorcery/confluence/focus_skyward_focus.png`
- `textures/items/sorcery/confluence/focus_star_focus.png`
- `textures/items/sorcery/confluence/focus_starmetal_lens_focus.png`
- `textures/items/sorcery/confluence/focus_timeless_focus.png`
- `textures/items/sorcery/confluence/focus_unbalanced_focus.png`
- `textures/items/sorcery/confluence/focus_vigil_focus.png`
- `textures/items/sorcery/confluence/focus_weather_clear_focus.png`
- `textures/items/sorcery/confluence/focus_weather_rain_focus.png`
- `textures/items/sorcery/confluence/focus_weather_storm_focus.png`
- `textures/items/sorcery/confluence/trophy_aurora_scale.png`
- `textures/items/sorcery/confluence/trophy_colossus_gear.png`
- `textures/items/sorcery/confluence/trophy_dissonant_shard.png`
- `textures/items/sorcery/confluence/trophy_forge_fathers_hammerhead.png`
- `textures/items/sorcery/confluence/trophy_last_light.png`
- `textures/items/sorcery/confluence/trophy_starfallen_crest.png`
- `textures/items/sorcery/confluence/trophy_starless_core.png`
- `textures/items/sorcery/confluence/trophy_twin_heart.png`
- `textures/items/sorcery/confluence/trophy_wardens_heart.png`

### `tools/gen_models_sorcery.py` (23 files)
Sorcery: the JSON block models.

- `models/block/sorcery/astral_gateway.json`
- `models/block/sorcery/astral_nexus.json`
- `models/block/sorcery/attunement_altar.json`
- `models/block/sorcery/celestial_altar.json`
- `models/block/sorcery/celestial_array.json`
- `models/block/sorcery/celestial_engine.json`
- `models/block/sorcery/crystal_pool.json`
- `models/block/sorcery/dawnstone_lens.json`
- `models/block/sorcery/ember_lens.json`
- `models/block/sorcery/firmament_ward.json`
- `models/block/sorcery/lightwell.json`
- `models/block/sorcery/luminous_table.json`
- `models/block/sorcery/observatory.json`
- `models/block/sorcery/ritual_pedestal.json`
- `models/block/sorcery/starlight_altar.json`
- `models/block/sorcery/starlight_collector.json`
- `models/block/sorcery/starlight_generator_1.json`
- `models/block/sorcery/starlight_generator_2.json`
- `models/block/sorcery/starlight_generator_3.json`
- `models/block/sorcery/starlight_generator_4.json`
- `models/block/sorcery/starlight_relay.json`
- `models/block/sorcery/throne_of_stars.json`
- `models/block/sorcery/world_gate.json`

### `tools/gen_textures_confluence.py` (59 files)
Confluence Circles: every block, item and fluid texture (stone, inlays, joints, plinth, hatch, Quintessence, heartstones, sigils, foci).

- `textures/blocks/confluence/confluence_hatch.png`
- `textures/blocks/confluence/confluence_hatch_top.png`
- `textures/blocks/confluence/confluence_stone_bottom.png`
- `textures/blocks/confluence/confluence_stone_side.png`
- `textures/blocks/confluence/confluence_stone_top.png`
- `textures/blocks/confluence/ember_inlay.png`
- `textures/blocks/confluence/ember_inlay_2.png`
- `textures/blocks/confluence/focus_plinth.png`
- `textures/blocks/confluence/focus_plinth_top.png`
- `textures/blocks/confluence/joint_astralite.png`
- `textures/blocks/confluence/joint_cosmic_sunsteel.png`
- `textures/blocks/confluence/joint_nova.png`
- `textures/blocks/confluence/joint_starmetal.png`
- `textures/blocks/confluence/quintessence_cluster.png`
- `textures/blocks/confluence/quintessence_flow.png`
- `textures/blocks/confluence/quintessence_flow.png.mcmeta`
- `textures/blocks/confluence/quintessence_still.png`
- `textures/blocks/confluence/quintessence_still.png.mcmeta`
- `textures/blocks/confluence/test_star_inlay.png`
- `textures/items/confluence/cold_star_shard.png`
- `textures/items/confluence/focus_biome.png`
- `textures/items/confluence/focus_link.png`
- `textures/items/confluence/focus_ore_seed.png`
- `textures/items/confluence/focus_shaping.png`
- `textures/items/confluence/focus_soul_lens.png`
- `textures/items/confluence/heartstone_ev.png`
- `textures/items/confluence/heartstone_hv.png`
- `textures/items/confluence/heartstone_iv.png`
- `textures/items/confluence/heartstone_luv.png`
- `textures/items/confluence/heartstone_lv.png`
- `textures/items/confluence/heartstone_mv.png`
- `textures/items/confluence/heartstone_uev.png`
- `textures/items/confluence/heartstone_uhv.png`
- `textures/items/confluence/heartstone_uiv.png`
- `textures/items/confluence/heartstone_umv.png`
- `textures/items/confluence/heartstone_uv.png`
- `textures/items/confluence/heartstone_uxv.png`
- `textures/items/confluence/heartstone_zpm.png`
- `textures/items/confluence/quintessence_bucket.png`
- `textures/items/confluence/quintessence_crystal.png`
- `textures/items/confluence/sigil_ascension.png`
- `textures/items/confluence/sigil_biome_shaping.png`
- `textures/items/confluence/sigil_calling.png`
- `textures/items/confluence/sigil_confluence_field.png`
- `textures/items/confluence/sigil_confluence_link.png`
- `textures/items/confluence/sigil_earthshaping.png`
- `textures/items/confluence/sigil_eventide_watch.png`
- `textures/items/confluence/sigil_fusion.png`
- `textures/items/confluence/sigil_greening.png`
- `textures/items/confluence/sigil_hearthward.png`
- `textures/items/confluence/sigil_kindling.png`
- `textures/items/confluence/sigil_lodestar.png`
- `textures/items/confluence/sigil_ore_seeding.png`
- `textures/items/confluence/sigil_sanctuary.png`
- `textures/items/confluence/sigil_stillness.png`
- `textures/items/confluence/sigil_tempering.png`
- `textures/items/confluence/sigil_veinsight.png`
- `textures/items/confluence/sigil_worldbridge.png`
- `textures/items/confluence/ward_focus.png`

### `tools/gen_textures_alchemy.py` (86 files)
Confluence Alchemy: the Athanor (casing, controller, 13 coils, six hatches), Conjoining Vessel, Vapour Censer, essence and Muddied Essence fluids, Anima, Emberglass, Kindled Cores, aspect salts, Ampoule and Essence Oil; Embers' crops (Dawnstone Oreberry, Emberina, Quintessence Bloom), their produce and the Block of Ember Crystal.

- `textures/blocks/confluence/athanor_casing.png`
- `textures/blocks/confluence/athanor_coil_astralite.png`
- `textures/blocks/confluence/athanor_coil_confluent.png`
- `textures/blocks/confluence/athanor_coil_cosmic_sunsteel.png`
- `textures/blocks/confluence/athanor_coil_dawnforged.png`
- `textures/blocks/confluence/athanor_coil_dawnstone.png`
- `textures/blocks/confluence/athanor_coil_duskmetal.png`
- `textures/blocks/confluence/athanor_coil_eventide.png`
- `textures/blocks/confluence/athanor_coil_nova.png`
- `textures/blocks/confluence/athanor_coil_spacetime.png`
- `textures/blocks/confluence/athanor_coil_starforged.png`
- `textures/blocks/confluence/athanor_coil_starmetal.png`
- `textures/blocks/confluence/athanor_coil_sunsteel.png`
- `textures/blocks/confluence/athanor_coil_transcendent.png`
- `textures/blocks/confluence/athanor_front.png`
- `textures/blocks/confluence/athanor_hatch_ember.png`
- `textures/blocks/confluence/athanor_hatch_fluid_in.png`
- `textures/blocks/confluence/athanor_hatch_fluid_out.png`
- `textures/blocks/confluence/athanor_hatch_item_in.png`
- `textures/blocks/confluence/athanor_hatch_item_out.png`
- `textures/blocks/confluence/athanor_hatch_kindling.png`
- `textures/blocks/confluence/conjoining_vessel_side.png`
- `textures/blocks/confluence/conjoining_vessel_top.png`
- `textures/blocks/confluence/crops/dawnstone_oreberry/1.png`
- `textures/blocks/confluence/crops/dawnstone_oreberry/2.png`
- `textures/blocks/confluence/crops/dawnstone_oreberry/3.png`
- `textures/blocks/confluence/crops/dawnstone_oreberry/4.png`
- `textures/blocks/confluence/crops/emberina/1.png`
- `textures/blocks/confluence/crops/emberina/2.png`
- `textures/blocks/confluence/crops/emberina/3.png`
- `textures/blocks/confluence/crops/emberina/4.png`
- `textures/blocks/confluence/crops/quintessence_bloom/1.png`
- `textures/blocks/confluence/crops/quintessence_bloom/2.png`
- `textures/blocks/confluence/crops/quintessence_bloom/3.png`
- `textures/blocks/confluence/crops/quintessence_bloom/4.png`
- `textures/blocks/confluence/ember_crystal_block.png`
- `textures/blocks/confluence/essence_flow.png`
- `textures/blocks/confluence/essence_flow.png.mcmeta`
- `textures/blocks/confluence/essence_still.png`
- `textures/blocks/confluence/essence_still.png.mcmeta`
- `textures/blocks/confluence/muddied_essence_flow.png`
- `textures/blocks/confluence/muddied_essence_flow.png.mcmeta`
- `textures/blocks/confluence/muddied_essence_still.png`
- `textures/blocks/confluence/muddied_essence_still.png.mcmeta`
- `textures/blocks/confluence/vapour_censer_side.png`
- `textures/blocks/confluence/vapour_censer_top.png`
- `textures/items/confluence/anima.png`
- `textures/items/confluence/confluence_ampoule.png`
- `textures/items/confluence/core_astralite.png`
- `textures/items/confluence/core_confluent.png`
- `textures/items/confluence/core_cosmic_sunsteel.png`
- `textures/items/confluence/core_dawnforged.png`
- `textures/items/confluence/core_dawnstone.png`
- `textures/items/confluence/core_duskmetal.png`
- `textures/items/confluence/core_eventide.png`
- `textures/items/confluence/core_nova.png`
- `textures/items/confluence/core_spacetime.png`
- `textures/items/confluence/core_starforged.png`
- `textures/items/confluence/core_starmetal.png`
- `textures/items/confluence/core_sunsteel.png`
- `textures/items/confluence/core_transcendent.png`
- `textures/items/confluence/dawnstone_oreberry.png`
- `textures/items/confluence/emberglass.png`
- `textures/items/confluence/essence_oil.png`
- `textures/items/confluence/quintessence_petal.png`
- `textures/items/confluence/salt_aevitas.png`
- `textures/items/confluence/salt_alcara.png`
- `textures/items/confluence/salt_armara.png`
- `textures/items/confluence/salt_bootes.png`
- `textures/items/confluence/salt_copper.png`
- `textures/items/confluence/salt_dawnstone.png`
- `textures/items/confluence/salt_discidia.png`
- `textures/items/confluence/salt_evorsio.png`
- `textures/items/confluence/salt_fornax.png`
- `textures/items/confluence/salt_gelu.png`
- `textures/items/confluence/salt_horologium.png`
- `textures/items/confluence/salt_iron.png`
- `textures/items/confluence/salt_lead.png`
- `textures/items/confluence/salt_lucerna.png`
- `textures/items/confluence/salt_mineralis.png`
- `textures/items/confluence/salt_octans.png`
- `textures/items/confluence/salt_pelotrum.png`
- `textures/items/confluence/salt_silver.png`
- `textures/items/confluence/salt_ulteria.png`
- `textures/items/confluence/salt_vicio.png`
- `textures/items/confluence/salt_vorux.png`

### `tools/gen_textures_gear.py` (17 files)
Combined gear: Confluence Plate armour (icons and armour layers), the blade, glaive and bow, the Confluence Gauntlet, gauntlet plates, glyphs, the Invocation Stencil and the Waymark Stone.

- `textures/items/confluence/confluence_blade.png`
- `textures/items/confluence/confluence_bow_pulling_0.png`
- `textures/items/confluence/confluence_bow_pulling_1.png`
- `textures/items/confluence/confluence_bow_pulling_2.png`
- `textures/items/confluence/confluence_bow_standby.png`
- `textures/items/confluence/confluence_gauntlet.png`
- `textures/items/confluence/confluence_glaive.png`
- `textures/items/confluence/confluence_plate_boots.png`
- `textures/items/confluence/confluence_plate_chestplate.png`
- `textures/items/confluence/confluence_plate_helmet.png`
- `textures/items/confluence/confluence_plate_leggings.png`
- `textures/items/confluence/gauntlet_plate.png`
- `textures/items/confluence/invocation_glyph.png`
- `textures/items/confluence/invocation_stencil.png`
- `textures/items/confluence/waymark_stone.png`
- `textures/models/armor/confluence/plate_layer_1.png`
- `textures/models/armor/confluence/plate_layer_2.png`

### `tools/gen_textures_automata.py` (39 files)
Automata (1.4): the Spirit Lantern for each age, the Companion Bell and the five Lantern Companion forms.

- `textures/blocks/confluence/automaton_bench_side.png`
- `textures/blocks/confluence/automaton_bench_top.png`
- `textures/blocks/confluence/automaton_dock_side.png`
- `textures/blocks/confluence/automaton_dock_top.png`
- `textures/blocks/confluence/spirit_lantern_ev.png`
- `textures/blocks/confluence/spirit_lantern_hv.png`
- `textures/blocks/confluence/spirit_lantern_iv.png`
- `textures/blocks/confluence/spirit_lantern_luv.png`
- `textures/blocks/confluence/spirit_lantern_mv.png`
- `textures/blocks/confluence/spirit_lantern_uhv.png`
- `textures/blocks/confluence/spirit_lantern_uv.png`
- `textures/blocks/confluence/spirit_lantern_zpm.png`
- `textures/blocks/confluence/workplace_marker_0.png`
- `textures/blocks/confluence/workplace_marker_1.png`
- `textures/blocks/confluence/workplace_marker_2.png`
- `textures/entity/confluence/automaton_astralite.png`
- `textures/entity/confluence/automaton_dawnforged.png`
- `textures/entity/confluence/automaton_eventide.png`
- `textures/entity/confluence/automaton_nova.png`
- `textures/entity/confluence/automaton_sunsteel.png`
- `textures/entity/confluence/automaton_transcendent.png`
- `textures/entity/confluence/companion_copper.png`
- `textures/entity/confluence/companion_dawnstone.png`
- `textures/entity/confluence/companion_iron.png`
- `textures/entity/confluence/companion_lead.png`
- `textures/entity/confluence/companion_silver.png`
- `textures/items/confluence/automaton_astralite.png`
- `textures/items/confluence/automaton_body_astralite.png`
- `textures/items/confluence/automaton_body_dawnforged.png`
- `textures/items/confluence/automaton_body_eventide.png`
- `textures/items/confluence/automaton_body_nova.png`
- `textures/items/confluence/automaton_body_sunsteel.png`
- `textures/items/confluence/automaton_body_transcendent.png`
- `textures/items/confluence/automaton_dawnforged.png`
- `textures/items/confluence/automaton_eventide.png`
- `textures/items/confluence/automaton_nova.png`
- `textures/items/confluence/automaton_sunsteel.png`
- `textures/items/confluence/automaton_transcendent.png`
- `textures/items/confluence/companion_bell.png`

### `tools/gen_textures_realm.py` (25 files)
The Confluence Realm (1.5): realm stone, soil, turf, riverbed, bricks and the two gates.

- `textures/blocks/confluence/confluence_engine_side.png`
- `textures/blocks/confluence/confluence_engine_top.png`
- `textures/blocks/confluence/ember_vent_side.png`
- `textures/blocks/confluence/ember_vent_top.png`
- `textures/blocks/confluence/realm_altar_0.png`
- `textures/blocks/confluence/realm_altar_1.png`
- `textures/blocks/confluence/realm_altar_2.png`
- `textures/blocks/confluence/realm_altar_3.png`
- `textures/blocks/confluence/realm_altar_4.png`
- `textures/blocks/confluence/realm_bed.png`
- `textures/blocks/confluence/realm_bricks.png`
- `textures/blocks/confluence/realm_engine_casing.png`
- `textures/blocks/confluence/realm_gate.png`
- `textures/blocks/confluence/realm_return_gate.png`
- `textures/blocks/confluence/realm_soil.png`
- `textures/blocks/confluence/realm_stone.png`
- `textures/blocks/confluence/realm_turf.png`
- `textures/blocks/confluence/realm_turf_top.png`
- `textures/entity/confluence/realm_cinder_warden.png`
- `textures/entity/confluence/realm_forge_warden.png`
- `textures/entity/confluence/the_gyre.png`
- `textures/items/confluence/gyre_heart.png`
- `textures/items/confluence/warden_key_0.png`
- `textures/items/confluence/warden_key_1.png`
- `textures/items/confluence/warden_key_2.png`

### `tools/gen_textures_forgecraft.py` (105 files)
Forgecraft (1.7): the felling axe and scythe heads (with their shine and starlit overlays), the new tool parts and their stamps, the forged armour (layered icons and the armour layers with their brass overlay), shield, bow, crossbow, arrow and bolt, the seven linings, the four braces, the forge patterns and the Grand Forge blocks.

- `textures/blocks/forgecraft/forge_core_hv.png`
- `textures/blocks/forgecraft/forge_core_iv.png`
- `textures/blocks/forgecraft/forge_core_luv.png`
- `textures/blocks/forgecraft/forge_core_uev.png`
- `textures/blocks/forgecraft/forge_core_zpm.png`
- `textures/blocks/forgecraft/grand_forge_casing.png`
- `textures/blocks/forgecraft/grand_forge_controller.png`
- `textures/blocks/forgecraft/grand_forge_controller_active.png`
- `textures/items/embers/forged/overlay_shine_felling.png`
- `textures/items/embers/forged/overlay_shine_felling_broken.png`
- `textures/items/embers/forged/overlay_shine_scythe.png`
- `textures/items/embers/forged/overlay_shine_scythe_broken.png`
- `textures/items/embers/forged/overlay_starlit_felling.png`
- `textures/items/embers/forged/overlay_starlit_scythe.png`
- `textures/items/embers/forged/part_fittings.png`
- `textures/items/embers/forged/part_head_felling.png`
- `textures/items/embers/forged/part_head_scythe.png`
- `textures/items/embers/forged/part_limbs.png`
- `textures/items/embers/forged/part_plating_boots.png`
- `textures/items/embers/forged/part_plating_chestplate.png`
- `textures/items/embers/forged/part_plating_helmet.png`
- `textures/items/embers/forged/part_plating_leggings.png`
- `textures/items/embers/forged/part_shield_plate.png`
- `textures/items/embers/forged/part_spring.png`
- `textures/items/embers/forged/stamp_head_felling.png`
- `textures/items/embers/forged/stamp_head_felling_raw.png`
- `textures/items/embers/forged/stamp_head_scythe.png`
- `textures/items/embers/forged/stamp_head_scythe_raw.png`
- `textures/items/embers/forged/stamp_limbs.png`
- `textures/items/embers/forged/stamp_limbs_raw.png`
- `textures/items/embers/forged/stamp_plating_boots.png`
- `textures/items/embers/forged/stamp_plating_boots_raw.png`
- `textures/items/embers/forged/stamp_plating_chestplate.png`
- `textures/items/embers/forged/stamp_plating_chestplate_raw.png`
- `textures/items/embers/forged/stamp_plating_helmet.png`
- `textures/items/embers/forged/stamp_plating_helmet_raw.png`
- `textures/items/embers/forged/stamp_plating_leggings.png`
- `textures/items/embers/forged/stamp_plating_leggings_raw.png`
- `textures/items/embers/forged/stamp_shield_plate.png`
- `textures/items/embers/forged/stamp_shield_plate_raw.png`
- `textures/items/embers/forged/tool_felling_head.png`
- `textures/items/embers/forged/tool_felling_head_broken.png`
- `textures/items/embers/forged/tool_scythe_head.png`
- `textures/items/embers/forged/tool_scythe_head_broken.png`
- `textures/items/forgecraft/armour_boots_fittings.png`
- `textures/items/forgecraft/armour_boots_lining.png`
- `textures/items/forgecraft/armour_boots_plate.png`
- `textures/items/forgecraft/armour_boots_shine.png`
- `textures/items/forgecraft/armour_chestplate_fittings.png`
- `textures/items/forgecraft/armour_chestplate_lining.png`
- `textures/items/forgecraft/armour_chestplate_plate.png`
- `textures/items/forgecraft/armour_chestplate_shine.png`
- `textures/items/forgecraft/armour_helmet_fittings.png`
- `textures/items/forgecraft/armour_helmet_lining.png`
- `textures/items/forgecraft/armour_helmet_plate.png`
- `textures/items/forgecraft/armour_helmet_shine.png`
- `textures/items/forgecraft/armour_leggings_fittings.png`
- `textures/items/forgecraft/armour_leggings_lining.png`
- `textures/items/forgecraft/armour_leggings_plate.png`
- `textures/items/forgecraft/armour_leggings_shine.png`
- `textures/items/forgecraft/arrow_head.png`
- `textures/items/forgecraft/arrow_shaft.png`
- `textures/items/forgecraft/bolt_head.png`
- `textures/items/forgecraft/bolt_shaft.png`
- `textures/items/forgecraft/bow_arrow_pulling_0.png`
- `textures/items/forgecraft/bow_arrow_pulling_1.png`
- `textures/items/forgecraft/bow_arrow_pulling_2.png`
- `textures/items/forgecraft/bow_grip.png`
- `textures/items/forgecraft/bow_limbs.png`
- `textures/items/forgecraft/bow_limbs_pulling_0.png`
- `textures/items/forgecraft/bow_limbs_pulling_1.png`
- `textures/items/forgecraft/bow_limbs_pulling_2.png`
- `textures/items/forgecraft/bow_string.png`
- `textures/items/forgecraft/bow_string_pulling_0.png`
- `textures/items/forgecraft/bow_string_pulling_1.png`
- `textures/items/forgecraft/bow_string_pulling_2.png`
- `textures/items/forgecraft/brace_hv.png`
- `textures/items/forgecraft/brace_iv.png`
- `textures/items/forgecraft/brace_uhv.png`
- `textures/items/forgecraft/brace_zpm.png`
- `textures/items/forgecraft/crossbow_bolt.png`
- `textures/items/forgecraft/crossbow_limbs.png`
- `textures/items/forgecraft/crossbow_stock.png`
- `textures/items/forgecraft/crossbow_string.png`
- `textures/items/forgecraft/crossbow_string_drawn.png`
- `textures/items/forgecraft/forge_pattern_assemble.png`
- `textures/items/forgecraft/forge_pattern_fold.png`
- `textures/items/forgecraft/forge_pattern_reinforce.png`
- `textures/items/forgecraft/forge_pattern_repair.png`
- `textures/items/forgecraft/forge_pattern_swap.png`
- `textures/items/forgecraft/lining_ashen.png`
- `textures/items/forgecraft/lining_bio.png`
- `textures/items/forgecraft/lining_electric.png`
- `textures/items/forgecraft/lining_frost.png`
- `textures/items/forgecraft/lining_heat.png`
- `textures/items/forgecraft/lining_radio.png`
- `textures/items/forgecraft/lining_wool.png`
- `textures/items/forgecraft/shield_grip.png`
- `textures/items/forgecraft/shield_plate.png`
- `textures/items/forgecraft/shield_rim.png`
- `textures/items/forgecraft/shield_shine.png`
- `textures/models/armor/forgecraft/forged_layer_1.png`
- `textures/models/armor/forgecraft/forged_layer_1_overlay.png`
- `textures/models/armor/forgecraft/forged_layer_2.png`
- `textures/models/armor/forgecraft/forged_layer_2_overlay.png`

### `tools/gen_textures_175.py` (6 files)
Fix 1.7.5: the six textures 1.7.4 asked for but never shipped (the arena altar, Confluence Signet, Quintessence Vial, Orrery Belt, Kindled Charm and Rune Charm).

- `textures/blocks/confluence/realm_altar_arena.png`
- `textures/items/confluence/confluence_signet.png`
- `textures/items/confluence/kindled_charm.png`
- `textures/items/confluence/orrery_belt.png`
- `textures/items/confluence/quintessence_vial.png`
- `textures/items/confluence/rune_charm.png`

### `tools/gen_bower_powered_art.py` (13 files)
Fairies (1.9): the Arcane and Electric Bowers.

- `textures/blocks/fairy/bower_arcane_bottom.png`
- `textures/blocks/fairy/bower_arcane_front.png`
- `textures/blocks/fairy/bower_arcane_front_active.png`
- `textures/blocks/fairy/bower_arcane_side.png`
- `textures/blocks/fairy/bower_arcane_top.png`
- `textures/blocks/fairy/bower_electric_bottom.png`
- `textures/blocks/fairy/bower_electric_front.png`
- `textures/blocks/fairy/bower_electric_front_active.png`
- `textures/blocks/fairy/bower_electric_side.png`
- `textures/blocks/fairy/bower_electric_top.png`
- `textures/gui/fairy/bower.png`
- `textures/gui/fairy/bower_dark.png`
- `textures/gui/fairy/bower_light.png`

### `tools/gen_bow_art.py` (16 files)
Forgecraft 1.10: the bows and the Confluence Bow, drawn on the diagonal as the game holds them.

- `textures/items/confluence/confluence_bow_pulling_0.png`
- `textures/items/confluence/confluence_bow_pulling_1.png`
- `textures/items/confluence/confluence_bow_pulling_2.png`
- `textures/items/confluence/confluence_bow_standby.png`
- `textures/items/forgecraft/bow_arrow_pulling_0.png`
- `textures/items/forgecraft/bow_arrow_pulling_1.png`
- `textures/items/forgecraft/bow_arrow_pulling_2.png`
- `textures/items/forgecraft/bow_grip.png`
- `textures/items/forgecraft/bow_limbs.png`
- `textures/items/forgecraft/bow_limbs_pulling_0.png`
- `textures/items/forgecraft/bow_limbs_pulling_1.png`
- `textures/items/forgecraft/bow_limbs_pulling_2.png`
- `textures/items/forgecraft/bow_string.png`
- `textures/items/forgecraft/bow_string_pulling_0.png`
- `textures/items/forgecraft/bow_string_pulling_1.png`
- `textures/items/forgecraft/bow_string_pulling_2.png`

<!-- generated:end -->
