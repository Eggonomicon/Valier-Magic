---
title: The Fairy Bower
school: fae
ages: [steam]
systems: [fairies]
items: [valiermagic:fairy_bower]
codex: fairy.bower
quests: [fae.bower, fae.target, fae.dust, fae.life]
shots: [wiki-scene-bowers.png, wiki-scene-bower-menu.png]
---
The home of a fairy line. An Heir and a Sprite become a Sovereign, who makes dust and at the end of her life leaves a
brood of the species you chose. New here? Start with [Your first fairies](/guides/fairies.html).

## The menu

- **Parents**, on the left: the Heir above, the Sprite below. Crowning uses one Sprite.
- **Offspring**, in the middle: the species every child will have. Left-click for the next choice, right-click for the
  one before, or use the arrows. The Bower remembers your choice while the pair still offers it.
- **Magic**, **Next brood** and **Life**: three named bars.
- **Output**, on the right: nine slots for dust and children.

## Fuel

| In the magic slot | Runs |
|---|---|
| Ember Shard | 8 cycles |
| Primal shard (Aer, Terra, Ignis, Aqua, Ordo or Perditio) | 8 cycles |
| Ethereal Essence | 16 cycles |
| Charged Mantle Jar | one cycle for 50 ember, and the jar stays |

A cycle is 27.5 seconds. A Sovereign that waits spends no fuel and doesn't age.

## What never stops it

Land, light, height, hours, weather and flowers. Those traits describe how a fairy lives in the wild. Two things do
matter: fuel, and room in the output.

## Automation

- Pipes, hoppers and Valier barrels feed it and empty it on any side.
- A native brood needs up to five free slots. If the output is full the brood waits inside at no cost.
- A Bower in a chunk that was unloaded catches up when it loads, as far as its stored magic, its space and a cap of 200
  cycles allow.

## Performance

Bowers never tick. A clock wakes the ones whose cycle is due: 64 working Bowers cost less than 0.01 ms a tick when this
was measured for 1.8.0.
