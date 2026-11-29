---
title: Starforge
school: hybrid
ages: [mv]
systems: [sockets, forged-tools]
items: [valiermagic:starforge]
shots: [wiki-block-starforge.png, wiki-codex-page-confluence.starforge.png]
codex: confluence.starforge
quests: [embers.mv.starforge]
---
The Starforge tempers socket hosts from level 2 to 3 and from 3 to 4, heating them with ember and quenching them in starlight. It also folds forged-tool heads.

## How to build it
An MV hull, 4 [Duskmetal](/pages/embers/duskmetal.html) plates, 2 Aquamarine and 2 MV circuits (by hand with a wrench, or in an MV assembler).

## How to use it
1. Feed it ember with a receptor, and place it next to a starlight store (a Luminous Crafting Table, an [Ember Prism](/pages/hybrid/ember-starlight-bridge.html)).
2. Use a host at level 2 or 3 until its heat is full.
3. Put the host in. When both energies are there, it comes out tempered one level, with one more socket.

No Ember Crystals are needed here, unlike the anvil and the Inferno Forge.

## Energy and limits
| Temper | Ember | Starlight | Heat the host needs |
| --- | --- | --- | --- |
| level 2 to 3 | 2,000 (`embers.sockets.forgeEmber`) | 100 (`embers.sockets.forgeStarlight`) | 768 |
| level 3 to 4 | 3,200 | 160 | 1,229 |

- It holds 16,000 ember and 800 starlight.
- A host only tempers if it has room for another socket: at most 1 + its host tier, and at most 2 + its highest socket tier. To reach level 3 a host needs an LV socket and host tier 2 (iron); level 4 needs an MV socket and host tier 3 (diamond). Raise sockets at the [Socketing Table](/pages/hybrid/socketing-table.html).
- Level 4 to 5 and 5 to 6 are the [Inferno Forge](/pages/hybrid/inferno-forge.html)'s (HV).

## Automation
Pipes put hosts in and take tempered ones out (one at a time). It works when a host, ember or starlight arrives and sleeps otherwise. WAILA shows "Next: temper to level 3", the cost, what it is waiting for, or "Idle: needs a level 2 or 3 host with full heat", plus the host's level, heat and sockets.

## Folding
A forged-tool head in the Starforge is folded instead, raising its speed, damage and uses toward 110% of the GregTech tool's. See [Folding](/pages/core/folding.html).

## Tips
- The tuned (MV) Socket Frame comes at the same age: raise a socket to MV first, or the Starforge won't take the host past level 3.
