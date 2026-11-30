package com.valier.magic.confluence.automata;

/** A spirit's job, run by a Spirit Lantern. */
public interface ISpiritJob {

    /** School-prefixed id: "confluence.courier", "sorcery.grower". */
    String id();

    /** The lantern age it needs (MV = 2). */
    int opens();

    /**
     * One bounded step; returns ticks until the next (20 or more) or
     * {@link com.valier.magic.perf.MagicScheduler#SLEEP}.
     * The job calls {@link ILanternView#take} (simulate, then for real) for each action, so finding nothing costs
     * nothing.
     */
    int work(ILanternView l, long now);
}
