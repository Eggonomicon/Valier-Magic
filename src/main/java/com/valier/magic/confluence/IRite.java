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

    /**
     * Costs are paid and the centre and foci taken (a Vigil keeps its foci on the plinths). A Calling spawns its boss
     * here; a Vigil starts; a Binding does its one thing.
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
