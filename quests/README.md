# Valier Magic quests (BetterQuesting)

Short specs here; `tools/build_quests.py` turns them into BetterQuesting 3.8.94-GTNH DefaultQuests files, and
`tools/install_quests.py <server>` copies them into a server's `config/betterquesting/DefaultQuests`.

```
python -I tools/build_quests.py            # validate and write build/quests/
python -I tools/install_quests.py <server> --dry-run
python -I tools/install_quests.py <server> # then /bq_admin default load (in game or console)
```

## Files
- `lines.json`: the quest lines (tabs): `{"lines": [{key, name, desc, icon, visibility?, after}]}`.
  - `key` is stable (`valiermagic`); the line's id comes from it.
  - `after` is the tab name in `QuestLinesOrder.txt` that ours goes after ("Adept Thaumaturgy").
  - `visibility` defaults to UNLOCKED, as GTNH's own tabs.
- One file per chapter, all in the same line: `embers.json` (Embers, Steam to HV); Sorcery adds `starlight.json`.
  Each is `{"line": "valiermagic", "quests": [ ... ]}`.

## A quest
| Field | Meaning |
| --- | --- |
| `key` | stable id, `<chapter>.<name>` (e.g. `embers.first_bore`). Never rename it: the quest id comes from it. |
| `name`, `desc` | literal English, GTNH style: `§` colour codes, `\n`, `[note]...[/note]`. Name colour per tier: `§c§l` Steam, `§2§l` LV, `§6§l` MV, `§5§l` HV. |
| `icon` | an item (below) |
| `x`, `y`, `size` | position on the line's 24 px grid (GTNH spaces quests 48 px apart) and icon size (default 24) |
| `requires` | our keys, or `"gtnh:<N>"` for GTNH's legacy quest UUID(0, N); an entry may be `{"key": ..., "type": "implicit"\|"hidden"}` |
| `tasks` | `{type: retrieval\|crafting\|checkbox, items: [...], consume?: false, anyOne?: false}` (`anyOne`: any one of the items is enough) |
| `rewards` | `{type: item\|choice, items: [...]}` or `{type: xp, amount: N, levels?: true}` |
| `main` | bool, a main quest (`isMain`, drawn with BQ's main-quest frame); default false |
| `visibility` | NORMAL (default), CHAIN, UNLOCKED, SECRET, HIDDEN |
| `taskLogic`, `questLogic` | AND (default), OR, XOR |

**Items:** `{id, damage, count?, ore?, nbt?, pending?}`. `count` defaults to 1. `ore` is an ore dictionary name the
task also accepts. `nbt` is written as BetterQuesting writes NBT (keys with type suffixes, `"Size:3": 100`). `pending:
true` marks an item that is being built and not in the code yet: the build warns instead of failing.

**Layout of the line** (x right, y down): columns by GT age (Steam x 0-168, LV 216-336, MV 408-528, HV 576 on); Ember
quests in y 0-200, Confluence in y 210-240, Starlight in y 250-450. Each age's first quest requires GTNH's milestone
quest for that tier: `gtnh:44` Steam (plus `gtnh:13`, as Novice Thaumaturgy does), `gtnh:88` LV, `gtnh:1148` MV,
`gtnh:160` HV, `gtnh:176` EV, `gtnh:213` IV.

**Rewards, GTNH style:** `enhancedlootbags:lootbag` with damage 2 (Steam), 4 (LV), 5 (MV), 6 (HV), and Dark Wizard
coins as GTNH pays per tier (`dreamcraft:CoinDarkWizard` 10, 15, 25; `CoinDarkWizardI` 5 at HV), plus a few Valier
Magic items.

## Ids
- Quest: `uuid5(NAMESPACE_URL, "valiermagic:quest:" + key)`; line: `uuid5(NAMESPACE_URL, "valiermagic:questline:" + key)`.
- Stored as `questIDHigh:4`/`questIDLow:4` (signed 64-bit halves). File names end in the URL-safe base64 of the 16
  bytes, as GTNH's do. `build/quests/keys.json` lists key to UUID.
- Players' progress is kept per quest id, so editing a quest's text, tasks or position keeps it.
