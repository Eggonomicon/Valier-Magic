---
title: Confluence Ascendant
school: embers
ages: [uxv]
systems: [weapons, sockets, sets]
items: [valiermagic:confluence_helm, valiermagic:confluence_chest, valiermagic:confluence_legs, valiermagic:confluence_boots]
shots: [wiki-item-confluence_helm_0.png, wiki-item-confluence_chest_0.png, wiki-item-confluence_legs_0.png, wiki-item-confluence_boots_0.png, wiki-codex-page-embers.confluence_ascendant.png]
codex: embers.confluence_ascendant
quests: [embers.uxv.confluence_ascendant]
---
The last armour: four UXV socket hosts of Confluent Magmatter. Worn as four, with an augment, a rune and a gem in
every piece, they wake every hybrid set there is.

## How to build it
Each piece comes from a UXV assembler: Confluent Magmatter plates (5 for the Crown, 8 for the Mantle, 7 for the
Greaves, 4 for the Treads), an Eternal Spark (see [Eternal Forge](/pages/embers/eternal-forge.html)), a Stellar Heart
(see [Stellar Hearth](/pages/embers/stellar-hearth.html)) and two UXV circuits. The recipes differ only in plate
count, so each takes a programmed circuit: 1 Crown, 2 Mantle, 3 Greaves, 4 Treads.

Each piece comes out at level 3 with three sockets already open at socket tier XIV (UXV).

## How to use it
1. Socket one augment, one rune and one gem into every piece, at the
   [Celestial Socketing Altar](/pages/hybrid/celestial-socketing-altar.html). The tooltip lists what a piece still
   lacks ("This piece still lacks: Augment, Gem, Rune").
2. Wear all four pieces.
3. The tooltip then reads "The Confluence is awake" with the number of hybrid sets it wakes.

A hybrid set is any set with an Embers augment or rune beside a gem ([Sets](/pages/core/sets.html)). The pieces wake
them all as if their members were socketed, even sets whose members you never gathered.

## Energy and limits
| What | Value | Config (`embers.uxv`) |
| --- | --- | --- |
| Power a woken set runs with | half the pieces' mean socket power | `ascendantShare` |
| Most power a woken set runs with | 40 | `ascendantSetPower` |
| Most the woken sets add to a blow you deal | +100% | `ascendantAttackCap` |
| Most they take off a blow you take | half | `ascendantDefendCap` |
| Most they add to mining speed | +100% | `ascendantSpeedCap` |
| Sockets a new piece has open | 3 (3 to 8) | `ascendantSockets` |

- Each set's own caps still hold, and 40 is below what a real set of UXV members gives.
- Only worn and combat effects wake: blows dealt and taken, mining speed and the once-a-second effects, run on the
  Mantle. Harvest effects such as vein mining only come from a real set in a tool.
- A set you already hold for real, in your armour or in the item in your hand, is not woken twice.
- Protection 4/9/7/4, durability factor 200 (diamond's is 33), enchantability 25. Host tier 13.

## Tips
- Temper the pieces further like any host to open more sockets, up to 8, for socketables of your own
  ([Sockets](/pages/core/sockets.html), [Chrono Forge](/pages/embers/chrono-forge.html)).
- A UXV socketable has about 450 power (1.6^13), so with UXV socketables in the pieces the woken sets already run at
  the cap of 40.
- The four pieces take the helmet slot too, so they replace the [Confluence Crown](/pages/embers/confluence-crown.html)
  and the four-piece [Spacetime armour](/pages/embers/spacetime-armour.html).
- The Codex entry is one of the eight UXV entries that open Ascension, the capstone of the Ember tab.
