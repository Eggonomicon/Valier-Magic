---
title: Eternal tools (unbreakable)
school: sorcery
ages: [uv]
systems: [forged-tools]
items: [valiermagic:celestial_altar]
shots: [wiki-sorcery-eternal-grid.png, wiki-sorcery-eternal-waila.png, wiki-sorcery-eternal-tooltip.png]
codex: sorcery.eternal_tools
quests: []
---
**Eternal** is the last step for a forged tool: it never wears and never breaks again. Unbreakable belongs to the
**whole tool**, so it stays through any part swap.

## What you need

- A forged tool woven to **Reinforced III** at the Dawnstone Anvil (the Ember art's Reinforcing Mesh I, II and III).
- A working [Celestial Crafting Altar](celestial-altar.md) (UV), in its pillars.
- **32,000 starlight and 16,000 ember**, fed while it works.

## The grid

```
C F C      C  UV circuit (circuitSuperconductor), four
P T P      F  UV Field Generator, two
C F C      P  Eventide plate (Neutronium if the pack has no Eventide), two
           T  the Reinforced III tool
```

## How it works

1. Lay out the grid. The altar starts as soon as the pattern is complete.
2. Over **1,200 ticks** (a minute) it draws about **26.7 starlight and 13.3 ember a tick**. The altar holds only
   16,000 starlight, so feed it from a **Starlight Collector or Celestial Array** and from **ember emitters**
   (its ember buffer is 16,000).
3. Short of either, it pauses and **keeps its progress**. WAILA shows the progress and what it waits for.
4. The tool comes out **Eternal and mended**. One of each ring item is used.

The tool's tooltip and WAILA show "Unbreakable". An Eternal tool can't be made Eternal again.
