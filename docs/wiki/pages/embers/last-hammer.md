---
title: The Last Hammer
school: embers
ages: [uev, uxv]
systems: [forged-tools]
items: [valiermagic:forged_hammer]
shots: [wiki-codex-page-embers.last_hammer.png, wiki-codex-page-embers.grandhammer.png]
codex: embers.last_hammer
---
The final forged tool: a Confluent Magmatter hammer with the confluence core fitted, which runs every other forged
trait at once, capped.

## How to build it
A UXV assembler makes it whole in 300 seconds: 10 Confluent Magmatter plates, 3 rods and a ring, 2 Eternal Sparks,
2 Stellar Hearts, 4 UXV circuits and programmed circuit 13. There is no Dawnstone Anvil step.

The confluence core on its own comes from the same assembler in 60 seconds: 4 Confluent Magmatter plates, an Eternal
Spark, a Stellar Heart, a UXV circuit and programmed circuit 14.

The item cards below are forged hammers of other metals; the recipe card is the Last Hammer's.

## How to use it
1. Mine with it like any forged hammer: it breaks the 3x3 round the block you hit
   ([Hammers and excavators](/pages/core/forged-aoe.html)).
2. Fit a spare confluence core into another forged tool at the [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html),
   as a part the tool lacks ([Forged tools](/pages/core/forged-tools.html)).

## Energy and limits
- The core (part kind 13, trait level 14, `coreLevel`) carries every other registered forged trait: 13 in this build,
  among them kindling, radiant, starlit, astral, nova, nightfall, cosmic, starmatter and confluent.
- Each runs at power 30 (`lastHammerTraitPower`), or at the core's own power if that is lower, so every trait's own
  caps hold.
- Together they add at most +100% mining speed (`lastHammerSpeedCap`) and +100% damage (`lastHammerDamageCap`).
- Traits that cost ember still take it from your jars.
- A trait the tool already carries is not run twice.
- Confluent Magmatter parts carry the confluent trait: +5% mining speed and damage for each other trait on the tool,
  at most +50% (`confluentStep`, `confluentCap`).
- A plain Forged Confluent Magmatter Hammer has harvest level 13 and 4,587,520 uses.

Keys in `embers.uxv`. The traits themselves are on [Forged traits](/pages/core/forged-traits.html).

## Before it: the Grandhammer of the Confluence (UEV)
A forged hammer whose Starforged Infinity head is forged in a UEV assembler with a Reawakened Motive Core (8 plates,
2 rods, the core and 2 UEV circuits). Set the head on a binding and handle at the Dawnstone Anvil.

- Its reach trait also breaks the outer ring of the 5x5: up to 16 more blocks a swing (`grandhammerRing`), each paid
  with 1,000 ember from your jars (`grandhammerEmber`).
- The ring follows the hammer's own rules: claims, harvest level and hardness. Sneak to break a single block.
- Starforged Infinity parts also carry the starforged trait: up to all the speed lost in the air or under water given
  back, and up to +25% damage.

Keys in `embers.uev`.

## Tips
- Keep a [Starforged or Transcendent jar](/pages/embers/endgame-jars.html) on you: the Grandhammer's ring and some of
  the core's traits run on ember.
- Without Confluent Magmatter in the pack, the core and the hammer fall back to GregTech's magmatter, then spacetime,
  infinity, cosmic neutronium or neutronium.
- The Last Hammer is one of the eight UXV entries that open Ascension, the capstone of the Ember tab.
