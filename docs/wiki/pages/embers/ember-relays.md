---
title: Ember Relays and Beam Splitters
school: embers
ages: [hv]
systems: [ember-transport]
items: [valiermagic:ember_relay, valiermagic:beam_splitter]
shots: [wiki-block-ember_relay.png, wiki-block-beam_splitter.png, wiki-codex-page-embers.relays.png]
codex: embers.relays
---
An Ember Relay catches ember bursts and sends them on to its own target, so several emitters can feed one long line. A Beam Splitter does the same for two targets, half of each burst to each.

## How to build it
Both are crafted by hand at HV from stainless steel and Dawnstone plates around an Ember Emitter and an Ember Receptor; the Beam Splitter is built on a relay, with two more emitters and an HV circuit.

## How to use it
Link them with the Tinker's Hammer (right-click), as you link an emitter (see [Ember Transport](/pages/embers/ember-transport.html)):
1. Right-click the block the relay should feed (a receptor, another relay, an [Ember Turbine](/pages/embers/ember-turbine.html)) to remember it.
2. Right-click the relay: it now sends there. The target must be within 32 blocks, in the same dimension.
3. To remember a relay as a target, sneak and right-click it, then right-click each emitter (or the relay before it) that should feed it.
4. A Beam Splitter takes two links: the first sets its first target, the second its second, and the next replaces the first.

## Energy and limits
- It sends bursts of up to 160 ember (`embers.hv.relayBurst`), four emitter bursts (`embers.transfer.emitterBurst` 40), and holds four bursts' worth, 640.
- A splitter shares each burst between the targets that want ember: half each, or all of it to one if the other is full or gone.
- It takes bursts only while it has a target and room. It needs no redstone and sleeps when empty; with ember but no target that wants it, it looks again every second.

## Automation
- No items and no pipes. It only catches bursts and only sends bursts: receptors and cells can't push into it, and an emitter on it pulls nothing.
- WAILA: "Sending to x, y, z" for each target, or "No target: link it with the Tinker's Hammer"; a splitter with one target says "Link a second target with the Tinker's Hammer to split". Sneaking adds the bursts sent. It also shows its ember.

## Tips
- An emitter fires one 40-ember burst a second while powered, so four emitters fill one relay's bursts.
- Chain relays to go further than one 32-block link.
- A burst that doesn't fit is lost. A [Geyser Tap](/pages/embers/archaic-geysers.html) sends up to 2,560 at once, far more than a relay's 640: aim taps at a turbine instead.
