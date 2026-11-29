---
title: Ember Turbine
school: embers
ages: [iv]
systems: [conversion, eu-links, power, multiblocks]
items: [valiermagic:ember_turbine, valiermagic:astralite_rotor]
shots: [wiki-block-ember_turbine.png, wiki-item-astralite_rotor_0.png, wiki-codex-page-embers.ember_turbine.png]
codex: embers.ember_turbine
quests: [embers.iv.ember_turbine]
---
The Ember Turbine turns ember into GregTech power at IV: 6 EU per ember, in whole amps of 8,192 V, out of the bottom of its centre.

## How to build it
- Astralite Turbine Rotor: in an IV assembler (7,680 EU/t, 20 s) from 4 Astralite plates, a long Astralite rod and 2 tungstensteel rings.
- The turbine: by hand from an IV hull, two rotors, two [Ember Dynamos](/pages/core/ember-eu.html), Astralite plates and IV circuits.
- Place the centre with a free 3x3 around it: it builds its own casing. Breaking any part takes the whole turbine down.

## How to use it
1. Put an IV cable, an IV machine or a Valier Grid Plug directly under the centre.
2. Feed it ember. Link emitters, relays or a [Geyser Tap](/pages/embers/archaic-geysers.html) to it with the Tinker's Hammer: right-click the centre to remember it (the casing blocks don't count), then the source. Or put a receptor on the centre's top.
3. It sends power as soon as it holds the ember for one amp.

## Energy and limits
- 6 EU per ember (`embers.iv.turbineEuPerEmber`): one amp of IV is about 1,365 ember.
- At most 2 amps a tick (`embers.iv.turbineAmps`), 16,384 EU/t, which would need about 54,600 ember a second. In practice the feed sets the output: every 1,000 ember a second is 300 EU/t.
- It holds 64,000 ember (`embers.iv.turbineCapacity`).
- The [Ember Dynamo](/pages/core/ember-eu.html) makes 4 EU per ember and the Ember Kindler takes 8 EU for one ember, so nothing gains by going round. See the [ember, starlight and EU guide](/guides/ember-starlight-eu.html).

## Automation
- Power leaves only through the bottom face of the centre; it takes no EU in.
- Ember comes from bursts aimed at the centre and from a receptor on its top, never from below. It gives no ember out.
- Without the ember for an amp it sleeps; with nothing below that takes its power, it looks again every second.
- WAILA: "Sending N EU/t down (8192 V, up to 2 A)", "N ember an amp", and "Nothing below takes IV power: a cable or machine under the centre" when that is the problem; sneaking adds the total EU sent.

## Tips
- Use cable that carries 2 A of IV.
- A Geyser Tap linked to it: a geyser's 1,200 to 2,400 ember a second gives 360 to 720 EU/t.
- Its 64,000 store takes a whole Geyser Tap burst (2,560) where a receptor or relay would lose part of it.
