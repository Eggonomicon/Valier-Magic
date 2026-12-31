---
title: The Confluence Realm
school: hybrid
ages: [uev, uiv, umv, uxv]
systems: [world, rituals]
items: [valiermagic:realm_gate, valiermagic:realm_stone, valiermagic:rite_sigil, valiermagic:heartstone, valiermagic:realm_altar, valiermagic:confluence_engine, valiermagic:realm_crystal, valiermagic:realm_shard, valiermagic:realm_lens, valiermagic:warden_key, valiermagic:gyre_heart, valiermagic:ember_vent, valiermagic:celestial_regulator, valiermagic:starfall_cinder, valiermagic:cold_star_shard]
shots: [wiki-scene-engine.png]
---
The late ages (1.5) open a world of their own, a rite that joins two worlds, and Ascension.

## The Confluence Realm (UIV)

One shared dimension of floating isles under a sky that is always midnight, every constellation up (Sorcery's sky).
Rivers of liquid ember run in a stone floor far below; past that floor there is nothing.

- **The way in:** a Realm Gate inside an active Grand Ring of UIV or later. Using it costs 1000 mB of the ring's
  Quintessence; the ring's owner and their team may use it. You arrive on the **Gate isle**.
- **The way out:** the Return Gate on the Gate isle takes you back where you came from.
- **The isles:**
  - the **Heart isle** in the middle (sealed until three Warden Keys open it);
  - the **Gate isle** 160 blocks south;
  - three **outer isles** 224 blocks out, each a warden's: the Cinder isle, the Forge isle and the Dim isle;
  - two dozen small stepping isles between them.
- **Springs:** Quintessence springs on the Heart isle and each outer isle.
- **Ember vents** rise through the riverbed (about one chunk in six) and on each warden's isle. A vent can't be broken;
  it refills 200 ember a second, up to 4000, for Ember Emitters set against it.
- **The wardens:** offer a Quintessence cluster at a warden's altar to call it.
  - The **Warden of Cinders** hurls homing ember bolts, slams the ground and burns it; when hurt, it rains bolts.
  - The **Warden of the Forge** drops anvils where you stood a breath earlier (watch for sparks), and when hurt it
    tempers itself against both arts for a few seconds.
  - The **Warden of the Dim Isle** is Sorcery's: a starlight duellist.
  - Each drops its **Warden Key**.
- **The Heart Lock** on the Heart isle's south edge takes the three keys, one at a time. Once your team has set all
  three, the Heart is open to you; until then its seal sends you back to the Gate isle.
- **The Gyre** (UMV) waits at the Heart's altar: a storm that flies round its arena, strikes the nearest of you with
  light and pulls everyone in, harder as it weakens. It drops the **Gyre Heart**. You need three: one for the Engine, one
  for the UXV heartstone and one for Ascension.
- **The Last Light** (UXV) waits at the same altar. Carry a **UXV Heartstone** in your main inventory and offer a
  Quintessence Cluster: the cluster is spent, the stone stays with you. It wards against one art at a time, so change your
  art when it does. Past its first third it flares in novas, so keep moving. To fight the Gyre again instead, put your UXV
  Heartstones in a chest first.
- **Arenas:** on eight of the stepping isles, Arena Altars call the earlier bosses, each for a Quintessence cluster.
- **Rules:** claims work there as anywhere. The realm loads only while someone is in it, has no weather, and nobody
  respawns there (you wake at home). Liquid ember burns: 4 a second, and fire.
- **The realm's id** is a config value (default -37), checked free when the server starts.

## The last two heartstones

Both are Workings in a [Grand Ring](/pages/hybrid/confluence-circles.html), like the ones before them, but their focus
comes from the realm.

| Heartstone | Ring holds | On the stone | On five separate plinths |
|---|---|---|---|
| UMV | a UIV heartstone | an Exotic Circuit | two SpaceTime plates, two SpaceTime Astralite plates, a **Realm Shard** |
| UXV | the UMV heartstone | a Cosmic Circuit | two Magmatter plates, two Confluent Magmatter plates, a **Gyre Heart** |

Take a Realm Shard by hand from a charged crystal in the realm.

## The Confluence Engine (UMV)

A team's one Engine: a 3x3x3 of Engine Casing with the controller on top (the middle may be anything). Set the Gyre
Heart in it and it runs:

- **The pool:** a deep store of ember, starlight and Quintessence. Your team's circles in that world draw on it when
  they run short, and Sorcery's starlight devices draw starlight from it.
- **Quintessence:** 100,000 mB a second, from 16 ember and 1 starlight each.
- **Weather:** sneak with an empty hand to choose left alone, clear, rain or storm. It holds that every 30 seconds, at
  most one change in ten minutes, and never when the server's switch is off. Only the Overworld keeps its own weather.
- **Biome painting:** set a bound Biome focus in it, and it paints your team's own claimed chunks within 16 chunks with
  that biome.

## Worldbridge (UEV)

A Vigil on a Grand Ring of UEV. Lay a Link focus bound to another Grand Ring of UEV or later, of your team, in any
world. While it runs, the two rings are one:

- **One pool:** a rite at either ring that runs short pays the rest from the other.
- **Goods:** the bridging ring's output goes to the far ring. Fluid crosses both ways, sixteen times what a Confluence
  Link carries.

Both rings must be loaded; the bridge never loads a chunk.

## Ascension (UXV)

Once per player, for good. On a Grand Ring with the UXV heartstone:

1. Put the Sigil of Ascension on the stone.
2. Lay one of every token on the plinths: every boss's trophy, and the realm bosses' tokens.
3. Stand on the stone wearing a full set of UXV Confluence Plate.

A minute later the tokens are spent and you are **Ascendant**:

- you fly at no cost;
- you never take fall damage;
- your circles run rites at half cost inside your team's own claims;
- Sorcery adds two more self-infusion slots, an aura that strikes monsters only, and a halo.
