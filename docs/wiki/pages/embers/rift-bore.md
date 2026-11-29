---
title: Rift Bore
school: embers
ages: [umv]
systems: [ember-sources, multiblocks, power]
items: [valiermagic:rift_bore, valiermagic:spacetime_catalyst]
shots: [wiki-block-rift_bore.png, wiki-item-spacetime_catalyst_0.png, wiki-codex-page-embers.rift_bore.png]
codex: embers.rift_bore
quests: [embers.umv.rift_bore]
---
A UMV 3x3 that digs ember out of the void between dimensions, at any height in any dimension, paid with GregTech
power or Spacetime Catalysts.

## How to build it
A UMV assembler makes it from a UMV hull and an [Ember Bore](/pages/embers/ember-bore.html), with SpaceTime Astralite
and spacetime plates. Unlike the Ember Bore it needs no deep rock and no ember density.

Place it where the eight blocks round it are free: it builds its own edges. Breaking any block of it breaks the whole
bore and drops what it holds.

## How to use it
1. Run a GT cable to any of its nine blocks (a Valier Grid Point works too). It takes any voltage up to UMV, at most
   4 amps a tick.
2. Or put Spacetime Catalysts in its catalyst slot: right-click it with them, or pipe them in. When it has no EU for a
   dig, a catalyst pays instead.
3. Put ember stores against any of its blocks (an [Ember Singularity](/pages/embers/ember-singularity.html) under
   it), or emitters on it. It never takes ember in.
4. Take Void Ember Cells from its eight output slots with an empty hand, or by pipe.

## Energy and limits
| What | Value | Config (`embers.umv`) |
| --- | --- | --- |
| A dig | every 20 ticks, 10,485,760 ember | `riftDigTicks`, `riftEmberPerDig` |
| EU a dig | 73,400,320 (7 EU an ember) | `riftEuPerEmber` |
| Amps it takes | at most 4 a tick, any voltage | `riftAmps` |
| EU buffer | 293,601,280 (four digs) | |
| Ember store | 41,943,040 | `riftBuffer` |
| Push into stores beside it | at most 1,048,576 ember a tick | `riftPush` |
| Void Ember Cell | one every 4 digs | `riftCellEvery` |
| Spacetime Catalyst | pays for 256 digs | `catalystDigs` |

A dig a second costs about 3,670,016 EU/t. Seven EU an ember is more than the
[Ember Turbine](/pages/embers/ember-turbine.html) makes back (6), so rift ember never pays for its own power.

## Automation
- Cables, pipes and emitters work on all nine blocks. Pipes put catalysts in and take cells out.
- A cell made while the eight output slots are full is lost: pipe them out.
- It sleeps with no EU and no catalyst, or with a full store and nowhere to push, and costs no server time then.
- WAILA: "Digging the rift" or why it stopped (no EU and no catalyst, or a full store), its EU buffer and EU/t coming
  in, catalyst digs left and the stores beside it. Sneak for digs, ember made and cells.

## Tips
- Four amps of UHV (8,388,608 EU/t) or more keep up with a dig every second; below that it digs as fast as the EU
  comes in.
- Don't feed it UXV: one UXV amp (536,870,912 EU) is more than its whole EU buffer, so it takes none.
- Four of its own cells, a spacetime plate and two SpaceTime Astralite plates make a Spacetime Catalyst, so it can run
  where no cable reaches.
- Void Ember Cells give 16,000 ember each in an [Ember Activator](/pages/embers/ember-activator.html) or
  [Dawn Reactor](/pages/embers/dawn-reactor.html), and go into [Spacetime armour](/pages/embers/spacetime-armour.html).
  See [Endgame jars](/pages/embers/endgame-jars.html).
