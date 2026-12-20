# Mirrored fairies (Valier Magic 1.8, `fae.mirror`)

Fairies make every resource bees make. Every bee species in the pack has a matching fairy, found once at load
complete: 487 on GTNH 2.9.2, from Forestry, Extra Bees, MagicBees, GregTech, GT++, Gendustry and Computronics. A
pack update's new bees get fairies with no code change. Bees stay in the pack, and existing apiaries keep working.

## What a mirrored fairy is
- **The item.** One item, `valiermagic:mirror_fairy`. Its damage is the caste: 0 Sprite (drone), 1 Heir (princess),
  2 Sovereign (mated queen). Its NBT is the bee's own (genome, mate, health, analysis). Nothing is saved by index.
- **Names and art.** Names read "Copper Fairy Heir". The item is drawn with the fairies' own body, wing and mark
  pictures, tinted with the bee's two colours. Round a working Bower they fly in the fairy look whose glow is nearest
  the bee's colour (`MirrorFairies.lookIndex`).
- **Tooltip.** It is Forestry's own (genes once analysed), plus the caste and life.

## In a Fairy Bower
- **Pairing and work.** An Heir and a Sprite pair into a Sovereign at once. A Sovereign works one cycle every
  `fairy.mirror.cycleTicks` (550, Forestry's own) on the Bower's clock; the Bower never ticks.
- **Forestry's own rules.** Each cycle follows Forestry's Apiary logic: the bee's own work checks (climate, light,
  sky, rain, cave), its flowers, `produceStacks`, a chance to plant a flower, and ageing. At death it leaves an Heir
  and Sprites through the bee's own `spawnPrincess`/`spawnDrones`. So every product, specialty, mutation and
  mutation condition is the bee mods' own (GT's block-below and dimension rules, MagicBees' research rules).
- **The Bower as housing.** `BowerHousing` is an `IBeeHousing` at the Bower's place. Its modifier is
  `fairy.mirror.production` 0.25 (an Apiary 0.1), `lifespan` 1 and `mutation` 1. Its owner is the placer, for
  breeding records and research-gated mutations.
- **Left out, for speed.** Bee effects (an Apiary runs them every tick) and tree pollination.
- **Errors.** The bee's error lights the Bower's lamp: flower → fancy; space; rain → weather;
  light/night/sky → hours; anything else → haunt. WAILA shows the bee's own words.
- **Catch-up.** A Bower catches up at most `catchUpCycles` (64) missed cycles when its chunk loads, stopping at the
  first that can't work.
- **Flowers.** The flower found is re-checked with one block test; a full search runs only when it goes, or every
  `flowerRecheckCycles`.

## Getting them
- **Glamour.** Any bee plus one Fairy Dust (shapeless) makes that very bee's fairy, every gene kept.
- **Fairy Hollows.** A Hollow also frees an Heir and a Sprite of a root species (one no mutation makes) living in
  that climate, at `hollowChance` 0.5.
- **Wild fairies.** One caught with the net is a root species living there at `wildChance` 0.2.
- **Breeding.** Everything else is bred, as with bees.

## NEI
- **Fairy Bower: produce.** For each species, the Heir and its bee's products with their chances; specialties are
  marked.
- **Fairy Bower: breeding.** Every non-secret bee mutation as fairies, with its base chance and special conditions.
- **Lookups.** R on a comb shows the fairies that make it. U on a fairy, or on a real bee, shows its produce and
  breeding.

## Self-tests `fairy.mirror.*`
- `registry`: every species is mirrored; every fairy is its bee, both ways; looks.
- `glamour`: 3 species × 3 castes.
- `produce`: every species with products makes them through a Bower's housing (470/470 on 2.9.2).
- `bower`: a real Bower on its clock pairs, works, ages and leaves young.
- `mutation`: Forest × Meadows gives Common through a Bower.
- `perf`: a cycle costs 0.0094 ms, and 64 Bowers at 550 ticks cost 0.0011 ms a tick.

## Performance
- Nothing ticks. One cycle per Sovereign per 550 ticks.
- Item drawing reads the species from the genome's first chromosome, cached per tag.
- NEI builds each species' Heir once.
