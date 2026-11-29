---
title: Ember Singularity
school: embers
ages: [uhv]
systems: [ember-storage, ember-transport, multiblocks]
items: [valiermagic:ember_singularity]
shots: [wiki-block-ember_singularity.png, wiki-codex-page-embers.ember_singularity.png]
codex: embers.ember_singularity
quests: [embers.uhv.ember_singularity]
---
Sixteen Crystal Cells pressed into one 3x3 store of a billion ember.

## How to build it
A UHV assembler makes it (120 s at 1,966,080 EU/t): a UHV hull, 16 [Crystal Cells](/pages/embers/crystal-cell.html), 8 Cosmic Sunsteel plates, 8 cosmic neutronium plates and 4 UHV circuits. While Cosmic Sunsteel isn't in the pack, cosmic neutronium (then neutronium) plates take its place.

Place the centre with a free ring of eight blocks around it; it builds its edges. Breaking any part breaks the whole, and the item keeps the ember it held.

## How to use it
Treat it as one very large cell:
- Receptors on any block push ember in; emitters on any block pull it out.
- Bursts from relays and emitters aimed at it land in it.
- To make it send bursts itself, link it to a target with the Tinker's Hammer, as you link an emitter ([ember transport](/pages/embers/ember-transport.html)), then give the centre or any edge a redstone signal. It sends one burst a second while the target wants ember.

## Energy and limits
- It holds 1,000,000,000 ember (`embers.uhv` `singularityCapacity`).
- At most 1,310,720 ember a second goes in, and as much comes out, whatever the way (`singularityRate`).
- Its own bursts carry up to 655,360 ember, a UHV relay burst, once a second (`singularityBurst`).
- It is built from 16 Crystal Cells (`singularityCells`).
- It does no work while it waits, so an idle Singularity costs nothing.

## Automation
- Every edge hands ember, bursts, links and WAILA to the centre.
- A [Dawn Reactor Mk II](/pages/embers/dawn-reactor-mk2.html) set on top of it pushes its ember straight in.
- WAILA: its throughput and its link target, or that the link waits for redstone. Sneak for this second's ember in and out, the bursts sent, and a hint when nothing is linked.

## Tips
- The limit is per second for all inputs together: more receptors won't fill it faster than 1,310,720 a second.
- To move it, just break it: the ember goes with the item and comes back when you place it.
