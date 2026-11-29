---
title: Linking to GT power
ages: [lv, iv, uv, umv, uxv]
systems: [eu-links, power]
---
How to connect Valier Magic's power blocks to GregTech cables, machines and the Valier Grid: which blocks give or take
EU, at what voltage, on which faces, and how to wire them safely.

## Which blocks touch EU

Every Valier Magic block that makes or takes power is a GregTech energy block. GregTech cables, machines, transformers
and Valier Grid Plugs and Points connect to it as to any GT generator or machine. Valier Magic runs without Valier
Tweaks; the Grid is only one more way to carry the power.

**Blocks that give EU:**

| Block | Age | Voltage | Amps a tick | Where the power comes out |
| --- | --- | --- | --- | --- |
| [Ember Dynamo](/pages/core/ember-eu.html) | LV | 32 V (LV) | up to 2 | every side, into whatever takes it |
| Starlight Generator Mk I to XIII (Sorcery) | LV to UXV | its tier's voltage (Mk I 32 V, Mk II 128 V, ...) | 1 | every side |
| [Ember Turbine](/pages/embers/ember-turbine.html) | IV | 8,192 V (IV) | up to 2 | the bottom of its centre block |
| [Starfire Reactor](/pages/embers/starfire-reactor.html) | UV | 524,288 V (UV) | up to 2 | the top and bottom of its centre block |
| Celestial Engine (Sorcery) | UMV | 33,554,432 V | 1 to each acceptor beside it | every side |
| [Stellar Hearth](/pages/embers/stellar-hearth.html) | UXV | 536,870,912 V (UXV) | 1 | the top and bottom of its centre block |

**Blocks that take EU:**

| Block | Age | Voltage | Most it takes | Where the power goes in |
| --- | --- | --- | --- | --- |
| [Ember Kindler](/pages/core/ember-eu.html) | LV | any | 128 EU a tick | every side |
| [Rift Bore](/pages/embers/rift-bore.html) | UMV | any | 4 amps a tick | any of its nine blocks |

The rates behind these (EU per ember, per starlight) are in [Ember, starlight and EU](/guides/ember-starlight-eu.html).

## Step by step: a generator into a GT network

1. **Check the voltage.** A Valier Magic generator sends at its own voltage, like any GT generator. A machine of a lower
   tier explodes on it, so put a transformer (or a GT battery buffer of the right tier) between them.
2. **Check the cable.** Use a cable rated for that voltage and for the amps: 2 amps for the Dynamo, Turbine and Reactor,
   1 for a Starlight Generator and the Stellar Hearth.
3. **Connect the right face.** The Dynamo and the generators send from every side. The Turbine sends only from the
   bottom of its centre block; the Starfire Reactor and the Stellar Hearth from the top and bottom of theirs.
4. **Feed it.** Ember from emitters, receptors or relays; starlight from a store touching it. The Turbine, the Reactor
   and the Hearth save up and send only whole amps they can pay for.
5. **Look at it with WAILA.** It shows the EU/t sent, the ember and starlight held, and what it is short of.

## Step by step: GT power into ember

1. Put an Ember Kindler on any GT cable. It takes any voltage, so it needs no transformer, and turns up to 128 EU a
   tick into ember (8 EU an ember).
2. Put an emitter on the Kindler and link it to the machine that needs ember.
3. For more, add Kindlers: each takes its own 128 EU a tick.

At UMV the [Rift Bore](/pages/embers/rift-bore.html) is GregTech power into ember at scale: a dig a second brings
10,485,760 ember for 73,400,320 EU (about 3.7 million EU/t). It takes up to 4 amps of any voltage on any of its nine
blocks, so at UHV voltage or above it can keep its full pace; below that it digs less often. A Spacetime Catalyst pays
for 256 digs instead of EU.

## The Valier Grid

- A **Grid Plug** next to a Dynamo, generator, Turbine, Reactor or Hearth (on a face it sends from) takes its power
  into the Grid.
- A **Grid Point** next to an Ember Kindler, a Rift Bore or any GT machine gives it power from the Grid.
- The same voltage rules apply: the Grid carries what the generator sends.

## Config

| Key | Default | What it sets |
| --- | --- | --- |
| `embers.energy.dynamoVolts` | 32 | the Dynamo's voltage (8 to 2,048) |
| `embers.energy.dynamoAmps` | 2 | the Dynamo's most amps a tick |
| `embers.energy.kindlerEuPerTick` | 128 | the most EU a tick a Kindler takes |
| `embers.iv.turbineAmps` | 2 | the Turbine's most amps a tick (1 to 4) |
| `embers.uv.reactorAmps` | 2 | the Starfire Reactor's most amps a tick |
| `embers.uxv.hearthAmps` | 1 | the Stellar Hearth's most amps a tick (1 to 4) |
| `embers.umv.riftAmps` | 4 | the Rift Bore's most amps a tick |

## Tips

- The Dynamo at full output burns 16 ember a tick (2 amps of LV). One emitter's bursts, 40 ember a second, give about
  8 EU/t; relays from HV carry four bursts at a time.
- A Starlight Generator gathers starlight only under the night sky and pays out of its bank by day. Put a battery
  buffer after it if the machines need steady power.
