package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.List;

import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.config.MagicConfig;
import com.valier.magic.sorcery.world.SorceryFeatures;
import com.valier.magic.worldgen.ChunkMarkers;
import com.valier.magic.worldgen.Feature;
import com.valier.magic.worldgen.Features;
import com.valier.magic.worldgen.RetroGen;

import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code vmagic selftest sorcery.retrogen}: Valier Sorcery's ores ride the Valier Magic core's retro-gen. Both features
 * are registered with their versions; an old chunk without their markers needs them; the core's retro-gen runs them on
 * the next server ticks and marks the chunk, loading no chunk; a second pass changes nothing. (The core's own
 * {@code core.retrogen} step covers the queue itself: waiting for neighbours, unloads, save and load.)
 */
final class RetroTest {

    private RetroTest() {}

    static void run() {
        Feature c = Features.get(SorceryFeatures.CRYSTAL), a = Features.get(SorceryFeatures.AQUAMARINE);
        check(
            c != null && c.version() == SorceryFeatures.CRYSTAL_VERSION,
            "sorcery.rock_crystal is a core feature, version " + SorceryFeatures.CRYSTAL_VERSION);
        check(
            a != null && a.version() == SorceryFeatures.AQUAMARINE_VERSION,
            "sorcery.aquamarine is a core feature, version " + SorceryFeatures.AQUAMARINE_VERSION);
        if (c == null || a == null) return;

        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 20, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 2, cz - 2, cx + 2, cz + 2);
        ChunkMarkers.INSTANCE.forget(w, cx, cz, c.id);
        ChunkMarkers.INSTANCE.forget(w, cx, cz, a.id);
        List<Feature> pending = Features.pending(w, cx, cz, ChunkMarkers.INSTANCE.get(w, cx, cz));
        check(pending.contains(c) && pending.contains(a), "an old chunk without the markers needs both ores");

        boolean paused = RetroGen.INSTANCE.paused;
        int maxChunks = MagicConfig.retrogenMaxChunksPerTick, scan = MagicConfig.retrogenScanPerTick;
        double budget = MagicConfig.retrogenBudgetMs;
        RetroGen.INSTANCE.paused = false;
        // Every old chunk loaded in the test world is queued ahead of ours (4 a tick normally): let the queue drain
        // within these few ticks, so the test sees the real core path without waiting minutes.
        MagicConfig.retrogenMaxChunksPerTick = 100000;
        MagicConfig.retrogenScanPerTick = 100000;
        MagicConfig.retrogenBudgetMs = 10000;
        try {
            int loaded = SelfTest.loadedChunks(w);
            RetroGen.INSTANCE.enqueue(w, cx, cz);
            for (int i = 0; i < 40 && RetroGen.INSTANCE.isQueued(w, cx, cz); i++) tick();
            check(!RetroGen.INSTANCE.isQueued(w, cx, cz), "the core's retro-gen did the chunk within 40 ticks");
            check(
                ChunkMarkers.INSTANCE.version(w, cx, cz, c.id) == c.version()
                    && ChunkMarkers.INSTANCE.version(w, cx, cz, a.id) == a.version(),
                "the chunk is marked with both ore versions");
            check(
                SelfTest.loadedChunks(w) == loaded,
                "and no chunk was loaded for it (" + loaded + " before and after)");
            check(
                !Features.pending(w, cx, cz, ChunkMarkers.INSTANCE.get(w, cx, cz))
                    .contains(c),
                "a marked chunk no longer needs Rock Crystal");

            long hash = hash(w, cx, cz);
            RetroGen.INSTANCE.enqueue(w, cx, cz);
            for (int i = 0; i < 40 && RetroGen.INSTANCE.isQueued(w, cx, cz); i++) tick();
            check(hash(w, cx, cz) == hash, "a second pass over the marked chunk changes nothing");
        } finally {
            RetroGen.INSTANCE.paused = paused;
            MagicConfig.retrogenMaxChunksPerTick = maxChunks;
            MagicConfig.retrogenScanPerTick = scan;
            MagicConfig.retrogenBudgetMs = budget;
        }
    }

    static void tick() {
        RetroGen.INSTANCE.onServerTick(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
    }

    /** A cheap fingerprint of the chunk's blocks up to y 80. */
    static long hash(WorldServer w, int cx, int cz) {
        long h = 17;
        for (int x = cx << 4; x < (cx << 4) + 16; x++) {
            for (int z = cz << 4; z < (cz << 4) + 16; z++) {
                for (int y = 1; y < 80; y++) h = h * 31 + net.minecraft.block.Block.getIdFromBlock(w.getBlock(x, y, z));
            }
        }
        return h;
    }
}
