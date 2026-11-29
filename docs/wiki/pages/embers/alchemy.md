---
title: Alchemy
school: embers
ages: [ev]
systems: [metalwork]
items: [valiermagic:exchange_tablet, valiermagic:alchemy_pedestal, valiermagic:aspect_ash, valiermagic:wildfire_core]
shots: [wiki-block-exchange_tablet.png, wiki-block-alchemy_pedestal.png, wiki-item-aspect_ash_0.png, wiki-item-aspect_ash_4.png, wiki-item-wildfire_core_0.png, wiki-codex-page-embers.exchange_tablet.png, wiki-codex-page-embers.wildfire_core.png]
codex: embers.exchange_tablet
quests: [embers.ev.exchange_tablet]
---
The Exchange Tablet turns a centre item and Aspect Ash into rare Embers parts, never GregTech materials. Ashen Cloth, Ember Crystal Clusters and Wildfire Cores all come from it.

## How to build it
- Exchange Tablet: by hand or in an EV assembler (1,920 EU/t, 30 s).
- Alchemy Pedestals: by hand, two at a time.
- Aspect Ash: shapeless, 2 Ash, 1 dust of the aspect's metal and 1 Ember Shard make 4. The five aspects are iron, copper, lead, silver and Dawnstone. A [Combustion Chamber](/pages/embers/hv-machines.html) leaves Ash as it burns.

## How to use it
1. Place the tablet and set Alchemy Pedestals on its level, at most 3 blocks away (inside the 7x7 around it).
2. Put the recipe's Aspect Ash on the pedestals, one aspect per pedestal (right-click).
3. Put the centre item on the tablet and feed it ember through a receptor.
4. After 10 s the result waits on the tablet; take it with an empty hand.

The aspects on the pedestals choose the work: ash of an aspect the recipe doesn't use stops it. It takes exactly the recipe's ash; any more stays on the pedestals. If two works fit, it does the one that needs more ash.

| Result | Centre item | Ash | Ember |
| --- | --- | --- | --- |
| 2 Ashen Cloth | any wool | 2 iron, 2 lead | 1,000 |
| 4 Archaic Brick (the item) | Caminite Brick | 2 copper, 2 lead | 1,500 |
| Ancient Motive Core | Ember Crystal | 8 iron, 4 copper, 4 Dawnstone | 6,000 |
| Ember Crystal Cluster | Ember Crystal | 4 copper, 4 silver, 8 Dawnstone | 4,000 |
| Wildfire Core | unused Ember Crystal Cluster | 4 iron, 8 silver, 8 Dawnstone | 8,000 |

## Energy and limits
- 200 ticks a work (`embers.ev.tabletTicks`), its ember spread over them. The tablet holds 32,000 (`embers.ev.tabletCapacity`). Pedestal reach: `embers.ev.tabletRadius` (3).
- The Wildfire Core burns in the [Ember Activator](/pages/embers/ember-activator.html) for 14,000 ember (`embers.ev.wildfireEmber`), almost six crystals. Making one costs a little more (a crystal's 2,400, then 4,000 and 8,000): it is a dense store, not free ember. It is the heart of the EV machines and weapons.

## Automation
- Pipes put centre items into the tablet (only items some work takes) and take only the result. Pipes can fill and empty pedestals.
- [Accelerators](/pages/embers/hv-machines.html) against the tablet speed it up.
- WAILA on the tablet: "Transmuting into X: NN%" with its cost, or "X needs exactly these aspects: ...", the ash on the pedestals around it; sneaking adds the count made. On a pedestal: the ash it holds.

## Tips
- Two works take an Ember Crystal as centre item; clear off the aspects the one you want doesn't use.
- Clusters feed the [Ember Injector](/pages/embers/crystal-cell.html); Ashen Cloth makes [Ashen Armour](/pages/embers/ashen-armour.html).
