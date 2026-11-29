---
title: Ember Bore
school: embers
ages: [steam]
systems: [ember-sources, multiblocks]
items: [valiermagic:ember_bore, valiermagic:mech_core, valiermagic:shard_ember, valiermagic:crystal_ember, valiermagic:dust_ember]
shots: [wiki-block-ember_bore.png, wiki-block-mech_core.png, wiki-item-shard_ember_0.png, wiki-item-crystal_ember_0.png, wiki-codex-page-embers.bore.png]
codex: embers.bore
quests: [embers.first_bore, embers.ember_crystals]
---
The Ember Bore burns furnace fuel and digs Ember Shards and Crystals out of the deep stone: your first source of ember.

## How to build it
Craft the Mechanical Core first (iron plates, a lead plate and a compass), then the Bore from Caminite Bricks, a copper plate, iron plates and the core. Both can also be made in an LV assembler.

The Bore is a 3x3 machine. When you place it, it fills the eight blocks around it with its own edge blocks, so those must be free. Breaking any part removes the whole Bore.

## How to use it
1. Dig down to Y 7 or lower. The Bore does nothing higher up.
2. Check the spot with an [Atmospheric Gauge](/pages/embers/ember-storage.html): the higher the density, the more digs succeed.
3. Place the Bore and put any furnace fuel in it.
4. Take out what it digs, by hand or with a hopper or pipe.

Every 10 seconds it tries one dig; the chance it succeeds is the ember density at that spot. A successful dig gives one piece, by weight: Ember Shard 60, Ember Crystal 20, Ember Grit 20.

| Piece | Ember in an [Activator](/pages/embers/ember-activator.html) |
| --- | --- |
| Ember Shard | 400 |
| Ember Crystal | 2,400 |
| Ember Grit | none (it is not Activator fuel) |

Keep some Crystals: tempering hosts at the [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html) and the Inferno Forge uses them.

## Energy and limits
- Fuel: 3 burn ticks a tick (`embers.bore.fuelPerTick`), so one coal (1,600) lasts about 533 ticks, under three dig tries.
- Dig every 200 ticks (`embers.bore.digTicks`), only at Y 7 or below (`embers.bore.maxY`).
- Weights: `embers.bore.weightShard` 60, `weightCrystal` 20, `weightGrit` 20.
- Ember density drifts slowly over days, so a good spot does not stay good forever.

## Automation
Eight output slots and one fuel slot. Hoppers and pipes on any side can put fuel in and take the dug items out. A pipe straight into an Activator's bottom makes a hands-off ember source.

WAILA shows whether it is digging and the density there, fuel time left, or "Too high: the Bore digs only at Y 7 or below". Sneak to see how many digs and items it has made.

## Tips
- At 50% density, one dig try is worth about 360 ember on average, so a coal brings in close to 1,000 ember.
- Ember Grit has no use yet; void it or store it.
- A Flat Stamp at the [Stamper](/pages/embers/stamper.html) splits an Ember Crystal into 6 Ember Shards.
- Later the Rift Bore (UMV) digs ember for EU: see [Rift Bore](/pages/embers/rift-bore.html).
