---
title: The quest line
ages: [steam, lv]
systems: [quests, research]
---
Valier Magic has six chapters in GTNH's quest book, 315 quests in all. This guide explains how it is laid out, how its quests teach
the mod, and how it stays in the book after a pack update.

## Where to find it

Open the quest book. The chapters stand together, after Adept Thaumaturgy:

| Chapter | What it teaches |
|---|---|
| **Valier Magic** | ember and starlight, from the first bore to UXV |
| **Valier Magic: Confluence** | circles and the realm |
| **Valier Magic: Workshop** | alchemy, automata and combined gear, in any order |
| **Valier Magic: Forgecraft** | forged armour and weapons, the Grand Forge, and [Regalia](/pages/hybrid/regalia.html) |
| **Valier Magic: Fairies** | from the first brood to a fairy for every bee |
| **Valier Magic: Fieldwork** | a workshop for every age, Steam to UXV |

Every quest is also on the [Quests](/quests.html) pages of this site, with its full text.

## Fieldwork

One column an age. Start in the middle with the **bench** job. Above it is a **field test**, below it a **gear check**.
The gear check looks at what you carry and takes nothing. You tick the other jobs off yourself once you have seen the
result. Seven extra trials are optional side workshops.

## How it is laid out

- Every quest stands beside the one that leads to it. A backbone runs from left to right through the ages, from Steam to
  UXV, and side quests branch off it.
- A line to a quest far away shows only while the mouse is on one of the two.
- **Ember** and **Confluence** quests (the hybrids, sockets, forged tools) run along the top; **Starlight** quests along
  the bottom.
- Each age's first quest needs GTNH's own tier quest (Welcome to Tier 0.5, Steam!; Welcome to Tier 1, LV; Tier 2 (MV);
  and so on), so the magic never runs ahead of the main progression. The first Ember quest also needs And So It Begins'
  early quest, as Novice Thaumaturgy does.
- The order follows the real path: the first ember, the first starlight, the Socketing Table, the first forged tool,
  then each age's milestones. See [Milestones by GT age](/guides/gt-ages.html).

## How a quest teaches

1. Each quest opens with a one-line goal and, for machines, why you want it, then a few short steps and what to look at
   when it goes wrong.
2. It names the Codex entry and the wiki page that go deeper.
3. Its task checks a real action: **crafting** for things you make by hand or in a machine, **retrieval** for things
   you find or build, and a **checkbox** only for quests you just read.
4. Rewards are GTNH's: loot bags of the quest's tier and Dark Wizard coins.

A quest's task is usually the same item its research in the [Confluence Codex](/pages/hybrid/confluence-codex.html)
asks for, so doing one tends to light the other.

## Your progress is safe

Every quest has a fixed id made from its key (for example `embers.first_bore`), so updates to the mod replace quests in
place and keep each player's progress.

## After a pack update (server admins)

A GTNH pack update replaces the quest book's defaults, which used to remove the Valier Magic line. The mod now puts it
back by itself:

1. At server start, after BetterQuesting loads its database, and again after `/bq_admin default load`, Valier Magic
   checks its own line and quests.
2. It adds or updates only its own quests and its own line (fixed ids). It never touches anyone else's quests or
   lines, and never anyone's progress; progress on its own quests that a reload emptied is given back.
3. When everything is already current it writes nothing.
4. Before any change it backs up the whole quest database to
   `<world>/betterquesting/backup/valiermagic-<time>/QuestDatabase.json`, keeps its 10 newest backups and logs what it
   did.

This is the config option `quests.autoInstall` in `config/valiermagic.cfg`, on by default. Nothing else is needed
after an update.

## Commands (ops and the console)

| Command | What it does |
| --- | --- |
| `/vmagic quests status` | whether `quests.autoInstall` is on, and what the last run did |
| `/vmagic quests check` | a dry run: what it would add or update, without writing |
| `/vmagic quests install` | runs it now, also when `quests.autoInstall` is off |

With `quests.autoInstall` off, install by hand with `/vmagic quests install`, or with the repo's
`tools/install_quests.py` (it copies the line into DefaultQuests) followed by `/bq_admin default load`.

## Tips

- A quest that seems stuck usually waits for GTNH's tier quest of that age.
- `/vmagic quests check` is safe to run any time: it changes nothing.
