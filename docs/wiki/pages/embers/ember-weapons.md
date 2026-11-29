---
title: Blazing Ray and Cinder Staff
school: embers
ages: [ev]
systems: [weapons, sockets]
items: [valiermagic:blazing_ray, valiermagic:cinder_staff]
shots: [wiki-item-blazing_ray_0.png, wiki-item-cinder_staff_0.png, wiki-codex-page-embers.ember_weapons.png]
codex: embers.ember_weapons
quests: [embers.ev.ember_weapons]
---
Two EV weapons that spend ember from the [Mantle Jars](/pages/embers/mantle-jar.html) you carry: the Blazing Ray fires a beam, the Cinder Staff throws a cinder that bursts. Neither harms a block or another player. Both are socket hosts.

## How to build it
Both are crafted by hand around a Wildfire Core (from the [Exchange Tablet](/pages/embers/alchemy.html)), with Sunsteel and an EV circuit; the ray also takes an Ember Crystal.

## How to use it
Carry filled Mantle Jars (or, from LuV, [Ember Cartridges](/pages/embers/ember-charger.html)) anywhere in your inventory.

Blazing Ray:
1. Right-click: a beam hits the first creature in your line of sight and sets it on fire.

Cinder Staff:
1. Hold right-click to gather a cinder; a full charge takes 1 s. To start, your jars need a quarter of a full blast's ember.
2. Let go: the cinder flies where you look and bursts over every creature around that spot. Under a quarter charge nothing happens.

## Energy and limits
| | Blazing Ray | Cinder Staff (full charge) |
| --- | --- | --- |
| Damage | 10 fire (`blazingRayDamage`) | 8 fire to each creature in the burst (`cinderStaffDamage`) |
| Reach | 24 blocks (`blazingRayRange`) | 20 blocks (`cinderStaffRange`), burst radius 3 (`cinderStaffRadius`) |
| Ember | 40 a shot (`blazingRayEmber`) | 150 (`cinderStaffEmber`) |
| Cooldown | 10 ticks (`blazingRayCooldown`) | 30 ticks (`cinderStaffCooldown`) |

- All keys are in `embers.ev`. The staff's damage, radius (at least 1 block) and ember scale with the charge; `cinderStaffCharge` (20 ticks) is a full charge.
- Both are socket hosts of tier 4 (up to 5 sockets). The ray's beam counts as your own hit, so its sockets' attack effects work on it, and a socketed Focal Lens lengthens the beam by up to 24 blocks. The staff's burst does not set off socket effects.
- Sockets that slow time on their host (the Rune of Aeon, UHV) shorten both cooldowns.
- In creative mode they cost no ember.

## Tips
- They spare players, not pets or villagers: mind your animals when the staff's cinder bursts.
- No jar ember, no shot: keep spare jars, or a cartridge, on you.
- At IV the [Grandhammer and Tyrfing](/pages/embers/iv-weapons.html) follow.
