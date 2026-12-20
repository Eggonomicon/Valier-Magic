package com.valier.magic.fae.mirror;

import net.minecraftforge.common.config.Configuration;

/** The mirrored fairies' settings (category "fairy.mirror" of valiermagic.cfg). */
public final class MirrorConfig {

    private MirrorConfig() {}

    public static boolean enabled = true;
    /** Ticks a work cycle (Forestry's own is 550: a queen ages one step and rolls her products once a cycle). */
    public static int cycleTicks = 550;
    /** Production factor (an Apiary is 0.1, an Alveary 1.0 before frames). */
    public static double production = 0.25;
    /** Lifespan factor (1 = an Apiary's). */
    public static double lifespan = 1.0;
    /** Mutation factor (1 = an Apiary's). */
    public static double mutation = 1.0;
    /** Cycles a Bower catches up on when its chunk loads (at most the Sovereign's life). */
    public static int catchUpCycles = 64;
    /** Work cycles between flower searches while the last flower found still stands. */
    public static int flowerRecheckCycles = 8;
    /** Chance a Fairy Hollow also frees an Heir and a Sprite of a root bee species living there. */
    public static double hollowChance = 0.5;
    /** Chance a wild fairy caught with a net turns out to be a root bee species living there. */
    public static double wildChance = 0.2;
    /** Bee species UIDs that get no fairy (e.g. "gregtech.bee.speciesTest"). */
    public static String[] blacklist = new String[0];

    public static void load(Configuration c) {
        String k = "fairy.mirror";
        c.setCategoryComment(
            k,
            "Mirrored fairies: one fairy for every bee species in the pack, run on the bee mods' own rules in a Fairy Bower.");
        enabled = c.getBoolean("enabled", k, enabled, "Mirrored fairies on or off.");
        cycleTicks = c.getInt("cycleTicks", k, cycleTicks, 20, 72000, "Ticks a work cycle (Forestry: 550).");
        production = c.get(k, "production", production, "Production factor (Apiary 0.1, Alveary 1.0).")
            .getDouble();
        lifespan = c.get(k, "lifespan", lifespan, "Lifespan factor (1 = an Apiary's).")
            .getDouble();
        mutation = c.get(k, "mutation", mutation, "Mutation chance factor (1 = an Apiary's).")
            .getDouble();
        catchUpCycles = c.getInt("catchUpCycles", k, catchUpCycles, 0, 4096, "Cycles caught up on a chunk load.");
        flowerRecheckCycles = c
            .getInt("flowerRecheckCycles", k, flowerRecheckCycles, 1, 1000, "Cycles between flower searches.");
        hollowChance = c.get(k, "hollowChance", hollowChance, "Chance a Fairy Hollow also frees a root bee's fairies.")
            .getDouble();
        wildChance = c.get(k, "wildChance", wildChance, "Chance a netted wild fairy is a root bee's fairy.")
            .getDouble();
        blacklist = c.getStringList("blacklist", k, blacklist, "Bee species UIDs that get no fairy.");
    }
}
