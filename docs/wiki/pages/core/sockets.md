---
title: Sockets
school: core
ages: [steam, lv, mv, hv, ev, iv, uiv]
systems: [sockets]
items: []
shots: [wiki-codex-page-embers.heat.png, wiki-codex-page-embers.modifiers.png]
codex: embers.heat
quests: [embers.dawnstone_anvil, embers.superheater, embers.lv.socketing_table]
---
Sockets let tools, weapons and armour carry augments, runes and gems from both arts. A host learns to take heat, fills with heat as you use it, and is tempered level by level; each level opens a socket.

## Hosts
Any non-stacking tool, weapon, bow, hoe or armour piece, including GregTech tools and Valier's forged tools and ember weapons. Its **host tier** comes from its material: wood 0, stone 1, iron 2, diamond 3 (armour: leather and gold 1, chain and iron 2, diamond 3); GT tools use their head material's tool quality.

## Heat and levels
1. Prepare: an Ancient Motive Core at the [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html).
2. Use the host: blocks mined, hits dealt and hits taken add heat.
3. When the heat is full, temper it at the station for its level:

| Level | Station | Cost |
| --- | --- | --- |
| 0 to 1, 1 to 2 | [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html) (Steam) | 1, then 2 Ember Crystals |
| 2 to 3, 3 to 4 | [Starforge](/pages/hybrid/starforge.html) (MV) | 2,000 then 3,200 ember, 100 then 160 starlight |
| 4 to 5, 5 to 6 | [Inferno Forge](/pages/hybrid/inferno-forge.html) (HV) | 8,000 then 12,800 ember, 5 then 6 Ember Crystals |
| 6 to 7, 7 to 8 | [Chrono Forge](/pages/embers/chrono-forge.html) (UIV) | ember, starlight and Time Crystals |

Heat to temper from level L: 300 x 1.6^L (`sockets.heatBase`, `sockets.heatGrowth`): 300, 480, 768, 1,229, 1,966, 3,146...

## How many sockets
The smallest of: the host's level, 1 + its host tier, 8 (`sockets.maxSockets`), and 2 + its highest socket tier. A host won't temper past that limit.

## Socket tiers
Sockets open at Steam (socket tier I) and are raised with [Socket Frames](/pages/core/socket-frames.html): LV is II, MV III, HV IV, EV V, IV VI, up to UXV at XIV. A socketable fits a free socket of its own tier or higher.

| Socket work | Where |
| --- | --- |
| Steam socketables | crafting grid (host + item), free; a GT hard hammer takes the last one out |
| Steam to EV | [Socketing Table](/pages/hybrid/socketing-table.html) |
| IV to UXV | [Celestial Socketing Altar](/pages/hybrid/celestial-socketing-altar.html) only |

## Power
Each socketed item works with: 1.6^tier (`sockets.tierStep`; Steam 1, LV 1.6, EV 6.55, UV 42.95, UXV 450.36) x grade (I 1.0 to V 1.6, +0.15 a grade, `sockets.gradeStep`) x the host's quality (1 + 0.1 x host tier, `sockets.hostStep`) x the item's own quality (crystals and gems).

- Grades grow with use: II at 400, III 1,200, IV 2,800, V 6,000 (`sockets.gradeXpBase`).
- Several items of one kind in a host add their power together.
- A gem with several constellations works as each of them: each at 70% of its power with two (`sockets.share2`), 60% with three (`sockets.share3`).
- Sets of matching items wake an extra effect: see [Sets](/pages/core/sets.html).

## Tips
- Raise one socket early: Steam sockets stop a host at two.
- WAILA on any socketing station lists the host's level, heat, sockets and gems.
- Step-by-step: the [Socketing guide](/guides/socketing.html). What to put in: [Augments](/pages/core/augments.html), [Runes](/pages/core/runes.html).
