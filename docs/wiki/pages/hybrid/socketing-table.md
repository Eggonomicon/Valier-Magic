---
title: Socketing Table
school: hybrid
ages: [lv]
systems: [sockets]
items: [valiermagic:socketing_table]
shots: [wiki-block-socketing_table.png, wiki-codex-page-confluence.socketing_table.png]
codex: confluence.socketing_table
quests: [embers.lv.socketing_table]
---
The Socketing Table puts socketables above Steam tier into hosts, raises sockets with Socket Frames, and takes socketed items out, for ember and starlight. It works socket tiers up to EV.

## How to build it
An LV hull, 2 Dawnstone plates, a Rock Crystal and 2 LV circuits (by hand with steel plates and a wrench, or in an LV assembler).

## How to use it
1. Feed it ember: a receptor on it, linked to an emitter.
2. Give it starlight: place it next to a starlight store (a Luminous Crafting Table, an [Ember Prism](/pages/hybrid/ember-starlight-bridge.html)). It pulls what a job needs.
3. Put the host in (a prepared tool, weapon or armour piece), then a socketable or a Socket Frame.
4. Take the finished host out.

A **socketable** (augment, rune, gem, Kindled Crystal) goes into a free socket of its tier or higher, the lowest that fits. A **Socket Frame** raises the host's lowest open socket below the frame's tier to that tier, a free one first (see [Socket Frames](/pages/core/socket-frames.html)).

**Take an item out**: give the table a redstone signal. It takes the host's last socketed item out instead, grade and stats kept.

**Tune a socketable**: put a lone socketable (not in a host) in the host slot by hand, and a frame one tier above it: the socketable rises to the frame's tier, grade and crystal stats kept.

## Energy and limits
| Job | Ember | Starlight |
| --- | --- | --- |
| Socket an item of tier T | 200 x 1.6^T (`embers.sockets.socketEmber`) | 10 x 1.6^T (`embers.sockets.socketStarlight`) |
| Raise a socket, or tune, to tier T | twice that | twice that |
| Take out an item of tier T | half that | half that |

LV 320 and 16, MV 512 and 26, HV 819 and 41, EV 1,311 and 66 (rounded). The table holds 8,000 ember and 400 starlight.

**Above EV**, the table refuses the job and WAILA says "Above tier 4: needs a Celestial Socketing Altar". IV and up are socketed, raised and taken out only at the [Celestial Socketing Altar](/pages/hybrid/celestial-socketing-altar.html). Steam-tier socketables work here too (200 ember, 10 starlight), or for free in the crafting grid.

## Automation
Pipes put hosts into the host slot and socketables and frames into the second slot, and take the finished host and removed items out. It works only when something changes and sleeps otherwise. WAILA shows the next job and its cost ("Next: socket Rune of Haste (LV) (tier 1)"), what it is waiting for, "Redstone on: takes the last gem out", and the host's level, heat and sockets.

## Tips
- Without the Sorcery art, an Ember Prism next to the table supplies its starlight from ember.
- A redstone lever on the table is the easy way to swap a host's last socketable.
- More in the [Socketing guide](/guides/socketing.html).
