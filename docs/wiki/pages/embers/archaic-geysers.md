---
title: Archaic Geysers and the Geyser Tap
school: embers
ages: [iv]
systems: [ember-sources, world]
items: [valiermagic:archaic_geyser, valiermagic:geyser_tap]
shots: [wiki-block-archaic_geyser.png, wiki-block-geyser_tap.png, wiki-codex-page-embers.archaic_geysers.png]
codex: embers.archaic_geysers
quests: [embers.iv.geyser_tap]
---
Archaic Geysers are ember vents in the Nether, ringed with archaic bricks by the old smiths. A Geyser Tap set on one draws its ember for you, with no fuel.

## Finding a geyser
- Only in the Nether, on a flat natural floor (netherrack, or any Nether biome's ground: overgrown netherrack, flesh, magma, soul sand) between Y 32 and Y 110 (`embers.iv.geyserMinY`, `embers.iv.geyserMaxY`), the vent in a ring of eight Archaic Bricks.
- One candidate chunk per 6x6-chunk region (`embers.iv.geyserRegionChunks`), and half of those get a geyser (`embers.iv.geyserChance` 0.5): at most about one per 72 Nether chunks.
- They appear in new chunks and, by retro-gen, in old ones, but never in or near claims, player blocks or places players have spent time.
- A geyser does nothing on its own; untapped it puffs embers. It is hard to break, and breaking it spends it: it drops nothing.

## How to use it
1. Craft a Geyser Tap (an IV hull, an [Ember Siphon](/pages/embers/hv-machines.html), an Ember Emitter, Astralite plates and IV circuits) and set it on top of the geyser.
2. Take the ember from the tap's sides and top: an Ember Siphon, an emitter, an [Ember Charger](/pages/embers/ember-charger.html), anything that pulls ember.
3. Or link it with the Tinker's Hammer (right-click the target to remember it, then the tap): it sends a burst to that target once a second.

## Energy and limits
- A geyser gives 1,200 ember a second (`embers.iv.geyserEmber`) times its strength, 1 to 2 (`embers.iv.geyserMaxStrength`), rolled from the world seed: 1,200 to 2,400.
- The tap holds 24,000 (`embers.iv.tapCapacity`) and sends bursts of up to 2,560 (`embers.iv.tapBurst`) once a second.
- It takes no ember in and gives none down into the geyser.

## Automation
- WAILA on the geyser: "N ember a second to a Geyser Tap on top", and "Tapped" or "Untapped: set a Geyser Tap on it".
- On the tap: "Drawing N ember a second from the geyser" or "No geyser below: set it on an Archaic Geyser", its target; sneaking adds the bursts sent, or "No target: link it with the Tinker's Hammer, or take ember from its sides".
- Away from a geyser, or full with nowhere to send, the tap sleeps.

## Tips
- Link the tap to an [Ember Turbine](/pages/embers/ember-turbine.html) (64,000 store): a geyser makes 360 to 720 EU/t there.
- A burst that doesn't fit its target is lost: a relay holds 640 and a receptor 2,000, both less than a full 2,560 burst. Aim bursts at a turbine, or pull from the tap's sides.
- WAILA tells you a geyser's strength before you carry the tap all the way: it shows its ember a second.
