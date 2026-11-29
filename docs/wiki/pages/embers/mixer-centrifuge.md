---
title: Mixer Centrifuge
school: embers
ages: [steam]
systems: [metalwork]
items: [valiermagic:mixer]
shots: [wiki-block-mixer.png, wiki-codex-page-embers.mixer.png]
codex: embers.mixer
quests: [embers.mixer]
---
The Mixer Centrifuge mixes molten metals into alloys. In the Steam Age it is the only way to make Dawnstone.

## How to build it
Seven iron plates, a copper plate and a Mechanical Core (see [Ember Bore](/pages/embers/ember-bore.html)); or an LV assembler. It is two blocks tall: place it and the top appears above.

## How to use it
1. Pipe one molten metal into each side tank of the **bottom**: north, south, west and east are four separate tanks. Filling from above or below picks a tank that already has that metal, or an empty one.
2. Put a receptor on the **top** and feed it ember.
3. Pipe the alloy out of the top.
4. Stamp it with the Bar or Plate Stamp at the [Stamper](/pages/embers/stamper.html).

| Alloy | Inputs per unit | Output per unit |
| --- | --- | --- |
| Dawnstone | 4 mB copper + 4 mB gold | 8 mB |
| Bronze | 6 mB copper + 2 mB tin | 6 mB |

Electrum needs GregTech's LV mixer and is not made here. Bronze mixes at the hand-crafting ratio, so GT's own mixer stays the better way for bronze.

## Energy and limits
- One unit a tick, 4 ember a unit (`embers.mixer.emberPerTick`): a Dawnstone ingot (144 mB) takes 18 ticks and 72 ember.
- Each side tank and the output tank hold 8,000 mB; the top holds 8,000 ember.
- It only mixes when every input of a recipe is there in full and the output tank has room.

## Automation
- Bottom: pipes in on the four sides (one metal per side); right-click shows the tanks.
- Top: ember from a receptor; alloy out by pipe.
- At EV, [accelerators](/pages/embers/hv-machines.html) against the bottom mix more units a tick for the same ember a unit.
- WAILA shows "Mixing Molten Dawnstone", "Ready to mix ...", or "Idle: fill the side tanks with a recipe's metals", and the units mixed when sneaking.

## Tips
- A full Steam line: two [Melters](/pages/embers/melter.html) (copper and gold) into the Mixer's sides, the Mixer into a Stamp Base with a Bar Stamp.
- Dawnstone is a real GregTech material: its plates go into the [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html), the [bridge blocks](/pages/hybrid/ember-starlight-bridge.html), the [Socketing Table](/pages/hybrid/socketing-table.html) and [Duskmetal](/pages/embers/duskmetal.html). From LV, GT's mixer also makes Dawnstone dust (1 copper + 1 gold dust).
