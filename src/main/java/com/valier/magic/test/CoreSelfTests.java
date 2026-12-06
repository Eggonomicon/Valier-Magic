package com.valier.magic.test;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;

import com.valier.magic.config.MagicConfig;
import com.valier.magic.worldgen.ChunkMarkers;
import com.valier.magic.worldgen.Feature;
import com.valier.magic.worldgen.Features;
import com.valier.magic.worldgen.GtBridge;
import com.valier.magic.worldgen.OreHelper;
import com.valier.magic.worldgen.RetroGen;
import com.valier.magic.worldgen.StructureGuard;
import com.valier.magic.worldgen.StructurePlacer;
import com.valier.magic.worldgen.StructureRecords;
import com.valier.magic.worldgen.WorldUtil;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.Materials;
import gregtech.common.ores.OreInfo;
import gregtech.common.ores.OreManager;
import serverutils.data.ClaimedChunk;
import serverutils.data.ClaimedChunks;
import serverutils.data.ServerUtilitiesTeamData;
import serverutils.lib.data.ForgeTeam;
import serverutils.lib.data.Universe;
import serverutils.lib.math.ChunkDimPos;

/**
 * The core's own self-test steps: {@code core.boot}, {@code core.retrogen}, {@code core.guard}, {@code core.gtbridge},
 * {@code core.ores}, {@code core.perf}. They build in chunks x 600..660, z 600..660 of the test world, and register a
 * few
 * test-only features that exist only in those chunks (and, for core.gtbridge, in far chunks generated fresh each run).
 */
public final class CoreSelfTests {

    private CoreSelfTests() {}

    /** Chunk ranges (inclusive) the test features live in. */
    static final int RETRO_X0 = 600, RETRO_X1 = 619, RETRO_Z0 = 600, RETRO_Z1 = 619;
    static final int PERF_X0 = 640, PERF_X1 = 657, PERF_Z0 = 600, PERF_Z1 = 617;
    static final int FAR_X0 = 20000, FAR_X1 = 70000;

    static final TestFeature A = new TestFeature("core.test_a", 0, RETRO_X0, RETRO_X1, RETRO_Z0, RETRO_Z1, false);
    static final TestFeature REACH = new TestFeature(
        "core.test_reach",
        1,
        RETRO_X0,
        RETRO_X1,
        RETRO_Z0,
        RETRO_Z1,
        false);
    static final TestFeature GEN = new TestFeature("core.test_gen", 0, FAR_X0, FAR_X1, 0, 1000, false);
    static final TestFeature PERF = new TestFeature("core.test_perf", 0, PERF_X0, PERF_X1, PERF_Z0, PERF_Z1, true);

    public static void register() {
        Features.register(A);
        Features.register(REACH);
        Features.register(GEN);
        Features.register(PERF);
        SelfTests.register("core.boot", Boot::new);
        SelfTests.register("core.retrogen", Retro::new);
        SelfTests.register("core.guard", Guard::new);
        SelfTests.register("core.gtbridge", GtGen::new);
        SelfTests.register("core.ores", Ores::new);
        SelfTests.register("core.perf", Perf::new);
        SelfTests.register("core.scheduler", Sched::new);
        SelfTests.register("core.quests", QuestSelfTest::new);
        SelfTests.register("recipes.conflicts", RecipeConflictsTest::new); // 1.7.3
        if (cpw.mods.fml.common.Loader.isModLoaded("betterquesting"))
            SelfTests.register("core.quests.install", com.valier.magic.compat.quests.QuestInstallTests::new);
        SocketSelfTests.register();
    }

    /** Counts its calls per chunk; places a glass block high in the sky so retro-gen writes something. */
    static final class TestFeature extends Feature {

        final int reach, x0, x1, z0, z1;
        final boolean work;
        final Map<Long, Integer> calls = new HashMap<>();
        final Map<Long, Boolean> viaGt = new HashMap<>();

        TestFeature(String id, int reach, int x0, int x1, int z0, int z1, boolean work) {
            super(id, 1);
            this.reach = reach;
            this.x0 = x0;
            this.x1 = x1;
            this.z0 = z0;
            this.z1 = z1;
            this.work = work;
        }

        @Override
        public int reach() {
            return reach;
        }

        @Override
        public boolean appliesTo(World w, int cx, int cz) {
            return cx >= x0 && cx <= x1 && cz >= z0 && cz <= z1;
        }

        @Override
        public Result generate(World w, int cx, int cz, Random rand, boolean retro) {
            long k = WorldUtil.key(cx, cz);
            calls.merge(k, 1, Integer::sum);
            viaGt.put(k, Features.viaGt);
            if (work) { // about what a light ore scatter costs: read a column of every x,z
                int n = 0;
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 4; y < 64; y += 4)
                    if (w.getBlock((cx << 4) + x, y, (cz << 4) + z) == Blocks.stone) n++;
                return n >= 0 ? Result.NOTHING : Result.PLACED;
            }
            if (!retro) return Result.NOTHING;
            w.setBlock((cx << 4) + 8, 250, (cz << 4) + 8, Blocks.glass, 0, 2);
            return Result.PLACED;
        }

        void setVersion(int v) {
            version = v;
        }

        int calls(int cx, int cz) {
            return calls.getOrDefault(WorldUtil.key(cx, cz), 0);
        }
    }

    /** Only touches chunks that are loaded: takes them off the unload queue autosave puts them on. */
    static void hold(WorldServer w, int cx0, int cz0, int cx1, int cz1) {
        for (int cx = cx0; cx <= cx1; cx++) for (int cz = cz0; cz <= cz1; cz++)
            if (w.theChunkProviderServer.chunkExists(cx, cz)) w.theChunkProviderServer.loadChunk(cx, cz);
    }

    // ------------------------------------------------------------------------------------------------ core.boot
    static final class Boot extends SelfTestStep {

        @Override
        public void begin() {
            WorldServer w = TestArea.overworld();
            check(MagicConfig.config != null, "valiermagic.cfg loaded");
            check(MagicConfig.retrogenEnabled, "retro-gen is on");
            check(WorldUtil.retrogenAllowed(w), "the Overworld gets retro-gen");
            check(
                !WorldUtil.isPersonalSpace(w) && !WorldUtil.isSpace(w),
                "the Overworld is neither a Personal Space nor space");
            check(
                Features.get("core.test_a") != null && Features.all()
                    .size() >= 4,
                "test features registered (" + Features.all()
                    .size() + " features)");
            check(!Loader.isModLoaded("gregtech") || GtBridge.isActive(), "joined GregTech's world generation");
            boolean found = false;
            for (Object o : gregtech.api.GregTechAPI.sWorldgenList)
                if (o instanceof gregtech.api.world.GTWorldgen g && "valiermagic.features".equals(g.mWorldGenName))
                    found = true;
            check(found, "valiermagic.features is in GregTechAPI.sWorldgenList");
            check(com.valier.magic.ValierMagic.hasModule("embers"), "the Embers school is loaded");
            if (com.valier.magic.ValierMagic.hasModule("sorcery")) check(true, "the Sorcery school is loaded");
            else log("the Sorcery school is not in this build yet");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ core.retrogen
    static final class Retro extends SelfTestStep {

        WorldServer w;
        int phase, wait, loadedAfterReload;
        final int ix0 = 602, ix1 = 605, iz0 = 602, iz1 = 605; // the 16 "old" chunks
        final int wx = 607, wz = 604; // edge chunk whose +x neighbours are unloaded
        final int c0x = 603, c0z = 603;

        @Override
        public int timeoutTicks() {
            return 3000;
        }

        @Override
        public void begin() {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, 600, 600, 607, 607);
            phase = 0; // the unload/reload happens at tick 20: chunks generated this tick don't unload yet
        }

        /** Saves the 16 chunks without markers, unloads them and loads them again, as old chunks would. */
        void makeOld() {
            for (int cx = ix0; cx <= ix1; cx++) for (int cz = iz0; cz <= iz1; cz++) {
                Chunk c = w.getChunkFromChunkCoords(cx, cz);
                if (!c.isTerrainPopulated) log("chunk " + cx + "," + cz + " not populated yet");
                ChunkMarkers.INSTANCE.forget(w, cx, cz);
            }
            A.calls.clear();
            REACH.calls.clear();
            boolean allGone = true;
            for (int cx = ix0; cx <= ix1; cx++)
                for (int cz = iz0; cz <= iz1; cz++) allGone &= TestArea.unloadChunk(w, cx, cz);
            check(allGone, "16 test chunks saved without markers and unloaded");
            for (int cx = ix0; cx <= ix1; cx++)
                for (int cz = iz0; cz <= iz1; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
            boolean allQueued = true;
            for (int cx = ix0; cx <= ix1; cx++)
                for (int cz = iz0; cz <= iz1; cz++) allQueued &= RetroGen.INSTANCE.isQueued(w, cx, cz);
            check(allQueued, "loading them again (no marker, populated) queued all 16 for retro-gen");
            loadedAfterReload = TestArea.loadedChunks(w);
            phase = 1;
        }

        boolean innerQueued() {
            for (int cx = ix0; cx <= ix1; cx++)
                for (int cz = iz0; cz <= iz1; cz++) if (RetroGen.INSTANCE.isQueued(w, cx, cz)) return true;
            return false;
        }

        @Override
        public void tick(int t) {
            hold(w, 600, 600, 607, 607);
            switch (phase) {
                case 0 -> {
                    if (t >= 20) makeOld();
                }
                case 1 -> { // wait for the 16 to be worked on
                    if (innerQueued() && t < 400) return;
                    boolean once = true, marked = true, glass = true;
                    for (int cx = ix0; cx <= ix1; cx++) for (int cz = iz0; cz <= iz1; cz++) {
                        once &= A.calls(cx, cz) == 1 && REACH.calls(cx, cz) == 1;
                        marked &= ChunkMarkers.INSTANCE.version(w, cx, cz, A.id) == 1
                            && ChunkMarkers.INSTANCE.version(w, cx, cz, REACH.id) == 1;
                        glass &= w.getBlock((cx << 4) + 8, 250, (cz << 4) + 8) == Blocks.glass;
                    }
                    check(!innerQueued(), "retro-gen finished the 16 chunks (tick " + t + ")");
                    check(once, "each feature ran exactly once in each chunk");
                    check(marked, "each chunk is marked with both features' versions");
                    check(glass, "retro-gen's writes are there");
                    check(
                        TestArea.loadedChunks(w) <= loadedAfterReload,
                        "retro-gen loaded no chunks (" + loadedAfterReload + " -> " + TestArea.loadedChunks(w) + ")");
                    for (int cx = ix0; cx <= ix1; cx++)
                        for (int cz = iz0; cz <= iz1; cz++) RetroGen.INSTANCE.enqueue(w, cx, cz);
                    wait = t + 10;
                    phase = 2;
                }
                case 2 -> { // a second pass changes nothing
                    if (t < wait) return;
                    boolean same = true;
                    for (int cx = ix0; cx <= ix1; cx++)
                        for (int cz = iz0; cz <= iz1; cz++) same &= A.calls(cx, cz) == 1 && REACH.calls(cx, cz) == 1;
                    check(same && !innerQueued(), "queuing them again changes nothing");
                    for (int z = wz - 1; z <= wz + 1; z++) TestArea.unloadChunk(w, wx + 1, z);
                    ChunkMarkers.INSTANCE.forget(w, wx, wz, REACH.id);
                    ChunkMarkers.INSTANCE.forget(w, wx, wz, A.id);
                    REACH.calls.remove(WorldUtil.key(wx, wz));
                    A.calls.remove(WorldUtil.key(wx, wz));
                    RetroGen.INSTANCE.enqueue(w, wx, wz);
                    wait = t + 20;
                    phase = 3;
                }
                case 3 -> { // a chunk whose neighbour isn't loaded waits
                    if (t < wait) return;
                    check(
                        !w.theChunkProviderServer.chunkExists(wx + 1, wz),
                        "neighbour chunk " + (wx + 1) + "," + wz + " is not loaded");
                    check(
                        REACH.calls(wx, wz) == 0 && RetroGen.INSTANCE.isQueued(w, wx, wz),
                        "a reach-1 feature waits while a neighbour is unloaded");
                    check(
                        A.calls(wx, wz) == 1 && ChunkMarkers.INSTANCE.version(w, wx, wz, A.id) == 1,
                        "...while a reach-0 feature in the same chunk goes ahead (edge chunks get their ores)");
                    for (int z = wz - 1; z <= wz + 1; z++) w.theChunkProviderServer.loadChunk(wx + 1, z);
                    wait = t + 40;
                    phase = 4;
                }
                case 4 -> {
                    hold(w, wx + 1, wz - 1, wx + 1, wz + 1);
                    if (RetroGen.INSTANCE.isQueued(w, wx, wz) && t < wait) return;
                    check(
                        REACH.calls(wx, wz) == 1 && !RetroGen.INSTANCE.isQueued(w, wx, wz),
                        "...and runs once the neighbour loads");
                    check(A.calls(wx, wz) == 1, "the reach-0 feature did not run a second time");
                    check(TestArea.unloadChunk(w, c0x, c0z), "chunk " + c0x + "," + c0z + " saved and unloaded");
                    w.theChunkProviderServer.loadChunk(c0x, c0z);
                    check(
                        ChunkMarkers.INSTANCE.version(w, c0x, c0z, A.id) == 1,
                        "its marker survived save, unload and reload");
                    check(!RetroGen.INSTANCE.isQueued(w, c0x, c0z), "a marked chunk is not queued when it loads");
                    A.setVersion(2);
                    TestArea.unloadChunk(w, c0x, c0z);
                    w.theChunkProviderServer.loadChunk(c0x, c0z);
                    check(
                        RetroGen.INSTANCE.isQueued(w, c0x, c0z),
                        "after a version bump the chunk is queued again on load");
                    wait = t + 40;
                    phase = 5;
                }
                case 5 -> {
                    if (RetroGen.INSTANCE.isQueued(w, c0x, c0z) && t < wait) return;
                    check(A.calls(c0x, c0z) == 2, "the bumped feature ran a second time");
                    check(REACH.calls(c0x, c0z) == 1, "the other feature did not run again");
                    check(ChunkMarkers.INSTANCE.version(w, c0x, c0z, A.id) == 2, "the marker now says version 2");
                    done();
                }
                default -> done();
            }
        }

        @Override
        public void cleanup() {
            A.setVersion(1);
        }
    }

    // ------------------------------------------------------------------------------------------------ core.guard
    static final class Guard extends SelfTestStep {

        WorldServer w;
        final int cx = 622, cz = 602;
        int x0, y0 = 80, z0, x1, y1 = 85, z1;
        static final String FEATURE = "core.test_structure";

        @Override
        public void begin() {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, cx - 3, cz - 3, cx + 3, cz + 3);
            x0 = (cx << 4) + 4;
            z0 = (cz << 4) + 4;
            x1 = x0 + 6;
            z1 = z0 + 6;
            int m = MagicConfig.structureMargin;
            TestArea.fill(w, x0 - m - 1, y0 - m - 1, z0 - m - 1, x1 + m + 1, y1 + m + 1, z1 + m + 1, Blocks.stone, 0);
            TestArea.fill(w, x0, y0, z0, x1, y1, z1, Blocks.air, 0);
            for (int x = cx - 1; x <= cx + 1; x++)
                for (int z = cz - 1; z <= cz + 1; z++) w.getChunkFromChunkCoords(x, z).inhabitedTime = 0;
            StructureRecords.get(w)
                .forget(FEATURE, cx, cz);

            StructureGuard.Result r = guard();
            check(r.verdict == StructureGuard.Verdict.OK, "clean natural ground is OK (" + r + ")");

            w.setBlock(x1 + m, y0, z0, Blocks.planks, 0, 2);
            r = guard();
            check(
                r.verdict == StructureGuard.Verdict.REJECT && r.reason.contains("planks"),
                "planks in the margin are rejected (" + r + ")");
            w.setBlock(x1 + m, y0, z0, Blocks.stone, 0, 2);

            w.setBlock(x0 + 3, y0, z0 + 3, Blocks.chest, 0, 2);
            r = guard();
            check(r.verdict == StructureGuard.Verdict.REJECT, "a chest in the footprint is rejected (" + r + ")");
            w.setBlock(x0 + 3, y0, z0 + 3, Blocks.air, 0, 2);

            w.getChunkFromChunkCoords(cx + 1, cz).inhabitedTime = MagicConfig.structureMaxInhabitedTicks + 100;
            r = guard();
            check(
                r.verdict == StructureGuard.Verdict.REJECT && r.reason.contains("players spent"),
                "a chunk players spent time in is rejected (" + r + ")");
            w.getChunkFromChunkCoords(cx + 1, cz).inhabitedTime = 0;

            r = guard();
            check(r.verdict == StructureGuard.Verdict.OK, "OK again after undoing all that (" + r + ")");

            if (Loader.isModLoaded("serverutilities")) Su.claims(this);
            else check(false, "ServerUtilities is loaded");

            // candidate choice is deterministic: exactly one chunk per region at chance 1
            int n = 0;
            for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++)
                if (StructurePlacer.isCandidate(w, FEATURE, 640 + x, 640 + z, 8, 1, 1.0)) n++;
            check(n == 1, "one candidate chunk per 8x8 region at chance 1 (" + n + ")");
            boolean same = true;
            for (int x = 0; x < 8; x++)
                for (int z = 0; z < 8; z++) same &= StructurePlacer.isCandidate(w, FEATURE, 640 + x, 640 + z, 8, 1, 0.5)
                    == StructurePlacer.isCandidate(w, FEATURE, 640 + x, 640 + z, 8, 1, 0.5);
            check(same, "candidates are the same every time");
        }

        /**
         * Chunks loaded in the same tick don't unload on this server, so the unloaded-neighbour test waits 20 ticks.
         */
        @Override
        public void tick(int t) {
            hold(w, cx - 3, cz - 3, cx + 1, cz + 3);
            if (t < 20) return;
            StructureGuard.Result r;
            // retro-gen waits for unloaded neighbours
            for (int z = cz - 1; z <= cz + 1; z++) TestArea.unloadChunk(w, cx + 2, z);
            int bx = (cx + 1 << 4) + 12; // box in chunk cx+1 whose neighbour cx+2 is unloaded
            r = StructureGuard.check(w, bx, y0, z0, bx + 2, y1, z0 + 2, true);
            check(
                r.verdict == StructureGuard.Verdict.WAIT,
                "retro-gen waits when a neighbour chunk is not loaded (" + r + ")");
            check(!w.theChunkProviderServer.chunkExists(cx + 2, cz), "...and the check did not load it");
            r = StructureGuard.check(w, bx, y0, z0, bx + 2, y1, z0 + 2, false);
            check(
                r.verdict != StructureGuard.Verdict.WAIT,
                "a chunk being generated now skips unloaded neighbours (" + r + ")");

            done();
        }

        StructureGuard.Result guard() {
            return StructureGuard.check(w, x0, y0, z0, x1, y1, z1, true);
        }

        @Override
        public void cleanup() {
            int m = MagicConfig.structureMargin;
            TestArea.fill(w, x0 - m - 1, y0 - m - 1, z0 - m - 1, x1 + m + 1, y1 + m + 1, z1 + m + 1, Blocks.air, 0);
            StructureRecords.get(w)
                .forget(FEATURE, cx, cz);
        }

        /**
         * Real ServerUtilities claims, by team vmagictest (the boot script creates it with team create_server_team).
         */
        static final class Su {

            static void claims(Guard g) {
                WorldServer w = g.w;
                check2(ClaimedChunks.isActive(), "ServerUtilities chunk claiming is on");
                ForgeTeam team = Universe.get()
                    .getTeam("vmagictest");
                if (team != null && !team.isValid()) team = null;
                check2(team != null, "team vmagictest exists");
                if (team == null || !ClaimedChunks.isActive()) return;
                ChunkDimPos pos = new ChunkDimPos(g.cx + MagicConfig.structureClaimRadius, g.cz, 0);
                ClaimedChunks.instance.addChunk(new ClaimedChunk(pos, ServerUtilitiesTeamData.get(team)));
                ClaimedChunks.instance.processQueue();
                try {
                    StructureGuard.Result r = g.guard();
                    check2(
                        r.verdict == StructureGuard.Verdict.REJECT && r.reason.contains("claim"),
                        "a claim " + MagicConfig.structureClaimRadius + " chunks away is rejected (" + r + ")");
                    final boolean[] built = { false };
                    Feature.Result p = StructurePlacer
                        .place(w, FEATURE, g.cx, g.cz, g.x0, g.y0, g.z0, g.x1, g.y1, g.z1, true, ww -> built[0] = true);
                    check2(
                        p == Feature.Result.REJECTED && !built[0],
                        "the placer rejects the candidate and builds nothing");
                    StructureRecords.Rec rec = StructureRecords.get(w)
                        .find(FEATURE, g.cx, g.cz);
                    check2(rec != null && rec.state == StructureRecords.REJECTED, "the rejection is recorded");
                } finally {
                    ClaimedChunks.instance.removeChunk(pos);
                    ClaimedChunks.instance.processQueue();
                }
                check2(g.guard().verdict == StructureGuard.Verdict.OK, "the claim is gone again");
                final boolean[] built = { false };
                Feature.Result p = StructurePlacer
                    .place(w, FEATURE, g.cx, g.cz, g.x0, g.y0, g.z0, g.x1, g.y1, g.z1, true, ww -> built[0] = true);
                check2(
                    p == Feature.Result.NOTHING && !built[0],
                    "a rejected candidate is never tried again, even once the claim is gone");
                StructureRecords.get(w)
                    .forget(FEATURE, g.cx, g.cz);
                p = StructurePlacer
                    .place(w, FEATURE, g.cx, g.cz, g.x0, g.y0, g.z0, g.x1, g.y1, g.z1, true, ww -> built[0] = true);
                check2(p == Feature.Result.PLACED && built[0], "an undecided candidate on clean ground is placed");
                built[0] = false;
                p = StructurePlacer
                    .place(w, FEATURE, g.cx, g.cz, g.x0, g.y0, g.z0, g.x1, g.y1, g.z1, true, ww -> built[0] = true);
                check2(p == Feature.Result.NOTHING && !built[0], "...and only once");
            }

            static void check2(boolean ok, String what) {
                SelfTests.check(ok, what);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ core.gtbridge
    static final class GtGen extends SelfTestStep {

        WorldServer w;
        int bx, bz;
        long callsBefore;

        @Override
        public void begin() {
            w = TestArea.overworld();
            bx = FAR_X0 + (int) (System.currentTimeMillis() / 1000 % 10000) * 4;
            bz = 500;
            callsBefore = GtBridge.calls;
            check(
                !w.theChunkProviderServer.chunkExists(bx + 1, bz + 1),
                "chunk " + (bx + 1) + "," + (bz + 1) + " is new");
            TestArea.keepLoaded(w, bx, bz, bx + 2, bz + 2);
            int cx = bx + 1, cz = bz + 1;
            Chunk c = w.getChunkFromChunkCoords(cx, cz);
            check(c.isTerrainPopulated, "the new chunk is populated");
            check(GEN.calls(cx, cz) == 1, "the feature ran once in the new chunk (" + GEN.calls(cx, cz) + ")");
            check(
                Boolean.TRUE.equals(GEN.viaGt.get(WorldUtil.key(cx, cz))),
                "it ran inside GregTech's world generation");
            check(
                GtBridge.calls > callsBefore,
                "GregTech called the bridge (" + (GtBridge.calls - callsBefore) + " chunks)");
            check(ChunkMarkers.INSTANCE.version(w, cx, cz, GEN.id) == 1, "the new chunk is marked");
            check(!RetroGen.INSTANCE.isQueued(w, cx, cz), "a new chunk is not queued for retro-gen");
            done();
        }

        @Override
        public void cleanup() {
            for (int x = bx; x <= bx + 2; x++) for (int z = bz; z <= bz + 2; z++) TestArea.unloadChunk(w, x, z);
        }
    }

    // ------------------------------------------------------------------------------------------------ core.ores
    static final class Ores extends SelfTestStep {

        WorldServer w;
        int x, y = 60, z;

        @Override
        public void begin() {
            w = TestArea.overworld();
            x = (630 << 4) + 4;
            z = (600 << 4) + 4;
            TestArea.keepLoaded(w, 629, 599, 631, 601);
            TestArea.fill(w, x - 1, y - 1, z - 1, x + 5, y + 5, z + 5, Blocks.stone, 0);
            int cx = x + 2, cy = y + 2, cz = z + 2;
            check(
                OreHelper.placeOre(w, cx, cy, cz, Materials.Copper, false, true),
                "copper ore goes into stone enclosed by stone");
            check(isOre(cx, cy, cz, Materials.Copper), "GregTech reads it as copper ore");
            w.setBlock(cx, cy + 1, cz, Blocks.air, 0, 2);
            check(
                !OreHelper.placeOre(w, cx, cy + 2, cz, Materials.Copper, false, true),
                "not next to air when enclosed is asked");
            check(
                OreHelper.placeOre(w, cx, cy + 2, cz, Materials.Copper, true, false),
                "next to air is allowed otherwise (small ore)");
            w.setBlock(cx + 1, cy, cz + 1, Blocks.planks, 0, 2);
            check(
                !OreHelper.placeOre(w, cx + 1, cy, cz + 2, Materials.Copper, false, false),
                "never next to a player block");
            check(
                !OreHelper.placeOre(w, cx + 1, cy, cz + 1, Materials.Copper, false, false),
                "never into a player block");
            int far = 900;
            check(
                !w.theChunkProviderServer.chunkExists(far, far)
                    && !OreHelper.placeOre(w, far << 4, 40, far << 4, Materials.Copper, false, false)
                    && !w.theChunkProviderServer.chunkExists(far, far),
                "never into, or loading, an unloaded chunk");
            done();
        }

        boolean isOre(int x, int y, int z, Materials mat) {
            OreInfo<?> info = OreManager.getOreInfo(w, x, y, z);
            try {
                return info != null && info.material == mat;
            } finally {
                if (info != null) info.release();
            }
        }

        @Override
        public void cleanup() {
            TestArea.fill(w, x - 1, y - 1, z - 1, x + 5, y + 5, z + 5, Blocks.air, 0);
        }
    }

    // ------------------------------------------------------------------------------------------------ core.perf
    static final class Perf extends SelfTestStep {

        WorldServer w;
        int startTick, count;

        @Override
        public int timeoutTicks() {
            return 4000;
        }

        @Override
        public void begin() {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, PERF_X0, PERF_Z0, PERF_X1, PERF_Z1);
            PERF.calls.clear();
            for (int cx = PERF_X0 + 1; cx < PERF_X1; cx++) for (int cz = PERF_Z0 + 1; cz < PERF_Z1; cz++) {
                ChunkMarkers.INSTANCE.forget(w, cx, cz, PERF.id);
                RetroGen.INSTANCE.enqueue(w, cx, cz);
                count++;
            }
            RetroGen.INSTANCE.resetTiming();
            log("queued " + count + " chunks");
        }

        @Override
        public void tick(int t) {
            hold(w, PERF_X0, PERF_Z0, PERF_X1, PERF_Z1);
            boolean busy = false; // only this step's chunks: edge chunks of other features may wait for unloaded
                                  // neighbours
            for (int cx = PERF_X0 + 1; cx < PERF_X1 && !busy; cx++)
                for (int cz = PERF_Z0 + 1; cz < PERF_Z1 && !busy; cz++) busy = RetroGen.INSTANCE.isQueued(w, cx, cz);
            if (busy && t < 3500) return;
            double[] tm = RetroGen.INSTANCE.timing();
            int ran = 0;
            for (int c : PERF.calls.values()) ran += c;
            log(
                String.format(
                    "%d chunks in %d ticks: %.3f ms per working tick on average, %.3f ms at most (budget %.2f ms, %d chunks a tick)",
                    ran,
                    t,
                    tm[0],
                    tm[1],
                    MagicConfig.retrogenBudgetMs,
                    MagicConfig.retrogenMaxChunksPerTick));
            check(ran == count, "every queued chunk was worked on once (" + ran + "/" + count + ")");
            check(
                tm[0] <= MagicConfig.retrogenBudgetMs + 0.5,
                String.format(
                    "average %.3f ms per tick stays near the %.2f ms budget",
                    tm[0],
                    MagicConfig.retrogenBudgetMs));
            check(tm[1] <= MagicConfig.retrogenBudgetMs * 4 + 5, String.format("worst tick %.3f ms", tm[1]));
            done();
        }
    }

    /**
     * {@code core.scheduler}: a worker that plans its own next run while it works (as a machine's syncSoon does) stays
     * queued once, keeps the earlier of the two plans, and never holds back another worker that is due.
     */
    static final class Sched extends SelfTestStep {

        net.minecraft.world.WorldServer w;
        final int[] runsA = new int[1], runsB = new int[1];
        long start;
        com.valier.magic.perf.MagicScheduler.Worker a, b;

        @Override
        public void begin() {
            w = TestArea.overworld();
            com.valier.magic.perf.MagicScheduler s = com.valier.magic.perf.MagicScheduler.INSTANCE;
            a = new com.valier.magic.perf.MagicScheduler.Worker() {

                @Override
                public int work(long now) {
                    runsA[0]++;
                    s.soon(w, this, 5); // plans itself while it works...
                    return 3; // ...and asks for an earlier run: 3 wins
                }

                @Override
                public boolean isWorkerValid() {
                    return runsA[0] < 4;
                }
            };
            b = new com.valier.magic.perf.MagicScheduler.Worker() {

                @Override
                public int work(long now) {
                    runsB[0]++;
                    return 7;
                }

                @Override
                public boolean isWorkerValid() {
                    return runsB[0] < 4;
                }
            };
            start = s.now();
            s.schedule(w, a, 1);
            s.schedule(w, b, 2);
        }

        @Override
        public void tick(int t) {
            com.valier.magic.perf.MagicScheduler s = com.valier.magic.perf.MagicScheduler.INSTANCE;
            if (t == 2) check(
                s.isScheduled(w, a) && runsA[0] == 1,
                "a worker that plans itself while it works stays queued (runs " + runsA[0] + ")");
            if (t == 30) {
                check(
                    runsA[0] == 4 && runsB[0] == 4,
                    "both workers ran on their own plans (runs " + runsA[0] + ", " + runsB[0] + ")");
                s.remove(w, a);
                s.remove(w, b);
                done();
            }
        }

        @Override
        public void cleanup() {
            if (w == null) return;
            com.valier.magic.perf.MagicScheduler.INSTANCE.remove(w, a);
            com.valier.magic.perf.MagicScheduler.INSTANCE.remove(w, b);
        }
    }
}
