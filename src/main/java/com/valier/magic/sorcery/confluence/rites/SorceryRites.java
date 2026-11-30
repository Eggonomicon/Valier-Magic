package com.valier.magic.sorcery.confluence.rites;

import net.minecraft.world.World;

import com.valier.magic.confluence.ConfluenceRites;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.sorcery.confluence.boss.BossDef;
import com.valier.magic.sorcery.confluence.boss.ConfluenceBosses;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/** Registers Sorcery's Confluence rites and the ring's starlight intake (called in init). */
public final class SorceryRites {

    private SorceryRites() {}

    /** Each star inlay that sees the sky gathers this share of what a starlight gatherer at the stone gets. */
    public static final double PER_INLAY = 0.5;

    public static void register() {
        ConfluenceRites.register(new ZoneVigilRite(false)); // Clearsky, HV
        ConfluenceRites.register(new WeathercallRite(0)); // EV: clear, rain, storm
        ConfluenceRites.register(new WeathercallRite(1));
        ConfluenceRites.register(new WeathercallRite(2));
        ConfluenceRites.register(new ZoneVigilRite(true)); // Skyward, EV
        ConfluenceRites.register(new TimeRite(true)); // Dawncall, IV
        ConfluenceRites.register(new TimeRite(false)); // Duskcall, IV
        ConfluenceRites.register(new ConstellationVigilRite()); // ZPM
        ConfluenceRites.register(new TimelessVigilRite()); // UIV (1.5)
        for (BossDef d : ConfluenceBosses.all()) if (!d.realm) ConfluenceRites.register(new CallingRite(d)); // HV to
                                                                                                             // UEV
        ConfluenceRites.setStarIntake(SorceryRites::starIntake);
    }

    /**
     * Starlight a second the ring's star inlays gather: what a starlight gatherer at the stone gets now (night, moon,
     * the spot's sky, Wards; a lens over the stone counts), times {@link #PER_INLAY} for each star inlay that sees the
     * sky. Ring I's four star inlays gather twice a Luminous Crafting Table's rate.
     */
    public static double starIntake(ICircle c) {
        int open = c.openStarInlays();
        if (open <= 0) return 0;
        World w = c.world();
        double perTick = Gathering.rate(w, SkyEvents.seed(w), c.x(), c.y(), c.z(), 20);
        return Math.max(0, perTick) * 20 * PER_INLAY * open;
    }

    /** Self-tests: growth ticks Timeless Vigils have given. */
    public static long timelessTicksGiven() {
        return TimelessVigilRite.ticksGiven;
    }

    /** Self-tests: growth ticks a Timeless Vigil owes a plant for one pass over this many columns. */
    public static double timelessOwed(int columns) {
        return TimelessVigilRite.owed(columns);
    }

    /** Self-tests: the Constellation Vigil treats every constellation as up. */
    public static void allConstellationsUpForTests(boolean on) {
        ConstellationVigilRite.allUpForTests = on;
    }

    /** Self-tests: the Constellation Vigil's block window at (x, z) instead of a random spot; null to undo. */
    public static void vigilWindowForTests(int[] at) {
        ConstellationVigilRite.windowForTests = at;
    }
}
