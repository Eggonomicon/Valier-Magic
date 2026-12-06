---
title: The age alloys
school: hybrid
ages: [ev, iv, luv, zpm, uv, uhv, uev, uiv, umv, uxv]
systems: [materials, forged-tools]
items: []
shots: []
codex:
quests: []
---
From EV on, each GregTech age has one **hybrid alloy** of the two arts: real GregTech materials (BartWorks
Werkstoffs, ids 31741 to 31751) with plates, rods, long rods, rings, frames, ingots, molten metal and GT hammer and
saw heads. Each is a step up in tool quality, durability and speed, so the forged tools and GT tools
made from them climb with the ages. Their parts mix the arts' own metals (Dawnstone from the Ember art, Starmetal from
the Starlight art) with the age's GregTech metal, and each age's alloy goes into the next.

## The alloys

| Alloy | Age | Made of | Blast furnace heat | Voltage | Mixed in | Tool quality | Durability | Speed |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Sunsteel | EV | Dawnstone + Starmetal + Titanium | 4,500 K | 1,920 EU/t | mixer (dusts) | 4 | 5,120 | 12 |
| Astralite | IV | Starmetal + TungstenSteel | 5,400 K | 7,680 EU/t | mixer (dusts) | 5 | 10,240 | 16 |
| Dawnforged Steel | LuV | Dawnstone + HSSG | 6,600 K | 30,720 EU/t | mixer (dusts) | 6 | 20,480 | 20 |
| Nova Alloy | ZPM | Naquadah + Sunsteel | 7,800 K | 122,880 EU/t | mixer (dusts) | 7 | 40,960 | 24 |
| Eventide | UV | Neutronium + Astralite | 9,000 K | 491,520 EU/t | mixer (dusts) | 8 | 81,920 | 28 |
| Cosmic Sunsteel | UHV | Sunsteel + CosmicNeutronium | 10,800 K | 1,966,080 EU/t | mixer (dusts) | 9 | 163,840 | 32 |
| Starforged Infinity | UEV | Infinity + Eventide | 11,700 K | 7,864,320 EU/t | mixer (dusts) | 10 | 327,680 | 36 |
| Transcendent Sunsteel | UIV | Sunsteel + TranscendentMetal | 12,600 K | 31,457,280 EU/t | Plasma Forge (molten metals) | 11 | 655,360 | 40 |
| SpaceTime Astralite | UMV | Astralite + SpaceTime | 12,600 K | 125,829,120 EU/t | Plasma Forge (molten metals) | 12 | 1,310,720 | 44 |
| Starmatter Eventide | UXV | Eventide + RawStarMatter | 12,600 K | 503,316,480 EU/t | Plasma Forge (molten metals) | 13 | 2,621,440 | 48 |
| Confluent Magmatter | UXV | MagMatter + Sunsteel + Astralite + Eventide | 12,600 K | 503,316,480 EU/t | Plasma Forge (molten metals) | 13 | 2,621,440 | 48 |

UXV has two: Starmatter Eventide and Confluent Magmatter, the meeting of every alloy before it.

## How they are made

1. **Mix** the parts' dusts in a GT mixer at the age's voltage (EV to UEV), with circuit 20 plus the number of dusts
   (22 for two, 23 for three). From UIV on, the **Plasma Forge** melts
   the parts' molten metals together at the age's voltage and coil heat instead.
2. **Smelt** the mixed dust in an electric blast furnace at the alloy's heat (BartWorks' own recipe; NEI shows
   the exact steps).
3. Every GT part comes from GregTech's own machines, as for any material.

## The early metals

| Metal | Age | Made of | Notes |
| --- | --- | --- | --- |
| Dawnstone | Steam/LV | copper + gold (1 : 1) | the Ember art's alloy; no blast furnace (melts at 1,350 K) |
| Starmetal | MV | iron dust bathed in liquid starlight | MV blast furnace (1,800 K); see [Starmetal](../sorcery/starmetal.md) |
| Duskmetal | MV | Dawnstone + Starmetal (1 : 1) | MV blast furnace (2,100 K); kindling and starlit at half in forged tools |

Durability doubles each age, quality rises by one and speed by four (the user's decision of 28 Nov 2026).
