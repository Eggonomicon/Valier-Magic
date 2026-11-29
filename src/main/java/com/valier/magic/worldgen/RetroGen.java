package com.valier.magic.worldgen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.world.WorldEvent;

import com.valier.magic.ValierMagic;
import com.valier.magic.config.MagicConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Adds features to chunks that existed before them, lazily: a chunk is queued when it loads without the current marker
 * ({@link ChunkMarkers}), and worked on at the end of server ticks within a time budget. A feature only runs while the
 * chunk, and every chunk it may write into ({@link Feature#reach()}), is loaded; retro-gen never loads one. Features
 * whose chunks are all loaded go ahead and the others wait, so a chunk at the edge of the loaded land gets its ores at
 * once and its structures when the land next to it loads. A chunk that unloads first leaves the queue and comes back
 * the next time it loads, so nothing is lost and nothing runs twice.
 */
public final class RetroGen {

    public static final RetroGen INSTANCE = new RetroGen();

    public volatile boolean paused;

    /** Raised by {@link RetroSweep} while it runs on an empty server (0 = the config's own budget). */
    private volatile double boostMs;
    private volatile int boostChunks;

    /**
     * {@link RetroSweep}: a bigger budget for retro-gen while it feeds it on an empty server; (0, 0) for the config's.
     */
    public void boost(double ms, int chunks) {
        boostMs = ms;
        boostChunks = chunks;
    }

    private final Map<World, Queue> queues = new WeakHashMap<>();

    long offered, processed, dropped, waits, ticksWorked, totalNanos, maxTickNanos;

    private RetroGen() {}

    private static final class Queue {

        final ArrayDeque<Long> order = new ArrayDeque<>();
        final Set<Long> members = new HashSet<>();
        /** Chunks waiting for neighbours are looked at again only after this tick (once a second). */
        final java.util.Map<Long, Long> retryAt = new java.util.HashMap<>();
    }

    private long tickCount;
    private static final int RETRY_TICKS = 20;

    /** Called from {@link ChunkMarkers} when a populated chunk loads. */
    void offer(World w, int cx, int cz, NBTTagCompound markers) {
        if (!MagicConfig.retrogenEnabled || w.isRemote || !WorldUtil.retrogenAllowed(w)) return;
        if (Features.pending(w, cx, cz, markers)
            .isEmpty()) return;
        enqueue(w, cx, cz);
    }

    /** Queues a loaded chunk (self-tests use this directly). */
    public void enqueue(World w, int cx, int cz) {
        Queue q = queues.computeIfAbsent(w, k -> new Queue());
        long key = WorldUtil.key(cx, cz);
        if (q.members.add(key)) {
            q.order.add(key);
            offered++;
        }
    }

    /**
     * {@link RetroSweep}: these chunks' neighbours are all loaded now, so try them on the next tick instead of after
     * the usual wait (a chunk loaded before its neighbours waits {@value #RETRY_TICKS} ticks between looks).
     */
    public void wake(World w, java.util.Collection<Long> keys) {
        Queue q = queues.get(w);
        if (q == null) return;
        for (long k : keys) q.retryAt.remove(k);
    }

    public boolean isQueued(World w, int cx, int cz) {
        Queue q = queues.get(w);
        return q != null && q.members.contains(WorldUtil.key(cx, cz));
    }

    public int queued(World w) {
        Queue q = queues.get(w);
        return q == null ? 0 : q.members.size();
    }

    public int queuedTotal() {
        int n = 0;
        for (Queue q : queues.values()) n += q.members.size();
        return n;
    }

    public void clear() {
        queues.clear();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        tickCount++;
        if (paused || !MagicConfig.retrogenEnabled || queues.isEmpty()) return;
        long start = System.nanoTime();
        long budget = (long) (Math.max(MagicConfig.retrogenBudgetMs, boostMs) * 1_000_000L);
        int maxChunks = Math.max(MagicConfig.retrogenMaxChunksPerTick, boostChunks);
        int worked = 0, scanned = 0;
        boolean any = false;
        for (WorldServer w : DimensionManager.getWorlds()) {
            Queue q = queues.get(w);
            if (q == null || q.order.isEmpty()) continue;
            int n = q.order.size();
            for (int i = 0; i < n; i++) {
                if (worked >= maxChunks || scanned >= Math.max(MagicConfig.retrogenScanPerTick, boostChunks * 16)
                    || System.nanoTime() - start > budget) break;
                Long key = q.order.poll();
                if (key == null) break;
                scanned++;
                Long due = q.retryAt.get(key);
                if (due != null && due > tickCount) { // still waiting for its neighbours: cheap skip
                    q.order.add(key);
                    continue;
                }
                int r = process(w, WorldUtil.keyX(key), WorldUtil.keyZ(key));
                if (r == WAITING || r == PARTLY) {
                    q.order.add(key);
                    q.retryAt.put(key, tickCount + RETRY_TICKS);
                    if (r == PARTLY) {
                        worked++;
                        any = true;
                    }
                } else {
                    q.members.remove(key);
                    q.retryAt.remove(key);
                    if (r == WORKED) {
                        worked++;
                        any = true;
                    }
                }
            }
        }
        if (scanned > 0) com.valier.magic.perf.Cost.add("Retro-gen", start);
        if (any) {
            long t = System.nanoTime() - start;
            ticksWorked++;
            totalNanos += t;
            if (t > maxTickNanos) maxTickNanos = t;
        }
    }

    /** WORKED: done; WAITING: nothing could run yet; GONE: unloaded or nothing left; PARTLY: some ran, some wait. */
    private static final int WORKED = 0, WAITING = 1, GONE = 2, PARTLY = 3;

    private int process(WorldServer w, int cx, int cz) {
        if (!w.theChunkProviderServer.chunkExists(cx, cz)) {
            dropped++; // it unloaded; it comes back to the queue when it next loads
            return GONE;
        }
        List<Feature> todo = Features.pending(w, cx, cz, ChunkMarkers.INSTANCE.get(w, cx, cz));
        if (todo.isEmpty()) return GONE;
        int loaded = loadedReach(w, cx, cz, todo);
        boolean wait = false, ran = false;
        for (Feature f : todo) {
            if (f.reach() > loaded) { // a chunk it may write into isn't loaded: it waits, the others go ahead
                wait = true;
                continue;
            }
            ran = true;
            Feature.Result r;
            try {
                r = f.generate(w, cx, cz, WorldUtil.random(w, cx, cz, f.id), true);
            } catch (Throwable t) {
                ValierMagic.LOG.error("Feature " + f.id + " failed in retro-gen of chunk " + cx + "," + cz, t);
                r = Feature.Result.NOTHING; // marked, so a broken feature doesn't retry every load
            }
            Features.count(f, true, r);
            if (r == Feature.Result.WAIT) wait = true;
            else ChunkMarkers.INSTANCE.mark(w, cx, cz, f.id, f.version());
        }
        if (ran) processed++;
        if (wait) {
            waits++;
            return ran ? PARTLY : WAITING;
        }
        return WORKED;
    }

    /** How far around (cx, cz) every chunk is loaded, counted up to the largest reach of these features. */
    private static int loadedReach(World w, int cx, int cz, List<Feature> todo) {
        int need = 0;
        for (Feature f : todo) need = Math.max(need, f.reach());
        int ok = 0;
        while (ok < need && WorldUtil.areaLoaded(w, cx, cz, ok + 1)) ok++;
        return ok;
    }

    /**
     * {@link RetroSweep}: whether this loaded chunk still needs a feature that could run now (every chunk within the
     * feature's reach is loaded).
     */
    public static boolean canProgress(World w, int cx, int cz) {
        if (!WorldUtil.loaded(w, cx, cz)) return false;
        List<Feature> todo = Features.pending(w, cx, cz, ChunkMarkers.INSTANCE.get(w, cx, cz));
        if (todo.isEmpty()) return false;
        int loaded = loadedReach(w, cx, cz, todo);
        for (Feature f : todo) if (f.reach() <= loaded) return true;
        return false;
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload e) {
        queues.remove(e.world);
    }

    public List<String> status() {
        List<String> lines = new ArrayList<>();
        lines.add(
            "Valier Magic retro-gen: "
                + (!MagicConfig.retrogenEnabled ? "off in config" : paused ? "paused" : "running")
                + ", "
                + queuedTotal()
                + " chunks queued");
        lines.add(
            " offered " + offered
                + ", worked "
                + processed
                + ", left unloaded "
                + dropped
                + ", waits "
                + waits
                + String.format(
                    ", %.3f ms per working tick on average, %.3f ms at most",
                    ticksWorked == 0 ? 0.0 : totalNanos / 1e6 / ticksWorked,
                    maxTickNanos / 1e6));
        for (WorldServer w : DimensionManager.getWorlds()) {
            int n = queued(w);
            if (n > 0) lines.add(" dim " + w.provider.dimensionId + ": " + n + " queued");
        }
        return lines;
    }

    /** Self-tests: average and max ms per working tick, and how many ticks worked. */
    public double[] timing() {
        return new double[] { ticksWorked == 0 ? 0 : totalNanos / 1e6 / ticksWorked, maxTickNanos / 1e6, ticksWorked };
    }

    public void resetTiming() {
        ticksWorked = totalNanos = maxTickNanos = 0;
    }
}
