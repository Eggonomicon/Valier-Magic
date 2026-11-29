---
title: The Confluence Crown
school: embers
ages: [uev]
systems: [sockets, sets, weapons]
items: [valiermagic:confluence_crown]
shots: [wiki-item-confluence_crown_0.png, wiki-codex-page-embers.confluence_crown.png]
codex: embers.confluence_crown
quests: [embers.uev.confluence_crown]
---
A UEV helmet that is a socket host of the highest tier, and wakes for ember when your other armour carries four hybrid
sets.

## How to build it
A UEV assembler makes it round a Reawakened Motive Core (see [Heart of the Forge](/pages/embers/heart-of-the-forge.html))
and four Celestial Cores. It is a helmet only: protection 4, durability factor 66 (diamond's is 33), enchantability 25.

## How to use it
1. Temper it and raise its sockets like any host ([Sockets](/pages/core/sockets.html)). Host tier 10 means up to eight
   sockets once every socket is raised. Its sockets take augments, runes and constellation gems alike; above EV you
   socket at the [Celestial Socketing Altar](/pages/hybrid/celestial-socketing-altar.html).
2. Put hybrid sets in your chest, legs and boots. A hybrid set has members from both arts: an Embers augment or rune
   beside Sorcery's constellation gems (Forgefire, Starbore, Emberward, Comet, the cosmic and constellation sets, the
   Genesis Cycle, the Spacetime sets). See [Sets](/pages/core/sets.html).
3. Carry ember in a jar ([Endgame jars](/pages/embers/endgame-jars.html)).
4. Wear the Crown. Once a second it counts the distinct hybrid sets active on the other three pieces. With four, and
   the ember paid, it is awake. The tooltip shows "Awake" or "Asleep".

A set counts once, however many pieces hold it. The Crown's own sockets work as normal but don't count toward the
four.

## Energy and limits
| Awake | Value | Config (`embers.uev`) |
| --- | --- | --- |
| Hybrid sets needed on chest, legs and boots | 4 | `crownSets` |
| Blows you take | 20% lighter | `crownCut` |
| Your melee blows | 20% harder | `crownBoost` |
| Ember from carried jars | 2,000 a second | `crownEmber` |

- The cut skips damage that ignores armour, and the boost counts only blows struck with your own hand, not arrows.
- It runs after your socket effects, so it multiplies what they leave.
- It sleeps again at the next count if a set breaks or your jars can't pay the 2,000.

## The Genesis Cycle
The UEV hybrid set: Rune of Genesis, Rune of Ending, Flame Shield, Aevitas and Evorsio. It gives back up to 4 health
(`cycleHealCap`) for a blow that fells a monster, every 40 ticks at most (`cycleCooldown`). It is one of the sets the
Crown counts. The runes and the augment are on [Runes](/pages/core/runes.html) and
[Augments](/pages/core/augments.html).

## Tips
- HV's hybrid sets have only two members each, so four of them fit on three pieces long before you have eight sockets.
- Any jar in your main inventory or hotbar pays: a [Starforged Jar](/pages/embers/endgame-jars.html) holds 6,400,000
  ember, which is 3,200 seconds of an awake Crown.
- The Crown takes the helmet slot, so it can't be worn with the four-piece
  [Spacetime armour](/pages/embers/spacetime-armour.html) bonus or the
  [Confluence Ascendant](/pages/embers/confluence-ascendant.html).
