---
title: The Athanor
school: hybrid
ages: [lv, mv, hv, ev, iv, luv, zpm, uv, uhv, uev, uiv, umv, uxv]
systems: [alchemy, multiblocks]
items: [valiermagic:athanor, valiermagic:athanor_casing, valiermagic:athanor_coil, valiermagic:athanor_hatch, valiermagic:aspect_salt, valiermagic:emberglass, valiermagic:kindled_core, valiermagic:anima, valiermagic:starlight_lens_hatch, valiermagic:star_retort]
shots: [wiki-scene-athanor.png, wiki-scene-athanor-unformed.png, wiki-scene-grand-athanor.png]
---
The Athanor is Confluence Alchemy's furnace (1.2): a multiblock that draws aspects out of matter and joins them with
Quintessence. It runs like a GT machine: buses and hatches, programmed circuits, parallels, pipes and AE2 patterns.

## Building it

- **Athanor (3x3x3):** the controller faces you from the middle of the bottom layer. Behind it: a floor of casings, a
  ring of eight coils round an empty heart, a roof of casings.
- **Grand Athanor (5x5x5, LuV coils or better):** the same with three rings of sixteen coils round an empty 3x3 heart.
  It runs four times the parallels.
- **Hatches:** any casing may be a hatch instead: input and output buses (16 slots), input and output fluid hatches
  (64,000 mB), an **Ember Receptor Hatch** (takes ember bursts and ember pipes), a **Kindling Hatch** (GT EU into ember,
  8 EU an ember) and Sorcery's **Starlight Lens Hatch**.
- **Coils:** all coils must be of one age. The LV coil comes from a GT assembler; each later coil is the one below it,
  joined in the Athanor with that age's plates, alloy and circuit.
- **Hologram projector:** the trigger's stack size picks what to build: 1 to 13 an Athanor with coils of that age,
  14 to 21 a Grand Athanor (LuV to UXV). NEI previews both.

## Modes

A programmed circuit in an input bus picks the mode:

| Circuit | Mode | What it does |
|---|---|---|
| 1 | Fusion | Quintessence at scale: 144 mB a parallel every 5 s, 16 ember and 1 starlight a mB; better coils cut that to half |
| 2 | Calcination | four metal dusts into one ember-aspect salt (iron, copper, lead, silver, Dawnstone); Aspect Ash goes four times as far; Muddied Essence back into salts |
| 3 | Distillation | Sorcery's: Rock Crystal into star-aspect salts, only while that constellation is up over the lens hatch |
| 4 | Conjunction | aspects and Quintessence into matter: Emberglass, Kindled Cores, Anima, the coils, essences and oils |

## Parallels and power

- **Parallels:** 1 at LV and MV, then doubling every second age (2 at HV and EV ... 64 at UMV and UXV), times four for a
  Grand Athanor.
- **Starting:** it starts a run only if it can feed its first second.
- **Running short:** it pauses. Only Fusion is lost when cut short (harmless sparks).
- **The dearest late recipes** (coils and Kindled Cores that need more in a second than the shell can hold) are paid in
  instalments: the run waits until its share has arrived and then goes on. Nothing is charged twice.
- **A full output bus or hatch** holds the rest back inside the Athanor. It comes out as soon as there is room.
- **WAILA** shows the structure, coils, parallels, mode, the run and why it waits.

## Lost a batch?

Check the circuit in the input bus: 1 is Fusion, 2 Calcination, 3 Distillation and 4 Conjunction. Test one batch before
you fill the bus. A power cut destroys a Fusion batch, so give Fusion a full ember store.

## Performance

The Athanor never ticks: it works once a second through the scheduler and sleeps when idle. Sixteen running Athanors
cost under 0.1 ms a tick on the test server.
