---
title: Melter
school: embers
ages: [steam]
systems: [metalwork]
items: [valiermagic:melter]
shots: [wiki-block-melter.png, wiki-codex-page-embers.melter.png]
codex: embers.melter
quests: [embers.melter]
---
The Melter melts GregTech ores and metal items into GregTech's own molten metal, with ember for the heat.

## How to build it
Caminite Bricks, a Caminite Plate, a copper plate, iron plates and a furnace; or an LV assembler. It is two blocks tall: place it and the top appears above.

## How to use it
1. Put a receptor on the **bottom** and link an emitter to it: the bottom takes the ember.
2. Put metal into the **top**: right-click, hopper, pipe, or drop items onto it.
3. Pipe the molten metal out of the top on any side, into a [Stamp Base](/pages/embers/stamper.html), the [Mixer Centrifuge](/pages/embers/mixer-centrifuge.html) or GregTech's Fluid Solidifier.

## What it melts
Copper, tin, lead, silver, nickel, iron and gold, plus bronze, electrum and Dawnstone:

| Item | Molten metal |
| --- | --- |
| Ore (any stone type, GregTech ores) | 288 mB (`embers.melter.oreMb`) |
| Ingot, dust, plate, crushed ore | 144 mB |
| Nugget | 16 mB |
| Block | 1,296 mB |

Aluminium is refused: GTNH keeps it for the Electric Blast Furnace.

## Energy and limits
- 2 ember a tick (`embers.melter.emberPerTick`) for 200 ticks (`embers.melter.ticksPerItem`): 400 ember and 10 seconds an item.
- The bottom holds 8,000 ember; the top's tank holds 4,000 mB.
- It only works while the tank has room for the result.
- An ore gives 288 mB, as much as GT's Steam Macerator's two crushed ores. GT's full ore lines still give more.

## Automation
- Top: items in on any side; molten metal out on any side.
- Bottom: ember from a receptor (or anything that pushes ember in).
- At HV, a Geologic Separator beside the top catches a byproduct; at EV, a Combustion Chamber or Catalytic Plug against the bottom speeds it up. Both are on [HV machines](/pages/embers/hv-machines.html).
- WAILA shows "Melting Copper Ore into Molten Copper: 40%", "Can't melt ... (or the tank is full)" or "Idle: put metal in the top", the tank, and the count melted when sneaking.

## Tips
- Melt ores, then stamp with the Plate Stamp: one ore becomes 288 mB, enough for one plate and change, without a forge hammer.
- Feed it from a [Copper Cell](/pages/embers/ember-storage.html): one emitter line (40 ember a second) keeps one Melter running at full speed.
