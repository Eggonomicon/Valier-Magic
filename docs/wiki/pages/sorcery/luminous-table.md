---
title: Luminous Crafting Table
school: sorcery
ages: [lv]
systems: [starlight, altars]
items: [valiermagic:luminous_table]
shots: [wiki-block-luminous_table.png, wiki-sorcery-luminous-table-gui.png, wiki-sorcery-luminous-table-pattern.png, wiki-sorcery-luminous-table-waila.png, wiki-sorcery-nei-luminous-table.png]
codex: sorcery.luminous_table
quests: [starlight.table]
---
The first altar. A 3 x 3 crafting grid that works by starlight: it gathers starlight at night and crafts its recipes
over time once it holds enough.

## How to use it

1. Place it **under the open sky**, on a good spot (check with the Resonating Wand).
2. Lay out a recipe in the grid. NEI shows its recipes (the Luminous Crafting Table page).
3. At night it fills its buffer (**1,000 starlight**; 1 a tick at the best spot on a clear full-moon midnight). When
   it holds the recipe's starlight it crafts, one tick at a time, into the output slot.
4. Take the result from the output slot, or pipe it out of the bottom.

Changing the grid starts the craft over. The first craft opens the codex's **Crafting by Starlight** research.

## Pipes and automation

- Pipes put items in from the top and sides and take results from the bottom.
- The table **remembers the pattern**: a cell emptied by crafting keeps its item (drawn faded), so pipes refill it.
  Items are spread evenly over the cells of each kind, so one pipe can feed a whole pattern. Click a faded cell with
  an empty hand to forget it.
- Lenses on top and starlight from neighbours (the Starlight Network, the Ember Prism) top up its buffer.

## WAILA

WAILA shows the starlight held, the recipe and its progress, or what it still needs. Sneak to see the gathering
rate.
