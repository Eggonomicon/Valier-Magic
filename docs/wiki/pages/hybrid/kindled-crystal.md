---
title: Kindled Crystal
school: hybrid
ages: [lv]
systems: [sockets, sets]
items: [valiermagic:kindled_crystal]
shots: [wiki-item-kindled_crystal_0.png, wiki-codex-page-confluence.kindled_crystal.png]
codex: confluence.kindled_crystal
quests: [embers.lv.kindled_crystal]
---
A Kindled Crystal is a Sorcery Rock Crystal fired with ember: a socketable that makes its host gather heat faster and its blows burn.

## How to make it
1. Build a [Starfire Hearth](/pages/hybrid/ember-starlight-bridge.html) next to a starlight store.
2. Put a Rock Crystal into the Hearth (by hand or pipe).
3. Once the Hearth holds 1,000 ember of its own making (`embers.bridge.kindleEmber`), the crystal comes out kindled.

It keeps the Rock Crystal's size, purity and cut, and starts at LV.

## How to use it
1. Socket it into a prepared host with a free LV socket at the [Socketing Table](/pages/hybrid/socketing-table.html) (320 ember, 16 starlight).
2. Use the host as usual.

## What the crystal's stats do
| Stat | Effect |
| --- | --- |
| Size | quality: 0.5 + size / 400, a multiplier on its power |
| Cut | growth: 0.75 + cut / 100, how fast it gains grades with use |
| Purity | the share of its growth it keeps when the host is tempered (purity / 100) |

At each temper of its host the crystal loses 20% x (1 - purity / 100) of its growth: none at purity 100, a fifth at purity 0. Augments and runes lose nothing.

## Effect
- Heat from use x (1 + 0.15 x power).
- Hits set the target alight for 1 + power seconds and do 0.3 x power more damage (not to fire-proof creatures).
- Power: 1.6 to its tier, times its grade, times its quality, times the host's quality.

## Sets
**Hearthfire**: a Kindled Crystal with a Superheater on the same host: heat from use x1.5. **Kindled Growth** (HV): with a Pelotrum gem, a crop nearby may grow each second. See [Sets](/pages/core/sets.html).

## Automation
The Hearth takes Rock Crystals by pipe and gives Kindled Crystals out by pipe. Its WAILA says "Kindling the crystal needs 1,000 ember" while it waits.

## Tips
- Pick big crystals: size is the strength. A Rock Crystal shows its size, purity and cut once you carry it, so compare a few before you kindle one.
- A Socket Frame alone with the crystal at the Socketing Table tunes it up a tier, keeping its stats.
