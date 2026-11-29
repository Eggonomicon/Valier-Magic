---
title: Forged Hammer and Excavator
school: core
ages: [luv]
systems: [forged-tools]
items: [valiermagic:forged_hammer, valiermagic:forged_excavator]
shots: [wiki-item-forged_hammer_0.png, wiki-item-forged_excavator_0.png, wiki-codex-page-embers.dawnforged_tools.png]
codex: embers.dawnforged_tools
quests: [embers.luv.forged_hammer]
---
Two LuV forged tools: the hammer breaks the 3x3 around the block you hit, the excavator digs the 5x5, in the plane of the face you strike.

## How to build it
Their heads come from a GregTech assembler only (there is no part stamp for them), at the metal's voltage:
- Hammer head: 6 plates, 2 rods, Programmed Circuit 6, 30 s.
- Excavator head: 4 plates, 2 rods, Programmed Circuit 7, 25 s.

At LuV the metal is Dawnforged steel (30,720 EU/t; HSS-G while Dawnforged steel isn't in the pack). Later metals make them too: Starforged Infinity (UEV), SpaceTime Astralite (UMV), Starmatter Eventide and Confluent Magmatter (UXV).

Assemble them as any [forged tool](/pages/core/forged-tools.html): the head on the Dawnstone Anvil, a binding and a handle beside it, one strike.

## How to use it
1. Mine as usual: the hammer is a pickaxe, the excavator a shovel.
2. The blocks around the one you break, in the plane of the face you hit, break with it. They break as if you broke them: claims and protection hold, and drops, wear and traits work as usual.
3. Sneak to break a single block.

An extra block only breaks if the tool works on it, its harvest level is no higher than the tool's, and it is no harder than 1.5 times the block you hit, plus 1. Bedrock never breaks.

## Energy and limits
- Hammer: radius 1, up to 8 extra blocks (`embers.luv` `hammerRadius`, 0 to 2).
- Excavator: radius 2, at most 24 extra blocks (`excavatorRadius` 0 to 3, `excavatorMax` 0 to 48).
- Hardness rule: `aoeHardness` 1.5.
- Every block costs a use, and both swing at a third of a pickaxe's speed, so they never beat GregTech's own tools of the metal. Otherwise their numbers follow the forged rules, held to the GT hard hammer; [folding](/pages/core/folding.html) works on their heads.
- An all-Dawnforged hammer: harvest level 6, speed 4.3, 35,840 uses, host tier 6.

## Tips
- Dawnforged parts carry kindling 7 and a half radiant; an all-Dawnforged tool smelts every drop that can be smelted.
- [Reinforce](/pages/core/reinforcing.html) them: with a use per block, they gain the most from it.
- At UEV, a Starforged Infinity hammer head forged with a Reawakened Motive Core takes the reach of the Confluence: the hammer also breaks up to 16 blocks of the outer ring of the 5x5, for 1,000 ember each from your jars (the Grandhammer of the Confluence).
