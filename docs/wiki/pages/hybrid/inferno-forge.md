---
title: Inferno Forge
school: hybrid
ages: [hv]
systems: [sockets, multiblocks]
items: [valiermagic:inferno_forge]
shots: [wiki-block-inferno_forge.png, wiki-codex-page-embers.inferno_forge.png]
codex: embers.inferno_forge
quests: [embers.hv.inferno_forge]
---
The Inferno Forge tempers socket hosts from level 4 to 5 and from 5 to 6, after the [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html) (to level 2) and the [Starforge](/pages/hybrid/starforge.html) (to level 4).

## How to build it
Craft it by hand or in an HV assembler (480 EU/t, 30 s). Place it with a free 3x3 around it on the same level: it builds its eight edge blocks itself, and won't go down if anything is in the way. Breaking any part breaks the whole forge and drops what it holds.

Only the centre block holds ember and items. Its four sides are edges, so its free faces are the top and the bottom: put the Ember Receptor (and any pipe) there. Right-clicking any part works by hand.

## How to use it
1. Use the host until its heat is full (see [Sockets](/pages/core/sockets.html)).
2. Right-click the forge with the host, then with Ember Crystals: 5 for a temper from level 4, 6 from level 5.
3. Feed it ember through a receptor on the centre's top or bottom.
4. When it is done, right-click with an empty hand: the tempered host comes out first.

## Energy and limits
| From level | Ember | Ember Crystals | Time |
| --- | --- | --- | --- |
| 4 | 8,000 | 5 | 10 s |
| 5 | 12,800 | 6 | 10 s |

- Ember: `embers.hv.infernoEmber` (8,000) x 1.6 for level 5. Time: `embers.hv.infernoTime` (200 ticks). It holds `embers.hv.infernoCapacity` (32,000), four level-4 tempers.
- The ember is burnt over the work time; with too little coming in, the temper just runs slower. A receptor pushes 10 ember every 2 ticks (`embers.transfer.receptorPush`), 100 a second, so let the store fill between tempers.
- The host sets the real limit. A host has at most 1 + its host tier sockets, and at most 2 + its highest socket tier. To reach level 5 it needs host tier 4 (tungstensteel tools and better) and an HV socket; level 6 needs host tier 5 and an EV socket. Raise sockets with [Socket Frames](/pages/core/socket-frames.html).
- Heat to temper: 1,966 from level 4 and 3,146 from level 5 (`sockets.heatBase` 300 x `sockets.heatGrowth` 1.6 per level).

## Automation
- Pipes on the centre's top or bottom: a host goes in only while the host slot is empty; Ember Crystals stack in their own slot; only the tempered host comes out.
- WAILA: "Tempering to level N: X%", or what it waits for ("Needs N Ember Crystals", "The host needs more heat (or an HV socket for more levels)", "Take the tempered host out first"), the next temper's cost, the host's level, heat and sockets, and the forge's ember.

## Tips
- Keep a stack of Ember Crystals in it: each temper takes only what it needs. At EV an [Ember Injector](/pages/embers/crystal-cell.html) grows crystals from ember.
- Past level 6, the [Chrono Forge](/pages/embers/chrono-forge.html) (UIV) takes hosts to levels 7 and 8.
