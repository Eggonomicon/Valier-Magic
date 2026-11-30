---
title: Automata
school: hybrid
ages: [mv, hv, ev, iv, luv, zpm, uv, uhv, uiv]
systems: [automata]
items: [valiermagic:spirit_lantern, valiermagic:companion_bell, valiermagic:automaton_bench, valiermagic:automaton_body, valiermagic:automaton, valiermagic:workplace_marker, valiermagic:automaton_dock]
shots: []
---
Automata (1.4) are small spirits and constructs that work for you. Every one needs **both arts**: the ember aspect
shapes the body, the star aspect gives it a purpose, and Anima wakes it.

- **Spirit Lanterns** hold one spirit that works the blocks around them. They never walk and count toward no limit.
- **The Lantern Companion** follows you around. You have one, beside any automata.
- **Mobile automata** walk: workers stay in a marked workplace, escorts stay with you. You may have a few out.

## Spirit Lanterns

Put a star salt and an ember salt in a lantern, then use Anima on it. The pair picks the spirit. A pair no spirit
answers (or one that needs a later lantern) spends the Anima for nothing.

| Age | MV | HV | EV | IV | LuV | ZPM | UV | UHV |
|---|---|---|---|---|---|---|---|---|
| Reach (blocks) | 5 | 9 | 13 | 17 | 25 | 33 | 49 | 65 |

Lanterns run on ember from emitters (20,000 stored), starlight from lenses or the Starlight Network, and Quintessence
piped in from EV. They look for machines and inventories one chunk of their reach at a time, and sleep when there is
nothing to do.

### Embers' spirits

| Spirit | Salts | From | Work |
|---|---|---|---|
| Courier | Vicio + Copper | MV | items from the inventory under it into inventories in reach that already hold them; 4 an age a second, 2 ember an item |
| Pourer | Octans + Copper | MV | fluids from the tank under it into tanks that already hold them; 250 mB an age a second, 1 ember a 100 mB |
| Stoker | Fornax + Dawnstone | MV | fuel into the furnaces in reach, their smelting back; 4 items an age a second |
| Hand | Horologium + Iron | EV | uses the first item under it on the block above it, as you; 20 ember a use |
| Breaker | Evorsio + Lead | IV | breaks the block above it as you, drops into the inventory under it; 50 ember a block |

Sorcery's spirits (Gatherer, Harvester, Grower, Sorter, Herder, Lamplighter, Warden) are on [their own page](../sorcery/star-automata.md). Claims
apply to every block a spirit changes.

## The Lantern Companion

Make a Companion Bell, then bind it at a circle of MV or later: the bell on the stone; Anima, one star salt and one
ember salt on the plinths; the teammate it is for standing on the stone.

- **Form** by the ember salt: Iron hound, Copper moth, Lead tortoise, Silver owl, Dawnstone salamander.
- **Boon** by the star salt, while it is out (Sorcery's).
- **Level** is the circle's age. Rebinding at a later circle raises it and keeps the owner.
- Ring the bell to call it and again to fold it. It hovers after you, strikes monsters near you (2 + level every two
  seconds; never players or tame animals), and from HV gathers dropped items into your pack.
- It costs 10 ember a minute from your Mantle Jars. It folds when they run dry, when you log off or when you change
  dimension.
- The bell takes sockets from HV (one, up to four from LuV); they work for you while the companion is out.

## Mobile automata

1. **Attune** a blank automaton anima to a constellation at the Attunement Altar (Sorcery's). That is its kind.
2. **Kindle** it: use it on an Ember Kindler with an Anima and an ember salt in your pack (4,000 ember from the
   Kindler). The salt shapes the body.
3. **Build** it: a body and the kindled anima on the Automaton Bench, for 1,000 ember an age of the body.
4. **Set it down:** on a Workplace Marker for a worker, anywhere else for an escort. The first to set it down owns it.

| Body | Age | Health | Sockets | Workplace | Notes |
|---|---|---|---|---|---|
| Sunsteel | EV | 40 | 1 | 17 | |
| Astralite | IV | 60 | 1 | 17 | |
| Dawnforged | LuV | 80 | 2 | 33 | |
| Nova | ZPM | 100 | 2 | 33 | |
| Eventide | UV | 140 | 3 | 65 | never breaks |
| Transcendent Sunsteel | UIV | 200 | 4 | 65 | never breaks |

| Form (ember salt) | Effect |
|---|---|
| Iron | half again the health |
| Copper | a quarter faster |
| Lead | no knockback |
| Silver | reaches two blocks further |
| Dawnstone | works a quarter faster |

- **How many:** one out at EV, two at IV, three at LuV, four from UV, by your best body; workers and escorts
  together. No more than eight in one chunk.
- **Workers** stay in their marker's box (17, 33 or 65 blocks across, and no bigger than the body keeps). An
  Automaton Dock in the box keeps their ember and starlight topped up and holds what they carry. If a worker can't find
  a path, it waits ten seconds before it tries again.
- **Escorts** stay within 32 blocks of you and take ember from your Mantle Jars. When you log off or change
  dimension they fold back to you; if you're away, they wait for your next login. Their sockets work for you while they
  are out.
- **Harm:** players never hurt automata; monsters, fire and lava can. A broken automaton drops folded, with body,
  anima and sockets kept. Eventide and later bodies never break.
- Sneak and use an empty hand on yours to fold it. Use it without sneaking to see its stores.

### Embers' kinds

| Kind | Star aspect | Work |
|---|---|---|
| Vicio Ferry | Vicio | carries items from the Dock to the chests in its workplace that already hold them, 16 an age past IV a trip, 2 ember an item |
| Evorsio Digger | Evorsio | digs out its workplace below the marker, layer by layer, as you (claims apply). It leaves bedrock, liquids, machines and anything harder than obsidian, and sends what it digs to the Dock. 30 ember a block |

Sorcery's kinds (Armara guard and guardian, Aevitas field worker and mender, Discidia striker, Ulteria archer) are on
[their own page](../sorcery/star-automata.md).
