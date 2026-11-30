package com.valier.magic.confluence.automata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.confluence.alchemy.Aspect;

/**
 * Automata (1.4), a public API for both schools. Everything is woken from Anima: the ember aspect shapes the body, the
 * star aspect gives the purpose.
 * <ul>
 * <li><b>Spirit jobs</b> ({@link ISpiritJob}), keyed by star aspect + ember aspect, run in Spirit Lanterns: blocks, not
 * mobs, workers in the core's scheduler.</li>
 * <li><b>Automaton kinds</b> ({@link IAutomatonKind}), keyed by star aspect: mobile workers and escorts, capped per
 * player (1 at EV, 2 at IV, 3 at LuV, 4 from UV) and per chunk (8).</li>
 * </ul>
 * Rules for every job and kind: block changes through {@code ConfluenceForces.mayChange(owner, ...)}, strikes on
 * monsters only, bounded work (at most 64 blocks looked at a wake), costs taken only when something is done.
 */
public final class Automata {

    private Automata() {}

    private static final Map<String, ISpiritJob> JOBS = new LinkedHashMap<>();
    private static final Map<String, String> JOB_BY_PAIR = new LinkedHashMap<>();
    private static final Map<Aspect, IAutomatonKind> KINDS = new LinkedHashMap<>();

    static String pair(Aspect star, Aspect ember) {
        return star.id + "+" + ember.id;
    }

    public static synchronized void registerJob(Aspect star, Aspect ember, ISpiritJob job) {
        if (star.art != Aspect.Art.STAR || ember.art != Aspect.Art.EMBER)
            throw new IllegalArgumentException("a spirit is a star aspect and an ember aspect");
        if (JOBS.containsKey(job.id()) || JOB_BY_PAIR.containsKey(pair(star, ember)))
            throw new IllegalArgumentException("spirit job " + job.id() + " (or its pair) registered twice");
        JOBS.put(job.id(), job);
        JOB_BY_PAIR.put(pair(star, ember), job.id());
    }

    public static synchronized void registerKind(Aspect star, IAutomatonKind kind) {
        if (KINDS.put(star, kind) != null)
            throw new IllegalArgumentException("automaton kind " + star + " registered twice");
    }

    public static ISpiritJob job(String id) {
        return JOBS.get(id);
    }

    /** The job a star salt and an ember salt pick, or null. */
    public static ISpiritJob job(Aspect star, Aspect ember) {
        String id = star == null || ember == null ? null : JOB_BY_PAIR.get(pair(star, ember));
        return id == null ? null : JOBS.get(id);
    }

    public static IAutomatonKind kind(Aspect star) {
        return KINDS.get(star);
    }

    public static Map<String, ISpiritJob> jobs() {
        return Collections.unmodifiableMap(JOBS);
    }

    /** Mobile automata a player may have: 1 at EV, 2 at IV, 3 at LuV, 4 from UV (by their best body). */
    public static int cap(int bestAge) {
        return bestAge >= 8 ? 4 : bestAge >= 6 ? 3 : bestAge >= 5 ? 2 : bestAge >= 4 ? 1 : 0;
    }

    public static final int PER_CHUNK = 8;

    /** A lantern's reach by age: 5 at MV, 9 at HV, 13 at EV, 17 at IV, 25 at LuV, 33 at ZPM, 49 at UV, 65 from UHV. */
    /**
     * A job's targets, kept in its data under {@code key}: the ones it remembers that still pass {@code isTarget}, plus
     * new ones from the next chunk of its reach ({@link ILanternView#nextTiles}), up to 16. The lantern and the block
     * under it are never targets.
     */
    public static List<int[]> targets(ILanternView l, String key, Predicate<TileEntity> isTarget) {
        World w = l.world();
        NBTTagCompound d = l.data();
        NBTTagList found = d.getTagList(key, 11);
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < found.tagCount(); i++) {
            int[] t = found.func_150306_c(i);
            if (t.length == 3 && w.blockExists(t[0], t[1], t[2]) && isTarget.test(w.getTileEntity(t[0], t[1], t[2])))
                out.add(t);
        }
        if (out.size() < 16) for (TileEntity te : l.nextTiles()) {
            if (out.size() >= 16) break;
            if (te.xCoord == l.x() && te.zCoord == l.z() && (te.yCoord == l.y() || te.yCoord == l.y() - 1)) continue;
            if (!isTarget.test(te)) continue;
            boolean known = false;
            for (int[] t : out) if (t[0] == te.xCoord && t[1] == te.yCoord && t[2] == te.zCoord) known = true;
            if (!known) out.add(new int[] { te.xCoord, te.yCoord, te.zCoord });
        }
        NBTTagList save = new NBTTagList();
        for (int[] t : out) save.appendTag(new NBTTagIntArray(t));
        d.setTag(key, save);
        return out;
    }

    private static final java.util.Set<String> WARM = new java.util.HashSet<>();
    private static long warmTick = -1;
    /** Self-tests: owners' stand-in players made ahead of their first job. */
    public static long warmed;

    /**
     * True once the owner's stand-in player (named {@code name}) exists. Making one reads that player's stats file, so
     * at most one is made a tick across the server: a spirit or automaton waits a tick or two before its first job
     * rather than all of them making theirs on the same tick after a restart.
     */
    public static boolean warm(net.minecraft.world.World w, java.util.UUID owner, String name) {
        if (owner == null || w == null || w.isRemote) return true;
        String key = owner + name;
        if (WARM.contains(key)) return true;
        long now = w.getTotalWorldTime();
        if (warmTick == now) return false;
        warmTick = now;
        net.minecraftforge.common.util.FakePlayerFactory
            .get((net.minecraft.world.WorldServer) w, new com.mojang.authlib.GameProfile(owner, name));
        WARM.add(key);
        warmed++;
        return true;
    }

    public static int radius(int age) {
        int[] r = { 5, 5, 5, 9, 13, 17, 25, 33, 49, 65 };
        return r[Math.max(0, Math.min(r.length - 1, age))];
    }
}
