---
title: Ember Activator
school: embers
ages: [steam]
systems: [ember-sources]
items: [valiermagic:ember_activator]
shots: [wiki-block-ember_activator.png, wiki-codex-page-embers.activator.png]
codex: embers.activator
quests: [embers.activator]
---
The Ember Activator burns Ember Shards and Crystals into usable ember, held in the copper cage on top.

## How to build it
Copper plates around a hard hammer, with iron plates and a furnace below; or an LV assembler (5 copper plates, a furnace, 2 iron plates). It is two blocks tall: place it and the top appears above, so that space must be free.

## How to use it
1. Put Ember Shards or Crystals into the bottom block, by hand, hopper or pipe.
2. Every 2 seconds one item burns into ember in the top, if the top has room for all of it.
3. Put an [Ember Emitter](/pages/embers/ember-transport.html) on the top to send the ember on, or fill a [Mantle Jar](/pages/embers/mantle-jar.html) from it.

## Energy and limits
| Fuel | Ember |
| --- | --- |
| Ember Shard | 400 (`embers.ember.shardEmber`) |
| Ember Crystal | 2,400 (`embers.ember.crystalEmber`) |
| Wildfire Core (EV) | 14,000 (`embers.ev.wildfireEmber`) |
| Void Ember Cell (UMV) | 16,000 (`embers.umv.voidCellEmber`) |

- The top holds 16,000 ember (`embers.activator.capacity`).
- One item every 40 ticks (`embers.activator.ticksPerItem`): at most 1,200 ember a second from Crystals.
- Ember Grit is not fuel.
- An item only burns when all of its ember fits in the top, so a full top stops the bottom.

## Automation
- Bottom: pipes and hoppers insert on any side; nothing can be pulled back out.
- Top: emitters pull from it; it takes no ember in. A Mantle Jar right-clicked on it fills.
- WAILA shows "Burning Ember Crystal: 50% (+2400 ember)" or "Idle: put Ember Crystals, Shards or Grit in" (Grit is named there but is refused); sneak for the count burnt. The ember line on the top shows what it holds.

## Tips
- Put a [Copper Cell](/pages/embers/ember-storage.html) between the Activator and your machines so a load of Crystals keeps working while you are away.
- Burning 10,000 ember in one Activator unlocks the "An Ember Hoard" research.
- Later sources that skip the Activator: the [Starfire Hearth](/pages/hybrid/ember-starlight-bridge.html) (starlight to ember) and the [Ember Kindler](/pages/core/ember-eu.html) (EU to ember).
