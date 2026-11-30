package com.valier.magic.confluence.automata;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import com.valier.magic.confluence.alchemy.Aspect;

/**
 * Automata (1.4), a public API for both schools. Everything is woken from Anima: the ember aspect shapes the body, the
 * star aspect gives the purpose.
 * <ul>
 * <li><b>Spirit jobs</b> ({@link SpiritJob}), keyed by star aspect + ember aspect, run in Spirit Lanterns: blocks, not
 * mobs, workers in the core's scheduler.</li>
 * <li><b>Automaton kinds</b> ({@link AutomatonKind}), keyed by star aspect: mobile workers and escorts, capped per
 * player (1 at EV, 2 at IV, 3 at LuV, 4 from UV) and per chunk (8).</li>
 * </ul>
 * Rules for every job and kind: block changes through {@code ConfluenceForces.mayChange(owner, ...)}, strikes on
 * monsters only, bounded work (at most 64 blocks looked at a wake), costs taken only when something is done.
 */
public final class Automata {

    private Automata() {}

    /** What a spirit job sees of its lantern. Server side, from the lantern's scheduler worker. */
    public interface LanternView {

        World world();

        int x();

        int y();

        int z();

        /** The lantern's reach in blocks (5 at MV ... 65 from UHV). */
        int radius();

        /** The lantern's age (MV = 2 ...). */
        int age();

        UUID owner();

        /** A fake player acting as the owner, for block changes and anything that checks who acts. */
        EntityPlayer asOwner();

        /**
         * A cursor over the lantern's reach, kept between wakes: the next position to look at, as {dx, dy, dz} from the
         * lantern, walking the cube row by row (jobs look at most 64 a wake).
         */
        int[] nextCursor();

        /** Takes ember, starlight and Quintessence (mB) from the lantern's buffers, all or nothing. */
        boolean take(double ember, double starlight, int quintMb, boolean simulate);

        /** The job's own data, saved with the lantern. */
        net.minecraft.nbt.NBTTagCompound data();
    }

    /** A spirit's job, run by a Spirit Lantern. */
    public interface SpiritJob {

        /** School-prefixed id: "confluence.courier", "sorcery.grower". */
        String id();

        /** The lantern age it needs (MV = 2). */
        int opens();

        /**
         * One bounded step; returns ticks until the next (20 or more) or
         * {@link com.valier.magic.perf.MagicScheduler#SLEEP}.
         * The job calls {@link LanternView#take} (simulate, then for real) for each action, so finding nothing costs
         * nothing.
         */
        int work(LanternView l, long now);
    }

    /** A mobile automaton's kind (a worker bound to a workplace, or an escort bound to its owner). */
    public interface AutomatonKind {

        String id();

        boolean escort();

        /** The age it opens at (EV = 4). */
        int opens();

        /** One step of its job; returns ticks to the next. Bounded; paths only inside the workplace. */
        int tick(AutomatonView a, long now);
    }

    /** What an automaton kind sees of its automaton. */
    public interface AutomatonView {

        net.minecraft.entity.EntityLiving entity();

        UUID owner();

        EntityPlayer asOwner();

        /** The workplace box {x0, y0, z0, x1, y1, z1}, or null for an escort. */
        int[] workplace();

        /** The body's age (EV = 4 ...): speed, sockets, workplace size. */
        int age();

        boolean take(double ember, double starlight, boolean simulate);

        net.minecraft.nbt.NBTTagCompound data();
    }

    private static final Map<String, SpiritJob> JOBS = new LinkedHashMap<>();
    private static final Map<String, String> JOB_BY_PAIR = new LinkedHashMap<>();
    private static final Map<Aspect, AutomatonKind> KINDS = new LinkedHashMap<>();

    static String pair(Aspect star, Aspect ember) {
        return star.id + "+" + ember.id;
    }

    public static synchronized void registerJob(Aspect star, Aspect ember, SpiritJob job) {
        if (star.art != Aspect.Art.STAR || ember.art != Aspect.Art.EMBER)
            throw new IllegalArgumentException("a spirit is a star aspect and an ember aspect");
        if (JOBS.containsKey(job.id()) || JOB_BY_PAIR.containsKey(pair(star, ember)))
            throw new IllegalArgumentException("spirit job " + job.id() + " (or its pair) registered twice");
        JOBS.put(job.id(), job);
        JOB_BY_PAIR.put(pair(star, ember), job.id());
    }

    public static synchronized void registerKind(Aspect star, AutomatonKind kind) {
        if (KINDS.put(star, kind) != null)
            throw new IllegalArgumentException("automaton kind " + star + " registered twice");
    }

    public static SpiritJob job(String id) {
        return JOBS.get(id);
    }

    /** The job a star salt and an ember salt pick, or null. */
    public static SpiritJob job(Aspect star, Aspect ember) {
        String id = star == null || ember == null ? null : JOB_BY_PAIR.get(pair(star, ember));
        return id == null ? null : JOBS.get(id);
    }

    public static AutomatonKind kind(Aspect star) {
        return KINDS.get(star);
    }

    public static Map<String, SpiritJob> jobs() {
        return Collections.unmodifiableMap(JOBS);
    }

    /** Mobile automata a player may have: 1 at EV, 2 at IV, 3 at LuV, 4 from UV (by their best body). */
    public static int cap(int bestAge) {
        return bestAge >= 8 ? 4 : bestAge >= 6 ? 3 : bestAge >= 5 ? 2 : bestAge >= 4 ? 1 : 0;
    }

    public static final int PER_CHUNK = 8;

    /** A lantern's reach by age: 5 at MV, 9 at HV, 13 at EV, 17 at IV, 25 at LuV, 33 at ZPM, 49 at UV, 65 from UHV. */
    public static int radius(int age) {
        int[] r = { 5, 5, 5, 9, 13, 17, 25, 33, 49, 65 };
        return r[Math.max(0, Math.min(r.length - 1, age))];
    }
}
