---
title: Starfire Reactor
school: embers
ages: [uv]
systems: [conversion, power, multiblocks, eu-links]
items: [valiermagic:starfire_reactor, valiermagic:starfire_core]
shots: [wiki-block-starfire_reactor.png, wiki-item-starfire_core_0.png, wiki-codex-page-embers.starfire_reactor.png]
codex: embers.starfire_reactor
quests: [embers.uv.starfire_reactor]
---
The Starfire Reactor fuses ember and starlight into GregTech power at UV (524,288 V), up to 2 amps a tick.

## How to build it
Both parts come from a UV assembler at 491,520 EU/t:
- Starfire Core (40 s): 4 Eventide plates, 2 UV circuits, a UV Emitter, 8 Ember Crystals, 4 aquamarine.
- Starfire Reactor (60 s): a UV hull, a UV Field Generator, 2 Starfire Cores, an Ember Prism, 8 Eventide plates, 8 neutronium plates, 4 UV circuits.

It is a 3x3 ring. Place the centre with room for the eight edges around it; it raises them itself. Breaking any part breaks the whole reactor.

## How to use it
1. Bring ember into any part of the ring: receptors, emitters, or bursts aimed at it.
2. Bring starlight into any part: push it in (an Ember Prism or any starlight store), or set a starlight store against the ring's outer faces, above or below it, and the reactor pulls from it.
3. Put a UV cable, a UV machine or a Valier Grid Plug on the **top or bottom of the centre**. Power leaves only there.

It sends only whole amps it has both energies for. When either runs out it simply stops: there is no meltdown.

## Energy and limits
- One amp (524,288 EU) costs about 72,818 ember and 4,551 starlight. Half the EU is paid in ember at the Ember Dynamo's rate (4 EU an ember), half in starlight at the Starlight Generator's (64 EU a starlight), at 90% efficiency (`embers.uv` `reactorEmberShare`, `reactorEfficiency`).
- While it sends, the containment burns 2,048 ember and 128 starlight more each tick (`reactorUpkeepEmber`, `reactorUpkeepStarlight`).
- At 2 amps (`reactorAmps`) it sends 1,048,576 EU/t for about 147,700 ember and 9,230 starlight a tick.
- It holds 8,000,000 ember and 500,000 starlight.
- It is never cheaper than the Dynamo and the Generator together; what it gives you is UV power from one block.

## Automation
- Every edge hands ember and starlight to the centre. A block changing next to the ring makes it look for starlight stores again.
- WAILA: amps, volts and EU/t sent, or why it stopped (short of ember, short of starlight, nothing above or below takes the power); what an amp costs; starlight held. Sneak for the upkeep and efficiency, the starlight stores it touches and the EU sent in total.
- It works every tick only while sending; short of starlight it checks its stores once a second, otherwise it sleeps.

## Tips
- Feed ember from a big store, a [Crystal Cell](/pages/embers/crystal-cell.html) or later an [Ember Singularity](/pages/embers/ember-singularity.html).
- The other routes between ember, starlight and EU: [the conversion guide](/guides/ember-starlight-eu.html).
