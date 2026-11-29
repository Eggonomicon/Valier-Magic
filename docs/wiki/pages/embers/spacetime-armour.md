---
title: Spacetime Armour
school: embers
ages: [umv]
systems: [weapons, sockets, sets]
items: [valiermagic:spacetime_helm, valiermagic:spacetime_coat, valiermagic:spacetime_greaves, valiermagic:spacetime_boots]
shots: [wiki-item-spacetime_helm_0.png, wiki-item-spacetime_coat_0.png, wiki-item-spacetime_greaves_0.png, wiki-item-spacetime_boots_0.png, wiki-codex-page-embers.spacetime_armour.png, wiki-codex-page-embers.set_of_sets.png]
codex: embers.spacetime_armour
quests: [embers.umv.spacetime_armour]
---
UMV armour of SpaceTime Astralite whose strength is its sockets: four hosts of UMV's tier that wake a fifth bonus,
Worldline, when each holds one of the four Spacetime sets.

## How to build it
Each piece comes from a UMV assembler: the helm from a diamond helmet, the coat, greaves and boots from
[Ashen armour](/pages/embers/ashen-armour.html), each with SpaceTime Astralite plates and 8 Void Ember Cells from the
[Rift Bore](/pages/embers/rift-bore.html). Repair a piece in an anvil with SpaceTime Astralite plates.

## How to use it
1. Temper each piece and raise its sockets ([Sockets](/pages/core/sockets.html)). Each set needs five sockets.
   Socketing at this age is done at the [Celestial Socketing Altar](/pages/hybrid/celestial-socketing-altar.html).
2. Socket one Spacetime set (table below) into each piece.
3. Wear all four pieces. When all four sets are awake in them at once, Worldline wakes. The tooltip then reads
   "Worldline is awake".

| Set | Its five members, from both arts |
| --- | --- |
| Hindsight | Rune of Before, Rune of Mending, Rune of Vigor, Aevitas, Octans |
| Foresight | Rune of After, Rune of Sight, Focal Lens, Discidia, Lucerna |
| Interval | Winding Gears, Rocket Booster, Rune of Haste, Horologium, Vicio |
| Continuum | Rune of Aeon, Rune of Stillness, Eldritch Insignia, Ulteria, Alcara |

## Energy and limits
Each piece has diamond's protection (3/8/6/3), durability factor 66 and enchantability 25, and is a socket host of
tier 12. The sets at UMV power, from the Codex (keys in `embers.umv`):

- **Hindsight:** 25% of each blow taken heals back 2 seconds later (`hindsightCap`, `hindsightDelay`).
- **Foresight:** night vision, and whatever strikes you takes 30% of the blow back, never players (`foresightCap`).
- **Interval:** Speed II and Haste II for 64 ember a second from carried jars (`intervalSpeed`, `intervalHaste`,
  `intervalEmber`). Without ember it does nothing.
- **Continuum:** Wither and Poison wear off each second; fire and lava hurt half as much (`continuumFireCut`).
- **Worldline:** every blow 15% lighter, once a blow however the pieces are set (`worldlineCut`), and Regeneration I
  (`worldlineRegen`). It adds nothing to the sets' own caps.

The spacetime runes (Before, After) are on [Runes](/pages/core/runes.html); every set on [Sets](/pages/core/sets.html).

## Tips
- The four sets work in any host. Only Worldline needs these four pieces.
- Keep a [Starforged or Transcendent jar](/pages/embers/endgame-jars.html) in your inventory for Interval.
- Worldline needs the helm, so it can't be worn with the [Confluence Crown](/pages/embers/confluence-crown.html).
