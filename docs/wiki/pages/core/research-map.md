---
title: The Valier Codex (research map)
school: core
ages: [steam, lv]
systems: [codex]
items: [valiermagic:astral_tome, valiermagic:confluence_codex]
shots: [wiki-sorcery-codex-map.png, wiki-codex-states.png, wiki-sorcery-codex-page.png, wiki-sorcery-codex-basics.png, wiki-codex-tab-sorcery.png]
codex: basics.codex
quests: [starlight.discovery]
---
The Valier Codex is the shared guide book of both arts: a map of research, one tab per school, where each research
links by lines to what it builds on, and opens its pages when clicked.

## Getting it

The Ember art's codex and the Starlight art's Astral Tome both open it; both become the **Confluence Codex** once you
reach it. Right-click to open the map on the last tab you used.

## Reading the map

- **Tabs** on the left: Basics (the codex and the GT ages), Ember, Starlight, Confluence (where the two arts meet).
- **Gold** research is known: click it to read. **Blue** can be learned next: its requirements are known. **Grey**
  is out of reach. Some research stays hidden until you are close to it.
- **Lines** link a research to what it needs, across tabs too: a Starlight research can need an Ember one.
- Drag to look around, scroll to zoom. The counter shows how much of the tab you know.

## Learning research

Research is learned by doing, not by reading: making or picking up things, carrying them, reaching a GregTech age
(your first circuit of each tier opens that age's Basics entry), finishing quests, and the arts' own deeds such as
watching the sky, attuning a gem or reading an old ruin. A toast says what you learned. Something done before its
requirements are known is remembered and lights up when they are.

## Pages

A research opens as a two-page spread: text, notes, item pictures, recipes (NEI's own pages, for every recipe kind,
GT machines included) and multiblock layers. Page through with the arrows; Escape goes back to the map.

## For server admins

`/vmagic research grant|revoke|list|reset <player> [id]`. Research is saved with the player
(`ValierMagic.Research`).
