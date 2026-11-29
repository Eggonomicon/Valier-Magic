---
title: Ember, starlight and EU
ages: [lv, iv, luv, uv, uhv, umv, uxv]
systems: [conversion, power]
---
Valier Magic has two energies of its own, ember and starlight, beside GregTech's EU. This guide shows every block
that turns one into another, the rates, and which route to use.

## The rule: no free loops

Every conversion loses something, and the rates are set so that no loop of blocks makes energy. Convert only when a
machine needs the other energy, and make EU from each energy directly. The defaults are in `config/valiermagic.cfg`;
a server can change them, but the config comments say which values must stay above which.

## The rates

| From | To | Block | Rate | Age |
| --- | --- | --- | --- | --- |
| starlight | ember | [Starfire Hearth](/pages/hybrid/ember-starlight-bridge.html) | 1 starlight to 8 ember | LV |
| ember | starlight | [Ember Prism](/pages/hybrid/ember-starlight-bridge.html) | 32 ember to 1 starlight | LV |
| ember | EU | [Ember Dynamo](/pages/core/ember-eu.html) | 1 ember to 4 EU, 32 V, up to 2 A | LV |
| EU | ember | [Ember Kindler](/pages/core/ember-eu.html) | 8 EU to 1 ember, any voltage, up to 128 EU/t | LV |
| starlight | EU | Starlight Generator Mk I to XIII (Sorcery) | 1 starlight to 64 EU, one amp at its tier | LV to UXV |
| ember | EU | [Ember Turbine](/pages/embers/ember-turbine.html) | 1 ember to 6 EU, IV, up to 2 A | IV |
| ember and starlight | EU | [Starfire Reactor](/pages/embers/starfire-reactor.html) | half the EU paid in each, at 90% efficiency, plus upkeep | UV |
| EU | ember | [Rift Bore](/pages/embers/rift-bore.html) | 7 EU to 1 ember | UMV |
| ember and starlight | EU | [Stellar Hearth](/pages/embers/stellar-hearth.html) | half the EU paid in each, at 80% efficiency, plus upkeep | UXV |

Config keys: `embers.bridge.emberPerStarlight` and `emberPerStarlightOut`; `embers.energy.euPerEmber`,
`euPerEmberIn`, `dynamoVolts`, `dynamoAmps` and `kindlerEuPerTick`; `sorcery.generator.euPerStarlight`;
`embers.iv.turbineEuPerEmber`; `embers.uv.reactor*`; `embers.umv.riftEuPerEmber`; `embers.uxv.hearth*`.

## Why each route loses

- **Starlight into EU:** a generator pays 64 EU a starlight. Through the Hearth and a Dynamo it is 8 ember, worth only
  32 EU. Burn starlight in a generator for power; use the Hearth only when you need ember.
- **Ember into EU:** a Dynamo pays 128 EU for 32 ember. Through the Prism and a generator the same 32 ember make one
  starlight, worth 64 EU. Use the Prism only when a machine needs starlight.
- **EU into ember and back:** the Kindler takes 8 EU for an ember; the Dynamo gives 4 back, the Turbine 6. The Rift
  Bore asks 7 EU an ember, still more than the Turbine returns. Ember from EU is for running ember machines on GT
  power, never for making power.
- **The fusion blocks** (Starfire Reactor, Stellar Hearth) are never cheaper than a Dynamo and a generator together:
  each EU costs half its worth in ember at the Dynamo's rate and half in starlight at the generator's, divided by their
  efficiency, plus a containment upkeep each tick they send. Their point is one big block at UV or UXV voltage.

## Step by step: the first conversions (LV)

1. **Ember for GT machines:** put an [Ember Dynamo](/pages/core/ember-eu.html) next to a cable, aim an emitter at it
   or put a receptor on it. At its full 2 amps of LV it burns 16 ember a tick, the bursts of eight emitters.
2. **GT power for ember machines:** put an Ember Kindler on a cable of any voltage and an emitter on the Kindler.
   It turns up to 128 EU a tick into ember on the spot.
3. **Starlight for ember machines:** put a Starfire Hearth beside a starlight store (a Luminous Table, a collector, an
   Ember Prism). It pulls starlight, makes 8 ember from each, and an emitter on it sends the ember on.
4. **Ember for starlight machines:** put a receptor on an Ember Prism. Every 32 ember become a starlight, which it
   pushes into starlight stores beside it (a generator, an altar) and which the Socketing Table and Sorcery machines
   pull from it.

## Starlight as coolant

Two late ember sources burn starlight as coolant rather than converting it:

- The [Dawn Reactor](/pages/embers/dawn-reactor.html) (LuV) gives a quarter more ember than an Activator for the same
  crystals, and takes 60 starlight for each Ember Crystal. The extra is about 10 ember a starlight, and only as much as
  the fuel allows, so feeding it from an Ember Prism never pays.
- The [Dawn Reactor Mk II](/pages/embers/dawn-reactor-mk2.html) (UHV) takes one starlight for every 256 ember it makes
  from Wildfire Cores and crystal clusters.

## The big blocks, in numbers

| Block | Output | Each amp costs | Upkeep each tick it sends |
| --- | --- | --- | --- |
| Ember Turbine (IV) | up to 2 A of 8,192 V | about 1,365 ember | none |
| Starfire Reactor (UV) | up to 2 A of 524,288 V | about 72,800 ember and 4,550 starlight | 2,048 ember, 128 starlight |
| Stellar Hearth (UXV) | 1 A of 536,870,912 V | 83,886,080 ember and 5,242,880 starlight | 1,048,576 ember, 65,536 starlight |

The reactor and the Hearth send only whole amps they can pay for, so they simply stop when either energy runs out:
there is no meltdown.

## Tips

- WAILA on any of these blocks shows what it holds and what it is sending.
- To carry ember further, use [Ember Relays](/pages/embers/ember-relays.html) (HV), and from UIV the
  [Ember Lattice](/pages/embers/ember-lattice.html), which needs no beam and loses 2% on the way.
- How to wire the EU side safely: see [Linking to GT power](/guides/eu-links.html).
