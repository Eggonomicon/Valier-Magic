# Fairy breeding 1.9: no dice, and powered Bowers

The user asked for this on 21 Dec 2026: "make fairy breeding deterministic like CropsNH" and "make fairy breeding houses have a magical one that runs on essentia (conservative) and or aspects like ordo shard, aer shard, etc. So solid or essentia fuel, and a EU powered one. Powered ones would ignore biome, lighting, temp, flowers, etc requirements."

They also gave four answers:
- **Pairs with several results:** the Bower has a target button.
- **Traits:** each comes from the better parent, one step up when both parents are equal. Nothing is hidden.
- **Mutations in powered Bowers:** they need a block under the Bower, like CropsNH.
- **Costs:** the Arcane Bower burns 1 shard per 8 cycles. The Electric Bower runs on MV.

## The rules (native fairies: `genetics/FaeBreeding`; bee fairies: `mirror/MirrorBreed`)

- **All young are alike.** A brood is one Heir plus the Sovereign's brood of Sprites (a bee fairy's fertility). Every one has the same genome, with both copies equal.
- **Species: the Bower's target.** The choices are each result the pair can mutate into, then "keep" (the Sovereign's own species). The first result is the default. Left-click the icon above the arrow to step forward, right-click to step back.
  - **The mutation happens** if its condition holds at the moment the young are left. In a powered Bower, the condition is the right block under it.
  - **Otherwise** the young keep the Sovereign's species. The bar under the icon is green while the mutation would happen.
- **Ranked traits:** native lifespan, glamour, brood, reach and weather; bee speed, lifespan, fertility, flowering, territory, the tolerances and the yes/no traits.
  - Each comes from the better parent.
  - When both parents are equal, it goes up `fae.equalStep` steps (default 1), to the best value.
  - A bee trait's next step is the next registered allele of the same kind. A tolerance's next step goes the same way one level up; NONE becomes BOTH_1.
- **The other traits:** native haunt, hours, boon and fancy; bee flower and effect.
  - They come from the Sovereign.
  - After a mutation, they come from the new species' template instead.

## Powered Bowers (`TileFaeBowerArcane`, `TileFaeBowerElectric`)

Neither one ticks. Fuel is taken when a cycle comes.

**What they ignore:**
- For native fairies: haunt, fancy, hours and weather.
- For bee fairies: climate, light, sky, rain and flowers. Flowers aren't planted either.
- Backlash (restless) still counts.

**Arcane Fairy Bower** (only when Thaumcraft is loaded):
- Burns one primal shard (Thaumcraft `ItemShard` 0 to 5) every `fae.arcaneShardCycles` cycles (default 8), from its shard slot.
- With no shard, it takes `fae.arcaneEssentia` primal essentia a cycle (default 2) from any `IAspectContainer` touching it.

**Electric Fairy Bower:**
- Uses `fae.electricEUt` EU a tick of work (default 64), paid a whole cycle at a time.
- Its buffer holds 2 cycles. It accepts up to `fae.electricVoltage` (default 128, MV) and 2 A a tick; higher voltage is refused.

**The block under a powered Bower, for a mutation:**
- **Native fairies** (`Catalyst.forCondition`):

  | Condition | Block under |
  |---|---|
  | Wildwood | a log (`logWood`) |
  | Meadow | grass |
  | Fen | clay |
  | Ember | netherrack |
  | Frost | packed ice |
  | Coast | sand |
  | Highland | stone bricks |
  | Arcane | lapis block |
  | Day | glowstone |
  | Night | obsidian |
  | Twilight | redstone lamp |
  | Full moon | quartz block |
  | New moon | coal block |
  | Constellation | `blockRockCrystal` |
  | Grove | bookshelf |
  | Heart | Beacon |

  Anywhere and backlash have no block; backlash is still checked as it is.
- **Bee fairies:**
  - The mutation's own block-below condition, if it has one.
  - Otherwise the block for its first climate, biome or daytime condition (the table in `MirrorBreed`).
  - Conditions with no block are still checked as the bee mod wrote them: a dimension, a date, a research, or GregTech's running-machine condition.

## Recipes

| Bower | Recipe |
|---|---|
| Arcane | IAI / ABA / IAI: I = Thaumium ingot, A = Balanced Shard, B = Fairy Bower |
| Electric | PCP / WBW / PHP: P = aluminium plate, C = good circuit, W = 1x annealed copper cable, B = Fairy Bower, H = MV machine hull |

## Clients

1.9 adds two blocks, so clients need 1.9: `acceptableRemoteVersions = "[1.9.0,1.10)"`.
