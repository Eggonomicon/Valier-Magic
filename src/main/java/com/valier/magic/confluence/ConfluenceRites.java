package com.valier.magic.confluence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;

/**
 * The registry of Confluence Circle rites. Schools register theirs in init; the order of registration is the order
 * {@link #match} asks them. Also holds the starlight intake the star inlays' owner (Sorcery) provides.
 */
public final class ConfluenceRites {

    private ConfluenceRites() {}

    private static final List<IRite> RITES = new ArrayList<>();
    private static final Map<String, IRite> BY_ID = new HashMap<>();

    /** How much starlight a ring gathers from the sky. */
    public interface IStarIntake {

        /** Starlight per second the circle's star inlays gather now (night, moon, constellations, open sky). */
        double perSecond(ICircle c);
    }

    private static IStarIntake starIntake = c -> 0;

    public static synchronized void register(IRite r) {
        if (BY_ID.containsKey(r.id())) throw new IllegalArgumentException("Rite " + r.id() + " is registered twice");
        BY_ID.put(r.id(), r);
        RITES.add(r);
    }

    public static synchronized List<IRite> all() {
        return Collections.unmodifiableList(new ArrayList<>(RITES));
    }

    public static synchronized IRite get(String id) {
        return BY_ID.get(id);
    }

    /** The first registered rite this centre item and these foci select, or null. */
    public static synchronized IRite match(ItemStack centre, List<ItemStack> foci) {
        for (IRite r : RITES) if (r.matches(centre, foci)) return r;
        return null;
    }

    /** Set once by the star inlays' owner in preInit or init. Until then the sky gives no starlight. */
    public static void setStarIntake(IStarIntake intake) {
        starIntake = intake;
    }

    public static IStarIntake starIntake() {
        return starIntake;
    }
}
