package com.valier.magic.confluence.athanor;

/** The Athanor's modes, picked by a programmed circuit in an input bus (circuit 1 to 4), as GT multiblocks do. */
public enum AthanorMode {

    /** Ember and starlight into Quintessence. */
    FUSION,
    /** Items and Aspect Ash into the five ember salts. */
    CALCINATION,
    /** Crystals into the sixteen star salts, while that constellation is up over the lens hatch (Sorcery). */
    DISTILLATION,
    /** Salts and Quintessence into materials, essences, coils and gear cores. */
    CONJUNCTION;

    public int circuit() {
        return ordinal() + 1;
    }

    public static AthanorMode byCircuit(int c) {
        AthanorMode[] v = values();
        return c >= 1 && c <= v.length ? v[c - 1] : null;
    }
}
