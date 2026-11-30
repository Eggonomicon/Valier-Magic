package com.valier.magic.confluence.automata;

/** A mobile automaton's kind (a worker bound to a workplace, or an escort bound to its owner). */
public interface IAutomatonKind {

    String id();

    /** True if it can be bound to its owner as an escort. */
    boolean escort();

    /** True if it can be bound to a workplace as a worker (by default, when it isn't an escort; a kind may be both). */
    default boolean worker() {
        return !escort();
    }

    /** The age it opens at (EV = 4). */
    int opens();

    /** One step of its job; returns ticks to the next. Bounded; paths only inside the workplace. */
    int tick(IAutomatonView a, long now);
}
