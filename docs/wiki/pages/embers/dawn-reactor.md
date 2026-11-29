---
title: Dawn Reactor
school: embers
ages: [luv]
systems: [ember-sources, starlight, multiblocks]
items: [valiermagic:dawn_reactor]
shots: [wiki-block-dawn_reactor.png, wiki-codex-page-embers.dawn_reactor.png]
codex: embers.dawn_reactor
quests: [embers.luv.dawn_reactor]
---
The Dawn Reactor burns Ember Crystals hotter than an Activator, in a core kept cool by starlight: a quarter more ember per crystal, and much faster.

## How to build it
On the LuV assembly line (30,720 EU/t, 60 s) from an LuV hull, Nano Mainframes, Dawnforged steel and HSS-G plates, two Ember Activators, four Wildfire Cores, a Starfire Hearth and soldering alloy. Its research comes from scanning a Crystal Cell in a Scanner. Place the centre with a free 3x3 around it: it builds its edges. Breaking any part breaks it all and drops its fuel.

## How to use it
1. Put Ember Crystals in by hand (right-click any part) or by pipe into the centre's top or bottom. Ember Shards and Wildfire Cores burn too.
2. Set a starlight store against any of its nine blocks: an [Ember Prism](/pages/hybrid/ember-starlight-bridge.html) or a Sorcery store. A Sorcery Starlight Collector or Relay within 8 blocks also feeds it.
3. Take the ember: emitters on any of its blocks draw from it, and it pushes into the cells and machines touching it.

## Energy and limits
| Fuel | Ember | Coolant (starlight) |
| --- | --- | --- |
| Ember Shard | 500 | 10 |
| Ember Crystal | 3,000 | 60 |
| Wildfire Core | 17,500 | 350 |

- Each item gives its Activator worth plus a quarter (`embers.luv.reactorBonus` 0.25) and needs 0.025 starlight per ember of its Activator worth (`embers.luv.reactorCoolant`), taken before it burns. Without coolant it waits.
- It makes at most 320 ember a tick (`embers.luv.reactorRate`, 6,400 a second) into a store of 160,000 (`embers.luv.reactorCapacity`), and holds 4,000 coolant (`embers.luv.reactorStarlight`).
- It pushes up to 640 ember a tick (`embers.luv.reactorPush`) into the ember stores touching it, but never into a starlight store (an Ember Prism, or a machine that runs on both energies). It takes no ember in.
- No loop: the extra ember is 10 per starlight, but an Ember Prism needs 1,920 ember to make a crystal's 60 starlight.

## Automation
- Pipes put fuel into the centre; nothing comes out by pipe.
- It sleeps with nothing to burn and nothing to give; fuel, coolant, a new neighbour or an emitter taking ember wake it.
- WAILA, on any of its blocks: "Burning X: N ember to come", "Next: N ember for N starlight", "Waiting for coolant: N starlight from a store beside it" or "Full: emitters and the stores around it must take ember", and the coolant held. Sneaking adds its rates, the count burnt and how many ember and starlight stores touch it.

## Tips
- An [Ember Charger](/pages/embers/ember-charger.html) or a [Crystal Cell](/pages/embers/crystal-cell.html) against it takes its ember as fast as it makes it.
- A Starfire Hearth makes 8 ember per starlight; the reactor's bonus is 10 per starlight, but only as much as the crystals burnt allow.
- The [Dawn Reactor Mk II](/pages/embers/dawn-reactor-mk2.html) follows at UHV.
