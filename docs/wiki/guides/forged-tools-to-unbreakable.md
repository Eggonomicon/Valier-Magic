---
title: Forged tools, from first parts to Unbreakable
ages: [steam, lv, mv, hv, ev, uv]
systems: [forged-tools, sockets]
---
Forged tools are pickaxes, axes, shovels and swords (and from LuV hammers and excavators) built from parts at the
Dawnstone Anvil. This guide takes one from its first cast parts in the Steam Age to an Unbreakable tool at UV.

## The rules in short

- **Three parts:** a **head** decides the tool kind, harvest level, speed and damage; a **binding** adds uses and a
  trait slot; a **handle** makes it last longer (the nearer its durability to the head's, the better).
- **GregTech numbers:** every stat comes from the metal's GregTech data. A plain head gives **85%** of the speed and
  damage of the GregTech tool of its metal, two folds bring it level, and four folds reach **110%** of its speed, damage
  and uses, the most forging can do (`embers.forged.plainFactor`, `ceiling`, `maxFolds`).
- **A socket host:** its host tier comes from all three parts, so a good binding and handle open more sockets.
- **Broken, not lost:** at zero uses it stops working and its sockets rest, but it keeps its parts and sockets until
  you repair it.

## 1. Cast parts (Steam)

1. Shape raw part stamps from Caminite Blend in a crafting grid (one shape each for the pickaxe head, axe head, shovel
   head, sword blade, binding and handle) and fire them in a furnace.
2. Set a stamp in the [Stamper](/pages/embers/stamper.html) and pipe molten metal from the
   [Melter](/pages/embers/melter.html) into the Stamp Base. A head takes **288 mB** (two ingots), a binding **72 mB**,
   a handle **144 mB** (`embers.forged.headMb`, `bindingMb`, `handleMb`). Any Melter metal with GregTech tool stats
   works: copper, bronze, iron, Dawnstone and more.
3. For steel and everything above, lay plates over the stamp in a GregTech assembler at the metal's voltage: 3 plates
   for a pickaxe or axe head, 2 for a sword blade, 1 for a shovel head. The stamp is kept.
4. A GregTech rod already is a handle, and a GregTech ring a binding, of their own metal.

See [Forged parts](/pages/core/forged-parts.html).

## 2. Assemble the tool (Steam)

1. Put the head on the [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html), then the binding and the handle.
2. Strike once with the Tinker's Hammer. Out comes, for example, a Forged Bronze Pickaxe.
3. WAILA on the anvil tells you what the next strike will do.

## 3. Make it a socket host

A forged tool takes heat, tempers and holds sockets like any host: an Ancient Motive Core on the anvil, use, then Ember
Crystals. Follow [Socketing](/guides/socketing.html). Its host tier is (2 x head + binding + handle) / 4 by the
metals' tool quality, plus one for each of the first two folds.

## 4. Etch runes into parts (LV)

1. Put a part (or a GregTech rod or ring) in the [Rune Scribe](/pages/hybrid/rune-scribe.html)'s plate slot and a rune
   in its stencil slot.
2. It costs what cutting that rune costs: 300 ember and 15 starlight, times 1.6 per GT tier of the rune
   (`embers.sockets.runeEmber`, `runeStarlight`). The rune is used up.
3. The part now holds the rune as a trait, as strong as the rune socketed at grade I, without using a socket. A head or
   handle holds one added trait, a binding two. Etching the same rune at a higher tier replaces the weaker one.

## 5. Fold the head (MV)

Put a head (not the whole tool) in the [Starforge](/pages/hybrid/starforge.html). Each fold raises it one grade, for
ember and starlight. See [Folding](/pages/core/folding.html).

| Folds | Speed and damage (share of the GT tool) | Cost of this fold | Host tier |
| --- | --- | --- | --- |
| 0 | 85% | | |
| 1 | 92.5% | 2,000 ember, 100 starlight | +1 |
| 2 | 100% | 3,200 ember, 160 starlight | +1 |
| 3 | 105% | 5,120 ember, 256 starlight | no change |
| 4 | 110% (uses too) | 8,192 ember, 410 starlight | no change |

Each fold also adds a tenth more uses, held to the GT tool's until the last two folds take it to 110%.

## 6. Traits from metals and starlight

Some metals carry a trait into every part made of them. A head gives it in full, a binding or handle at half, the same
trait from several parts adds up, and it grows with the tool's host tier. Plain GregTech metals carry none: their
numbers are their strength. See [Forged traits](/pages/core/forged-traits.html).

| Metal | Age | Trait |
| --- | --- | --- |
| Dawnstone | Steam | kindling: some drops come out smelted, hits singe |
| Starmetal | MV | starlit: faster and harder under the night sky |
| Duskmetal | MV | kindling and starlit, each at half |
| Sunsteel | EV | radiant: faster under the day sky, burns the undead |
| Astralite | IV | astral: faster and harder under any open sky |
| Later alloys | LuV to UXV | one each: Nova, nightfall, cosmic, starforged, timeless, starborn, starmatter, confluent |

Valier Sorcery adds starlight to parts: the Attunement Altar (HV) attunes a part to a constellation, which then acts
as its gem would (a head holds one, a binding two), and the Crystal Growth Pool (LuV) soaks a part with starlit levels.

## 7. Repair and swap parts

- **Repair:** put the tool on the anvil with plates or ingots of its head's metal. Each strike uses one and gives back
  a quarter of its uses (`embers.forged.repairShare`). A broken tool works again.
- **Swap:** put the tool on the anvil with a new head, binding or handle and strike. The new part goes in and the old
  one comes back worn by what the tool had spent (at least 10%, `wornMin`). The tool keeps its sockets and its wear.

## 8. Reinforce it (MV to EV)

Reinforcing Meshes are made in GregTech assemblers:

| Mesh | Age | Assembler recipe | Wear |
| --- | --- | --- | --- |
| I | MV | 4 aluminium plates, 2 Duskmetal plates, an MV circuit (120 EU/t, 30 s) | 25% less |
| II | HV | 4 stainless steel plates, 2 Starmetal plates, an HV circuit (480 EU/t, 40 s) | 50% less |
| III | EV | 4 titanium plates, 2 Sunsteel plates, an EV circuit (1,920 EU/t, 50 s) | 75% less |

1. Put the tool on the Dawnstone Anvil with the mesh of its **next** level and strike once. It goes one level at a
   time; WAILA tells you when a mesh isn't the tool's next level.
2. Reinforcement belongs to the whole tool: change the head, binding or handle and it stays.
3. Wear is counted exactly: the part of a use the tool owes carries over, so a Reinforced III tool spends one use in
   four (`embers.forged.reinforcedCut`).

See [Reinforcing](/pages/core/reinforcing.html).

## 9. Make it Eternal (UV, Valier Sorcery)

1. Bring a **Reinforced III** tool to Valier Sorcery's Celestial Crafting Altar. The step has a UV circuit gate and
   costs 32,000 starlight and 16,000 ember.
2. The tool comes out **Eternal**, mended as it goes: it never wears or breaks. Its name and tooltip say
   "Unbreakable", and so does WAILA when it sits in a machine.
3. Eternal lives on the tool, not a part, so it stays through every part swap. Sockets still take heat and level with
   use.

## 10. Later tools and parts

- **LuV:** Dawnforged steel heads and two new kinds, the hammer (3x3) and the excavator (5x5). See
  [Hammer and excavator](/pages/core/forged-aoe.html).
- **ZPM:** the ember core, a fourth part with its own trait slot, filled at the
  [Ember Infusion Matrix](/pages/embers/infusion-matrix.html) or the Rune Scribe.
- **UHV:** the starlight core, a fifth part that holds 4,000 starlight for faster digging and harder hits.
- **UEV:** the Grandhammer of the Confluence, a hammer that also breaks the outer ring of the 5x5.
- **UXV:** [the Last Hammer](/pages/embers/last-hammer.html), whose confluence core carries every forged trait.

## Tips

- Fold before you reinforce or socket: the first two folds raise the host tier, and with it the socket limit.
- Hammers and excavators break blocks as you, so claims still hold. GregTech's own tools and their wear are not
  changed.
- A swapped-out part keeps its etched runes and attunements; put it on another tool.
