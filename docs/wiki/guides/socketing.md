---
title: Socketing, from the first augment to eight sockets
ages: [steam, lv, mv, hv, ev, iv, luv, zpm, uv, uhv, uev, uiv, umv, uxv]
systems: [sockets, augments, runes, sets]
---
Any tool, weapon or armour piece can become a host for augments, runes and gems. This guide takes a host from its first
socket in the Steam Age to the eighth.

## How it works

A host first learns to take heat. Using it fills that heat, and a full host is tempered to its next level, which opens
a socket. Every socket opens at tier I (Steam); a Socket Frame raises it to a later GT age, and a socketable only fits
a socket of its own tier or higher. Socketed items grow from grade I to V as you use the host, and some groups of
socketables in one host wake a set bonus. See [Sockets](/pages/core/sockets.html) for the full rules.

## 1. Make a host (Steam)

1. Get an Ancient Motive Core: Ancient Golems drop it (see [Archaic ruins](/pages/embers/archaic-ruins.html)).
2. Put the item and the core together in a crafting grid. Once you have a
   [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html), put the item on the anvil, add the core and strike with the
   Tinker's Hammer instead.
3. The item can now take heat. Tools, weapons, bows and armour from vanilla, GregTech and Tinkers' all work.

## 2. Fill it and temper it

1. Use it. Each block mined, hit dealt or hit taken adds heat. Level 1 needs 300 heat, and each level after needs 1.6
   times more (`sockets.heatBase`, `sockets.heatGrowth`).
2. When the heat is full, temper it with as many Ember Crystals as its next level: one for level 1, two for level 2.
   Do it in a crafting grid, or on the Dawnstone Anvil with a strike of the hammer.
3. Each level opens one socket.

A host has at most **1 + its host tier** sockets (wood one, iron three, diamond four, better GregTech tools more), at
most **2 + its highest socket tier** (so Steam sockets stop at two until one is raised), and never more than **8**
(`sockets.maxSockets`).

## 3. Socket your first augment (Steam)

1. Craft a Superheater (copper plates, Caminite Plates, an Ember Crystal) or a Blasting Core (iron plates, gunpowder,
   an Ember Crystal).
2. Put the tempered host and the augment together in a crafting grid.
3. To take it out, put the host and a GregTech hammer in the grid. The augment comes back with its grade.

The crafting grid only handles Steam-tier socketables. See [Augments](/pages/core/augments.html).

## 4. The Socketing Table (LV)

1. Build a [Socketing Table](/pages/hybrid/socketing-table.html) (an LV hull, LV circuits, Dawnstone plates and a
   Rock Crystal). Put a receptor on top for ember, and a starlight store beside it: a Luminous Table, a generator, or
   an Ember Prism.
2. Put the host in its host slot and the socketable in the other. It takes both energies and sockets it.
3. To take the last socketed item out, give the table a redstone signal. The item keeps its grade.
4. Pipes can fill both slots and empty the output.

| Job | Ember | Starlight |
| --- | --- | --- |
| Socket an item of tier T | 200 x 1.6^T (LV 320, MV 512, HV 819, EV 1,311) | 10 x 1.6^T (LV 16, MV 26, HV 41, EV 66) |
| Raise a socket to tier T | twice that | twice that |
| Take an item out | half that | half that |

No Sorcery yet? An [Ember Prism](/pages/hybrid/ember-starlight-bridge.html) beside the table turns 32 ember into one
starlight, so ember alone can run it.

## 5. Raise sockets with frames

Put the host in and a Socket Frame in the other slot: one socket below the frame's tier rises to it. Frames are made
in GregTech assemblers of their age. See [Socket frames](/pages/core/socket-frames.html).

| Socket tier | Age | Frame | Where |
| --- | --- | --- | --- |
| I | Steam | none: every socket opens here | |
| II | LV | Socket Frame (LV): steel, Dawnstone | Socketing Table |
| III | MV | Socket Frame (MV): aluminium, Duskmetal | Socketing Table |
| IV | HV | Socket Frame (HV): stainless steel, Starmetal | Socketing Table |
| V | EV | Socket Frame (EV): titanium, Sunsteel | Socketing Table |
| VI | IV | Socket Frame (IV): tungstensteel, Astralite | Celestial Socketing Altar |
| VII | LuV | Socket Frame (LuV), from the assembly line | Celestial Socketing Altar |
| VIII to XIV | ZPM to UXV | one frame per age, of that age's alloy | Celestial Socketing Altar |

A socketable alone in the host slot with a frame one tier above it is **tuned** up to the frame's tier, keeping its
grade and crystal stats, for twice the socketing cost. Augments are also raised a tier in GregTech assemblers.

## 6. Grow past level 2

| Levels | Where | Cost |
| --- | --- | --- |
| 1 and 2 | crafting grid or [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html) (Steam) | 1, then 2 Ember Crystals |
| 3 and 4 | [Starforge](/pages/hybrid/starforge.html) (MV) | 2,000 ember and 100 starlight from level 2; 1.6 times that from level 3 |
| 5 and 6 | [Inferno Forge](/pages/hybrid/inferno-forge.html) (HV) | 8,000 ember and 5 Ember Crystals from level 4; 12,800 ember and 6 crystals from level 5 |
| 7 and 8 | [Chrono Forge](/pages/embers/chrono-forge.html) (UIV) | 655,360 ember, 32,768 starlight and a Time Crystal; then 1,048,576 ember, 52,429 starlight and 2 Time Crystals |

To reach level L a host needs a host tier of at least L - 1 and a socket raised at least to GT tier L - 2: LV for
level 3, MV for 4, HV for 5, EV for 6, IV for 7 and LuV for 8. A forge leaves a host that can't go further alone:
raise a socket, or use a better host.

## 7. Above EV: the Celestial Socketing Altar

The Socketing Table stops at EV. Sockets of IV and up (tier VI to XIV) are raised, filled and emptied only at the
[Celestial Socketing Altar](/pages/hybrid/celestial-socketing-altar.html), built at EV around Celestial Cores from the
[Astral Forge](/pages/hybrid/astral-forge.html). It works exactly as the table does and holds the much larger ember
and starlight those sockets cost. When a job is too high for the table, WAILA on the table says it needs a Celestial
Socketing Altar.

## 8. Grades and power

- Socketed items gain Xp as the host is used: grade II at 400 use, III at 1,200, IV at 2,800 and V at 6,000
  (`sockets.gradeXpBase`). They keep their grade when moved. Tempering takes some Xp from crystals that aren't pure.
- **Power** = 1.6^tier x grade (I is 1.0, each grade adds 0.15, so V is 1.6) x host quality (1 + 0.1 per host tier).
  Crystals also count their size (0.5 to 1.5).

| Age | Steam | LV | MV | HV | EV | IV | LuV | ZPM | UV | UHV | UEV | UIV | UMV | UXV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1.6^tier | 1.0 | 1.6 | 2.6 | 4.1 | 6.6 | 10.5 | 16.8 | 26.8 | 42.9 | 68.7 | 110 | 176 | 281 | 450 |

Every effect has a cap, so late tiers stay in line.

## 9. Sets

A set wakes when all its members sit in one host, and runs at their average power. See
[Sets](/pages/core/sets.html).

- **Hearthfire (LV):** Superheater and [Kindled Crystal](/pages/hybrid/kindled-crystal.html): heat from use x1.5.
- **Hybrid sets (HV):** Forgefire (Superheater and Fornax), Starbore (Blasting Core and Evorsio: follows an ore vein,
  at most 12 extra ores a break), Emberward (Rune of Warding and Armara), Comet (Caster Orb and Ulteria), Kindled
  Growth (Kindled Crystal and Pelotrum).
- **Cosmic sets (UV)** of four, **constellation sets (UHV)** of five, the **Genesis Cycle (UEV)**, the four
  **Spacetime sets (UMV)** that wake a fifth, Worldline, and the
  [Confluence Ascendant](/pages/embers/confluence-ascendant.html) (UXV), which wakes every hybrid set.
- **Gems with several constellations** (from Valier Sorcery's late stations) carry each constellation at 70% of the
  gem's power in a two-constellation gem and 60% in a three-constellation gem (`sockets.share2`, `sockets.share3`), and
  count toward the sets of every constellation they carry.

## Tips

- A host's material sets how many sockets it can ever have. For forged tools the parts decide: see
  [Forged tools](/guides/forged-tools-to-unbreakable.html).
- Runes come from the [Rune Scribe](/pages/hybrid/rune-scribe.html), constellation gems from Valier Sorcery's
  Attunement Altar, Kindled Crystals from the Starfire Hearth. See [Runes](/pages/core/runes.html).
- Keep Ember Crystals: the anvil and the Inferno Forge both eat them.
