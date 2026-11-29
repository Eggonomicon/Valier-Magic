package com.valier.magic.confluence;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/**
 * One rite of a Confluence Circle, registered with {@link ConfluenceRites} in a school's init. The framework (the
 * Confluence Stone) finds the rite from the centre item and the plinths' foci, checks the ring, heartstone and costs,
 * applies the coven discount, takes the costs and items, and runs it. Mild failure (a fizzle) is the framework's: a
 * rite
 * adds nothing harsher.
 */
public interface IRite {

    int STOP = -1;

    /** School-prefixed: "confluence.hearthward", "sorcery.weathercall", "sorcery.calling.cinder_warden". */
    String id();

    RiteKind kind();

    /** The heartstone it needs (GT age, LV = 1). */
    int tier();

    /** The ring it needs, 1 to 5 (5 = Grand Ring). */
    int minRing();

    /**
     * Whether this centre item and these foci (ring order, null for an empty plinth) select the rite. The framework
     * asks
     * each rite in registry order and takes the first match.
     */
    boolean matches(ItemStack centre, List<ItemStack> foci);

    /** Costs before the coven discount: once for a Working, Binding or Calling; per second for a Vigil. */
    double ember(ICircle c);

    double starlight(ICircle c);

    int quintessence(ICircle c);

    /**
     * Null when it may start now, else a lang key saying why not (shown in chat and WAILA): sky, claims, cooldown, op
     * switch. {@code starter} is null when the Confluence Hatch or redstone starts it.
     */
    String blocked(ICircle c, EntityPlayer starter);

    /** Workings: ticks until it finishes (the framework fizzles it if power or an input goes missing meanwhile). */
    default int ticks() {
        return 0;
    }

    /** True if the centre item stays on the stone when the rite finishes (a sigil that only selects the rite). */
    default boolean keepsCentre() {
        return false;
    }

    /**
     * True if the rite takes the items on the plinths (when it finishes; half of them when it fizzles). Rites selected
     * by a sigil that only read their foci (Fusion, Bindings that look, Vigils) say false, so nothing else on the
     * plinths is ever taken.
     */
    default boolean takesFoci() {
        return true;
    }

    /** Workings: true to start again by itself when it finishes, while the circle can pay (the Fusion Working). */
    default boolean repeats() {
        return false;
    }

    /**
     * The rite starts; its costs are paid (a Vigil's first second). Instant rites (a Binding, a Calling, a Working with
     * {@link #ticks()} 0) have had their centre and foci taken already: a Calling spawns its boss here, a Binding does
     * its one thing. A timed Working keeps its foci on the plinths and its centre on the stone until it finishes; they
     * are taken then, and taking one away meanwhile fizzles it. A Vigil keeps its foci.
     */
    void begin(ICircle c);

    /**
     * Vigils, from the stone's scheduler worker: one bounded step (at most 64 block operations and one entity box
     * query); returns the ticks to the next step (20 or more), or {@link #STOP}. The framework drains the per-second
     * cost
     * and stops the Vigil when it runs dry, the ring breaks or redstone says stop.
     */
    default int step(ICircle c, long now) {
        return STOP;
    }

    /** A Working finished: make its results (through {@link ICircle#output}). */
    default void finish(ICircle c) {}

    /** The rite ended (finished, stopped, ran dry or fizzled). */
    default void end(ICircle c) {}

    /** WAILA lines while the rite is active. */
    default void describe(ICircle c, List<String> lines) {}

    /** For the NEI page and the Codex: centre, foci, outputs, conditions. */
    RiteInfo info();
}
