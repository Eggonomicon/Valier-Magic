---
title: Astral Forge
school: hybrid
ages: [ev]
systems: [starlight, multiblocks, metalwork]
items: [valiermagic:astral_forge, valiermagic:celestial_core]
shots: [wiki-block-astral_forge.png, wiki-item-celestial_core_0.png, wiki-codex-page-confluence.astral_forge.png]
codex: confluence.astral_forge
quests: [embers.ev.astral_forge]
---
The Astral Forge runs on ember and starlight together. It makes the Celestial Core, the heart of the [Celestial Socketing Altar](/pages/hybrid/celestial-socketing-altar.html), and a dearer second route to Sunsteel.

## How to build it
Craft it by hand at EV. Place it with a free 3x3 around it: it builds its eight edges itself. Breaking any part breaks the whole forge and drops what it holds.

Only the centre block takes ember, starlight and items, and its four sides are edges: use the centre's top and bottom faces. Right-clicking any part works by hand.

## How to use it
1. Put an Ember Receptor on the centre's top and aim emitters at it.
2. Give it starlight: a starlight store under the centre (an [Ember Prism](/pages/hybrid/ember-starlight-bridge.html) or a Sorcery store), or, from IV, a Sorcery Starlight Collector or Relay within 8 blocks.
3. Right-click with each of a recipe's inputs, in any order. Nothing else may sit in the three input slots.
4. When both costs are there in full, it takes the inputs, ember and starlight at once, works, and puts the result in its output. Take it with an empty hand.

## Recipes
| Output | Inputs | Ember | Starlight | Time |
| --- | --- | --- | --- | --- |
| Celestial Core | 2 Sunsteel Plates, 1 Aquamarine, 1 Ember Crystal | 8,000 | 400 | 15 s |
| 2 Sunsteel Ingots | 1 Dawnstone, 1 Starmetal and 1 Titanium Ingot | 6,000 | 300 | 20 s |

These are the forge's own recipes; NEI shows them on the forge. At ZPM it also makes [Starlit Circuit Parts](/pages/embers/starlit-parts.html). GregTech's blast furnace stays the cheaper route to Sunsteel.

## Energy and limits
- It holds 32,000 ember and 1,600 starlight (set in code, no config key).
- Starlight is pulled from stores touching the centre, up to what the recipe needs, or pushed in. Ember comes from a receptor or anything that pushes ember. Neither comes back out.

## Automation
- Pipes on the centre's top or bottom put inputs in (only items some recipe uses) and take only the output.
- WAILA: "Next: forge X" with "Cost: N ember, N starlight", "Waiting for ember" or "Waiting for starlight from a neighbouring store", then "Forging X: NN%" while it works, and its starlight and ember.

## Tips
- Keep stacks in the slots: each run takes only the recipe's counts, so stacks of Sunsteel plates, Aquamarine and Ember Crystals make Cores one after another.
- With a receptor on top and a starlight store below there is no face left for pipes. At IV a Starlight Collector or Relay nearby frees the bottom face.
- An Ember Prism makes one starlight from 32 ember (`embers.bridge.emberPerStarlightOut`), so a Core's 400 starlight costs 12,800 more ember that way.
- At UHV, right-click the forge with a forged tool that has a Starlight Core to refill the core from the forge's starlight (see [Forged Traits](/pages/core/forged-traits.html)).
