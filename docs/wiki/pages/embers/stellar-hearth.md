---
title: Stellar Hearth
school: embers
ages: [uxv]
systems: [conversion, power, multiblocks, starlight]
items: [valiermagic:stellar_hearth, valiermagic:stellar_heart]
shots: [wiki-block-stellar_hearth.png, wiki-item-stellar_heart_0.png, wiki-codex-page-embers.stellar_hearth.png]
codex: embers.stellar_hearth
quests: [embers.uxv.stellar_hearth]
---
A UXV 3x3 of both arts that fuses ember and starlight into GregTech power: at most one amp of UXV
(536,870,912 EU/t), and never at a better rate than the Ember Dynamo and the Starlight Generator.

## How to build it
A UXV assembler makes it round a UXV hull, two [Starfire Reactors](/pages/embers/starfire-reactor.html) and four
Stellar Hearts, with Starmatter Eventide and star matter plates. Starmatter Eventide (Eventide and raw star matter) is
fused in GTNH's Plasma Forge from Forge of the Gods materials.

Place it where the eight blocks round it are free: it builds its own edges. Breaking any block breaks the whole.

## How to use it
1. Bring ember to any of its blocks: receptors or emitters, bursts linked to it, or an
   [Eternal Forge](/pages/embers/eternal-forge.html) against it.
2. Bring starlight: push it into any block, or put starlight stores against its outer faces, above it or below it.
3. Connect a UXV cable, a GT machine or a Valier Grid Plug to the top or the bottom of the centre block. Power leaves
   only there.
4. It saves both energies until it can pay for a whole amp, then sends it.

## Energy and limits
| What | Value | Config (`embers.uxv`) |
| --- | --- | --- |
| Most it sends | 1 amp of UXV a tick | `hearthAmps` (1 to 4) |
| Share of each EU paid in ember | half; the rest in starlight | `hearthEmberShare` |
| Efficiency | 80% | `hearthEfficiency` (never above 1) |
| One amp costs | 83,886,080 ember and 5,242,880 starlight | |
| Upkeep, each tick it sends | 1,048,576 ember and 65,536 starlight | `hearthUpkeepEmber`, `hearthUpkeepStarlight` |
| It holds | 200,000,000 ember, 12,000,000 starlight | `hearthEmberCapacity`, `hearthStarlightCapacity` |

An amp's price is half its EU at the Ember Dynamo's 4 EU an ember (`embers.energy` `euPerEmber`) and half at the
Starlight Generator's 64 EU a starlight (`sorcery.generator` `euPerStarlight`), divided by the 80% efficiency. With upkeep a sent
amp costs 84,934,656 ember and 5,308,416 starlight.

## Automation
- Ember and starlight go in on all nine blocks; neither comes back out. It has no item slots.
- When either energy runs short it simply stops. Nothing explodes.
- It polls the starlight stores round it once a second while it waits, and sleeps otherwise.
- WAILA: "Sending 1.00 A of 536870912 V...", or why it waits: short of ember, short of starlight, or "nothing on its
  top or bottom takes the power"; and the price of an amp. Sneak for the upkeep and efficiency, the starlight stores
  round it and the EU sent so far.

## Tips
- An Eternal Forge makes 1,048,576 ember a tick, so on its own it pays for one amp every 81 ticks. Running the hearth
  flat out takes far more ember than one forge makes.
- GregTech's own UXV generators give more power. Build the hearth to turn spare ember and starlight into EU, not as
  your main source.
- See [Ember, starlight and EU](/guides/ember-starlight-eu.html) for every conversion route.
