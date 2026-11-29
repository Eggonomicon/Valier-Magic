package com.valier.magic.worldgen;

import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.RegionFile;
import net.minecraft.world.chunk.storage.RegionFileCache;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.ValierMagic;
import com.valier.magic.config.MagicConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code /vmagic retrogen sweep}: fills in the land generated before Valier Magic, once, without waiting for players to
 * visit it. Retro-gen ({@link RetroGen}) only reaches an old chunk when it loads; the sweep loads them for it.
 * <ul>
 * <li>It finds the chunks from the region files on disk (headers), never generating one, and walks each dimension's
 * regions in a fixed order, a tile of {@value #TILE} x {@value #TILE} chunks at a time.</li>
 * <li>Per tile it reads each chunk's save (markers, population) straight from disk; only chunks that exist, are
 * populated and still lack a current feature marker are loaded, with their neighbours (features may read one chunk
 * around). The normal retro-gen works them with all its guards (claims, lived-in land, player blocks and the margin);
 * then the tile's chunks are unloaded (and so saved). At most two tiles' chunks are loaded at once.</li>
 * <li>Its own work each tick is held to a time budget; it waits while the server's mean tick is high, and goes slower
 * (or waits, per config) while players are online. On an empty server retro-gen may use a bigger budget.</li>
 * <li>Progress is saved ({@link SweepData}): a restart resumes where it stopped. A finished dimension stays finished; a
 * sweep run again only loads chunks that still lack markers (after a feature-version change, for example).</li>
 * </ul>
 * Personal Space dimensions are never swept.
 */
public final class RetroSweep {

    public static final RetroSweep INSTANCE = new RetroSweep();
    public static final int TILE = 8, TILES_PER_SIDE = 32 / TILE;
    private static final int SCAN = 0, LOAD = 1, WORK = 2;
    private static final int STALL_TICKS = 200, WORK_CAP = 2400, BACKOFF_TICKS = 100;

    private SweepData data;

    // the dimension being swept
    private WorldServer world;
    private int dimId = Integer.MIN_VALUE;
    private File regionDir;
    private final List<long[]> regions = new ArrayList<>(); // {rx, rz}, sorted
    private final Set<Long> regionSet = new HashSet<>();
    private final Map<Long, int[]> headers = new HashMap<>();
    private int regionIndex, headerIndex;
    private boolean counted;
    private String signature = "";

    // the tile being worked
    private int phase, phaseTicks, scanIndex, loadIndex, lastQueued, stall;
    private final List<Long> tileChunks = new ArrayList<>(); // tile + one ring, in scan order
    private final Map<Long, Info> info = new HashMap<>();
    private final List<Long> targets = new ArrayList<>();
    /** Targets with a neighbour that can't be loaded (missing or unpopulated): retro-gen can't finish them yet. */
    private final Set<Long> edge = new HashSet<>();
    private final List<Long> toLoad = new ArrayList<>();
    private final Set<Long> loadedByUs = new HashSet<>();
    /**
     * Chunks the tile needs that were loaded already when the sweep came to them (a mob's path search, a machine or a
     * portal in a chunk it loaded may load its neighbours): held like its own until the tile is done, never unloaded by
     * the sweep. Left unheld, an autosave would unload one, and every chunk around it would wait for it in vain.
     */
    private final Set<Long> borrowed = new HashSet<>();
    private final List<Long> regained = new ArrayList<>();
    private long reloads, borrowedCount;
    private int reloadsLogged;
    private final Set<Long> previous = new HashSet<>(); // the last tile's, unloaded once this one is loaded
    private long[] featureBefore = new long[0];
    /** The next tile's chunks, read from disk while retro-gen works this one. */
    private final Map<Long, Info> ahead = new HashMap<>();
    private final List<Long> aheadKeys = new ArrayList<>();
    private int aheadIndex, aheadRegion = -1, aheadTile = -1;
    private long readNanos, readCount, loadNanos, loadCount, workTicks;
    private int timeoutsLogged;
    private List<Feature> featureList = new ArrayList<>();

    // health and rate
    private long tickCount, backoffUntil, backoffs, lastActive;
    private String waitingFor = "";
    private final long[] perSecond = new long[60];
    private long secondStart;
    private int secondAt, secondsFilled;
    private long examinedThisSecond;
    private double worstOwnMs;

    /** Self-tests: stands in for the number of players online (null: the real count). */
    public static volatile Integer playersOverride;
    private long playerPauses;

    /** Self-tests: called with each finished tile's chunks (dimension, chunk keys) before they are unloaded. */
    public static java.util.function.BiConsumer<WorldServer, List<Long>> tileListener;

    private RetroSweep() {}

    private static final class Info {

        boolean exists, populated, pending, parsed;
    }

    // ------------------------------------------------------------------ commands

    /** Server started: picks up a sweep that was running before the restart. */
    public void serverStarted() {
        WorldServer ow = DimensionManager.getWorld(0);
        if (ow == null) return;
        data = SweepData.get(ow);
        resetRuntime();
        if (autoOn() && MagicConfig.retrogenEnabled && !data.stoppedByOp && !data.paused) {
            List<Integer> due = queueDue(data);
            if (!due.isEmpty()) ValierMagic.LOG.info(
                "Valier Magic retro-gen sweep (auto = {}): dimensions to do {}",
                MagicConfig.sweepAuto,
                data.queue);
        }
        if (data.running) ValierMagic.LOG
            .info("Valier Magic retro-gen sweep resumes{}: dimensions {}", data.paused ? " (paused)" : "", data.queue);
    }

    /**
     * Whether the sweep starts by itself. Never on a self-test server (its perf and retro-gen timing checks must not
     * share the server with a sweep), except on a copy of Valier's world started with -Dvaliermagic.livecopy=true.
     */
    static boolean autoOn() {
        if ("off".equalsIgnoreCase(MagicConfig.sweepAuto)) return false;
        return !com.valier.magic.test.SelfTests.ENABLED || Boolean.getBoolean("valiermagic.livecopy");
    }

    /** Queues every retro-gen dimension not done for the current features; returns those newly queued. */
    private List<Integer> queueDue(SweepData d) {
        List<Integer> dims = new ArrayList<>();
        String sig = globalSignature();
        for (int id : sweepableDims()) {
            SweepData.Dim sd = d.dim(id);
            if (sd.state == SweepData.DONE && sd.signature.equals(sig)) continue;
            if (d.queue.contains(id)) continue;
            if (sd.state == SweepData.DONE || sd.state == SweepData.IDLE) {
                sd.resetPass(); // a new pass: only chunks still lacking markers get loaded
                sd.total = 0;
            }
            sd.state = SweepData.QUEUED;
            d.queue.add(id);
            dims.add(id);
        }
        if (!d.queue.isEmpty()) d.running = true;
        d.markDirty();
        return dims;
    }

    public void serverStopped() {
        data = null;
        resetRuntime();
        RetroGen.INSTANCE.boost(0, 0);
    }

    private SweepData data() {
        if (data == null) {
            WorldServer ow = DimensionManager.getWorld(0);
            if (ow != null) data = SweepData.get(ow);
        }
        return data;
    }

    /** {@code sweep [dim|all]}: queues the dimension (or every retro-gen dimension not yet done) and starts. */
    public List<String> start(String which) {
        List<String> out = new ArrayList<>();
        SweepData d = data();
        if (d == null) {
            out.add("No world loaded.");
            return out;
        }
        if (!MagicConfig.retrogenEnabled) {
            out.add("Retro-gen is off in valiermagic.cfg (retrogen.enabled): nothing to sweep.");
            return out;
        }
        List<Integer> dims = new ArrayList<>();
        if (which == null || "all".equalsIgnoreCase(which)) {
            for (int id : sweepableDims()) {
                SweepData.Dim sd = d.dim(id);
                if (sd.state != SweepData.DONE || !sd.signature.equals(globalSignature())) dims.add(id);
            }
            if (dims.isEmpty()) out.add("Every retro-gen dimension is swept already.");
        } else {
            int id;
            try {
                id = Integer.parseInt(which);
            } catch (NumberFormatException e) {
                out.add("Not a dimension id: " + which);
                return out;
            }
            if (!sweepableDims().contains(id)) {
                out.add(
                    "Dimension " + id
                        + " can't be swept: it has no region files, isn't a retro-gen dimension, or is a Personal Space.");
                return out;
            }
            dims.add(id);
        }
        for (int id : dims) {
            SweepData.Dim sd = d.dim(id);
            if (sd.state == SweepData.DONE || sd.state == SweepData.IDLE) {
                sd.resetPass(); // a new pass: only chunks still lacking markers get loaded
                sd.total = 0;
            }
            if (sd.state != SweepData.RUNNING) sd.state = SweepData.QUEUED;
            if (!d.queue.contains(id)) d.queue.add(id);
        }
        if (!d.queue.isEmpty()) {
            d.running = true;
            d.paused = false;
            d.stoppedByOp = false;
        }
        d.markDirty();
        if (!dims.isEmpty())
            out.add("Valier Magic retro-gen sweep: queued dimensions " + dims + "; now " + d.queue + ".");
        out.addAll(status());
        return out;
    }

    public List<String> pause(boolean pause) {
        SweepData d = data();
        List<String> out = new ArrayList<>();
        if (d == null || !d.running) {
            out.add("No sweep is running.");
            return out;
        }
        d.paused = pause;
        d.markDirty();
        if (pause) releaseAll();
        out.add("Valier Magic retro-gen sweep " + (pause ? "paused (its chunks are unloaded)" : "resumed") + ".");
        return out;
    }

    public List<String> stop() {
        SweepData d = data();
        List<String> out = new ArrayList<>();
        if (d == null || !d.running) {
            out.add("No sweep is running.");
            return out;
        }
        for (int id : d.queue) {
            SweepData.Dim sd = d.dim(id);
            if (sd.state == SweepData.RUNNING || sd.state == SweepData.QUEUED) sd.state = SweepData.STOPPED;
        }
        d.queue.clear();
        d.running = false;
        d.paused = false;
        d.stoppedByOp = true; // the automatic start leaves it alone until an op starts it again
        d.markDirty();
        releaseAll();
        resetRuntime();
        out.add(
            "Valier Magic retro-gen sweep stopped; each dimension keeps its place, and a new sweep carries on from it.");
        return out;
    }

    public boolean running() {
        SweepData d = data();
        return d != null && d.running && !d.paused;
    }

    // ------------------------------------------------------------------ the tick

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        tickCount++;
        SweepData d = data;
        if (d == null || !d.running || d.paused || !MagicConfig.retrogenEnabled) {
            RetroGen.INSTANCE.boost(0, 0);
            return;
        }
        long t0 = System.nanoTime();
        MinecraftServer server = MinecraftServer.getServer();
        int online = playersOverride != null ? playersOverride : server.getCurrentPlayerCount();
        boolean players = online > 0;
        if (players && !"always".equalsIgnoreCase(MagicConfig.sweepAuto)) {
            if (!waitingFor.startsWith("waiting:")) {
                releaseAll(); // its chunks go at once; the tile starts over when the server is empty again
                playerPauses++;
            }
            waitingFor = "waiting: " + online + " player" + (online == 1 ? "" : "s") + " online";
            RetroGen.INSTANCE.boost(0, 0);
            return;
        }
        RetroGen.INSTANCE.boost(
            players ? 0 : MagicConfig.sweepRetrogenBudgetMs,
            players ? 0 : MagicConfig.sweepRetrogenChunksPerTick);
        ensureWorld();
        keepLoaded(); // autosaves queue unwatched chunks for unloading: the tile stays until it is done
        double mean = meanTickMs(server);
        if (tickCount < backoffUntil) {
            account(t0);
            return;
        }
        if (mean > MagicConfig.sweepMaxMeanTickMs) {
            backoffUntil = tickCount + BACKOFF_TICKS;
            backoffs++;
            waitingFor = String.format("mean tick %.1f ms is over %.1f ms", mean, MagicConfig.sweepMaxMeanTickMs);
            account(t0);
            return;
        }
        waitingFor = players ? "players online: going slower" : "";
        double budgetMs = players ? MagicConfig.sweepBudgetBusyMs : MagicConfig.sweepBudgetMs;
        long deadline = t0 + (long) (budgetMs * 1_000_000L);
        try {
            step(deadline);
        } catch (Throwable t) {
            ValierMagic.LOG.error("Valier Magic retro-gen sweep failed in dimension " + dimId + "; it stops", t);
            stop();
        }
        account(t0);
    }

    private void account(long t0) {
        double ms = (System.nanoTime() - t0) / 1e6;
        worstOwnMs = Math.max(worstOwnMs, ms);
        com.valier.magic.perf.Cost.add("Retro-gen sweep", t0);
        long now = System.currentTimeMillis();
        if (secondStart == 0) secondStart = now;
        if (now - secondStart >= 1000) {
            perSecond[secondAt] = examinedThisSecond;
            secondAt = (secondAt + 1) % perSecond.length;
            secondsFilled = Math.min(perSecond.length, secondsFilled + 1);
            examinedThisSecond = 0;
            secondStart = now;
        }
        SweepData.Dim sd = dimId == Integer.MIN_VALUE || data == null ? null : data.dim(dimId);
        if (sd != null) {
            if (lastActive > 0) sd.activeMs += Math.min(1000, now - lastActive);
            lastActive = now;
        }
    }

    private void step(long deadline) {
        SweepData d = data;
        if (world == null || dimId == Integer.MIN_VALUE || d.dim(dimId).state != SweepData.RUNNING) {
            if (!nextDimension()) return;
        }
        SweepData.Dim sd = d.dim(dimId);
        if (!counted) {
            countHeaders(deadline, sd);
            if (!counted) return;
        }
        while (System.nanoTime() < deadline) {
            if (regionIndex >= regions.size()) {
                finishDimension(sd);
                return;
            }
            switch (phase) {
                case SCAN -> {
                    if (tileChunks.isEmpty()) beginTile(sd);
                    while (scanIndex < tileChunks.size() && System.nanoTime() < deadline) {
                        long k = tileChunks.get(scanIndex++);
                        int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
                        Info in = ahead.remove(k);
                        if (in == null || WorldUtil.loaded(world, cx, cz)) in = read(cx, cz); // loaded since: ask the
                                                                                              // world
                        info.put(k, in);
                    }
                    if (scanIndex < tileChunks.size()) return;
                    planTile(sd);
                    if (targets.isEmpty()) {
                        endTile(sd);
                        continue;
                    }
                    phase = LOAD;
                }
                case LOAD -> {
                    int n = 0;
                    while (loadIndex < toLoad.size() && System.nanoTime() < deadline
                        && n < MagicConfig.sweepMaxLoadsPerTick) {
                        long k = toLoad.get(loadIndex++);
                        int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
                        boolean ours = previous.remove(k); // shared with the last tile: this one keeps it
                        if (!world.theChunkProviderServer.chunkExists(cx, cz)) {
                            long l0 = System.nanoTime();
                            world.theChunkProviderServer.loadChunk(cx, cz);
                            loadNanos += System.nanoTime() - l0;
                            loadCount++;
                            loadedByUs.add(k);
                            sd.loads++;
                            n++;
                        } else {
                            if (ours) loadedByUs.add(k);
                            else if (!loadedByUs.contains(k) && borrowed.add(k)) borrowedCount++;
                            world.theChunkProviderServer.loadChunk(cx, cz); // cancels an unload already queued
                        }
                    }
                    if (loadIndex < toLoad.size()) return;
                    RetroGen.INSTANCE.wake(world, targets); // every neighbour is in now: no need to wait a second
                    unloadSet(previous); // the last tile's chunks this one doesn't share
                    previous.clear();
                    phase = WORK;
                    phaseTicks = 0;
                    lastQueued = Integer.MAX_VALUE;
                    stall = 0;
                    return;
                }
                case WORK -> {
                    phaseTicks++;
                    int queued = 0;
                    for (long k : targets) {
                        int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
                        if (!RetroGen.INSTANCE.isQueued(world, cx, cz)) continue;
                        // at the edge of the land: wait only for what its loaded neighbours allow (its ores)
                        if (edge.contains(k) && !RetroGen.canProgress(world, cx, cz)) continue;
                        queued++;
                    }
                    if (queued < lastQueued) {
                        lastQueued = queued;
                        stall = 0;
                    } else stall++;
                    workTicks++;
                    if ((queued == 0 && phaseTicks >= 2) || stall > STALL_TICKS || phaseTicks > WORK_CAP) {
                        endTile(sd);
                        continue;
                    }
                    prefetch(sd, deadline);
                    return;
                }
                default -> {
                    return;
                }
            }
        }
    }

    /** Picks the next queued dimension; false when there is none (the sweep ends). */
    private boolean nextDimension() {
        SweepData d = data;
        releaseAll();
        resetRuntime();
        while (!d.queue.isEmpty()) {
            int id = d.queue.get(0);
            SweepData.Dim sd = d.dim(id);
            if (!sweepableDims().contains(id)) {
                d.queue.remove(0);
                sd.state = SweepData.STOPPED;
                continue;
            }
            WorldServer w = DimensionManager.getWorld(id);
            if (w == null) {
                DimensionManager.initDimension(id);
                w = DimensionManager.getWorld(id);
            }
            if (w == null) {
                ValierMagic.LOG.warn("Valier Magic retro-gen sweep: dimension {} would not load; skipped", id);
                d.queue.remove(0);
                sd.state = SweepData.STOPPED;
                continue;
            }
            world = w;
            dimId = id;
            featureList = new ArrayList<>();
            for (Feature f : Features.all()) if (f.allowedIn(w)) featureList.add(f);
            signature = globalSignature();
            if (featureList.isEmpty()) { // nothing belongs here (space dimensions today)
                sd.resetPass();
                sd.state = SweepData.DONE;
                sd.signature = signature;
                sd.finishedAt = System.currentTimeMillis();
                d.queue.remove(0);
                d.markDirty();
                ValierMagic.LOG.info("Valier Magic retro-gen sweep: dimension {} has no features; done", id);
                world = null;
                dimId = Integer.MIN_VALUE;
                continue;
            }
            if (sd.startedAt == 0) sd.startedAt = System.currentTimeMillis();
            sd.state = SweepData.RUNNING;
            regionDir = new File(w.getChunkSaveLocation(), "region");
            String[] files = regionDir.list((dir, n) -> n.matches("r\\.-?\\d+\\.-?\\d+\\.mca"));
            if (files != null) for (String n : files) {
                String[] p = n.split("\\.");
                long[] r = { Integer.parseInt(p[1]), Integer.parseInt(p[2]) };
                regions.add(r);
                regionSet.add(WorldUtil.key((int) r[0], (int) r[1]));
            }
            regions.sort((a, b) -> a[0] != b[0] ? Long.compare(a[0], b[0]) : Long.compare(a[1], b[1]));
            regionIndex = 0;
            if (sd.started) {
                while (regionIndex < regions.size() && (regions.get(regionIndex)[0] < sd.rx
                    || regions.get(regionIndex)[0] == sd.rx && regions.get(regionIndex)[1] < sd.rz)) regionIndex++;
                if (regionIndex >= regions.size() || regions.get(regionIndex)[0] != sd.rx
                    || regions.get(regionIndex)[1] != sd.rz) sd.tile = 0; // its region is gone: the next one, from the
                                                                          // top
            } else sd.tile = 0;
            counted = sd.total > 0;
            headerIndex = 0;
            d.markDirty();
            ValierMagic.LOG.info(
                "Valier Magic retro-gen sweep: dimension {} ({} region files{})",
                id,
                regions.size(),
                sd.started ? ", resuming at region " + sd.rx + "," + sd.rz + " tile " + sd.tile : "");
            return true;
        }
        d.running = false;
        d.markDirty();
        ValierMagic.LOG.info("Valier Magic retro-gen sweep: finished");
        return false;
    }

    private void countHeaders(long deadline, SweepData.Dim sd) {
        while (headerIndex < regions.size() && System.nanoTime() < deadline) {
            long[] r = regions.get(headerIndex++);
            int[] h = header((int) r[0], (int) r[1]);
            for (int v : h) if (v != 0) sd.total++;
        }
        if (headerIndex >= regions.size()) counted = true;
    }

    private void beginTile(SweepData.Dim sd) {
        long[] r = regions.get(regionIndex);
        int tx = sd.tile % TILES_PER_SIDE, tz = sd.tile / TILES_PER_SIDE;
        int x0 = (int) (r[0] << 5) + tx * TILE, z0 = (int) (r[1] << 5) + tz * TILE;
        tileChunks.clear();
        info.clear();
        if (aheadRegion != regionIndex || aheadTile != sd.tile) ahead.clear();
        aheadKeys.clear();
        aheadRegion = aheadTile = -1;
        for (int x = x0 - 1; x <= x0 + TILE; x++)
            for (int z = z0 - 1; z <= z0 + TILE; z++) tileChunks.add(WorldUtil.key(x, z));
        scanIndex = loadIndex = 0;
        featureBefore = new long[featureList.size() * 4];
        for (int i = 0; i < featureList.size(); i++)
            System.arraycopy(Features.counts(featureList.get(i).id, true), 0, featureBefore, i * 4, 4);
    }

    /** From the scanned chunks: which need work (inside the tile) and what to load for them. */
    private void planTile(SweepData.Dim sd) {
        long[] r = regions.get(regionIndex);
        int tx = sd.tile % TILES_PER_SIDE, tz = sd.tile / TILES_PER_SIDE;
        int x0 = (int) (r[0] << 5) + tx * TILE, z0 = (int) (r[1] << 5) + tz * TILE;
        targets.clear();
        edge.clear();
        toLoad.clear();
        int reach = 0;
        for (Feature f : featureList) reach = Math.max(reach, f.reach());
        Set<Long> load = new HashSet<>();
        for (int x = x0; x < x0 + TILE; x++) for (int z = z0; z < z0 + TILE; z++) {
            long k = WorldUtil.key(x, z);
            Info in = info.get(k);
            if (in == null || !in.exists) continue;
            sd.examined++;
            examinedThisSecond++;
            if (!in.populated) {
                sd.notPopulated++;
                continue;
            }
            if (!in.pending) continue;
            sd.needed++;
            targets.add(k);
            load.add(k);
            for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
                if (dx == 0 && dz == 0) continue;
                long n = WorldUtil.key(x + dx, z + dz);
                Info ni = info.get(n);
                if (ni == null) ni = read(x + dx, z + dz); // reach above one: outside the scanned ring
                if (ni.exists && ni.parsed && ni.populated) load.add(n); // never load a missing or unpopulated one
                else edge.add(k); // retro-gen waits for that neighbour: no use waiting for this chunk here
            }
        }
        toLoad.addAll(load);
        java.util.Collections.sort(toLoad);
    }

    private void endTile(SweepData.Dim sd) {
        for (long k : targets) {
            int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
            if (WorldUtil.loaded(world, cx, cz)
                && Features.pending(world, cx, cz, ChunkMarkers.INSTANCE.get(world, cx, cz))
                    .isEmpty())
                sd.worked++;
            else if (edge.contains(k)) sd.waiting++; // a neighbour is missing or unpopulated: the edge of the land
            else { // retro-gen didn't finish it in time (it gets it when the chunk next loads)
                sd.timedOut++;
                if (timeoutsLogged < 20) {
                    timeoutsLogged++;
                    logTimeout(cx, cz);
                }
            }
        }
        for (int i = 0; i < featureList.size(); i++) {
            long[] now = Features.counts(featureList.get(i).id, true);
            long placed = now[0] - featureBefore[i * 4], rejected = now[2] - featureBefore[i * 4 + 2],
                empty = now[1] - featureBefore[i * 4 + 1];
            sd.placed += placed;
            sd.rejected += rejected;
            sd.empty += empty;
            if (placed + rejected > 0) {
                long[] pf = sd.perFeature.computeIfAbsent(featureList.get(i).id, x -> new long[2]);
                pf[0] += placed;
                pf[1] += rejected;
            }
        }
        if (tileListener != null && !targets.isEmpty()) tileListener.accept(world, new ArrayList<>(targets));
        previous.addAll(loadedByUs); // unloaded once the next tile is loaded (they may share a border)
        loadedByUs.clear();
        borrowed.clear(); // not ours to unload
        if (previous.size() > 4 * (TILE + 2) * (TILE + 2)) {
            unloadSet(previous);
            previous.clear();
        }
        tileChunks.clear();
        targets.clear();
        edge.clear();
        toLoad.clear();
        info.clear();
        phase = SCAN;
        // the cursor moves on
        sd.tile++;
        if (sd.tile >= TILES_PER_SIDE * TILES_PER_SIDE) {
            sd.tile = 0;
            regionIndex++;
        }
        if (regionIndex < regions.size()) {
            sd.started = true;
            sd.rx = (int) regions.get(regionIndex)[0];
            sd.rz = (int) regions.get(regionIndex)[1];
        }
        data.markDirty();
    }

    /** Why a chunk timed out: what it still needs, and which chunks around it weren't loaded. */
    private void logTimeout(int cx, int cz) {
        if (!WorldUtil.loaded(world, cx, cz)) {
            ValierMagic.LOG.info(
                "Valier Magic retro-gen sweep: chunk {},{} in dimension {} timed out: it isn't loaded ({}); it gets its features when it next loads",
                cx,
                cz,
                dimId,
                describe(WorldUtil.key(cx, cz)));
            return;
        }
        List<String> ids = new ArrayList<>();
        for (Feature f : Features.pending(world, cx, cz, ChunkMarkers.INSTANCE.get(world, cx, cz))) ids.add(f.id);
        int reach = 0;
        for (Feature f : featureList) reach = Math.max(reach, f.reach());
        List<String> missing = new ArrayList<>();
        for (int x = cx - reach; x <= cx + reach; x++) for (int z = cz - reach; z <= cz + reach; z++)
            if (!WorldUtil.loaded(world, x, z)) missing.add(x + "," + z + " (" + describe(WorldUtil.key(x, z)) + ")");
        ValierMagic.LOG.info(
            "Valier Magic retro-gen sweep: chunk {},{} in dimension {} timed out still needing {}; not loaded around it: {}; it gets them when it next loads",
            cx,
            cz,
            dimId,
            ids,
            missing.isEmpty() ? "none" : missing);
    }

    private String describe(long k) {
        Info in = info.get(k);
        return (loadedByUs.contains(k) ? "loaded by the sweep"
            : borrowed.contains(k) ? "held, loaded by something else" : toLoad.contains(k) ? "planned" : "not planned")
            + (in == null ? ""
                : ", on disk: " + (in.exists ? "exists" : "missing")
                    + (in.exists && !in.parsed ? ", unreadable" : "")
                    + (in.exists && in.parsed && !in.populated ? ", not populated" : ""));
    }

    private void finishDimension(SweepData.Dim sd) {
        unloadSet(previous);
        previous.clear();
        unloadSet(loadedByUs);
        loadedByUs.clear();
        borrowed.clear();
        sd.state = SweepData.DONE;
        sd.started = false;
        sd.signature = signature;
        sd.finishedAt = System.currentTimeMillis();
        data.queue.remove((Integer) dimId);
        data.markDirty();
        ValierMagic.LOG.info(
            "Valier Magic retro-gen sweep: dimension {} done: {} chunks, {} needed a feature, {} finished, {} waiting at the edge of the land, {} timed out; features placed {}, refused by the guards {}",
            dimId,
            sd.examined,
            sd.needed,
            sd.worked,
            sd.waiting,
            sd.timedOut,
            sd.placed,
            sd.rejected);
        world = null;
        dimId = Integer.MIN_VALUE;
        resetRuntime();
    }

    // ------------------------------------------------------------------ chunks on disk

    /** A region file's header (1024 sector offsets; 0 = no chunk), read once per sweep of the dimension. */
    private int[] header(int rx, int rz) {
        long key = WorldUtil.key(rx, rz);
        int[] h = headers.get(key);
        if (h != null) return h;
        h = new int[1024];
        File f = new File(regionDir, "r." + rx + "." + rz + ".mca");
        if (f.isFile() && f.length() >= 4096) {
            try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
                byte[] b = new byte[4096];
                r.readFully(b);
                for (int i = 0; i < 1024; i++) h[i] = (b[i * 4] & 255) << 24 | (b[i * 4 + 1] & 255) << 16
                    | (b[i * 4 + 2] & 255) << 8
                    | b[i * 4 + 3] & 255;
            } catch (IOException e) {
                Arrays.fill(h, 0);
            }
        }
        if (headers.size() > 64) headers.clear(); // the walk moves on; keep a few regions
        headers.put(key, h);
        return h;
    }

    /** Whether a chunk exists, is populated and still needs a feature: from the world if loaded, else from disk. */
    private Info read(int cx, int cz) {
        long r0 = System.nanoTime();
        try {
            return read0(cx, cz);
        } finally {
            readNanos += System.nanoTime() - r0;
            readCount++;
        }
    }

    /** While retro-gen works this tile: read the next tile's chunks from disk with the time left in the budget. */
    private void prefetch(SweepData.Dim sd, long deadline) {
        int nextTile = sd.tile + 1, nextRegion = regionIndex;
        if (nextTile >= TILES_PER_SIDE * TILES_PER_SIDE) {
            nextTile = 0;
            nextRegion++;
        }
        if (nextRegion >= regions.size()) return;
        if (aheadRegion != nextRegion || aheadTile != nextTile) {
            ahead.clear();
            aheadKeys.clear();
            aheadRegion = nextRegion;
            aheadTile = nextTile;
            aheadIndex = 0;
            long[] r = regions.get(nextRegion);
            int x0 = (int) (r[0] << 5) + nextTile % TILES_PER_SIDE * TILE,
                z0 = (int) (r[1] << 5) + nextTile / TILES_PER_SIDE * TILE;
            for (int x = x0 - 1; x <= x0 + TILE; x++)
                for (int z = z0 - 1; z <= z0 + TILE; z++) aheadKeys.add(WorldUtil.key(x, z));
        }
        while (aheadIndex < aheadKeys.size() && System.nanoTime() < deadline) {
            long k = aheadKeys.get(aheadIndex++);
            ahead.put(k, read(WorldUtil.keyX(k), WorldUtil.keyZ(k)));
        }
    }

    private Info read0(int cx, int cz) {
        Info in = new Info();
        Chunk c = WorldUtil.chunkIfLoaded(world, cx, cz);
        if (c != null) {
            in.exists = in.parsed = true;
            in.populated = c.isTerrainPopulated;
            in.pending = !Features.pending(world, cx, cz, ChunkMarkers.INSTANCE.get(world, cx, cz))
                .isEmpty();
            return in;
        }
        int rx = cx >> 5, rz = cz >> 5;
        if (!regionSet.contains(WorldUtil.key(rx, rz))) return in;
        if (header(rx, rz)[(cx & 31) + (cz & 31) * 32] == 0) return in;
        in.exists = true;
        try {
            RegionFile rf = RegionFileCache.createOrLoadRegionFile(world.getChunkSaveLocation(), cx, cz);
            DataInputStream s = rf.getChunkDataInputStream(cx & 31, cz & 31);
            if (s == null) return in;
            NBTTagCompound root;
            try {
                root = CompressedStreamTools.read(s);
            } finally {
                s.close();
            }
            NBTTagCompound level = root.getCompoundTag("Level");
            in.parsed = true;
            in.populated = level.getBoolean("TerrainPopulated");
            NBTTagCompound markers = level.getCompoundTag(ChunkMarkers.TAG);
            in.pending = !Features.pending(world, cx, cz, markers)
                .isEmpty();
        } catch (Exception e) {
            in.parsed = false; // unreadable: never loaded (the game would make a new chunk in its place)
        }
        return in;
    }

    // ------------------------------------------------------------------ loading and unloading

    /**
     * Forge unloads a dimension with no chunks loaded (between tiles, or while the sweep only reads from disk): load it
     * again and start the tile over (the cursor is kept).
     */
    private void ensureWorld() {
        if (world == null || dimId == Integer.MIN_VALUE) return;
        WorldServer cur = DimensionManager.getWorld(dimId);
        if (cur == world) return;
        if (cur == null) {
            DimensionManager.initDimension(dimId);
            cur = DimensionManager.getWorld(dimId);
        }
        loadedByUs.clear(); // they went with the old world object
        borrowed.clear();
        previous.clear();
        tileChunks.clear();
        targets.clear();
        edge.clear();
        toLoad.clear();
        info.clear();
        phase = SCAN;
        world = cur;
        if (world == null) dimId = Integer.MIN_VALUE; // nextDimension tries again, or moves on
    }

    private void keepLoaded() {
        if (world == null) return;
        hold(loadedByUs, true);
        hold(borrowed, false);
        if (!regained.isEmpty()) {
            loadedByUs.addAll(regained); // the sweep loaded them again, so they are its own now
            regained.clear();
        }
    }

    /**
     * Keeps the tile's chunks loaded: cancels the unload an autosave queues for every unwatched chunk, and loads again
     * a chunk something else unloaded (counted, and the first few logged).
     */
    private void hold(Set<Long> set, boolean ours) {
        for (Iterator<Long> it = set.iterator(); it.hasNext();) {
            long k = it.next();
            int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
            if (!world.theChunkProviderServer.chunkExists(cx, cz)) {
                reloads++;
                if (reloadsLogged < 10) {
                    reloadsLogged++;
                    ValierMagic.LOG.info(
                        "Valier Magic retro-gen sweep: chunk {},{} in dimension {} was unloaded while the tile needed it ({}); loaded again",
                        cx,
                        cz,
                        dimId,
                        ours ? "the sweep had loaded it" : "something else had loaded it first");
                }
                if (!ours) {
                    it.remove();
                    regained.add(k);
                }
            }
            world.theChunkProviderServer.loadChunk(cx, cz); // a no-op for a loaded chunk; cancels a queued unload
        }
    }

    private void unloadSet(Set<Long> set) {
        if (world == null) return;
        int view = viewDistance();
        for (long k : set) {
            int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
            if (watched(cx, cz, view)) continue; // a player is near: the game unloads it when they leave
            world.theChunkProviderServer.unloadChunksIfNotNearSpawn(cx, cz);
        }
    }

    private boolean watched(int cx, int cz, int view) {
        for (Object o : world.playerEntities) {
            EntityPlayerMP p = (EntityPlayerMP) o;
            if (Math.abs(((int) p.posX >> 4) - cx) <= view + 1 && Math.abs(((int) p.posZ >> 4) - cz) <= view + 1)
                return true;
        }
        return false;
    }

    private static int viewDistance() {
        try {
            return MinecraftServer.getServer()
                .getConfigurationManager()
                .getViewDistance();
        } catch (Throwable t) {
            return 12;
        }
    }

    private void releaseAll() {
        unloadSet(previous);
        previous.clear();
        unloadSet(loadedByUs);
        loadedByUs.clear();
        borrowed.clear();
        tileChunks.clear();
        targets.clear();
        edge.clear();
        toLoad.clear();
        info.clear();
        phase = SCAN;
    }

    private void resetRuntime() {
        world = null;
        dimId = Integer.MIN_VALUE;
        regions.clear();
        regionSet.clear();
        headers.clear();
        tileChunks.clear();
        targets.clear();
        edge.clear();
        toLoad.clear();
        info.clear();
        loadedByUs.clear();
        borrowed.clear();
        previous.clear();
        phase = SCAN;
        counted = false;
        lastActive = 0;
    }

    // ------------------------------------------------------------------ which dimensions

    /** Registered dimensions with region files where retro-gen runs (never a Personal Space). */
    public static List<Integer> sweepableDims() {
        List<Integer> out = new ArrayList<>();
        File root = DimensionManager.getCurrentSaveRootDirectory();
        if (root == null) return out;
        Integer[] ids = DimensionManager.getStaticDimensionIDs();
        Arrays.sort(ids);
        for (Integer id : ids) {
            try {
                WorldProvider p = DimensionManager.createProviderFor(id);
                if (!WorldUtil.retrogenAllowed(id, p)) continue;
                String folder = p.getSaveFolder();
                File region = folder == null ? new File(root, "region") : new File(new File(root, folder), "region");
                String[] files = region.list((d, n) -> n.endsWith(".mca"));
                if (files != null && files.length > 0) out.add(id);
            } catch (Throwable ignored) {}
        }
        return out;
    }

    /** The features (and versions) that belong in a dimension, as a string; "" if it isn't loaded. */
    static String globalSignature() {
        // every feature, whichever dimension it belongs in: a version change anywhere gives each dimension one more
        // (quick) pass, which loads only the chunks still missing a marker
        StringBuilder b = new StringBuilder();
        for (Feature f : Features.all()) b.append(f.id)
            .append(':')
            .append(f.version())
            .append(';');
        return b.toString();
    }

    // ------------------------------------------------------------------ status

    private static double meanTickMs(MinecraftServer s) {
        long sum = 0;
        for (long v : s.tickTimeArray) sum += v;
        return sum / 1e6 / s.tickTimeArray.length;
    }

    /** Chunks looked at per second over the last minute. */
    public double rate() {
        long sum = 0;
        for (long v : perSecond) sum += v;
        return secondsFilled == 0 ? 0 : sum / (double) secondsFilled;
    }

    public List<String> status() {
        List<String> out = new ArrayList<>();
        SweepData d = data();
        if (d == null) {
            out.add("No world loaded.");
            return out;
        }
        MinecraftServer s = MinecraftServer.getServer();
        String state = !d.running ? "not running" : d.paused ? "paused" : "running";
        out.add(
            String.format(
                "Valier Magic retro-gen sweep (auto = %s): %s%s; queue %s; mean tick %.1f ms; budget %.1f ms a tick; %d back-offs for a busy server, %d waits for players",
                MagicConfig.sweepAuto,
                state + (d.stoppedByOp && !d.running ? ", stopped by an op" : ""),
                waitingFor.isEmpty() || !d.running ? "" : " (" + waitingFor + ")",
                d.queue,
                meanTickMs(s),
                MagicConfig.sweepBudgetMs,
                backoffs,
                playerPauses));
        Map<Integer, SweepData.Dim> shown = new LinkedHashMap<>(d.dims);
        for (int id : sweepableDims()) shown.computeIfAbsent(id, k -> new SweepData.Dim());
        for (Map.Entry<Integer, SweepData.Dim> e : shown.entrySet()) {
            SweepData.Dim sd = e.getValue();
            String progress = sd.total > 0 ? String.format(
                "%,d / %,d chunks (%.1f%%)",
                sd.examined,
                sd.total,
                Math.min(100.0, 100.0 * sd.examined / sd.total)) : String.format("%,d chunks", sd.examined);
            String eta = "";
            if (sd.state == SweepData.RUNNING && e.getKey() == dimId) {
                double r = rate();
                eta = r > 0 && sd.total > sd.examined
                    ? String
                        .format(", %.0f chunks/s, ETA %s", r, duration((long) ((sd.total - sd.examined) / r * 1000)))
                    : (counted ? "" : ", counting chunks");
            }
            out.add(
                String.format(
                    " dim %d: %s, %s%s; %,d needed a feature, %,d finished, %,d waiting at the edge of the land, %,d timed out; features placed %,d, refused by the guards %,d%s",
                    e.getKey(),
                    sd.stateName(),
                    progress,
                    eta,
                    sd.needed,
                    sd.worked,
                    sd.waiting,
                    sd.timedOut,
                    sd.placed,
                    sd.rejected,
                    sd.activeMs > 0 ? ", " + duration(sd.activeMs) + " of work" : ""));
            if (!sd.perFeature.isEmpty()) {
                StringBuilder b = new StringBuilder("   by feature (placed/refused):");
                for (Map.Entry<String, long[]> f : sd.perFeature.entrySet()) b.append(' ')
                    .append(f.getKey())
                    .append(' ')
                    .append(f.getValue()[0])
                    .append('/')
                    .append(f.getValue()[1]);
                out.add(b.toString());
            }
        }
        out.add(
            String.format(
                " work: %,d disk reads (%.2f ms each), %,d chunk loads (%.2f ms each), %,d ticks waiting for retro-gen; %,d chunks held that were loaded already, %,d loaded again after something else unloaded them",
                readCount,
                readCount == 0 ? 0 : readNanos / 1e6 / readCount,
                loadCount,
                loadCount == 0 ? 0 : loadNanos / 1e6 / loadCount,
                workTicks,
                borrowedCount,
                reloads));
        Runtime rt = Runtime.getRuntime();
        out.add(
            String.format(
                " memory: %,d MB in use after the last garbage collection (%,d MB including garbage not yet collected) of %,d MB; chunks the sweep holds loaded: %d; its worst tick %.1f ms",
                liveHeapAfterGc() >> 20,
                (rt.totalMemory() - rt.freeMemory()) >> 20,
                rt.maxMemory() >> 20,
                held(),
                worstOwnMs));
        return out;
    }

    /**
     * Heap still in use after the most recent garbage collection (summed over the heap pools), the honest measure of
     * what is kept: with ZGC the plain "used" figure includes garbage that simply hasn't been collected yet.
     */
    public static long liveHeapAfterGc() {
        long n = 0;
        for (java.lang.management.MemoryPoolMXBean p : java.lang.management.ManagementFactory.getMemoryPoolMXBeans()) {
            if (p.getType() != java.lang.management.MemoryType.HEAP) continue;
            java.lang.management.MemoryUsage u = p.getCollectionUsage();
            if (u != null) n += u.getUsed();
        }
        return n;
    }

    /** Self-tests: chunks the sweep holds loaded now. */
    public int held() {
        return loadedByUs.size() + previous.size() + borrowed.size();
    }

    /** Self-tests: [chunks held that were loaded already, chunks loaded again after something else unloaded them]. */
    public long[] holdCounts() {
        return new long[] { borrowedCount, reloads };
    }

    public SweepData.Dim dimState(int id) {
        SweepData d = data();
        return d == null ? null : d.dim(id);
    }

    static String duration(long ms) {
        long s = ms / 1000;
        if (s < 120) return s + " s";
        long m = s / 60;
        if (m < 120) return m + " min";
        return m / 60 + " h " + m % 60 + " min";
    }
}
