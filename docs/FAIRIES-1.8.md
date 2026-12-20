# Fairies in Valier Magic 1.8.0 (the bee remake, ported from 2.x)

The module id is `fairy` (`ValierMagic.hasModule("fairy")`, registered in `ValierMagic.MODULE_CLASSES`), package
`com.valier.magic.fae`, config category `fairy.*`, menus 160-169, entity `valiermagic.wild_fairy` (mod entity id 80;
1.x uses 0-2, 20-28, 40, 41, 45, 50-52, so it is free). Design: Valier Magic 2.x `docs/PHASE2-FAIRY.md`.

Differences from 2.x: no Verdance, no ages, no Materia, no Valier Core. Nothing is gated (no research needed to use
anything; the Codex tab "Fairies" is there to read). Bowers never tick; wild-fairy spawning is as cheap as in 2.x.
The default model is `slim`; the chibi stays behind the dev switch `-Dvaliermagic.fairy.chibi=true` (and
`/fairymodel chibi|slim` on a dev client).

## Verdance substitutions

| 2.x (Verdance) | 1.8 |
|---|---|
| Pollination (`TileFaeBower.pollinate`, `pollinated`, `fairy.pollinationTries`, the pollination Codex entry, the `fairy.pollination` test) | Removed |
| Tending boon: `VerdanceApi.growTick` | A bonemeal-style growth tick on any `IGrowable` block (crops, saplings) in reach that accepts it; `fairy.tendingTries` bounded tries a cycle (default 4), loaded blocks only |
| Fancy LEAVES (natural leaves) | Any block of material leaves |
| Fancy FLOWERS (wild plants) | Vanilla flowers (`BlockFlower`, double plants except grass and fern) |
| Fancy CROPS | `BlockCrops`, `BlockStem` |
| Fancy MUSHROOMS | `BlockMushroom` |
| Fancy REEDS | Sugar cane or lily pad |
| Fancy LEY_REED | Sugar cane or lily pad |
| Fancy VALE_LILY | Lily pad |
| Fancy GROVE (a grove tree's leaves) | Saplings (`BlockSapling`) |
| Fancy NIGHT_BLOOM | Any flower (as FLOWERS) |
| Fancy MOONPETAL | Blue orchid or allium (no night test: the fancy is looked for once and cached; the fairy's own hours trait decides when it works) |
| Fancy EMBER_FERN | Fire, netherrack, lava or glowstone (no 1.x Embers block fits as a plain world block) |
| Fancy GLIMMER_MOSS | Mossy cobblestone, mossy stone brick, vines |
| Fancy CRYSTAL_SPROUT | Quartz block or ore, glass, stained glass, glass panes |
| Fancy FROST_FLOWER (Verdance plant 0) | Snow, snow layer, ice, packed ice |
| Fancy SUN_DAISY (Verdance plant 2) | Dandelion or sunflower |
| Fancy FAE_CAP (Verdance plant 5) | Any mushroom, or a huge mushroom block |
| Lens verdure | Glimmer, same NBT key: refilled from glowstone dust (+32) or redstone (+16): sneak and use the Lens in the air, or craft the Lens with up to eight of them. `fairy.lensGlowstone`, `fairy.lensRedstone` |
| Lens reading a tree or crop; Verdant Sap refill | Removed (it reads fairies, Bowers and backlash) |
| Mutation condition GROVE (a grove within 12) | An Enchanting Table within 12 blocks (loaded chunks, 4 up or down), checked only when a brood is left |
| Mutation condition Grove Heart (Elder) | A Beacon within 12 blocks (new condition `HEART`) |
| Lucerna constellation (Star) | Unchanged: it is Sorcery's, and 1.x has it |
| Separation rows `fluid:verdant_sap`, `fluid:vitae` | Dropped from the centrifuge recipes (still in `FaeApi.separationTable()`) |
| `saplingGrove` ore name | Row skipped when the pack lacks it |

Other 2.x pieces replaced: `UiTheme` (copied, without the visual-flows line), `ChunkLists` (copied, plain `HashMap`),
`BookingClock` and `Pos` (a small `bower/BookingQueue`), `fork.Crafting` (plain ore recipes), the page catalog
`NeiPages` and `NeiPageAge` (the NEI pages use a fixed height and no age line; the Bower is their catalyst), Valier
Formulary targets (`FaeMutationFormulary`, removed), `FairyRemap` (no saved worlds to map). `TestArea.clearToSky` was added.

## Recipes

The 2.x crafting recipes are kept (Bower, Lens, Net, each species' dust to its product); ore names the pack lacks
simply never match. `FaeGregTech` adds one centrifuge recipe per species (1 Fairy Dust in, the separation rows out
at their chances, 5 EU/t, 5 s), using only ore names that hold an item at postInit; fluid rows only when the fluid is
registered and certain (not the sap or vitae).

## Self-tests (`/vmagic selftest fairy`)

`fairy.content`, `fairy.genome`, `fairy.crowning`, `fairy.cycle`, `fairy.conditions`, `fairy.offspring`,
`fairy.mutation`, `fairy.tending`, `fairy.fancies`, `fairy.centrifuge`, `fairy.catchup`, `fairy.lens`,
`fairy.hollow`, `fairy.perf.bowers`, plus FairyWildTests' steps (looks, wild fairies, net, perf.wild).
Not run here.
