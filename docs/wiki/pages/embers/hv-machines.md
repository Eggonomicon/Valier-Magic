---
title: HV Machines
school: embers
ages: [hv, ev]
systems: [metalwork, ember-storage]
items: [valiermagic:heat_coil, valiermagic:geo_separator, valiermagic:ember_siphon, valiermagic:combustion_chamber, valiermagic:catalytic_plug]
shots: [wiki-block-heat_coil.png, wiki-block-geo_separator.png, wiki-block-ember_siphon.png, wiki-block-combustion_chamber.png, wiki-block-catalytic_plug.png, wiki-codex-page-embers.heat_coil.png, wiki-codex-page-embers.geo_separator.png, wiki-codex-page-embers.siphon.png, wiki-codex-page-embers.accelerators.png]
codex: embers.heat_coil
---
The Heat Coil smelts with ember, the Geologic Separator catches ore byproducts from a Melter, and the Ember Siphon fills Mantle Jars. At EV, accelerators make these and other Embers machines faster.

## Heat Coil
Smelts anything a furnace smelts, with ember instead of fuel: one item every 2 s (`embers.hv.heatCoilTime`, 40 ticks) for 20 ember (`embers.hv.heatCoilEmber`), 10 ember a second while it works. It holds 8,000 (`embers.hv.heatCoilCapacity`). It is no faster than a GregTech HV furnace; what it saves is the power line.
1. Put an Ember Receptor on any face and aim an emitter at it.
2. Right-click with smeltable items; take the output with an empty hand.

Pipes put items in on any side and take only the output. WAILA: "Smelting into X: NN%" or "Idle: put something smeltable in"; sneaking adds the count smelted.

## Geologic Separator
Place it against one of the four sides of a [Melter](/pages/embers/melter.html)'s top block. Each time that Melter melts a GregTech ore, it catches 16 mB (`embers.hv.separatorAmount`) of the first of GregTech's byproducts for that ore that has a molten form. It needs no ember.
- It holds 1,000 mB (`embers.hv.separatorTank`). One separator per Melter. A byproduct that doesn't fit (tank full, or another fluid in it) is lost, so drain it.
- It never takes fluid in; pipes drain it from any side.
- WAILA shows its tank; sneaking adds the byproducts caught.

## Ember Siphon
Draws ember from the blocks around it that give ember on that side (Copper Cells, Activators, a Starfire Hearth, Crystal Cells) into the ember item in its slot: a Mantle Jar, an Ember Cartridge or a tool that runs on ember. Up to 200 ember a second (`embers.hv.siphonRate`).
- Right-click with the item to put it in; an empty hand takes it out.
- Pipes put items in on any side and take an item out only when it is full.
- WAILA: "Filling the item: N / N ember" or "Idle: put a Mantle Jar or other ember item in".

At LuV the [Ember Charger](/pages/embers/ember-charger.html) fills four items fifty times faster.

## Accelerators (EV)
A Combustion Chamber or a Catalytic Plug set against an Embers machine makes it work faster while it works: the Melter (its bottom), the Stamper, the Mixer (its bottom), the Heat Coil, the [Ember Injector](/pages/embers/crystal-cell.html) and the [Exchange Tablet](/pages/embers/alchemy.html). The ember per item stays the same; it only goes in faster. They burn nothing while the machine is idle.

| Block | Burns | Speed |
| --- | --- | --- |
| Combustion Chamber | any furnace fuel without a container (no lava buckets); one coal is 20 s of machine work | x1.5 (`embers.ev.combustionSpeed`) |
| Catalytic Plug | redstone 10 s, sulfur 15 s, glowstone 30 s, blaze powder 40 s | x1.5 (`embers.ev.catalyticSpeed`) |

- Only the best of each kind on a machine counts; both kinds together give at most x2 (`embers.ev.acceleratorCap`).
- The chamber leaves GregTech Ash, one per two coal (`embers.ev.ashPerBurn`), in its ash slot for pipes; a full slot loses the rest. [Aspect Ash](/pages/embers/alchemy.html) is made from it.
- WAILA: "Speed xN for about N s of machine work" or what it lacks; sneaking adds the work it sped up.
