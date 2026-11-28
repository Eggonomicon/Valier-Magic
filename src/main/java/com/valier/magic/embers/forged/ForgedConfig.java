package com.valier.magic.embers.forged;

import net.minecraftforge.common.config.Configuration;

/** {@code config/valiermagic.cfg}, category {@code embers.forged}: forged tools and their parts. */
public final class ForgedConfig {

    private ForgedConfig() {}

    /** Molten metal a stamped part takes: a head 2 ingots, a binding half an ingot, a handle one ingot. */
    public static int headMb = 288, bindingMb = 72, handleMb = 144;
    /** Share of a tool's uses one plate or ingot of its head's material restores at the Dawnstone Anvil. */
    public static double repairShare = 0.25;
    /** Least wear a part brings back from a swap (a share of the tool's uses). */
    public static double wornMin = 0.1;
    /** Kindling: chance per drop and point of trait power to come out smelted. */
    public static double kindlingChance = 0.15;
    /** Times a head can be folded at the Starforge. */
    public static int maxGrade = 2;

    public static void load(Configuration c) {
        String s = "embers.forged";
        c.setCategoryComment(s, "Forged tools (pickaxe, axe, shovel, sword) built from parts at the Dawnstone Anvil.");
        headMb = c.getInt("headMb", s, headMb, 1, 10000, "Molten metal for a stamped head (288 = 2 ingots).");
        bindingMb = c.getInt("bindingMb", s, bindingMb, 1, 10000, "Molten metal for a stamped binding.");
        handleMb = c.getInt("handleMb", s, handleMb, 1, 10000, "Molten metal for a stamped handle.");
        repairShare = c.get(s, "repairShare", repairShare, "Share of a tool's uses one plate or ingot restores.")
            .getDouble();
        wornMin = c.get(s, "wornMin", wornMin, "Least wear (share of uses) a part brings back from a swap.")
            .getDouble();
        kindlingChance = c
            .get(s, "kindlingChance", kindlingChance, "Kindling: smelting chance per drop and point of trait power.")
            .getDouble();
        maxGrade = c.getInt("maxGrade", s, maxGrade, 0, 2, "Times a head can be folded at the Starforge.");
    }
}
