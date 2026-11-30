package com.valier.magic.confluence.automata;

/** A mobile automaton's kind (a worker bound to a workplace, or an escort bound to its owner). */
public interface IAutomatonKind {

    String id();

    boolean escort();

    /** The age it opens at (EV = 4). */
    int opens();

    /** One step of its job; returns ticks to the next. Bounded; paths only inside the workplace. */
    int tick(IAutomatonView a, long now);
}
