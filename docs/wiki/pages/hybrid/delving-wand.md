---
title: Delving Wand
school: hybrid
ages: [steam, lv, mv, hv, ev, iv, luv, zpm, uv, uhv, uev, uiv, umv, uxv]
systems: [forged-tools, world]
items: [valiermagic:delving_wand]
shots: [wiki-delving-1-vein.png, wiki-delving-2-large-tunnel.png, wiki-delving-3-stairs-down.png, wiki-delving-4-mining-tunnel.png, wiki-item-delving_wand_3.png, wiki-delving-6-nei-tier-up.png]
---
The Delving Wand (1.6) digs in shapes. Break a block with it and the rest of the shape follows over the next few ticks.

- **Each block** is broken as you would break it, so claims hold.
- **Drops** go into your bag (what doesn't fit lands at your feet), and XP goes to you.
- **The outline** shows every block that will go, faintly through stone and brightly where you can see it.
- **The label** by the hotbar shows the shape, how many blocks will go and the wand's ember.

## Shapes

Sneak and turn the mouse wheel to change the shape. Sneak-use in the air works too.

| Shape | What it takes |
|---|---|
| Single | the block you break |
| Vein | connected blocks of the same kind, diagonals included. GregTech ores go by their metal, other ores by ore name, logs by wood |
| Line | 1 wide, straight into the face you hit |
| Small Tunnel | 1 wide and 2 high, into the face you hit (the block and the one above, or the one below at head height) |
| Large Tunnel | 3x3, into the face you hit |
| Mining Tunnel | the Small Tunnel, plus every ore vein touching its walls |
| Stairs Up / Stairs Down | 1 wide and 3 high, one block up or down each step, the way you face |
| Flat Layer | a square of the layer you hit: 3x3 at Steam, up to 15x15 |

A shape never takes air or fluids, unbreakable blocks, a block holding a machine or chest (GregTech ores are fine), or
a block the wand's tier can't harvest.

## Ember

- **Cost:** the block you break is free; every other block of the shape costs 4 ember.
- **Charge:** the wand holds 1,000 ember at Steam and 500 more each age.
- **Filling:** right-click an ember source with it (a Copper Cell, an Activator ...), as you fill a Mantle Jar. It also
  tops itself up from the Mantle Jars in your bag. When it can't pay for a block, it burns an Ember Shard or Crystal
  from your bag.
- **Empty:** it still digs as a tool of its tier, one block at a time; the shape waits for ember.
- **Creative mode:** costs nothing.

## Tiers

The wand digs as a pickaxe, shovel and axe at once, at the harvest level and speed of a GT tool of its tier's
material: Steam as Bronze, LV as Steel, MV as Stainless Steel, HV as Titanium, then as the age alloys from Sunsteel
(EV) to Confluent Magmatter (UXV). Its head is made of each age's Valier alloy and takes that alloy's colour.

| | Steam | LV | MV | HV | EV | IV | LuV | ZPM | UV | UHV | UEV | UIV | UMV | UXV |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Blocks per use | 16 | 24 | 40 | 64 | 80 | 96 | 128 | 144 | 160 | 192 | 208 | 224 | 240 | 256 |

- **Steam recipe:** Dawnstone plates round an Ember Crystal, on bronze rods.
- **Each age up:** the wand before it, that age's Kindled Core and three of its alloy plates. It keeps its shape and its ember.

## Right-click

Right-click acts on the clicked block and the connected blocks of its kind, up to the use's cap (in Single shape, the
clicked block only). The clicked block is free and every other one costs 4 ember; each is checked against claims.

- **Mature crops:** harvested and replanted.
- **Grass and dirt:** tilled to farmland.
- **Logs:** stripped (Et Futurum).
- **Sneak-use on grass, dirt or mycelium:** dirt path (Et Futurum).

## No sockets

The wand takes no sockets, infusions or augments: its power is its tier. Starbore and Evorsio area mining work through
the tool in your hand, so neither adds to the wand.

## Server settings

Config category `delving`:

- `caps`: blocks per use, by tier.
- `emberPerBlock`, `chargeBase`, `chargePerAge`: ember per block and the wand's charge.
- `blocksPerTick` (16) and `budgetMs` (1 ms a tick for all jobs together): how fast a use is dug.
- `actions`: the right-click actions.
- `enabled`: turns the shapes off.
