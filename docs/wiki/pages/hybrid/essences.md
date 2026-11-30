---
title: Essences and elixirs
school: hybrid
ages: [lv, mv, hv]
systems: [alchemy]
items: [valiermagic:confluence_ampoule, valiermagic:essence_oil, valiermagic:conjoining_vessel, valiermagic:vapour_censer]
shots: []
---
An essence is a star aspect and an ember aspect joined (1.2). There are eighty, one for each pair. The star aspect sets
what it does (Sorcery's sixteen effects); the ember aspect sets how.

## The ember modifiers

| Ember aspect | Modifier | Effect |
|---|---|---|
| Iron | long | twice the duration |
| Copper | spread | a splash or vapour reaches your team within 8 blocks (16 from a censer) |
| Lead | steady | milk doesn't clear it (damage never clears an elixir) |
| Silver | pure | one level stronger |
| Dawnstone | quick | half the duration, one level stronger |

## Making essences

- **Athanor (Conjunction):** a star salt, an ember salt, a salt dust and 25 mB of Quintessence make 1,000 mB. The
  coils must be at least the star aspect's age.
- **Conjoining Vessel (LV):** a star salt, an ember salt and 1,000 mB of water make 500 mB over 10 s, on 2 ember a tick.
  If its ember runs out mid-brew, the brew spoils into **Muddied Essence**, which the Athanor calcines back into salts.
  Salts go in by hand, hopper or pipe; water in by pipe; essence out by pipe or into an Ampoule (right-click).
- Essences are plain fluids: GT canners, pipes, tanks and AE2 fluid storage all handle them.

## Using them

- **Confluence Ampoule:** holds 1,000 mB of one essence (four doses). Drink a dose (3 minutes before modifiers), or sneak
  and use it to splash a dose on your team within 4 blocks.
- **Essence Oil:** 250 mB of an essence and an Emberglass make four. Use an oil from the hotbar to oil the weapon in the
  slot to its right: its next 64 hits carry the star aspect's on-hit effect.
- **Vapour Censer (HV):** pipe in an essence and feed it ember. Every 20 s, while any of the owner's team is within
  8 blocks, it spends 50 mB and 100 ember and gives each of them the essence for 45 s. With nobody near, it spends
  nothing.

## Who it touches

Elixirs, splashes, vapours and oils only ever help your own team (ServerUtilities teams). An oiled hit on a player
happens only where PvP and claims allow the hit at all.
