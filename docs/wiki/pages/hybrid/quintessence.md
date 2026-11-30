---
title: Quintessence and the Workings
school: hybrid
ages: [lv, mv, hv, ev, iv, luv, zpm, uv, uhv, uev, uiv]
systems: [rituals, conversion]
items: [valiermagic:quintessence_crystal, valiermagic:quintessence_cluster, valiermagic:quintessence_bucket, valiermagic:heartstone]
shots: [wiki-block-quintessence_cluster.png, wiki-codex-page-confluence.quintessence.png, wiki-codex-page-confluence.heartstone_ev.png]
---
Quintessence is the third resource: neither ember nor starlight, made only by fusing both. Advanced Confluence pieces
run on it.

## The Fusion Working

- **How:** lay the **Sigil of Fusion** on a Confluence Stone and begin.
- **What it costs:** each batch fuses **16 ember and 1 starlight into every mB** (equal value: 64 EU of each).
- **How much:** a batch is 144 mB at LV and twice that for each age of the heartstone. It goes into the stone's tank,
  and the next batch begins by itself while the circle can pay.
- **Mild risk:** a batch cut short (ring broken, heartstone taken) is lost as harmless sparks.

## Fluid and crystal

- **The fluid:** Quintessence is an ordinary fluid (`quintessence`). Valier pipes and barrels, GT pipes, tanks and cells
  and AE2 fluid storage all carry it.
- **Crystals:** a GT Fluid Solidifier sets 144 mB into a **Quintessence Crystal** (Ball mold) and 1,296 mB into a
  **Quintessence Cluster** (Block mold). A Fluid Extractor melts them back at 100%.
- **Counting:** a crystal counts as 144 mB wherever Quintessence is asked for. The stone and the hatch melt crystals
  into the circle's tank.

## What Workings cost

A Working of age *t* (LV = 1) takes:
- `100 x 2^(t-1)` mB of Quintessence: 100 at LV, 1,600 at IV, 12,800 at UV;
- `1,600 x 4^(t-1)` ember;
- a sixteenth of that in starlight.

It runs for twenty seconds. The numbers are in `valiermagic.cfg`, category `confluence`.

## Heartstones

The **LV Heartstone** is crafted from steel and Dawnstone plates, Rock Crystal, a Kindled Crystal and LV circuits.
Each later heartstone is a Working in a circle of the age below:
- on the stone, the age's circuit;
- on the plinths, two of its GT plates and two of its Valier alloy plates;
- from EV on, the trophy of the last summoned boss.

| Heartstone | GT plates | Alloy plates | Trophy | Other magic mods (`confluence.crossMod = deep`) |
| --- | --- | --- | --- | --- |
| MV | aluminium | Duskmetal | | |
| HV | stainless steel | Starmetal | | |
| EV | titanium | Sunsteel | Warden's Heart | Void Metal plate (light: twice the Quintessence) |
| IV | tungstensteel | Astralite | Starfallen Crest | |
| LuV | HSS-G | Dawnforged Steel | Twin Heart | |
| ZPM | naquadah alloy | Nova Alloy | Colossus Gear | Ichorium plate (light: twice the Quintessence) |
| UV | neutronium | Eventide | Dissonant Shard | |
| UHV | cosmic neutronium | Cosmic Sunsteel | Starless Core | Awakened Core (light: twice the Quintessence) |
| UEV | infinity | Starforged Infinity | Aurora Scale | |
| UIV | transcendent metal | Transcendent Sunsteel | Forge-Father's Hammerhead | |

The UMV and UXV heartstones come from the guardians of the Confluence Realm, in the deep tiers (Valier Magic 1.5).

`confluence.crossMod = deep` (the default) ties some recipes from EV up to other magic mods' materials, as GTNH does.
A tie whose mod is missing falls back to its light recipe by itself. `light` makes Valier Magic stand alone.
