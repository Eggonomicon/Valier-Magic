---
title: Endgame Jars
school: embers
ages: [uev, uiv, umv]
systems: [ember-storage]
items: [valiermagic:starforged_jar, valiermagic:transcendent_ember_jar, valiermagic:void_ember_cell]
shots: [wiki-item-starforged_jar_0.png, wiki-item-transcendent_ember_jar_0.png, wiki-item-void_ember_cell_0.png, wiki-codex-page-embers.starforged_jar.png, wiki-codex-page-embers.transcendent_jar.png]
codex: embers.starforged_jar
---
The carried ember of the last ages: the Starforged Jar (UEV), the Transcendent Ember Jar (UIV) and the Rift Bore's
Void Ember Cell (UMV).

## How to build it
- **Starforged Jar:** a UEV assembler seals a Grand Cartridge
  ([Ember Charger Mk II](/pages/embers/ember-charger-mk2.html)) in Starforged Infinity plates.
- **Transcendent Ember Jar:** a UIV assembler grows a [Mantle Jar](/pages/embers/mantle-jar.html) round a
  [Crystal Cell](/pages/embers/crystal-cell.html) with Transcendent Sunsteel plates.
- **Void Ember Cell:** not crafted. The [Rift Bore](/pages/embers/rift-bore.html) leaves one behind every 4 digs.

## How to use them
1. Fill a jar by right-clicking any block that gives ember: a [Heart of the Forge](/pages/embers/heart-of-the-forge.html),
   an Ember Singularity, a cell, a taking [Lattice Node](/pages/embers/ember-lattice.html) or an
   [Eternal Forge](/pages/embers/eternal-forge.html). Chat says how much it took.
2. Or put it in an [Ember Charger](/pages/embers/ember-charger.html), an Ember Charger Mk II or the Eternal Forge's
   item slots.
3. Carry it anywhere in your main inventory or hotbar. Everything that costs ember from carried jars draws from it:
   the [Confluence Crown](/pages/embers/confluence-crown.html), the Rune of Genesis, the Flame Shield, the
   Grandhammer, the Interval set and the rest.
4. Burn Void Ember Cells in an [Ember Activator](/pages/embers/ember-activator.html) or a
   [Dawn Reactor](/pages/embers/dawn-reactor.html), or keep them for Spacetime Catalysts and
   [Spacetime armour](/pages/embers/spacetime-armour.html).

## Energy and limits
| Item | Ember | Stack | Config |
| --- | --- | --- | --- |
| Starforged Jar | 6,400,000 (16 Grand Cartridges) | 1 | `embers.uev` `starforgedJarCapacity` |
| Transcendent Ember Jar | 16,777,216 | 1 | `embers.uiv` `transcendentJarCapacity` |
| Void Ember Cell | 16,000 when burnt | 64 | `embers.umv` `voidCellEmber` |

An effect takes its whole cost from all your ember items together, or nothing; it goes through your inventory in
order. Players in creative pay nothing.

## Automation
- The Lattice Link augment (UIV) fills the jars you carry from your Ember Lattice, at most 16,384 ember a second
  (`embers.uiv` `latticeLinkRate`); see [Augments](/pages/core/augments.html).
- Chargers and the Eternal Forge take empty jars by pipe and give back only full ones.
- Void Ember Cells come out of the Rift Bore by pipe from any of its nine blocks.

## Tips
- The durability bar shows how full a jar is.
- The Transcendent Ember Jar holds about 2.6 Starforged Jars. A Mantle Jar holds 2,000 ember, a Grand Cartridge
  400,000.
- The Codex has an entry for each jar: The Starforged Jar and The Transcendent Ember Jar, both on the Ember tab.
