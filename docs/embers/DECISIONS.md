# Valier Embers: design decisions (first slice, 28 Nov 2026)

The user gave full permission for design choices ("you dont have to ask you have full permission"). Each choice below
says what was decided and why.

1. **Base: Embers Rekindled 1.12.2** (DaedalusGame/EmbersRekindled, branch `rekindled`, commit `a2437713`).
   - The user chose the 1.12 era, and the code and art are MIT.
   - Mechanics are rewritten for 1.7.10. The textures, models, sounds and Codex text are copied verbatim, with
     provenance in `ASSETS-PROVENANCE.md` and the MIT notices in `LICENSE-EMBERS.txt`.
2. **Rendering: upstream JSON models.**
   - The core renderer (`com.valier.magic.client.model`) draws the 1.12 JSON element models in 1.7.10: an ISBRH for
     static parts and TESRs for moving ones (bore blades, stamper arm, contents).
   - This keeps Embers' look without hand-modelling. Astral 1.12 models can use the same renderer.
3. **No Embers ores.**
   - Copper, lead, silver, tin, nickel and aluminium all exist as GregTech veins (user decision 6: no duplicates).
   - The Melter takes GT ores of every stone type by ore dictionary.
   - Embers' own world-gen is the Small Ruin (with an Ancient Golem) and the ember density field. Both run through the
     core: inside GregTech's world generation for new chunks, and by retro-gen for old ones.
4. **Balance rule.**
   - Yield never above the best GT Steam Age route.
   - Fuel per operation about equal to the GT steam route: the Bore makes ~960 ember per coal, and GT steam ~4800 EU
     per coal, so Embers' ember costs roughly double upstream's.
   - Numbers come from `_staging/research/steam-age-balance.md`.

   | Thing | Embers | Valier | Why |
   |---|---|---|---|
   | Melter ore | 288 mB, 200 ember | 288 mB GT molten metal, 400 ember | Same yield as the Steam Macerator (2 crushed) |
   | Aluminium | melts | refused | GTNH aluminium needs the Electric Blast Furnace |
   | Stamper plate | 144 mB | 216 mB | GT's Steam Age makes 2 plates from 3 ingots |
   | Stamper ember | 80 | 160 | fuel parity |
   | Mixer bronze | 6 Cu + 2 Sn → 8 | → 6 | GTNH hand-mixing ratio; lossless mixing stays with GT's mixer |
   | Mixer electrum | yes | no | LV-mixer-only in GTNH |
   | Mixer ember | 2/t | 4/t | fuel parity |
   | Caminite blend | 8 per craft | 4 | GTNH halves cheap bulk recipes |

   - Machine recipes keep Embers' shapes with GT plates and rods, plus one GT hammer.
   - Each machine also has an LV assembler recipe, as in valier-tweaks.
5. **Ruins:** one seeded candidate per 8x8-chunk region, chance 0.35 (Embers: 1 in 5 chunks, far too dense for GTNH).
   Site (29 Nov, feature version 2): beside a cave where there is one, otherwise buried in solid natural stone at the
   same depth (y 8 up to 12 below the surface). Valier's world is Realistic World Gen (RWG2_CONTINENTS), which has
   almost no caves: 63 air to 104,459 stone in 64 chunks at that depth. On a copy of Valier's world, the cave-only
   rule placed no ruin in 6,825 old chunks. Now 63 of 64 candidate chunks find a site, and a fresh RWG world placed 2
   ruins in its spawn area. A buried ruin is found by mining. Natural golem spawns stay the other source of Archaic
   Bricks and the Motive Core.
   Archaic Geysers (29 Nov, feature version 2): any flat natural Nether floor, not only plain netherrack. In GTNH's
   Nether (Biomes O' Plenty, Et Futurum, Natura), only 12 to 24 of 64 fresh chunks had a plain-netherrack site, and the
   guard read Biomes O' Plenty flesh and overgrown netherrack, Et Futurum magma, natural fire and mod trees as player
   blocks. A census of fresh land (in the ruin and geyser self-tests) taught core NaturalBlocks that terrain. Cobblestone
   (RWG boulders, but the commonest player block) and dungeon, mineshaft and stronghold blocks stay unnatural on
   purpose.
   - Each ruin is kept inside its own chunk.
   - Natural golem spawns at weight 8 in the overworld biomes Embers used.
6. **Dawnstone:** comes from the core material registrar (Valier Sorcery side, as a real GT material).
   - The Mixer's Dawnstone recipe switches on as soon as `molten.dawnstone` exists.
   - No temporary fluid is registered, to avoid clashing with the real one.
7. **Codex:** the first slice had its own simple screen over `CodexPages`. Since the shared journal landed, the
   Ancient Codex opens the shared research map and turns into the Confluence Codex; the old screen (`GuiCodex`) is
   only a fallback for a build without the Confluence Codex.
8. **Linking UX:** as in 1.12: right-click the receptor with the Tinker's Hammer, then the emitter. Range is capped at
   32 blocks (Embers had no cap; bursts fade after ~30 blocks anyway).
9. **Sounds:** one-shots from the first slice; since 29 Nov also the machine loops. The Ember Bore loops while it runs
   (with its start and stop sounds), the Melter while it melts and the Mixer while it mixes. Each loop plays on the
   client only, follows the state the server already sends, and stops itself when the machine stops or unloads
   (`embers/client/MachineSound`). Embers Rekindled's `generator.loop` and the big receive sound have no machine here
   and stay unused.

## Performance and Valier integration (28 Nov, user's requirement)
The user asked for performance like every Valier mod, and for Valier pipes, barrels and Grid to work with it.

10. **No server ticking.**
    - Every Embers tile entity returns `canUpdate() false` on the server.
    - Machines are workers in the core's `MagicScheduler`: one loop at the end of each server tick, within
      `performance.budgetMs` (1.0). Each machine says when it next has work (bore: every tick while fuelled;
      activator: once per item; emitters: every 5 ticks; receptors: every 2 ticks while holding ember; melter and
      mixer: steps of 10 and 5 ticks while working).
    - Machines sleep when idle and wake on items, fluids or ember changing, a neighbour or redstone change, or a new
      link.
    - Only machines with moving parts or particles tick, and only on the client.
11. **Measured, not guessed:** `/vmagic cost` shows time per part. The `embers.perf` self-test runs 64 firing
    emitter-receptor links plus 160 idle machines and requires the loop to stay well under 1 ms a tick.
    - Valier Tweaks' `/valier cost` gets the same numbers once its `ValierCost.Part` has a `MAGIC` entry (asked of the
      main session).
12. **Pipes, barrels:** machines use only `IInventory`/`ISidedInventory`/`IFluidHandler`, so Valier item and fluid
    pipes, hoppers, barrels and Barrel Controllers work as with any block. Test steps `embers.vtpipes` and
    `embers.vtbarrels` build them through reflection (`com.valier.magic.compat.ValierTweaks`). Valier Tweaks stays
    optional.
13. **GregTech power:** the **Ember Dynamo** (1 ember → 4 EU, 32 V, 2 A a tick) is an `IEnergyConnected` source, and
    the **Ember Kindler** (8 EU → 1 ember, up to 128 EU a tick) is an `IEnergyConnected` sink.
    - GT cables and machines and Valier Grid Plugs and Points connect to them; a round trip loses half.
    - Recipes need LV parts (hull, motor or circuit, tin cable).
    - Models: Embers' Wildfire Stirling (dynamo) and Copper Charger (kindler).

## One mod, sockets and augments (28 Nov, merge into Valier Magic)
14. **One jar.** Embers is the `embers` school (`com.valier.magic.embers`) of the single `valiermagic` mod.
    - Its names are `valiermagic:<name>`, its assets sit in `embers/` folders, and its config lives in
      `valiermagic.cfg` under `embers.*`.
    - Nothing is on Valier yet, so no old-name remapping is needed.
15. **Augments on the core socket framework**, kept close to Embers' own heat system:
    - **Taking heat:** a tool, weapon or armour piece learns to take heat from an Ancient Motive Core, as in Embers.
    - **Heat:** it fills with use (a block mined, a hit dealt, a hit taken).
    - **Tempering:** a full host is tempered with (level + 1) Ember Crystals. Each level opens a socket, up to
      1 + the host's tier.
    - **For now:** these are crafting-grid recipes until the Dawnstone Anvil and Inferno Forge exist; the stations
      will write the same NBT.
    - **Unsocketing:** a GregTech hammer takes an augment out, and it keeps its grade.
16. **Augment power follows GT tiers:** power = 1.6^tier x grade (I-V, grown with use) x host quality.
    - Augments are made at Steam, then raised in GT assemblers: LV with steel plates and an LV circuit, MV with
      Sorcery's Starmetal plates and an MV circuit. Embers' MV gear therefore needs starlight work.
    - **Superheater:** cooks drops at a 50% x power chance. A furnace gives one ingot per ore, so GT ore processing
      stays the better yield. Hits burn.
    - **Blasting Core:** blasts monsters around a hit target, or blows back attackers when worn. It never breaks
      blocks and never hurts players or animals, so it is safe in claims. Embers' area mining waits for a claim-aware
      helper.
    - Embers' augments use ember from the inventory; ours don't yet, since there are no ember jars or cartridges.
17. **NEI:** the Melter, Stamper and Mixer each have a recipe page. They show GregTech's fluid display items, so a
    click on molten metal leads into GT's own recipes, and each machine is its page's catalyst.
