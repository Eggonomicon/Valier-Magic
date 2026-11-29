---
title: Ember Charger and Ember Cartridge
school: embers
ages: [luv]
systems: [ember-storage]
items: [valiermagic:ember_charger, valiermagic:ember_cartridge]
shots: [wiki-block-ember_charger.png, wiki-item-ember_cartridge_0.png, wiki-codex-page-embers.ember_charger.png]
codex: embers.ember_charger
quests: [embers.luv.ember_charger]
---
The Ember Charger fills four ember items at once, fifty [Ember Siphons](/pages/embers/hv-machines.html)' worth. The Ember Cartridge holds ten Mantle Jars' worth of ember for your weapons and tools.

## How to build it
Both come from an LuV assembler (30,720 EU/t): the charger (30 s) from an LuV hull, Nano Mainframes, HSS-G and Dawnforged steel plates and an Ember Siphon; the cartridge (20 s) from two [Mantle Jars](/pages/embers/mantle-jar.html), HSS-G and Dawnforged steel plates, a Nano Mainframe and glass.

## How to use it
1. Feed the charger: a receptor or a [Dawn Reactor](/pages/embers/dawn-reactor.html) pushes into it, or set it against an ember store (a cell, an Activator, a Geyser Tap) and it draws from that itself.
2. Right-click with up to four Mantle Jars, Ember Cartridges or ember tools, one per slot.
3. Take them out with an empty hand, or let pipes take them once full.

Carry the cartridge as you would a jar: everything that draws ember from your jars (the Caster Orb, the [Blazing Ray and Cinder Staff](/pages/embers/ember-weapons.html), the [Grandhammer and Tyrfing](/pages/embers/iv-weapons.html) and the augments that spend jar ember) draws from it too. Fill it at a charger or a siphon, or right-click a block that gives ember.

## Energy and limits
- Up to 10,000 ember a second for all four slots together (`embers.luv.chargerRate`), from its own store first, then from the stores beside it. It holds 20,000 itself (`embers.luv.chargerCapacity`). It moves ember and makes none.
- Cartridge: 20,000 ember, `embers.luv.cartridgeJars` (10) x the jar's 2,000 (`embers.sockets.jarCapacity`).

## Automation
- Pipes on any side put only items with room into empty slots, and take only full ones out.
- It takes ember in on every side but gives none out. Chargers don't draw from each other.
- WAILA: "Charging N items (N full): N / N ember" or "Idle: put Mantle Jars or Ember Cartridges in"; sneaking adds its rate and the ember charged so far.

## Tips
- Against a running Dawn Reactor a charger fills an empty cartridge in about two seconds.
- With a cartridge or two on you, the jar weapons last a long fight.
- The [Ember Charger Mk II](/pages/embers/ember-charger-mk2.html) and the Grand Cartridge follow at UV.
