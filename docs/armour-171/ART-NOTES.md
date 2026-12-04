# Valier forged armour 1.7.1 - art notes

Original code-placed pixels by Codex, 2026-12-04. Run `python -I tools/gen_armour_art.py` from the repository root.
The generator reads only the three model JSONs. It loads no images, font files, other painters or asset packs. Geometry, UVs, fixed rotations and the shared Robed/Mage sheet are unchanged.

## Construction

- Knight: dark iron fields, one-pixel lit top/left bevels and dark bottom/right bevels, an inner shoulder on broad surfaces, faint continuous diagonal grain. Cheeks, vambraces, cuisses, greaves, outer tassets and boot side plates have recessed seams and a lit lower lip wherever face height allows. Thin side returns receive the same bevel rules.
- Knight cloth: stepped value folds, a recessed seam and darkened lower hem. The split-crown/hanging-lozenge sigil is the explicit original SIGIL stencil. Fittings are restricted to visor cross, bosses, clasps, sigils, buckle, rivets and studs. No gold border on Knight cloth.
- Robed: a cloth return darkens into the untinted, open-bottom cowl shadow. Mantle, skirts and bell sleeves have folds and a single physical pixel of hem trim. Breastplate, raised rims, three shoulder lames, segmented greaves and boot side plates use the same iron bevels. The rear drape has a small fitted diamond.
- Mage: value-folded stepped crown, thin brim edge, fitted band and recessed violet gem. Body icons intentionally match Robed because the cuts share that body geometry.
- Leather: six fixed dark browns, recessed pouch flap and regular stitches. Violet gems remain on detail. Only two visor ember glints and two thin original rune seals use glow.
- Linings: wool has an interrupted weave and embroidered hem; ashen has a scalloped charred hem and box-seeded ash flecks; bio has sealed quilting and an original trefoil; frost has diamond stitches and a frost seal; heat has bounded foil panels; radio has broad upward chevrons; electric has smooth reduced-contrast folds and a forked bolt. All preserve the exact base cloth mask.
- Items: twelve new 32px silhouettes defined with integer polygons and explicit pixels, shaded into disjoint plate/fittings/lining/white-shine layers. Inventory silhouettes have a one-pixel dark keyline; shoulder plates occlude their cloth sleeves. Closed helm, open cowl and broad bent hat are distinct at 16px. Three 16px parchment construction cards are separately inked.
- Preview: orthographic software rasterization from the JSON boxes, inflates, fixed rotations, mirrored limbs and named pivots, plus approximate walking limb rotations. Armour alone is shown without a player skin. This is an art inspection, not an in-game screenshot. Scaling uses nearest neighbour. Preview letters are original 3x5 strokes, with no font input.

## Preview order

Seven rows: crimson/steel/gold; navy/Dawnstone; black/silver; moss/bronze; blue plate/yellow trim/white cloth; red plate/black trim/black cloth; black plate/light blue trim/cyan cloth. Each has Knight, Robed and Mage at front, side and rear angles, then the two tinted UV sheets. Below: all seven linings and walking poses, then all icons at 1x and 8x, a 16px check swatch and the cut cards.
Robed UV is reduced in this overview for fit; all game sheets are full resolution. Sample tint RGBs are preview choices and do not edit runtime material definitions.

## Palette - every opaque game-art RGB value

- Worn metal: #1C1C1C, #262626, #323232, #333333, #353535, #3C3C3C, #3D3D3D, #3F3F3F, #444444, #454545, #474747, #4C4C4C, #545454, #555555, #575757, #606060, #808080
- Worn cloth: #2A2A2A, #3A3A3A, #4E4E4E, #626262, #767676, #8A8A8A, #9A9A9A, #AAAAAA, #BABABA, #CACACA
- Worn trim: #A6A6A6, #B6B6B6, #C6C6C6, #D6D6D6, #E8E8E8
- Worn detail: #07060A, #0D0B11, #1B1213, #271916, #34221A, #422C1E, #543B26, #3A235B, #705233, #603D85, #9D7CBC
- Worn glow: #C84F19, #EC7C2C
- Cloth wool: #1E1E1E, #282828, #2A2A2A, #2E2E2E, #3A3A3A, #3E3E3E, #424242, #4C4C4C, #4E4E4E, #525252, #545454, #565656, #5E5E5E, #606060, #626262, #666666, #686868, #6A6A6A, #727272, #747474, #767676, #7A7A7A, #7C7C7C, #7E7E7E, #868686, #888888, #8A8A8A, #8C8C8C, #8E8E8E, #989898, #9A9A9A, #9E9E9E, #A8A8A8, #AAAAAA, #AEAEAE, #B8B8B8, #BABABA, #BEBEBE, #C8C8C8, #CACACA, #CECECE
- Cloth ashen: #2A2A2A, #3A3A3A, #4E4E4E, #626262, #767676, #8A8A8A, #9A9A9A, #AAAAAA, #BABABA, #CACACA
- Cloth bio: #2A2A2A, #3A3A3A, #4E4E4E, #626262, #767676, #8A8A8A, #9A9A9A, #AAAAAA, #BABABA, #CACACA
- Cloth frost: #2A2A2A, #3A3A3A, #4E4E4E, #626262, #767676, #8A8A8A, #9A9A9A, #AAAAAA, #BABABA, #CACACA
- Cloth heat: #3A3A3A, #4E4E4E, #626262, #767676, #8A8A8A, #9A9A9A, #AAAAAA, #BABABA, #CACACA
- Cloth radio: #2A2A2A, #3A3A3A, #4E4E4E, #626262, #767676, #8A8A8A, #9A9A9A, #AAAAAA, #BABABA, #CACACA
- Cloth electric: #4E4E4E, #626262, #767676, #8A8A8A, #9A9A9A, #AAAAAA, #BABABA
- Item plate: #0A0A0A, #0E0E0E, #121212, #161616, #1C1C1C, #222222, #262626, #4C4C4C, #545454, #606060, #686868, #707070, #8E8E8E
- Item fittings: #A6A6A6, #C6C6C6, #E8E8E8
- Item lining: #161616, #4E4E4E, #626262, #8A8A8A, #9A9A9A, #AAAAAA, #BABABA
- Item shine: #FFFFFF
- Pattern parchment, ink and thread: #31241F, #5E1924, #5D462F, #8F2630, #917A53, #BAA579, #D3C196
- Preview tints: CRIMSON STEEL GOLD: #C6CDDA, #F2BE4D, #B22130; NAVY DAWNSTONE: #F0AD81, #F1B86B, #20315D; BLACK SILVER: #C6CDDA, #D4DCED, #1E1D23; MOSS BRONZE: #B57B41, #E09F3F, #4C5F24; BLUE YELLOW WHITE: #3A54FF, #FFE432, #FFFFFF; RED BLACK BLACK: #FF2F3E, #1F1D21, #1F1D21; BLACK ICE CYAN: #1E1D21, #7DD1FF, #1CE9FF

## Validation

- knight: 45 canonical UV boxes, 270 faces, 17552 occupied pixels, 2 glow pixels (0.011%). Every face pixel has exactly one owner; unused UVs remain transparent.
- robed: 39 canonical UV boxes, 234 faces, 20760 occupied pixels, 23 glow pixels (0.111%). Every face pixel has exactly one owner; unused UVs remain transparent.
- All 75 game PNGs are RGBA with hard alpha. Worn masks are 256x128 or 256x256, item layers 32x32, cut cards 16x16. Metal, cloth, linings, trim and the first three icon layers are strictly greyscale. Shine is white.
- Every lining alpha mask is byte-identical to base cloth. All base layer sets and icon layer sets have zero overlapping opaque pixels.
- The script asserts UV union equality, layer exclusivity, dimensions, greyscale and alpha. Companion model-generator JSON stability is verified separately after generation.

## Quality checklist

- Reads at 16 px: pass - helm, cowl and hat retain distinct silhouettes; layered shoulders and skirt panels remain readable in the item check swatches.
- Dark iron: pass - plate fields around 50-100, with higher values confined to thin bevels and item highlights.
- Bevelled plate edges and side plates: pass - every metal face has lit top/left and dark bottom/right, including narrow returns; segmented outer faces have recessed seams and a lit lip.
- Gold only as accents: pass - no plate perimeter trim; robes use one-pixel hems and Knight cloth edges darken.
- Metal/cloth/trim distinct: pass - plate fields, directional folds and light fittings use separate neutral masks.
- Reads under any dye from black to bright: pass - seven preview rows exercise the three channels, including near-black plating and black fittings/cloth. Near-black dye deliberately suppresses fine detail, while mask bevel values remain separate.
- Fixed colours only on detail and glow: pass - leather, shadow, visor recesses and violet gems are on detail; sparse ember seals and eye glints on glow.
- Hood opening dark: pass - untinted deep shadow reaches the bottom edge; no lower border closes it.
- Each pixel on one layer: pass - exclusive writes, checked on every base sheet and icon layer set.
- Every face filled: pass - exact equality of JSON face coverage and the layer union, including Mage-only hat UVs.

## Omissions and geometry requests

Nothing omitted. No box or UV changes requested. 75 game PNGs plus the inspection preview. No Java, language, other generator, build, or provenance file is edited.

## Input JSON SHA256

- armour_knight.json: `ef8f67bb2cbce627c799bdc023f7effc54035b5384ff31bd6e467dc1b5ccec37`
- armour_robed.json: `37823b54f5ccfb139f587c39cbc1ea54e1705350e89d6a35843b42f64e4c5220`
- armour_mage.json: `b8170a973e599066bcdb866dd4da74329007f707422b0a6390508ca9c4c945e8`
