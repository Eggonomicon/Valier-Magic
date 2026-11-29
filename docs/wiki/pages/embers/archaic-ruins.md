---
title: Small Ruins and Ancient Golems
school: embers
ages: [steam]
systems: [world]
items: [valiermagic:brick_archaic, valiermagic:archaic_bricks, valiermagic:ancient_motive_core, valiermagic:archaic_light, valiermagic:archaic_edge, valiermagic:ashen_tile, valiermagic:ashen_brick]
shots: [wiki-block-archaic_bricks.png, wiki-block-archaic_light.png, wiki-item-ancient_motive_core_0.png, wiki-item-brick_archaic_0.png, wiki-codex-page-embers.ancient_golem.png]
codex: embers.ancient_golem
quests: [embers.codex]
---
Small Ruins are old shrines of archaic brick hidden underground, each guarded by an Ancient Golem. The golem drops the Archaic Bricks and Ancient Motive Core you need to start Embers.

## Where to find them
- **Small Ruins**: a 7 by 7 shrine, six blocks high, of archaic bricks, ashen tiles and ashen bricks with an Archaic Light on top. It sits in solid stone between y 8 and 12 blocks below the surface, in the Overworld: beside a cave where there is one, otherwise buried, so mining finds it. Valier's land has hardly any caves, so most ruins there are buried. Each 8 by 8 chunk region has one candidate chunk (`embers.world.ruinRegionChunks`) and a 35% chance (`embers.world.ruinChance`) of a ruin there.
- **How many**: about one ruin per 270 chunks. On a copy of Valier's world, retro-gen placed 476 ruins in 128,361 chunks; the rest of the candidates had no stone site or were too close to claims or builds.
- **Fewer ruins (server operators)**: lower `embers.world.ruinChance` (0 turns new ruins off) or raise `embers.world.ruinRegionChunks` (2 to 64; 16 means one candidate per 16 by 16 chunks, a quarter as many). A change only affects chunks that have not had their ruin pass yet; ruins already placed stay.
- Ruins also appear in old chunks as they load (retro-gen), but never near claims, player-placed blocks or places players have spent time.
- **Ancient Golems** also spawn on their own in cold, dry, snowy, hot and ocean biomes (spawn weight 8, `embers.world.golemSpawnWeight`; 0 means only at ruins).
- A ruin's golem tells players near it that they have found a ruin.

## Fighting the golem
- 40 health, 6 attack damage. It can't be knocked back and fire doesn't hurt it.
- Every 5 seconds it fires an ember bolt (4 damage) at its target.
- It drops 4 to 11 Archaic Bricks and one Ancient Motive Core.

## What the drops are for
- **Ancient Motive Core**: the [Ancient Codex](/pages/embers/ancient-codex.html), and preparing a host at the [Dawnstone Anvil](/pages/hybrid/dawnstone-anvil.html) so it can take heat. Each host needs one, so golems stay worth hunting.
- **Archaic Brick**: the Ancient Codex; 4 make a block of Archaic Bricks.
- At EV the [Exchange Tablet](/pages/embers/alchemy.html) can copy Archaic Bricks (from a Caminite Brick) and Ancient Motive Cores (from an Ember Crystal).

## Tips
- Bring a bow or a shield: the bolts hurt more than the punches early on.
- Archaic Lights, Archaic Edges, Ashen Tiles and Ashen Bricks have no recipe; mine them from the ruin if you want them for building.
- Finding a ruin and meeting a golem both count as research hints in the Codex.
