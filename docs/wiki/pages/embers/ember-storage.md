---
title: Ember Storage and Gauges
school: embers
ages: [steam]
systems: [ember-storage, ember-sources]
items: [valiermagic:copper_cell, valiermagic:ember_dial, valiermagic:ember_detector]
shots: [wiki-block-copper_cell.png, wiki-block-ember_dial.png, wiki-item-ember_detector_0.png, wiki-codex-page-embers.copper_cell.png]
codex: embers.copper_cell
quests: [embers.copper_cell, embers.gauge]
---
The Copper Cell stores ember, the Ember Dial reads how full a store is, and the Atmospheric Gauge reads the ember density for an [Ember Bore](/pages/embers/ember-bore.html).

## How to build it
- **Copper Cell**: a block of copper in Caminite Bricks and iron plates, or an LV assembler.
- **Ember Dial**: redstone, paper and a copper plate in a column.
- **Atmospheric Gauge**: copper and iron plates around redstone dust.

## How to use it
**Copper Cell**
1. Place it between your source and your machines.
2. Put a receptor on it to fill it and an emitter on it to drain it. It takes and gives ember on every side.

**Ember Dial**
1. Place it on the face of anything that holds ember (a cell, an Activator top, a machine).
2. Right-click it, or look at it, to read "Ember: stored / capacity".
3. A comparator behind it gives 1 to 15 as the store fills (0 when empty).

**Atmospheric Gauge**
1. Hold it: a dial on screen shows the ember density where you stand.
2. Right-click to get it in chat as a percentage.
3. Pick the spot with the highest reading before you dig down for a Bore.

## Energy and limits
- A Copper Cell holds 24,000 ember (`embers.transfer.copperCellCapacity`). It has no work of its own, so it costs nothing while idle.
- Density is a number from 0 to 100% per x and z. Part of it stays put; the rest drifts slowly, so readings change over days.
- The [Crystal Cell](/pages/embers/crystal-cell.html) (EV) holds 1,000,000 and grows to 2,000,000.

## Automation
Use the dial and a comparator to switch emitters: for example, cut the redstone to the Activator's emitter when the cell reads full, or turn on a Kindler line when it runs low. WAILA on a cell shows "Ember: stored / capacity" and the flow in and out per second.

## Tips
- Don't count on a broken Copper Cell keeping its ember: drain it before you move it.
- A [Mantle Jar](/pages/embers/mantle-jar.html) right-clicked on a cell fills from it.
- Reading the air with the Gauge once unlocks a research hint in the Codex.
