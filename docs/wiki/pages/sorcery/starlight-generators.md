---
title: Starlight Generators (Mk I to Mk XIII)
school: sorcery
ages: [lv, mv, hv, ev, iv, luv, zpm, uv, uhv, uev, uiv, umv, uxv]
systems: [starlight, eu-links]
items: [valiermagic:starlight_generator]
shots: [wiki-scene-generators.png, wiki-block-starlight_generator.png, wiki-sorcery-generator-mk4.png, wiki-sorcery-late-ages.png]
codex: sorcery.generator
quests: [starlight.generator1, starlight.generator4]
---
The Starlight Generator turns starlight into GregTech power: **64 EU for each starlight** (config `euPerStarlight`).
It gathers under the night sky like a table, takes more from lenses and neighbours (the Starlight Network, the Ember
Prism), and sends **one amp at its age's voltage**, so it can never overload a cable. Any GT energy acceptor beside
it takes the power, Valier Grid Plugs included.

## The line

Each Mk is made from the one before with that age's hull and circuits (and Starmetal lenses from Mk III on), in a GT
assembler at that age's voltage. Gathering is in tables' worth: Mk I gathers twice what a Luminous Crafting Table
does.

| Mk | Age | Sends | Bank (starlight) | Gathers (x a table) | Starlight a tick at full power |
| --- | --- | --- | --- | --- | --- |
| Mk I | LV | 32 V | 2,000 | 2 | 0.5 |
| Mk II | MV | 128 V | 8,000 | 6 | 2 |
| Mk III | HV | 512 V | 32,000 | 16 | 8 |
| Mk IV | EV | 2,048 V | 128,000 | 40 | 32 |
| Mk V | IV | 8,192 V | 512,000 | 160 | 128 |
| Mk VI | LuV | 32,768 V | 2,048,000 | 640 | 512 |
| Mk VII | ZPM | 131,072 V | 8,192,000 | 2,560 | 2,048 |
| Mk VIII | UV | 524,288 V | 32,768,000 | 10,240 | 8,192 |
| Mk IX | UHV | 2,097,152 V | 131,072,000 | 40,960 | 32,768 |
| Mk X | UEV | 8,388,608 V | 524,288,000 | 163,840 | 131,072 |
| Mk XI | UIV | 33,554,432 V | 2,097,152,000 | 655,360 | 524,288 |
| Mk XII | UMV | 134,217,728 V | 8,388,608,000 | 2,621,440 | 2,097,152 |
| Mk XIII | UXV | 536,870,912 V | 33,554,432,000 | 10,485,760 | 8,388,608 |

The UHV generator uses GregTech's MAX hull, since the pack has no UHV hull.

## Tips

- It is cheap to leave idle: it only wakes every 2 seconds when there is nothing to do (day, empty bank, nothing to
  power).
- A generator gathers its own sky only at night. For day power, bank enough at night, or feed it from a Starlight
  Collector under a Firmament Ward.
- 64 EU a starlight sits between the Ember art's Starfire Hearth (32) and Ember Prism (128), so ember and starlight
  can't be cycled into free power.
