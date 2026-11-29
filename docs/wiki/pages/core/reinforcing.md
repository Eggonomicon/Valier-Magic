---
title: Reinforcing and Unbreakable
school: core
ages: [mv, hv, ev, uv]
systems: [forged-tools]
items: [valiermagic:reinforcing_mesh]
shots: [wiki-item-reinforcing_mesh_1.png, wiki-item-reinforcing_mesh_2.png, wiki-item-reinforcing_mesh_3.png, wiki-codex-page-confluence.part_reinforcing.png]
codex: confluence.part_reinforcing
---
Reinforcing cuts a forged tool's wear by a quarter a level, Reinforced I to III; the last step, Eternal, makes it unbreakable. Both belong to the whole tool and stay through every part swap.

## How to build it
Reinforcing Mesh comes from GregTech assemblers:

| Mesh | Assembler | Inputs |
| --- | --- | --- |
| I | MV, 120 EU/t, 30 s | 4 aluminium plates, 2 Duskmetal plates, an MV circuit |
| II | HV, 480 EU/t, 40 s | 4 stainless steel plates, 2 Starmetal plates, an HV circuit |
| III | EV, 1,920 EU/t, 50 s | 4 titanium plates, 2 Sunsteel plates, an EV circuit |

While a hybrid metal is missing from the pack, the recipe takes steel (I), electrum (II), or Duskmetal then titanium (III) instead.

## How to use it
1. Put the forged tool on the [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html) and the mesh of its next level beside it.
2. Strike once with the Tinker's Hammer. The mesh is used up and the tool rises one level.
3. Repeat with the next mesh. Levels go one at a time: Mesh II does nothing on an unreinforced tool.

**Eternal** is Valier Sorcery's UV step, on the Celestial Crafting Altar: a Reinforced III tool, 4 UV circuits, 2 UV Field Generators and 2 Eventide plates, for 32,000 starlight and 16,000 ember over 1,200 ticks (60 s). The tool comes out mended and unbreakable: its wear is cleared, a broken tool works again, its name reads "Unbreakable ...", and it never wears again.

## Energy and limits
| Level | Wear it takes | So it lasts |
| --- | --- | --- |
| none | all | its listed uses |
| Reinforced I | 75% | 1.33 times as long |
| Reinforced II | 50% | twice as long |
| Reinforced III | 25% | four times as long |
| Eternal | none | for ever |

- `embers.forged` `reinforcedCut` (0.25, at most 0.3) is the share each level takes off. Parts of a use carry over to the next, so the count is exact.
- A trait that saves wear (UIV's timeless, on Transcendent Sunsteel, up to half) takes its share off what is left.
- Creative players never wear a tool.

## Automation
None: each level is a strike by hand. The anvil's WAILA says when to strike, when the mesh is not the tool's next level, and at Reinforced III that the rest is Eternal, with starlight at UV.

## Tips
- Reinforcement and Eternal live on the tool, not on a part. Swap the head, binding or handle, fold a new head, add a core: they stay.
- A reinforced tool still breaks at its last use and is repaired as before; it only gets there more slowly.
- The tooltip shows "Reinforced II: 50% less wear", or "Unbreakable".
- The whole path: [forged tools to Unbreakable](/guides/forged-tools-to-unbreakable.html).
