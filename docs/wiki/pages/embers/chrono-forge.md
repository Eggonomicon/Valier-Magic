---
title: Chrono Forge
school: embers
ages: [uiv]
systems: [sockets, multiblocks, starlight]
items: [valiermagic:chrono_forge, valiermagic:time_crystal]
shots: [wiki-block-chrono_forge.png, wiki-item-time_crystal_0.png, wiki-codex-page-embers.chrono_forge.png]
codex: embers.chrono_forge
quests: [embers.uiv.chrono_forge]
---
A UIV 3x3 forge of both arts that tempers socket hosts from level 6 to 7 and from 7 to 8, burning ember, starlight
and Time Crystals.

## How to build it
A UIV assembler makes it round an [Inferno Forge](/pages/hybrid/inferno-forge.html) and four Time Crystals. Time
Crystals come from the same assembler (a clock, an Ember Crystal Cluster, Ember Crystals and Transcendent Sunsteel).

Place it where the eight blocks round it are free: it builds its own edges. Breaking any block of it breaks the whole
forge and drops what it holds.

## How to use it
The tempering stations, in order: [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html) to level 2,
[Starforge](/pages/hybrid/starforge.html) to 4, Inferno Forge to 6, Chrono Forge to 8.

1. Bring a host to level 6 and fill its heat by using it. The forge adds no heat.
2. Right-click the forge with the host, then with Time Crystals: 1 for level 6 to 7, 2 for level 7 to 8.
3. Give it ember on any of its blocks (a receptor, or a taking [Lattice Node](/pages/embers/ember-lattice.html)
   against it) and starlight from a starlight store touching any of its blocks, or pushed in.
4. After 10 seconds, right-click with an empty hand to take the tempered host out.

## Energy and limits
| Temper | Ember | Starlight | Time Crystals |
| --- | --- | --- | --- |
| Level 6 to 7 | 655,360 | 32,768 | 1 |
| Level 7 to 8 | 1,048,576 | 52,429 | 2 |

- The costs are `chronoEmber` (100,000) and `chronoStarlight` (5,000) times 1.6^(level - 2). A temper takes 200 ticks
  (`chronoTime`). All in `embers.uiv`.
- It holds 2,097,152 ember (`chronoCapacity`) and 131,072 starlight (`chronoStarlightCapacity`), enough for either
  temper.
- It pays a share each tick as it works. If either energy runs short it pauses and keeps its progress.
- A host only goes as far as its own socket cap (at most 8 sockets, `sockets.maxSockets`; see
  [Sockets](/pages/core/sockets.html)). The forge refuses a host with no socket left to open.

## Automation
- Pipes reach only the centre block, from above or below: put hosts and Time Crystals in, take the tempered host out.
  It takes one host at a time; the crystal slot holds a full stack.
- Ember goes in on all nine blocks, starlight from stores against any of them. Neither comes back out.
- WAILA: "Tempering to level 7: 40%", or why it waits: "The host needs more heat", "Needs 2 Time Crystals", "Take the
  tempered host out first", the wrong level, or "No socket left to open". The host's level and sockets show below.

## Tips
- Keep a stack of Time Crystals in it; it takes what each temper needs.
- An idle forge sleeps. Ember, starlight, items or a block placed next to it wake it.
- Raise a socket at the [Celestial Socketing Altar](/pages/hybrid/celestial-socketing-altar.html) if WAILA says the
  host is at its socket cap.
