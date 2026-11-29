---
title: Forged Tools
school: core
ages: [steam, lv, mv, hv, ev]
systems: [forged-tools, sockets]
items: [valiermagic:forged_pickaxe, valiermagic:forged_axe, valiermagic:forged_shovel, valiermagic:forged_sword]
shots: [wiki-forged-gallery.png, wiki-forged-held.png, wiki-item-forged_pickaxe_0.png, wiki-item-forged_sword_0.png, wiki-codex-page-confluence.forged_tools.png, wiki-codex-page-confluence.forged_repair.png]
codex: confluence.forged_tools
quests: [embers.forged_tools]
---
A forged pickaxe, axe, shovel or sword is built from a head, a binding and a handle at the Dawnstone Anvil. It is a socket host, carries the traits of its parts, and is never lost.

## How to build it
1. Make a head, a binding (or a GregTech ring) and a handle (or a GregTech rod): see [forged parts](/pages/core/forged-parts.html).
2. Right-click the head onto the [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html), then the binding and the handle.
3. Strike once with the Tinker's Hammer.

The head decides the kind of tool. The LuV [hammer and excavator](/pages/core/forged-aoe.html) are built the same way.

## What its numbers are
GregTech in this pack has no pickaxe, axe, shovel or sword, so each forged tool is held to the nearest GT tool of its head's metal: the pickaxe, shovel and sword to the hard hammer, the axe to the saw.
- **Harvest level:** the head metal's tool quality.
- **Speed and damage:** 85% of that GT tool with a plain head; [folding](/pages/core/folding.html) takes it to 100%, then 110%.
- **Uses:** the head's durability, times up to 1.5 for a handle as durable as the head, plus a quarter of the binding's durability. Never above the GT tool's uses (110% after four folds).
- **Socket host tier:** (2 x head quality + binding quality + handle quality) / 4, plus one for each of the first two folds. A weak handle costs sockets.

For example, an all-bronze pickaxe has harvest level 2, speed 3.8 and 336 uses; an all-steel one level 3, speed 3.8, 896 uses and host tier 3.

A block costs 1 use and a hit 2; the sword the other way round. Blocks that break instantly cost nothing. Forged tools can't be enchanted at an enchanting table.

## How to use it
- **Swap a part:** put the tool on the anvil with a new head of the same kind, a binding or a handle, and strike. The old part comes back worn by the share of uses the tool had spent (at least 10%). The tool keeps its sockets, its reinforcement and how worn it was. A worn part starts any tool built with it that worn.
- **Breaking:** at its last use the tool breaks. It stops working (hand speed, no harvest level, traits and sockets rest) but keeps its parts and sockets.
- **Repair:** put it on the anvil with plates or ingots of its head's metal. Each strike uses one and gives back a quarter of its uses; a broken tool works again.
- **Sockets:** prepare and temper it on the anvil as any host ([sockets](/pages/core/sockets.html)).

## Energy and limits
`embers.forged`: `plainFactor` 0.85, `ceiling` 1.1, `repairShare` 0.25, `wornMin` 0.1. Wear can be cut by [reinforcing](/pages/core/reinforcing.html), up to Unbreakable.

## Automation
Each step is a strike of the Tinker's Hammer by hand. The anvil's WAILA names the next one (assemble, swap, repair) or what is missing.

## Tips
- The tooltip lists the parts (the head with its folds), any core, uses left, host tier and every trait's power.
- The whole path: [forged tools to Unbreakable](/guides/forged-tools-to-unbreakable.html).
