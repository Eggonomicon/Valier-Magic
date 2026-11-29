---
title: Crystal Cell and Ember Injector
school: embers
ages: [ev]
systems: [ember-storage]
items: [valiermagic:crystal_cell, valiermagic:ember_injector, valiermagic:ember_crystal_cluster]
shots: [wiki-block-crystal_cell.png, wiki-block-ember_injector.png, wiki-item-ember_crystal_cluster_0.png, wiki-codex-page-embers.crystal_cell.png, wiki-codex-page-embers.ember_injector.png]
codex: embers.crystal_cell
quests: [embers.ev.crystal_cell]
---
The Crystal Cell is the EV ember store: a million ember, growing with every Ember Crystal you feed it. The Ember Injector grows those crystals from an Ember Crystal Cluster and ember.

## How to build it
Both are crafted by hand at EV: the cell from two [Copper Cells](/pages/embers/ember-storage.html), Sunsteel plates, EV circuits and an EV hull; the injector around a Wildfire Core, with titanium plates, two Ember Emitters and an EV hull. Clusters and Wildfire Cores come from the [Exchange Tablet](/pages/embers/alchemy.html).

## Crystal Cell
1. Place it and feed it Ember Crystals by hand or pipe. Each one adds to what it can hold.
2. Ember goes in and out on every side, as with a Copper Cell: receptors push into it, emitters and siphons pull from it.

- Capacity: 1,000,000 (`embers.ev.crystalCellBase`) plus 20,000 per crystal (`embers.ev.crystalCellPerCrystal`), up to 50 crystals (`embers.ev.crystalCellMaxCrystals`): 2,000,000.
- A broken cell keeps the crystals fed in its item, not its ember.
- WAILA: "Ember Crystals fed: N of 50"; sneaking adds what each crystal adds and the most it can hold.

## Ember Injector
1. Put an Ember Crystal Cluster in (by hand or pipe, one at a time).
2. Feed it ember through a receptor.
3. It grows Ember Crystals one at a time; take them out by hand or pipe.

- A crystal costs 6,000 ember (`embers.ev.injectorEmber`) and 20 s (`embers.ev.injectorTicks`, 400). It holds 16,000 ember (`embers.ev.injectorCapacity`).
- A cluster grows 8 crystals (`embers.ev.clusterUses`) and is then used up; its tooltip shows how many are left.
- It never makes ember: an Activator gets only 2,400 back from a crystal (`embers.ember.crystalEmber`). It turns ember into crystals for crafting and tempering.
- [Accelerators](/pages/embers/hv-machines.html) speed it up; the ember per crystal stays the same.
- Pipes put clusters in only while the slot is empty, and take only the crystals.
- WAILA: "Growing an Ember Crystal: NN% (cluster: N more)", "Idle: put an Ember Crystal Cluster in" or "Full: take the crystals out", the cost per crystal; sneaking adds the count grown.

## Tips
- A cluster costs an Ember Crystal, 4,000 ember and ash at the tablet, then gives 8 crystals: worth it when you need many, such as for [Inferno Forge](/pages/hybrid/inferno-forge.html) tempers (5 or 6 each).
- Move a grown cell freely: it keeps its size.
- The [Ember Singularity](/pages/embers/ember-singularity.html) (UHV) is sixteen Crystal Cells pressed into one.
