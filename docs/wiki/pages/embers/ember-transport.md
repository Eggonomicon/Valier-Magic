---
title: Ember Transport
school: embers
ages: [steam]
systems: [ember-transport]
items: [valiermagic:ember_emitter, valiermagic:ember_receiver, valiermagic:tinker_hammer]
shots: [wiki-block-ember_emitter.png, wiki-block-ember_receiver.png, wiki-item-tinker_hammer_0.png, wiki-codex-page-embers.emitters.png]
codex: embers.emitters
quests: [embers.network]
---
Ember moves in bursts: an Ember Emitter fires them through the air at a linked Ember Receptor, which passes the ember into the block it sits on.

## How to build it
- **Ember Emitter** (4 at a time): 2 copper rods over 2 iron plates and a Caminite Plate, or an LV assembler.
- **Ember Receptor** (4 at a time): 2 iron plates, 2 copper plates and a Caminite Plate, or an LV assembler.
- **Tinker's Hammer**: iron plates, a lead ingot and sticks.

## How to use it
1. Place an emitter on the block that holds the ember (an Activator top, a Copper Cell, a Starfire Hearth, a Kindler). It pulls from the block behind it.
2. Place a receptor on the machine or store that should get the ember.
3. Right-click the receptor with the Tinker's Hammer, then the emitter. The emitter now aims at that receptor.
4. Give the emitter a redstone signal (a lever, a redstone torch). It only fires while powered.

Each burst flies as a trail of sparks and homes in on its target. A burst that the receptor can't fully take loses the rest in a puff of smoke, but an emitter doesn't fire at a full receptor.

## Energy and limits
| | Emitter | Receptor |
| --- | --- | --- |
| Holds | 200 (`embers.transfer.emitterCapacity`) | 2,000 (`embers.transfer.receptorCapacity`) |
| Moves | pulls 10 every 5 ticks (`emitterPull`); one burst of up to 40 a second (`emitterBurst`) | pushes 10 every 2 ticks (`receptorPush`) |
| A second | 40 ember | 100 ember |

- A link reaches 32 blocks, in the same dimension. The hammer says so if the receptor is too far.
- One emitter line moves at most 40 ember a second. Run several lines in parallel for hungry machines.
- An emitter can also aim straight at an [Ember Dynamo](/pages/core/ember-eu.html), an Ember Relay or a Beam Splitter.

## Automation
Emitters and receptors need no pipes. To switch a line on and off, switch its redstone. WAILA on an emitter shows "Sending to x, y, z", "No target: link it with the Tinker's Hammer" or "Needs a redstone signal to fire", and the bursts sent when sneaking; a receptor shows the bursts and ember it caught.

## Tips
- Link first, then power: an unlinked, powered emitter just fills up.
- For long lines and many emitters into one target, use the HV [Ember Relay and Beam Splitter](/pages/embers/ember-relays.html). Sneak-right-click a relay with the hammer to remember it as a target.
- The hammer remembers one receptor at a time; its tooltip shows which.
