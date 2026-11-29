---
title: Heart of the Forge
school: embers
ages: [uev]
systems: [ember-sources, multiblocks]
items: [valiermagic:heart_of_the_forge, valiermagic:starforged_frame, valiermagic:heartfire_catalyst, valiermagic:reawakened_core]
shots: [wiki-block-heart_of_the_forge.png, wiki-block-starforged_frame.png, wiki-item-heartfire_catalyst_0.png, wiki-codex-page-embers.heart_of_the_forge.png]
codex: embers.heart_of_the_forge
quests: [embers.uev.heart_of_the_forge]
---
The UEV ember source: a 3x3 multiblock on a cradle of Starforged Frames that burns Heartfire Catalysts for a fixed 65,536 ember a tick.

## How to build it
Every part comes from a UEV assembler. The Heart is built round a Reawakened Motive Core and a
[Dawn Reactor Mk II](/pages/embers/dawn-reactor-mk2.html); the same core also goes into the
[Confluence Crown](/pages/embers/confluence-crown.html) and the Grandhammer's head.

1. Lay nine Starforged Frames flat in a 3x3. This is the cradle.
2. Place the Heart on top of the middle frame. It builds its eight edges round itself, so the eight spaces must be free.
3. Breaking any block of it breaks the whole Heart and drops the catalysts inside.

## How to use it
1. Right-click any block of the Heart with Heartfire Catalysts to put them in (four slots). An empty hand takes them
   back out.
2. Put ember stores against it: an [Ember Singularity](/pages/embers/ember-singularity.html) on top, or
   [Crystal Cells](/pages/embers/crystal-cell.html) against its outer faces. It pushes into all of them.
3. Emitters placed on any of its nine blocks pull from its store.
4. To send ember further, right-click the target with the Tinker's Hammer, then the Heart (within 32 blocks, same
   dimension). It sends one burst a second ([Ember transport](/pages/embers/ember-transport.html)).

It never takes ember in.

## Energy and limits
| What | Value | Config (`embers.uev`) |
| --- | --- | --- |
| Output while a catalyst burns | 65,536 ember a tick, never more | `heartRate` |
| One Heartfire Catalyst | 1,200 ticks of output (78,643,200 ember) | `catalystTicks` |
| Store | 16,000,000 ember | `heartBuffer` |
| Push into stores beside it | at most 131,072 ember a tick | `heartPush` |
| Burst to its linked target | 2,621,440 ember, once a second | `heartBurst` |
| Frames needed under it | 9 | `heartFrames` |

A catalyst is only spent while ember is made: if the store fills, the Heart stops and keeps the rest of the catalyst
for later.

## Automation
- Only the centre block takes items. With frames under it and edges round it, its top face is the only free one, so a
  pipe or hopper has to come in from above. Nothing comes out by pipe.
- Ember leaves three ways: its push into stores beside any of its blocks, emitters on it, and bursts to a linked
  target.
- WAILA: "Awake and burning", "Idle: put Heartfire Catalysts in", "Asleep: 7 of 9 Starforged Frames under it" or
  "Stopped: its store is full and nothing takes the ember"; the catalyst's seconds left, the stores beside it and the
  linked target. Sneak for the output cap, the ember made and the bursts sent.

## Tips
- One catalyst lasts 60 seconds at full output, so a Heart running flat out burns about one catalyst a minute.
- If you want catalysts piped in, keep the centre's top free and put the stores against the sides instead of a
  Singularity on top.
- With no catalyst, no cradle, or a full store and nowhere to push, it sleeps and costs no server time.
- At UXV the [Eternal Forge](/pages/embers/eternal-forge.html) replaces it and needs no fuel at all.
