---
title: Dawn Reactor Mk II
school: embers
ages: [uhv]
systems: [ember-sources, starlight, multiblocks]
items: [valiermagic:dawn_reactor_mk2]
shots: [wiki-block-dawn_reactor_mk2.png, wiki-codex-page-embers.dawn_reactor_mk2.png]
codex: embers.dawn_reactor_mk2
quests: [embers.uhv.dawn_reactor_mk2]
---
The last reactor: a 3x3 core that burns Wildfire Cores and Ember Crystal Clusters for ember, cooled by starlight.

## How to build it
A UHV assembler makes it (120 s at 1,966,080 EU/t): a UHV hull, 8 Wildfire Cores, 4 Celestial Cores, 8 Cosmic Sunsteel plates, 4 cosmic neutronium plates and 4 UHV circuits.

Place the centre with room for its eight edges; it builds them. Breaking any part breaks the whole and drops its fuel.

## How to use it
1. Fill its nine fuel slots with Wildfire Cores or Ember Crystal Clusters: right-click any block of it, or pipe into the centre.
2. Give it starlight: a starlight store beside it, which it pulls from, or one that pushes into it.
3. Put an ember store beside any of its blocks: a [Crystal Cell](/pages/embers/crystal-cell.html), or an [Ember Singularity](/pages/embers/ember-singularity.html) under it. Emitters can pull from it too.

Without starlight it stops. It never takes ember in.

## Energy and limits
| Fuel | Ember | Rate | Coolant |
| --- | --- | --- | --- |
| Wildfire Core | 655,360 | 16,384 a tick | 2,560 starlight |
| Ember Crystal Cluster, fresh | 163,840 | 8,192 a tick | 640 starlight |

- A worn cluster gives less, by the share of uses it has left.
- One starlight of coolant for every 256 ember made (`embers.uhv` `emberPerStarlight`).
- It holds 4,000,000 ember (`reactorBuffer`) and 20,000 starlight (`reactorStarlight`).
- It pushes at most 32,768 ember a tick into the stores beside it (`reactorPush`). With its store full and nothing taking ember, it stops.
- Fuel values: `wildfireCoreEmber`, `wildfireCoreRate`, `clusterEmber`, `clusterRate`.

## Automation
- Pipes put fuel into the centre (its top or bottom; the edges ring its sides). Nothing comes out by pipe.
- Every edge takes starlight and hands WAILA to the centre.
- WAILA: burning, idle, stopped for coolant, or stopped full; the fuel burning, its ember left and rate; the coolant ratio; how many ember stores are beside it. Sneak for the ember made in total.
- It works in 10-tick steps while burning and sleeps with no fuel, no coolant or no room; fuel, starlight, a neighbour or ember taken out wakes it.

## Tips
- A Wildfire Core burns for 40 ticks and needs 64 starlight a tick meanwhile: keep a full starlight store beside it, not a trickle.
- On top of a Singularity it never backs up: the reactor pushes at most 655,360 ember a second, and a Singularity takes up to 1,310,720.
- The LuV [Dawn Reactor](/pages/embers/dawn-reactor.html) is the first of the two.
