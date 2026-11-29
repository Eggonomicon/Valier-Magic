---
title: Starfire Hearth and Ember Prism
school: hybrid
ages: [lv]
systems: [conversion, starlight, ember-sources]
items: [valiermagic:starfire_hearth, valiermagic:ember_prism]
shots: [wiki-block-starfire_hearth.png, wiki-block-ember_prism.png, wiki-codex-page-confluence.starfire_hearth.png, wiki-codex-page-confluence.ember_prism.png]
codex: confluence.starfire_hearth
quests: [embers.lv.bridge]
---
The bridge between the arts: the Starfire Hearth burns starlight into ember, the Ember Prism condenses ember back into starlight at a loss.

## How to build it
- **Starfire Hearth**: 4 Dawnstone plates, a Rock Crystal, 2 Ember Emitters and an LV circuit, with a wrench; or an LV assembler.
- **Ember Prism**: 4 Dawnstone plates, Aquamarine, 2 Ember Receptors and an LV circuit, with a wrench; or an LV assembler (2 Aquamarine).

Dawnstone comes from the [Mixer Centrifuge](/pages/embers/mixer-centrifuge.html); Rock Crystal and Aquamarine from the Sorcery art.

## How to use it
**Starfire Hearth**
1. Place it next to a starlight store (a Luminous Crafting Table, a collector, an Ember Prism). It pulls starlight from every side.
2. Put an emitter on it and link it as usual: see [Ember Transport](/pages/embers/ember-transport.html).
3. Optional: put a Rock Crystal in it to fire a [Kindled Crystal](/pages/hybrid/kindled-crystal.html).

**Ember Prism**
1. Put a receptor on it and send it ember.
2. It pushes the starlight into neighbouring stores that take it (a Starlight Generator, an altar, a Hearth), and Sorcery machines can pull it out on any side.

## Energy and limits
| | Starfire Hearth | Ember Prism |
| --- | --- | --- |
| Rate | 1 starlight = 8 ember (`embers.bridge.emberPerStarlight`) | 32 ember = 1 starlight (`embers.bridge.emberPerStarlightOut`) |
| Holds | 4,000 ember, 200 starlight | 4,000 ember, 100 starlight |
| Extra | kindling a crystal costs 1,000 ember (`embers.bridge.kindleEmber`) | |

- A round trip keeps a quarter: 1 starlight, 8 ember, a quarter starlight back. The bridge moves energy; it never makes it.
- One starlight is worth 8 ember, or 32 EU through an [Ember Dynamo](/pages/core/ember-eu.html).
- The Hearth looks for starlight every second while it has a neighbour, and sleeps without one.

## Automation
- Hearth: emitters pull ember; pipes put Rock Crystals in and take Kindled Crystals out. A [Mantle Jar](/pages/embers/mantle-jar.html) fills from it. WAILA: "Turning ... starlight a second into ... ember" or "Idle: needs a starlight store next to it".
- Prism: ember in from a receptor; WAILA: "Sending ... starlight a second to its neighbours", "Full: no neighbour takes starlight" or "Idle: needs ember (32 a starlight)".

## Tips
- The [Socketing Table](/pages/hybrid/socketing-table.html), [Rune Scribe](/pages/hybrid/rune-scribe.html) and [Starforge](/pages/hybrid/starforge.html) pull starlight from a neighbouring store: an Ember Prism next to them lets a pure-Embers base run them on ember alone, at the Prism's rate.
- See the guide [Ember, starlight and EU](/guides/ember-starlight-eu.html) for every conversion.
