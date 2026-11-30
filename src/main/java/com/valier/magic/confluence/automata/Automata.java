package com.valier.magic.confluence.automata;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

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
    public static int radius(int age) {
        int[] r = { 5, 5, 5, 9, 13, 17, 25, 33, 49, 65 };
        return r[Math.max(0, Math.min(r.length - 1, age))];
    }
}
