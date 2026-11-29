---
title: Ember Dynamo and Ember Kindler
school: core
ages: [lv]
systems: [conversion, eu-links, power]
items: [valiermagic:ember_dynamo, valiermagic:ember_kindler]
shots: [wiki-block-ember_dynamo.png, wiki-block-ember_kindler.png, wiki-codex-page-embers.dynamo.png, wiki-codex-page-embers.kindler.png]
codex: embers.dynamo
quests: [embers.lv.dynamo]
---
The Ember Dynamo turns ember into GregTech EU; the Ember Kindler turns EU back into ember at a loss. Together they link an ember network to GT power.

## How to build it
- **Ember Dynamo**: an LV hull, an Ember Receptor, 2 LV motors, 4 bronze plates and a tin cable (by hand or in an LV assembler).
- **Ember Kindler**: an LV hull, an Ember Emitter, 2 LV circuits, 4 bronze plates and a tin cable (by hand or in an LV assembler).

## How to use it
**Dynamo**
1. Feed it ember: a receptor on it, or aim an emitter straight at it.
2. Put a GT cable, a GT machine or a Valier Grid Plug next to it. It outputs on every side.

**Kindler**
1. Connect a GT cable or machine (or a Grid Point) to it. It takes power on every side, at any voltage.
2. Put an emitter on it to send the ember on, or fill a [Mantle Jar](/pages/embers/mantle-jar.html) from it.

## Energy and limits
| | Ember Dynamo | Ember Kindler |
| --- | --- | --- |
| Rate | 1 ember = 4 EU (`embers.energy.euPerEmber`) | 8 EU = 1 ember (`embers.energy.euPerEmberIn`) |
| Power | 32 V (`dynamoVolts`), up to 2 A (`dynamoAmps`) | up to 128 EU a tick (`kindlerEuPerTick`) |
| Most ember a tick | 16 used | 16 made |
| Holds | 8,000 ember | 8,000 ember |

- A loop through both loses half, so they move power between the arts; they never make it.
- One starlight through a [Starfire Hearth](/pages/hybrid/ember-starlight-bridge.html) gives 8 ember, which is 32 EU here.
- The Dynamo sleeps without ember and looks again every second when nothing takes its power.

## Automation
WAILA shows "Sending 64 EU/t (32 V, up to 2 A)" on a Dynamo, "Taking ... EU/t (up to 128 EU/t)" on a Kindler, and the total EU when sneaking.

## Later EU links
- [Ember Turbine](/pages/embers/ember-turbine.html) (IV): 6 EU an ember at IV.
- [Starfire Reactor](/pages/embers/starfire-reactor.html) (UV) and [Stellar Hearth](/pages/embers/stellar-hearth.html) (UXV): ember and starlight together into EU.
- The [Rift Bore](/pages/embers/rift-bore.html) (UMV) spends 7 EU for each ember it digs, more than any turbine gives back.
- The guides [Ember, starlight and EU](/guides/ember-starlight-eu.html) and [EU links](/guides/eu-links.html) compare them all.

## Tips
- A Dynamo on an LV line is a quiet use for spare Ember Crystals: one Crystal is 9,600 EU.
- A Kindler lets a GT base run Ember machines without a Bore: 128 EU a tick keeps 320 ember a second flowing.
