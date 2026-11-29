---
title: Ember Infusion Matrix
school: embers
ages: [zpm]
systems: [forged-tools, multiblocks]
items: [valiermagic:ember_infusion_matrix]
shots: [wiki-block-ember_infusion_matrix.png, wiki-codex-page-embers.infusion_matrix.png]
codex: embers.infusion_matrix
quests: [embers.zpm.infusion_matrix]
---
The Matrix writes a trait into forged parts, ember cores and cored forged tools, up to four at a time, for Aspect Ash and ember.

## How to build it
A ZPM assembler makes it (60 s at 122,880 EU/t): a ZPM hull, 2 Starlit Capacitors and a Starlit Lattice ([starlit parts](/pages/embers/starlit-parts.html)), an Exchange Tablet, a Wildfire Core, 4 Nova alloy plates and 2 ZPM circuits.

It is a 3x3 multiblock. Place the centre with a free ring of eight blocks around it and it builds its own edges. Breaking any block breaks the whole Matrix and drops what it holds.

## How to use it
1. Right-click any block of it with the **host**: forged parts (a GT rod or ring counts as a handle or binding), ember cores, or a forged tool that has an [ember core](/pages/core/forged-traits.html).
2. Add a **catalyst**: a rune, or a Dawnstone, Starmetal, Sunsteel or Nova alloy plate.
3. Add the Aspect Ash it asks for. Each of the three ash slots holds one aspect.
4. Feed it ember. After 15 seconds the batch is done; right-click with an empty hand to take it out.

One catalyst serves the whole batch, and what comes out is the host with a trait.

| Catalyst | Trait given | Ash per item |
| --- | --- | --- |
| Any rune | the rune's own, level = rune tier + 1 | 2 lead, 2 silver |
| Dawnstone plate | kindling 3 | 2 copper, 2 Dawnstone |
| Starmetal plate | starlit 4 | 2 iron, 2 silver |
| Sunsteel plate | radiant 7 | 2 silver, 4 Dawnstone |
| Nova alloy plate | nova 8 | 2 each of iron, lead, silver and Dawnstone |

A part takes a trait only into a free slot (a binding has two, every other part one), or to raise a weaker copy of the same trait. A cored tool takes the trait into its core, with no anvil needed.

## Energy and limits
- Ember per item: 800 x 1.6^(level - 1), so 800 at level 1 and 21,475 at level 8 (`embers.zpm` `matrixEmber`). Level L is as strong as a grade-I socketable of tier L - 1.
- 300 ticks a batch (`matrixTicks`), up to 4 items (`matrixParallel`), no trait above level 8 (`matrixMaxLevel`).
- It holds 128,000 ember (`matrixCapacity`); a batch of four level-8 items needs about 85,900. Short of ember, it waits.

## Automation
- Pipes, receptors and accelerators reach it through the top and bottom of the centre; the edges pass nothing on.
- Pipes can fill the host, catalyst and ash slots, and take out only finished items. Piped ash goes to the slot that already has its aspect, else to an empty one.
- WAILA: the trait, level, items and progress, and the cost; or why it waits (no host, no catalyst, the host can't take that trait, ash missing, output full). Sneak for the items infused so far.

## Tips
- A rune here serves four parts; etched at the [Rune Scribe](/pages/hybrid/rune-scribe.html) it serves one.
- Aspect Ash comes from [alchemy](/pages/embers/alchemy.html).
