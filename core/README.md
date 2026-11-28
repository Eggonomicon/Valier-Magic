# Valier Magic (core)

Shared pieces of Valier Magic, used by its two schools, Valier Embers (`../embers`) and Valier Sorcery
(`../sorcery`, branch sorcery). MIT. Needs GregTech for its world-gen bridge (it works without it); ServerUtilities for claim
checks. The combined Valier Magic will be GPLv3 (Valier Sorcery is GPLv3).

| Package | Owner | What |
|---|---|---|
| `worldgen` | Embers session | `Feature` registry; runs inside GregTech's world generation (`GtBridge`) or the core generator; `RetroGen` for old chunks (marker `Level.ValierMagic`, 0.5 ms/tick budget, never loads chunks); `StructureGuard`/`StructurePlacer`/`StructureRecords` (claims, InhabitedTime, natural blocks); `OreHelper` (GT-family ores through `OreManager`) |
| `test` | Embers session | `/vmagic selftest <step|prefix*|all>` with `-Dvaliermagic.selftest=true`; schools register steps |
| `config` | Embers session | `config/valiermagic.cfg` |
| `energy.ember` | Embers session | `IEmberStorage`, `IEmberPacketTarget`, `EmberStorage` |
| `client.model` | Embers session | 1.12 JSON element models drawn in 1.7.10 |
| `perf` | Embers session | `MagicScheduler` (machines don't tick: one bounded loop a tick, workers sleep until woken) and `Cost` (`/vmagic cost`, and `/valier cost` once Valier Tweaks has a MAGIC part) |
| `compat` | Embers session | `ValierTweaks`: reflection helpers to build Valier pipes, barrels and Grid blocks in self-tests (Valier Tweaks stays optional) |
| `socket` | reserved | `ISocketable`, NBT `ValierMagic.Sockets` (see docs/VALIER-MAGIC-PROPOSAL.md) |
| `codex`, `material`, `energy.starlight` | Sorcery session | journal framework, GT materials (Dawnstone, Starmetal), Starlight API |

Commands: `/vmagic retrogen status|pause|resume`, `/vmagic features`, `/vmagic structures`, `/vmagic cost` (ops).

The plan for merging the schools: `docs/VALIER-MAGIC-PROPOSAL.md`.
