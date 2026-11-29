---
title: Dawnstone Anvil
school: hybrid
ages: [steam]
systems: [sockets, forged-tools]
items: [valiermagic:dawnstone_anvil]
shots: [wiki-block-dawnstone_anvil.png, wiki-codex-page-embers.dawnstone_anvil.png]
codex: embers.dawnstone_anvil
quests: [embers.dawnstone_anvil]
---
On the Dawnstone Anvil a tool, weapon or armour piece becomes a socket host, and is tempered to its first two levels. Forged tools are assembled and repaired here too.

## How to build it
Three Dawnstone plates over Caminite Bricks, with a hard hammer. Dawnstone comes from the [Mixer Centrifuge](/pages/embers/mixer-centrifuge.html).

## How to use it
**Prepare a host**
1. Right-click the anvil with the tool, weapon or armour piece to put it on.
2. Right-click with an Ancient Motive Core (from [Ancient Golems](/pages/embers/archaic-ruins.html)).
3. Strike with the Tinker's Hammer. The host can now take heat.

**Temper it**
1. Use the host until its heat is full (mining, hitting, being hit). Its tooltip says "ready to temper".
2. Put it back on the anvil with Ember Crystals: 1 for level 1, 2 for level 2.
3. Strike with the Tinker's Hammer. Each level opens a socket.

An empty hand takes the host back, then any material left.

## Energy and limits
- No ember: the cost is the Motive Core and the crystals (level + 1 crystals a temper).
- The anvil stops at level 2. Levels 3 and 4 are the [Starforge](/pages/hybrid/starforge.html)'s, 5 and 6 the [Inferno Forge](/pages/hybrid/inferno-forge.html)'s.
- Steam-tier sockets stop at two: raise one at the [Socketing Table](/pages/hybrid/socketing-table.html) to grow further.
- A host never goes past its own socket limit, 1 + its host tier: a wooden tool stops at level 1, an iron one at 3.
- Heat to temper: 300 from level 0, 480 from level 1 (`sockets.heatBase`, x `sockets.heatGrowth` 1.6 a level).

## Automation
Pipes can fill the host and material slots, and take the host out once the material is used up. The strike still needs the hammer. WAILA tells you the next step: "Needs an Ancient Motive Core to prepare the host", "Strike with the Tinker's Hammer to temper (2 Ember Crystals)", "Needs more heat: use the host" or "Level 2: the Starforge tempers it further".

## Forged tools
With forged-tool parts on it (head, binding, handle) the hammer assembles a tool; it also swaps worn parts and repairs. See [Forged tools](/pages/core/forged-tools.html).

## Tips
- Unlike Embers' own anvil, it does not repair or break down ordinary items.
- Socket Steam augments in the crafting grid (host + augment); a GT hard hammer in the grid takes the last one out, grade kept. See [Sockets](/pages/core/sockets.html).
