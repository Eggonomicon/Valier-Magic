package com.valier.magic.confluence.athanor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The registry of Athanor recipes. Schools add theirs in init or postInit. */
public final class AthanorRecipes {

    private AthanorRecipes() {}

    private static final List<AthanorRecipe> ALL = new ArrayList<>();
    private static final Map<String, AthanorRecipe> BY_ID = new HashMap<>();

    public static synchronized void add(AthanorRecipe r) {
        if (BY_ID.containsKey(r.id)) throw new IllegalArgumentException("Athanor recipe " + r.id + " is added twice");
        BY_ID.put(r.id, r);
        ALL.add(r);
    }

    public static synchronized List<AthanorRecipe> all() {
        return Collections.unmodifiableList(new ArrayList<>(ALL));
    }

    public static synchronized List<AthanorRecipe> of(AthanorMode m) {
        List<AthanorRecipe> l = new ArrayList<>();
        for (AthanorRecipe r : ALL) if (r.mode == m) l.add(r);
        return l;
    }

    public static synchronized AthanorRecipe get(String id) {
        return BY_ID.get(id);
    }
}
