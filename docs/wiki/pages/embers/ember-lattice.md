---
title: Ember Lattice
school: embers
ages: [uiv]
systems: [ember-transport, ember-storage]
items: [valiermagic:lattice_node, valiermagic:lattice_tuner, valiermagic:lattice_shard]
shots: [wiki-block-lattice_node.png, wiki-item-lattice_tuner_0.png, wiki-codex-page-embers.ember_lattice.png]
codex: embers.ember_lattice
quests: [embers.uiv.lattice_node]
---
Wireless ember at UIV: Lattice Nodes put ember into a pool you share with your GregTech team, and take it out again
anywhere, in any dimension, as GT's wireless EU does for power.

## How to build it
All three parts come from a UIV assembler. Make Lattice Shards first (Ember Crystals and Eyes of Ender); the node
needs four of them and a [Crystal Cell](/pages/embers/crystal-cell.html), the Lattice Tuner one shard and an
Atmospheric Gauge.

## How to use it
1. Place a Lattice Node. It belongs to you, and the pool it uses is your GT team leader's (your own if you have no
   team).
2. A new node puts ember in. Feed it as you would any ember store: a receptor on it, or bursts from a relay, a
   [Heart of the Forge](/pages/embers/heart-of-the-forge.html) or a Singularity linked to it.
3. Where you need the ember, place a second node and sneak-right-click it with an empty hand (or sneak-use the
   Tuner on it). It now takes ember out: it pushes into the ember stores and machines on its six sides, and emitters
   on it pull from it.
4. Right-click a node with an empty hand to see its mode and its pool in chat. Right-click the air with the Tuner to
   see your pool from anywhere.

Only the owner, or a player in creative, can switch a node. A node with no owner does nothing; sneak-click it to
claim it.

## Energy and limits
| What | Value | Config (`embers.uiv`) |
| --- | --- | --- |
| Pool, per player or GT team | 16,000,000,000 ember | `latticePoolCapacity` |
| Lost on the way in | 2% | `latticeLoss` |
| Each node, in or out | 10,485,760 ember a second (a UIV relay burst) | `latticeNodeRate` |
| Each node holds on the way | 10,485,760 ember | `latticeNodeBuffer` |
| A taking node with full stores looks again | every 100 ticks | `latticePollTicks` |

The pools are kept in the overworld's save (`data/valiermagic_ember_lattice.dat`), so a node in any dimension reaches
the same pool.

## Automation
- Nodes never load chunks. A node in an unloaded chunk does nothing until it loads, so keep both ends loaded.
- A putting node takes ember from every side. A taking node gives on every side, but never to another node.
- The Lattice Link augment fills the jars you carry from your pool, at most 16,384 ember a second
  (`latticeLinkRate`); see [Augments](/pages/core/augments.html).
- WAILA: "Puts ember into the lattice" or "Takes ember out of the lattice", "Lattice pool: x / y ember", and why it
  waits: the pool is empty, the pool is full, or it moved its share this second. Sneak for the ember moved this second
  and the loss.

## Tips
- Each node has its own 10,485,760-a-second limit. Place more nodes side by side for more throughput.
- An idle node costs nothing: a taking node on an empty pool sleeps until the next deposit anywhere wakes it.
- You can fill a [Transcendent Ember Jar](/pages/embers/endgame-jars.html) by right-clicking a taking node with it.
- The [Chrono Forge](/pages/embers/chrono-forge.html) takes ember from a taking node placed against it.
