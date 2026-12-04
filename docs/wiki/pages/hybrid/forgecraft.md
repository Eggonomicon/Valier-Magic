---
title: Forgecraft
school: hybrid
ages: [steam, lv, mv, hv, ev, iv, luv, zpm, uv, uhv, uev, uiv, umv, uxv]
systems: [forged-tools, weapons, sockets]
items: [valiermagic:forged_shield, valiermagic:forged_bow, valiermagic:forged_crossbow, valiermagic:forged_ammo, valiermagic:forged_felling_axe, valiermagic:forged_scythe]
shots: [wiki-forge-3-creative-tab.png, wiki-item-forged_shield.png, wiki-item-forged_bow.png, wiki-item-forged_crossbow.png, wiki-item-forged_felling_axe.png]
---
Forgecraft (1.7) takes the forged tools further: armour (its own page), shields, bows and crossbows built from parts,
a felling axe and a scythe, a trait for every GT metal, mastery earned by use, and the Grand Forge (its own page).
Every number comes from the metal's GT data, and a piece's strength from the age of its face's metal.

## Shield (Steam)

A shield plate (cast in the Stamper from 4 ingots), a rim (a GT ring) and a grip (a GT rod), at the Dawnstone Anvil.
Hold use to raise it.

- **Blocking:** raised, it takes a share of each blow from the front. That share is half with bronze, rising with the
  plate's age to nine tenths at the top, plus a little for each of two folds.
- **Wear:** a use for each point of damage it takes.

## Bow (LV) and crossbow (HV)

- **The bow:** limbs (two GT rods and a plate in a GT assembler), a grip (a GT rod) and a string (string, or a GT fine
  wire, which draws 2 ticks faster).
  - **Draw:** 22 ticks at Steam, one less for each age of the limbs.
  - **Speed:** 4% more for each age, and 5% for each of two folds.
  - **Ammo:** forged arrows first, then plain arrows. One use a shot.
- **The crossbow:** a forged bow on the anvil with a stock (a GT rod) and a GT spring beside it. Its grip comes back.
  - Hold use to load a forged bolt; use again to shoot.
  - Slower to load (36 ticks at Steam, 20 at its fastest), but faster and harder hitting than the bow.
- **Ammo:**
  - Forged arrows: a GT arrowhead, a stick and a feather make four.
  - Forged bolts: a GT bolt, a stick and a feather make two.
  - Their damage comes from the head's metal, and a shot one comes back as itself.

## Felling axe and scythe (LV)

Both are forged tools: a head from a GT assembler (four plates for the felling axe, three for the scythe), a binding
and a handle.

- **Felling axe:** break a tree's lowest log and the tree comes down over a few ticks.
  - Each log is broken as you would break it, so claims hold, and costs one use.
  - Only trees with natural leaves (not leaves a player placed), at most 1,024 logs. Sneak to cut a single log.
  - It swings at half an axe's speed.
- **Scythe:** right-click a crop to reap the ripe crops round it and plant them again.
  - Its reach is 3x3, or 5x5 with a head of LuV or later. CropsNH crop sticks count too.
  - Each crop is checked against claims and costs a use. The harvest goes to your bag.

## Metal traits

Every GT metal carries traits worked out from its GT data, at a level of its age. A head, plating, shield plate or
limbs carries them in full; bindings, handles, fittings and grips at half.

| Trait | Which metals | What it does |
|---|---|---|
| Dense | atomic mass 150 and up (lead, tungsten, osmium, iridium, gold) | more knockback dealt, a slightly slower dig; worn, less knockback taken |
| Light | atomic mass 50 and below (aluminium, titanium, magnesium) | a faster dig; worn, a little faster on foot |
| Magnetic | GT's magnetic metals | drops of the blocks you break go into your bag |
| Heatproof | melting point 3,000 K and up | never burns; worn, cuts fire damage |
| Hardened | GT tool quality 5 and up | a share of wear is never taken |
| Lustrous | gold, silver, platinum and the other precious metals | more experience from blocks and kills |
| Sanctified | silver, sterling silver, platinum | more damage to the undead |
| Irradiated | uranium, plutonium, thorium and the other radioactive elements | hits poison; carrying it needs full radiological protection |

On the deep path (`confluence.crossMod = deep`), magic metals that are GT materials bridge in:

- Thaumium opens one more socket.
- Void Metal mends a use every 20 seconds.
- Knightmetal deals more damage to armoured foes.
- Blood Infused Iron heals you a little with each hit.

## Mastery

Forged tools and pieces earn mastery from use:

- **What counts:**
  - blocks broken (picks, shovels, axes, the scythe's crops);
  - hits landed (swords);
  - hearts of blows taken (armour) or blocked (shields);
  - arrows and bolts that hit.
- **Levels:** level 1 takes 100 blocks, 50 hits, 50 hearts or 50 arrows. Each level takes twice the last, up to 10.
- **Choosing a mark:** each level is a mark to choose at the Dawnstone Anvil. Put the piece alone on it.
  - A sneak-strike shows the next mark it offers.
  - A plain strike takes the mark shown. Taking a mark again raises it.

| Mark | Offered by | What it does |
|---|---|---|
| Quarrier | pickaxe, hammer, shovel, excavator | digs its own blocks faster |
| Veinfinder | pickaxe, hammer | breaking a GT ore marks its vein on your map (VisualProspecting) |
| Steady | everything | wears less |
| Woodsman | axe, felling axe, scythe | faster on wood, leaves and plants |
| Replanter | axe, felling axe | sets a sapling from your bag where a tree stood |
| Executioner | sword, scythe, bow, crossbow | more damage to foes below half health |
| Parry | sword, shield | a blow blocked within half a second of raising hands a share back |
| Swift Draw | bow, crossbow | draws and loads faster |
| Unshaken | armour, shield | less knockback |
| Sprinter | armour | a little faster on foot |

- **Strength:** marks grow with the piece's host tier, as traits do.
- **Masterwork:** a piece at mastery 10 whose face is of IV or later becomes a Masterwork, and its marks count double.
- **Limits:** no mark adds drops or protection.
