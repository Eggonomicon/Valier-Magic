---
title: Ember Charger Mk II and Grand Cartridge
school: embers
ages: [uv]
systems: [ember-storage]
items: [valiermagic:ember_charger_mk2, valiermagic:grand_cartridge]
shots: [wiki-block-ember_charger_mk2.png, wiki-item-grand_cartridge_0.png, wiki-codex-page-embers.ember_charger_mk2.png]
codex: embers.ember_charger_mk2
quests: [embers.uv.ember_charger_mk2]
---
The Ember Charger Mk II fills every ember item you carry at once; the Grand Cartridge is a 400,000-ember jar that everything jar-fed draws from.

## How to build it
Both come from a UV assembler at 491,520 EU/t:
- Ember Charger Mk II (40 s): a UV hull, a Crystal Cell, a Starfire Core, 4 Eventide plates, 2 UV circuits.
- Grand Cartridge (30 s): 8 Mantle Jars, 4 Eventide plates, 2 neutronium plates, a UV circuit, 4 glass.

The Starfire Core is the one the [Starfire Reactor](/pages/embers/starfire-reactor.html) uses.

## How to use it
Charge everything you carry:
1. Fill the charger with ember (receptors, emitter bursts).
2. Sneak-right-click it with an empty hand. A chat line confirms.
3. Stay within 4 blocks. Every ember item in your inventory and armour slots (Mantle Jars, Grand Cartridges, worn ember gear) fills together. It stops when they are all full, when you walk away, or when it runs dry.

Charge one item:
1. Right-click it with an ember item, or pipe one in.
2. When full, the item moves to the output slot. Take it with an empty hand or a pipe.

Use the Grand Cartridge as a jar: keep it in your inventory and every effect that draws ember from Mantle Jars draws from it too. You can also fill it by right-clicking a block that gives ember out, such as a cell.

## Energy and limits
- The charger holds 2,000,000 ember (`embers.uv` `chargerMk2Capacity`).
- It gives at most 40,000 ember a second, shared evenly by everything it charges (`chargerMk2Rate`); what one item can't take goes to the others. The item in its slot is served first.
- Range: 4 blocks (`chargerMk2Range`).
- A Grand Cartridge holds 400,000 ember (`grandCartridgeCapacity`), the worth of 200 Mantle Jars, and stacks to 1. Alone at the charger it fills from empty in 10 seconds.

## Automation
- Pipes put an ember item into the input slot from any side and take it from the output slot. Each slot holds one item.
- It works once a second while it has something to charge and sleeps otherwise; ember, an item or a player wakes it.
- WAILA: whose items it is charging and how many, or the hint to sneak-right-click; how full the item in the slot is; its rate and range.

## Tips
- The LuV [Ember Charger](/pages/embers/ember-charger.html) and its cartridges come first; the Mk II charges all of them.
- One cartridge replaces a row of jars in your inventory.
