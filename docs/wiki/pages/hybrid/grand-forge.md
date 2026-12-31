---
title: Grand Forge
school: hybrid
ages: [hv, iv, luv, zpm, uev]
systems: [forged-tools, multiblocks]
items: [valiermagic:grand_forge, valiermagic:forge_casing, valiermagic:forge_core, valiermagic:forge_pattern]
shots: [wiki-scene-grand-forge.png, wiki-forge-2-grand-forge.png]
---
The Grand Forge (1.7, HV) does every Dawnstone Anvil step without a player: assembling, swapping parts, repairing,
reinforcing and folding.

## Building it

It is a 3x3x3 of **Forge Casings** round a **Forge Anvil Core** in the middle layer's centre. The **Grand Forge**
controller sits at the front centre of the bottom layer, facing out. Any casing may be one of the Athanor's hatches:

- item buses in and out (Valier pipes, GT pipes and AE2 work with them);
- an Ember Receptor Hatch, or a Kindling Hatch for EU;
- a Starlight Lens Hatch, which folding needs.

It checks its shape only when a block next to it changes, and sleeps until a bus or hatch is fed.

## Running it

A **Forge Pattern** in an input bus sets its work. It is not used up.

| Pattern | What it does |
|---|---|
| Assemble | builds forged tools, armour pieces, shields and bows from their parts, and a bow, a stock and a spring into a crossbow |
| Swap | puts a part, lining, string or better brace into a tool or piece; the old one comes out |
| Repair | mends a tool or piece with plates of its face's metal |
| Reinforce | weaves in the next Reinforcing Mesh |
| Fold | folds a head, plating, shield plate or limbs once (starlight from the lens hatch) |

- **Parallels:** the core's tier sets how many it does at once: 1 at HV, 2 at IV, 4 at LuV, 8 at ZPM, 16 at UEV.
- **Time:** a run takes 5 seconds (config `forgeTicks`), whatever its parallels.
- **Ember:** each step costs 200 ember. A fold costs 2,000 ember and 400 starlight, 1.6 times more for each grade the
  part already has.
- **Limits:** Eternal stays the Celestial Altar's step, and mastery is only earned by use.
