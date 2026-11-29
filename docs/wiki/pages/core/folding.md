---
title: Folding
school: core
ages: [mv]
systems: [forged-tools]
shots: [wiki-codex-page-confluence.part_folding.png]
codex: confluence.part_folding
---
Folding a head at the Starforge raises it one grade. A plain head gives 85% of the nearest GregTech tool, two folds match it, four folds reach 110%.

## How to use it
1. Put a forged head (any kind, hammer and excavator heads too) in the [Starforge](/pages/hybrid/starforge.html)'s host slot, by hand or pipe.
2. Keep the Starforge fed with ember and starlight. It folds the head once and moves it to its output slot.
3. Take it out and put it back for the next fold, up to four.
4. Build the head into a tool, or [swap](/pages/core/forged-tools.html) it into one you have.

A folded head is named "(folded x2)" and so on; a tool's tooltip shows its head as "Steel +2".

## What each fold gives
Percentages are of the GregTech tool of the head's metal (the hard hammer for pickaxe, shovel, sword and the LuV tools, the saw for the axe).

| Folds | Speed and damage | Uses (+10% a fold) capped at | Host tier |
| --- | --- | --- | --- |
| 0 | 85% | 100% | from the parts |
| 1 | 92.5% | 100% | +1 |
| 2 | 100% | 100% | +2 |
| 3 | 105% | 105% | +2 |
| 4 | 110% | 110% | +2 |

An all-steel forged pickaxe, worked out from those rules (the plain one matches its tooltip):

| Folds | Speed | Damage | Uses | Host tier |
| --- | --- | --- | --- | --- |
| 0 | 3.8 | 4.25 | 896 | 3 |
| 2 | 4.5 | 5.0 | 1,024 | 5 |
| 4 | 4.95 | 5.5 | 1,126 | 5 |

## Energy and limits
Each fold costs 1.6 times the last, from `embers.sockets` `forgeEmber` (2,000) and `forgeStarlight` (100):

| Fold | Ember | Starlight |
| --- | --- | --- |
| 1st | 2,000 | 100 |
| 2nd | 3,200 | 160 |
| 3rd | 5,120 | 256 |
| 4th | 8,192 | 410 |

In `embers.forged`, `maxFolds` (0 to 4, default 4) sets how far a head can go; `plainFactor` (0.85) and `ceiling` (1.1) set the two ends.

## Automation
Pipes put heads in and take folded ones out, as with tempering. The Starforge only starts a fold while its output slot is empty. Its WAILA shows "Next: fold" with the head and the grade it will reach.

## Tips
- The first two folds raise the host tier: more sockets, and every trait in the tool grows stronger. The third and fourth add speed, damage and uses only.
- Folds stay with the head through every swap.
- Only folding lifts a tool's base numbers past the GT tool. Traits and [reinforcing](/pages/core/reinforcing.html) work on top of them.
