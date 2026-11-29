---
title: Celestial Socketing Altar
school: hybrid
ages: [ev, iv]
systems: [sockets, starlight]
items: [valiermagic:celestial_socketing_altar]
shots: [wiki-block-celestial_socketing_altar.png, wiki-codex-page-confluence.celestial_altar.png]
codex: confluence.celestial_altar
quests: [embers.ev.celestial_altar]
---
The Celestial Socketing Altar is the [Socketing Table](/pages/hybrid/socketing-table.html) for every socket tier. Above EV, sockets are opened, filled, tuned and emptied only here.

## How to build it
Craft it at EV from four Celestial Cores (made in the [Astral Forge](/pages/hybrid/astral-forge.html)), a Socketing Table, Sunsteel plates, an EV hull and an EV circuit. It is a single block.

## How to use it
It works exactly as the table does:
1. Feed it ember (a receptor) and starlight (a starlight store beside it, or from IV a Sorcery Starlight Collector or Relay within 8 blocks).
2. Right-click with a host that has heat, then with a socketable to socket it, or with a Socket Frame to raise one of its sockets to the frame's tier.
3. A socketable on its own with a Socket Frame one tier above it is tuned up to the frame's tier, keeping its grade.
4. With a redstone signal it takes the host's last socketed item out instead.
5. Take the result with an empty hand: the host first, then any removed item.

The Socketing Table refuses any job above EV; its WAILA then says "Above tier 4: needs a Celestial Socketing Altar". The altar does the lower tiers too, up to UXV.

## Energy and limits
Each job costs ember and starlight by its tier: socketing costs `embers.sockets.socketEmber` (200) and `embers.sockets.socketStarlight` (10) x 1.6 per GregTech tier above Steam (`sockets.tierStep`); raising a socket or tuning costs twice that, taking an item out half.

| Tier | Socket: ember / starlight | Raise or tune |
| --- | --- | --- |
| IV | 2,097 / 105 | 4,194 / 210 |
| LuV | 3,355 / 168 | 6,711 / 336 |
| ZPM | 5,369 / 268 | 10,737 / 537 |
| UV | 8,590 / 429 | 17,180 / 859 |
| UHV | 13,744 / 687 | 27,488 / 1,374 |
| UEV | 21,990 / 1,100 | 43,980 / 2,199 |
| UIV | 35,184 / 1,759 | 70,369 / 3,518 |
| UMV | 56,295 / 2,815 | 112,590 / 5,629 |
| UXV | 90,072 / 4,504 | 180,144 / 9,007 |

Its store is at least 64,000 ember and 3,200 starlight, and grows to 1.25 times the dearest raise of the pack: with Socket Frames up to UXV, about 225,180 ember and 11,259 starlight (set in code).

## Automation
- As the table: pipes put hosts with heat into the host slot and socketables or frames into the second slot, and take out only the finished host and any removed item. It sleeps until something changes.
- WAILA: the next job ("Next: socket X (tier N)", "Next: raise a socket to tier N", "Next: take out the last gem (tier N)"), its cost, what it waits for, the host's level, heat and sockets, and its ember and starlight.

## Tips
- [Socket Frame](/pages/core/socket-frames.html) tooltips say "at a Socketing Table": from IV on, use the altar.
- Taking out an IV or higher item also needs the altar.
- At UHV, right-clicking it with a forged tool that has a Starlight Core refills the core from the altar's starlight.
