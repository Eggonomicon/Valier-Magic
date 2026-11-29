---
title: Stamper
school: embers
ages: [steam]
systems: [metalwork]
items: [valiermagic:stamper, valiermagic:stamp_base, valiermagic:bin, valiermagic:stamp_bar, valiermagic:stamp_plate, valiermagic:stamp_flat, valiermagic:stamp_bar_raw, valiermagic:stamp_plate_raw, valiermagic:stamp_flat_raw]
shots: [wiki-block-stamper.png, wiki-block-stamp_base.png, wiki-block-bin.png, wiki-item-stamp_plate_0.png, wiki-codex-page-embers.stamper.png]
codex: embers.stamper
quests: [embers.stamper]
---
The Stamper presses molten metal on a Stamp Base into GregTech ingots and plates, using a stamp you choose.

## How to build it
- **Stamper**: Caminite Bricks, a copper plate and a block of iron (or an LV assembler).
- **Stamp Base**: iron plates, a bucket and Caminite Bricks (or an LV assembler).
- **Bin**: seven iron plates.
- **Stamps**: shape Caminite Blend into a Raw Bar, Plate or Flat Stamp and fire it in a furnace.

The layout, top to bottom: Stamper, one empty block, Stamp Base, Bin. The Stamper faces away from the block it hangs on, so hang it under a ceiling block.

## How to use it
1. Right-click the Stamper with a stamp to put it in (an empty hand takes it out).
2. Feed the Stamper ember with a receptor.
3. Pipe molten metal into the Stamp Base, or put an item on it.
4. Each stamp lands in the Bin below the base, or drops in the gap if there is no Bin.

| Stamp | Takes | Makes |
| --- | --- | --- |
| Bar Stamp | 144 mB (`embers.stamper.barMb`) | one ingot |
| Plate Stamp | 216 mB (`embers.stamper.plateMb`) | one plate |
| Flat Stamp | an Ember Crystal on the base | 6 Ember Shards |

The outputs are GregTech's own ingots and plates (Dawnstone too). The forged-tool part stamps also work here: see [Forged parts](/pages/core/forged-parts.html).

## Energy and limits
- 160 ember a stamp (`embers.stamper.emberPerStamp`), about one stamp every 4 seconds; EV [accelerators](/pages/embers/hv-machines.html) stamp sooner for the same ember.
- The Stamper holds 8,000 ember; the base holds 1,500 mB and one item.
- A plate takes 216 mB because GT's Steam Age makes 2 plates from 3 ingots, and so does this.

## Automation
- Stamp Base: molten metal by pipe, items by hopper or pipe; nothing comes out of it.
- Bin: catches the result and items dropped into its top; hoppers and pipes take from its sides and bottom. It holds one stack.
- WAILA on the Stamper shows the next result and time, "Needs 160 ember a stamp", or "No recipe: needs a stamp, and a Stamp Base two blocks in front with metal".

## Tips
- Melter, Stamper and a Bar Stamp turn ores straight into ingots at 2 per ore.
- Dawnstone from the [Mixer Centrifuge](/pages/embers/mixer-centrifuge.html) needs the Bar or Plate Stamp to become solid.
- The Flat Stamp loses no ember: 6 Shards hold 2,400, as one Crystal does.
