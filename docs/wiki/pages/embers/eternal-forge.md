---
title: The Eternal Forge
school: embers
ages: [uxv]
systems: [ember-sources, ember-storage, multiblocks]
items: [valiermagic:eternal_forge, valiermagic:eternal_spark]
shots: [wiki-block-eternal_forge.png, wiki-item-eternal_spark_0.png, wiki-codex-page-embers.eternal_forge.png]
codex: embers.eternal_forge
quests: [embers.uxv.eternal_forge]
---
The last ember source: built once at a great cost in magmatter, it needs no fuel and makes 1,048,576 ember a tick
into the Eternal Store it holds.

## How to build it
A UXV assembler binds four [Ember Singularities](/pages/embers/ember-singularity.html) and four Eternal Sparks round
a UXV hull in Confluent Magmatter and magmatter plates. That magmatter is its only cost: after that it never needs
anything. Confluent Magmatter (magmatter with Sunsteel, Astralite and Eventide) is the last hybrid alloy, fused in
GTNH's Plasma Forge from Forge of the Gods materials.

Place it where the eight blocks round it are free: it builds its own edges. Broken, it keeps its stored ember in the
item, and gives it back when you place it again.

## How to use it
1. Place it in a chunk that stays loaded. It makes ember only while loaded.
2. Put ember stores against any of its blocks; it pushes into them. Emitters on any block pull from it.
3. To fill ember items (Mantle Jars, cartridges, [endgame jars](/pages/embers/endgame-jars.html), ember tools),
   right-click it with them; it has two slots. An empty hand takes them back.
4. Receptors on it and bursts linked to it put ember into the store as well.

## Energy and limits
| What | Value | Config (`embers.uxv`) |
| --- | --- | --- |
| Makes, with no fuel | 1,048,576 ember a tick | `forgeOutput` |
| The Eternal Store | 256,000,000,000 ember (256 Singularities) | `storeCapacity` |
| In, and out, by any way | at most 335,544,320 ember a second each | `storeRate` |
| Push into stores beside it | at most 16,777,216 ember a tick | `forgePush` |
| Filling its two item slots | 10,485,760 ember a second | `forgeChargeRate` |
| Ember Singularities in its recipe | 4 | `forgeSingularities` |
| Confluent Magmatter plates in its recipe | 16 | `forgePlates` |

Its own making doesn't count against the throughput limit.

## Automation
- Ember goes in and out on all nine blocks. It never pushes into another Eternal Forge.
- Pipes reach its item slots only through the centre block, from above or below. Pipes put empty ember items in and
  take only full ones out; each slot holds one item.
- WAILA: "Making 1048576 ember a tick, with no fuel" or "The Eternal Store is full", its throughput and the stores
  beside it. Sneak for this second's ember in and out, and the total made.

## Tips
- It works out what it made from the world clock whenever its store is touched, so a waiting forge costs no server
  time. Time spent unloaded makes nothing.
- Put a [Stellar Hearth](/pages/embers/stellar-hearth.html) against it to turn its ember into UXV power.
- It replaces the [Heart of the Forge](/pages/embers/heart-of-the-forge.html), which burns catalysts.
