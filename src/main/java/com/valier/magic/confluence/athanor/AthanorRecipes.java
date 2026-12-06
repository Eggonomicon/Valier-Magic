package com.valier.magic.confluence.athanor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The registry of Athanor recipes. Schools add theirs in init or postInit.
 * <p>
 * 1.7.3: the Athanor takes the first recipe that fits, so each mode's list puts the more specific recipes first: more
 * kinds of input (items, fluids, Quintessence) before fewer, and otherwise the order they were added. Before, a plain
 * recipe added first kept a better one with the same inputs plus one more from ever running: oils made with an oil base
 * (8 for 4), calcining with Ash or a fraction (4 salts for 1), the Aevitas-Silver essence beside Anima
 * (recipes.conflicts).
 */
public final class AthanorRecipes {

    private AthanorRecipes() {}

    private static final List<AthanorRecipe> ALL = new ArrayList<>();
    private static final Map<String, AthanorRecipe> BY_ID = new HashMap<>();
    /** Each mode's recipes, most specific first (made once after each add). */
    private static final Map<AthanorMode, List<AthanorRecipe>> BY_MODE = new HashMap<>();

    public static synchronized void add(AthanorRecipe r) {
        if (BY_ID.containsKey(r.id)) throw new IllegalArgumentException("Athanor recipe " + r.id + " is added twice");
        BY_ID.put(r.id, r);
        ALL.add(r);
        BY_MODE.clear();
    }

    /** How specific a recipe is: the kinds of input it needs. */
    static int kinds(AthanorRecipe r) {
        return r.inputs.size() + r.fluidInputs.size() + (r.quintessence > 0 ? 1 : 0);
    }

    public static synchronized List<AthanorRecipe> all() {
        return Collections.unmodifiableList(new ArrayList<>(ALL));
    }

    /** A mode's recipes in the order the Athanor tries them: most specific first (a copy). */
    public static synchronized List<AthanorRecipe> of(AthanorMode m) {
        List<AthanorRecipe> l = BY_MODE.get(m);
        if (l == null) {
            l = new ArrayList<>();
            for (AthanorRecipe r : ALL) if (r.mode == m) l.add(r);
            l.sort((a, b) -> Integer.compare(kinds(b), kinds(a))); // stable: equal kinds keep the order added
            BY_MODE.put(m, l);
        }
        return new ArrayList<>(l);
    }

    public static synchronized AthanorRecipe get(String id) {
        return BY_ID.get(id);
    }
}
