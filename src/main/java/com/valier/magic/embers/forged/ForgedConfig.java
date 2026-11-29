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
    /**
     * Wear each Reinforced level (I-III, on the whole tool) takes off: a quarter, so Reinforced III wears a quarter.
     */
    public static double reinforcedCut = 0.25;
    /** Times a head can be folded at the Starforge (two folds match the GT tool, four reach the ceiling). */
    public static int maxGrade = 4;
    /** Speed and damage of a plain head, and the most folding reaches, as shares of the nearest GT tool's. */
    public static double plainFactor = 0.85, ceiling = 1.10;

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
        maxGrade = c.getInt(
            "maxFolds",
            s,
            maxGrade,
            0,
            ToolStats.MAX_GRADE,
            "Times a head can be folded at the Starforge (2 folds match the GT tool, 4 reach the ceiling).");
        reinforcedCut = c
            .get(
                s,
                "reinforcedCut",
                reinforcedCut,
                "Wear each Reinforced level (I-III, on the whole tool) takes off. Eternal (Sorcery, UV) takes it all.",
                0.0,
                0.3)
            .getDouble();
        plainFactor = c
            .get(
                s,
                "plainFactor",
                plainFactor,
                "Speed and damage of a plain head, as a share of the GT tool's.",
                0.5,
                1.0)
            .getDouble();
        ceiling = c
            .get(
                s,
                "ceiling",
                ceiling,
                "The most folding reaches (speed, damage and uses), as a share of the GT tool's.",
                1.0,
                1.1)
            .getDouble();
    }
}
