---
title: Your first ember
ages: [steam]
systems: [ember-sources, ember-transport, ember-storage, metalwork]
---
From nothing to a working ember network in the Steam Age: an Ember Bore digging crystals, an Activator turning them
into ember, emitters beaming it to a Melter, a Stamper and a Mixer, and your first Dawnstone.

## What you need

- Copper, iron and lead plates, a GregTech hammer, a furnace and coal.
- Clay and sand, a compass, redstone, a bucket, a block of copper and a block of iron.
- A spot at **Y 7 or below**. The Bore digs nothing higher up.

Most of these machines can also be made in an LV assembler once you have one; NEI shows both recipes.

## 1. Make Caminite

1. Mix 4 clay balls and a sand (shapeless) into 4 Caminite Blend.
2. Fire the blend in a furnace into Caminite Brick, and set 4 bricks into a block of Caminite Bricks.
3. Lay 4 blend in a square for a Raw Caminite Plate and fire it into a Caminite Plate. Emitters, receptors and the
   Melter need plates.

See [Caminite](/pages/embers/caminite.html).

## 2. Find a good spot

1. Make an Atmospheric Gauge: copper and iron plates around redstone dust.
2. Ember density differs from place to place and drifts slowly. Use the Gauge where you stand and pick a high reading.
3. Dig down to Y 7 or below there and clear a 3x3 room: the Bore is three blocks by three.

## 3. Build the Ember Bore

1. Make a Mechanical Core: 4 iron plates and a lead plate around a compass.
2. Make the Ember Bore: 4 Caminite Bricks, a copper plate, the Mechanical Core and 3 iron plates.
3. Place it and give it furnace fuel by hand, hopper or pipe. One coal lasts about 533 ticks.
4. Every 10 seconds it tries a dig, with the ember density as its chance. A dig gives an Ember Shard (60%), an Ember
   Crystal (20%) or Ember Grit (20%). Take them out of any side with a hopper or pipe.

See [Ember Bore](/pages/embers/ember-bore.html). The first digs of a Bore you placed light its research in the
Codex.

## 4. Turn crystals into ember

1. Make an Ember Activator: 5 copper plates, 2 iron plates and a furnace, with a GregTech hammer in the grid.
2. Feed Shards and Crystals into its bottom block (a hopper or pipe straight from the Bore works).
3. Every 2 seconds it burns one into ember in the copper cage on top: **400** ember from a Shard, **2,400** from a
   Crystal. The top holds 16,000.
4. Keep a stack of Ember Crystals aside: tempering tools takes them later. Grit holds no ember.

See [Ember Activator](/pages/embers/ember-activator.html).

## 5. Move ember with emitters and receptors

1. Make a Tinker's Hammer (iron plates, a lead ingot and sticks), 4 Ember Emitters (copper rods, iron plates and a
   Caminite Plate) and 4 Ember Receptors (iron and copper plates and a Caminite Plate).
2. Put an emitter on the block that holds ember (the Activator's top) and a receptor on the machine that needs it.
3. Right-click the **receptor** with the Tinker's Hammer first, then the **emitter**. A link reaches 32 blocks.
4. Give the emitter a redstone signal. It fires a burst of **40 ember once a second** while powered, and pulls 10
   ember from the block behind it every 5 ticks.

See [Ember transport](/pages/embers/ember-transport.html).

## 6. Store it

A Copper Cell (4 Caminite Bricks, 4 iron plates and a block of copper) holds **24,000** ember and takes it in and gives
it out on every side. Put one between the Activator and your machines so one load of crystals keeps them busy. A
broken cell keeps its ember. See [Ember storage](/pages/embers/ember-storage.html).

## 7. Melt and stamp metal

1. **Melter:** put a receptor on its bottom block and ores, ingots, dusts or plates into its top. Each item takes
   400 ember (2 a tick); an ore gives **288 mB** of GregTech's own molten metal, as much as a Steam Macerator's two
   crushed ores. Pipe the metal out of the top. Aluminium won't melt: it needs the blast furnace. One emitter
   (40 ember a second) keeps one Melter running.
2. **Stamper:** place it two blocks above a Stamp Base, with one block of air between, and a Bin under the base. Fire
   Caminite Blend shapes into stamps, put a stamp in the Stamper, give it ember and pipe molten metal into the base.
   A bar takes 144 mB, a plate 216 mB, and each press 160 ember.

See [Melter](/pages/embers/melter.html) and [Stamper](/pages/embers/stamper.html).

## 8. Make Dawnstone

1. Make a Mixer Centrifuge: 7 iron plates, a copper plate and a Mechanical Core.
2. Pipe molten copper into one side of its bottom block and molten gold into another; each side is its own tank.
3. Give the top 4 ember a tick (two emitters) and pump molten Dawnstone out of the top.
4. Stamp it into ingots with the Bar Stamp or plates with the Plate Stamp.

Dawnstone is a real GregTech material, and in the Steam Age only the Mixer makes it. See
[Mixer Centrifuge](/pages/embers/mixer-centrifuge.html).

## What next

- **The Dawnstone Anvil** (3 Dawnstone plates, 3 Caminite Bricks and a GT hammer) turns tools into socket hosts and
  assembles forged tools: see [Socketing](/guides/socketing.html) and
  [Forged tools](/guides/forged-tools-to-unbreakable.html).
- **Small Ruins and Ancient Golems** give Archaic Bricks and the Ancient Motive Core that teaches a tool to take heat:
  see [Archaic ruins](/pages/embers/archaic-ruins.html).
- **At LV,** the [Ember Dynamo](/pages/core/ember-eu.html) turns ember into EU and the
  [Starfire Hearth](/pages/hybrid/ember-starlight-bridge.html) turns starlight into ember: see
  [Ember, starlight and EU](/guides/ember-starlight-eu.html) and [Your first starlight](/guides/first-starlight.html).

## Tips

- Look at any machine with WAILA to see the ember it holds and what it is waiting for.
- A Bore at a poor spot wastes fuel. Move it rather than adding fuel.
- Emitters only fire with a redstone signal: a lever or a redstone torch next to them is enough.
