---
title: Forged Traits
school: core
ages: [steam, lv, mv, ev, iv, luv, zpm, uv, uhv]
systems: [forged-tools, runes]
items: [valiermagic:ember_core]
shots: [wiki-item-ember_core_0.png, wiki-codex-page-confluence.material_traits.png, wiki-codex-page-confluence.rune_etching.png, wiki-codex-page-embers.ember_core.png, wiki-codex-page-embers.starlight_core.png]
codex: confluence.material_traits
quests: [embers.zpm.ember_core]
---
Traits are a forged tool's ember and starlight effects: from a part's metal, added to a part, or carried by a core.

## How strong a trait is
A trait of level L in a tool of host tier H has power 1.6^(L - 1) x (1 + 0.1 x H), as strong as a grade-I socketable of tier L - 1. A head gives its metal's traits in full; a binding, handle or core at half. Added traits count in full. The same trait from several parts adds up. Traits rest while the tool is broken.

## Material traits
| Metal | Trait, level | Effect |
| --- | --- | --- |
| Dawnstone | kindling 1 | drops may come out smelted (15% a point of power); hits set fire |
| Starmetal | starlit 2 | faster and harder under the night sky |
| Duskmetal | kindling 3 and starlit 3, at half | both |
| Sunsteel | radiant 5 | faster under the day sky; burns and hurts the undead |
| Astralite (IV) | astral 6 | under an open sky: up to +60% mining, +40% damage |
| Dawnforged steel (LuV) | kindling 7, radiant 7 at half | both |
| Nova alloy (ZPM) | nova 8 | while you carry ember: up to +50% mining, +35% damage, 5 ember a block or hit |
| Eventide (UV) | nightfall 9 | a stack per kill at night, up to 10, each up to +5% damage; fades by day |
| Cosmic Sunsteel (UHV) | cosmic 10 | under any open sky: up to +50% mining, +30% damage |

The UEV to UXV metals carry starforged, timeless, starborn, starmatter and confluent. Plain GregTech metals carry none.

## Added traits
A part holds one added trait, a binding two. The same trait at a higher level replaces the weaker one.
- **Etching**, [Rune Scribe](/pages/hybrid/rune-scribe.html) (LV): a part (or GT rod or ring) in the plate slot, a rune in the stencil slot. The rune becomes a trait of level tier + 1, for what cutting it costs (300 ember and 15 starlight x 1.6^tier). No socket is used.
- **Infusion**, [Ember Infusion Matrix](/pages/embers/infusion-matrix.html) (ZPM): a rune or a metal plate, four parts a batch.
- **Starlight** (Valier Sorcery): the Crystal Growth Pool soaks starlit into a part; the Attunement Altar attunes it to a constellation.

## The ember core (ZPM)
A fourth part from a ZPM assembler (40 s): 4 Nova alloy plates, a [Starlit Resonator](/pages/embers/starlit-parts.html), a Wildfire Core, a ZPM circuit.
1. Put a forged tool on the Dawnstone Anvil, the core beside it, and strike. A second core swaps the first out.
2. Fill its trait slot at the Matrix (the whole tool can go in) or the Rune Scribe.

Its added trait runs in full, its metal's nova at half. Speed, uses and host tier stay the tool's.

## The starlight core (UHV)
A fifth part from a UHV assembler (30 s): 4 Cosmic Sunsteel plates, 2 Celestial Cores, a UHV circuit. Fit it the same way.
- It holds 4,000 starlight (`embers.uhv` `starlightCoreCapacity`). While charged the tool digs up to 30% faster and hits up to 30% harder; a block costs 2 starlight, a strengthened hit 6.
- Refill it: hold the tool or the core and right-click an Astral Forge or a Celestial Socketing Altar.
- It keeps its charge when swapped out. Its trait is level 10, plus cosmic at half.

## Tips
- The UXV confluence core carries every trait at once: [the Last Hammer](/pages/embers/last-hammer.html).
