---
title: Beam Cannon
school: embers
ages: [iv]
systems: [weapons]
items: [valiermagic:beam_cannon]
shots: [wiki-block-beam_cannon.png, wiki-codex-page-embers.beam_cannon.png]
codex: embers.beam_cannon
quests: [embers.iv.beam_cannon]
---
An ember turret: a Focal Lens on an IV hull that burns the nearest monster in front of it that it can see.

## How to build it
Craft it by hand from an IV hull, a Focal Lens augment of EV tier, tungstensteel and Astralite plates and IV circuits.

## How to use it
1. Place it against a block: its barrel points away from the face you placed it on. Set on a floor it points up; set on a wall it points straight out from the wall.
2. Feed it ember: put a receptor on it, or link an emitter or relay to it with the Tinker's Hammer.
3. It watches the half of the world in front of its barrel and fires on its own. A redstone signal turns it off.

## Energy and limits
- 24 damage a shot (`embers.iv.beamCannonDamage`, at most 64), 16 blocks (`embers.iv.beamCannonRange`, at most 32), 250 ember a shot (`embers.iv.beamCannonEmber`), a shot every 20 ticks (`embers.iv.beamCannonCooldown`).
- It holds 8,000 ember (`embers.iv.beamCannonCapacity`), 32 shots.
- With ember and nothing to shoot it looks again every 20 ticks (`embers.iv.beamCannonScan`); without the ember for a shot it sleeps.

## What it shoots
- Monsters only, the nearest one in range, in front of the barrel and in its line of sight.
- Never a player (fake players included), a tamed or named creature, a villager, a golem or a boss. It never breaks or burns blocks.
- Its kills are no player's: no player-only drops and no experience.

## Automation
- Ember in on any side, from receptors or from bursts. It gives no ember out and has no items.
- WAILA: "Watching for monsters", "Waiting for ember for a shot" or "Off (redstone signal)", then its range, damage and ember a shot; sneaking adds the shots fired.

## Tips
- Put it on a wall facing your mob farm's kill area, or on the floor of a courtyard to cover the sky above it.
- A cell set against it won't feed it (cells never push ember): use a receptor or bursts.
- Named monsters (name tags) are left alone, so tag anything you want to keep.
