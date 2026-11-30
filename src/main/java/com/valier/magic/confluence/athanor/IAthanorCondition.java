package com.valier.magic.confluence.athanor;

/** An extra rule a recipe runs under (Distillation: its constellation is up over the lens hatch). */
public interface IAthanorCondition {

    /** Null when the recipe may run now, else a lang key saying why not (shown in WAILA). */
    String blocked(IAthanorView a);
}
