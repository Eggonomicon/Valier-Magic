---
title: Forged Parts
school: core
ages: [steam, lv, mv, hv, ev, iv, luv, zpm, uv, uhv, uev, uiv, umv, uxv]
systems: [forged-tools, metalwork]
items: [valiermagic:tool_part, valiermagic:part_stamp, valiermagic:part_stamp_raw]
shots: [wiki-item-tool_part_0.png, wiki-item-part_stamp_0.png, wiki-item-part_stamp_raw_0.png, wiki-codex-page-confluence.forged_parts.png]
codex: confluence.forged_parts
quests: [embers.forged_tools]
---
A forged tool is a head, a binding and a handle. Soft metals are cast in the Stamper; steel and everything above it is made in a GregTech assembler.

## The parts
| Part | What it gives | Added traits it holds |
| --- | --- | --- |
| Head (pickaxe, axe, shovel, sword; hammer and excavator at LuV) | the tool's kind, harvest level, speed, damage and base durability | 1 |
| Binding | a quarter of its durability as extra uses (up to the head's), and a second trait slot | 2 |
| Handle | up to 1.5 times the uses, the nearer its durability is to the head's | 1 |

Every number comes from the metal's own GregTech data: durability, tool speed and tool quality. Heads are only Valier Magic's. A GregTech ring of a metal with tool stats is a plain binding of that metal; a GregTech rod (a wooden stick too) is a plain handle.

## Stamping (Steam)
1. Lay caminite blend in the part's pattern (each part has its own; see the recipes) and fire the raw stamp in a furnace.
2. Set the stamp in the [Stamper](/pages/embers/stamper.html) over molten metal from the [Melter](/pages/embers/melter.html).
3. A head takes 288 mB (two ingots), a binding 72 mB, a handle 144 mB (`embers.forged` `headMb`, `bindingMb`, `handleMb`).

Any metal the Melter melts that has GregTech tool stats can be cast, such as bronze, iron and Dawnstone.

## Assembler heads (LV and up)
Lay plates over a fired part stamp in a GregTech assembler. The stamp is the mould and is kept. A pickaxe or axe head takes 3 plates (14 s), a sword blade 2 (11 s), a shovel head 1 (8 s), at the metal's voltage:

| Voltage | Metals |
| --- | --- |
| LV | bronze, iron, Dawnstone, steel |
| MV | aluminium, Duskmetal, black steel |
| HV | stainless steel |
| EV | titanium, Sunsteel |
| IV | Astralite |
| LuV | Dawnforged steel |
| ZPM | Nova alloy |
| UV | Eventide (25, 25, 20 and 15 s) |
| UHV | Cosmic Sunsteel |
| UEV to UXV | Starforged Infinity, Transcendent Sunsteel, SpaceTime Astralite, Starmatter Eventide, Confluent Magmatter |

Their bindings and handles are the metal's GT rings and rods. Hammer and excavator heads have their own recipes: see [hammer and excavator](/pages/core/forged-aoe.html).

## What you do with parts
- Assemble them at the [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html): [forged tools](/pages/core/forged-tools.html).
- Etch a rune into one at the [Rune Scribe](/pages/hybrid/rune-scribe.html) or infuse it at the [Ember Infusion Matrix](/pages/embers/infusion-matrix.html): [forged traits](/pages/core/forged-traits.html). A GT rod or ring becomes a Valier part when it takes a trait.
- Fold a head at the [Starforge](/pages/hybrid/starforge.html): [folding](/pages/core/folding.html).

## Tips
- Part tooltips show the numbers, then the part's traits and free slots.
- A good binding and handle matter: they set the uses and half of the host tier.
