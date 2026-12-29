package com.valier.magic.forgecraft;

import net.minecraftforge.common.config.Configuration;

/** {@code config/valiermagic.cfg}, category {@code forgecraft}: Forgecraft (Valier Magic 1.7). */
public final class ForgeConfig {

    private ForgeConfig() {}

    /**
     * Forged armour's protection by the plating metal's age (Steam, LV ... UXV): a full set at full strength. It meets
     * GT's Mechanical Armor frames at their own tiers (75% HV, 85% IV, 95% ZPM, 100% UHV) and never passes them.
     */
    public static double[] curve = { 0.60, 0.65, 0.70, 0.75, 0.75, 0.85, 0.85, 0.95, 0.95, 1.0, 1.0, 1.0, 1.0, 1.0 };
    /** Share of the age's figure a plain plating gives, and a once-folded one (two folds give it all). */
    public static double plainFactor = 0.85, foldedOnce = 0.95;
    /** A forged shield's share of a frontal blow it takes: Steam (bronze) to UXV. */
    public static double shieldMin = 0.5, shieldMax = 0.9;
    /** The felling axe: most logs in one tree, and logs felled a tick per player. */
    public static int fellingMaxLogs = 1024, fellingPerTick = 8;
    /** The scythe's reach (a radius: 1 = 3x3), and from LuV heads. */
    public static int scytheRadius = 1, scytheRadiusLuv = 2;
    /** Mastery: what level 1 takes (each level twice the last), and the top level. */
    public static int masteryBlocks = 100, masteryHits = 50, masteryHearts = 50, masteryArrows = 50, masteryLevels = 10;
    /** The Grand Forge: ember per anvil step, per fold step (and starlight for folds). */
    public static double forgeEmberPerStep = 200, forgeFoldEmber = 2000, forgeFoldStarlight = 400;
    /** The Grand Forge's ticks per step. */
    public static int forgeTicks = 100;

    public static String[] regaliaPlates = Regalia.defaultPlates();
    public static int[] regaliaNoFlightDimensions = new int[0];

    public static void load(Configuration c) {
        String s = "forgecraft";
        regaliaNoFlightDimensions = c.get(s, "regaliaNoFlightDimensions", new int[0],
            "Dimension IDs that explicitly prohibit Regalia flight. Empty allows all unless the provider vetoes.")
            .getIntList();
        c.setCategoryComment(
            s,
            "Forgecraft (1.7): forged armour, shields, bows, crossbows, the felling axe and scythe, metal traits, mastery"
                + " and the Grand Forge.");
        try {
            regaliaPlates = Regalia.validate(
                c.get(s, "regaliaPlates", Regalia.defaultPlates(),
                    "One distinct GT plate ore name per reusable age pattern, Steam through UXV. Restart after changing.")
                    .getStringList());
        } catch (IllegalArgumentException bad) {
            ForgeLog.LOG.warn("Using default Regalia plates. " + bad.getMessage());
            regaliaPlates = Regalia.defaultPlates();
        }
        curve = c.get(s, "curve", curve, "Forged armour's protection by plating age, Steam to UXV (a full set).")
            .getDoubleList();
        if (curve.length < 14)
            curve = new double[] { 0.60, 0.65, 0.70, 0.75, 0.75, 0.85, 0.85, 0.95, 0.95, 1.0, 1.0, 1.0, 1.0, 1.0 };
        for (int i = 0; i < curve.length; i++) curve[i] = Math.max(0, Math.min(1, curve[i]));
        plainFactor = c.get(s, "plainFactor", plainFactor, "Share of the figure a plain plating gives.", 0.5, 1.0)
            .getDouble();
        foldedOnce = c.get(s, "foldedOnce", foldedOnce, "Share of the figure a once-folded plating gives.", 0.5, 1.0)
            .getDouble();
        shieldMin = c.get(s, "shieldMin", shieldMin, "A Steam shield's share of a frontal blow.", 0.0, 1.0)
            .getDouble();
        shieldMax = c.get(s, "shieldMax", shieldMax, "A UXV shield's share of a frontal blow.", 0.0, 1.0)
            .getDouble();
        fellingMaxLogs = c.getInt("fellingMaxLogs", s, fellingMaxLogs, 1, 4096, "Most logs the felling axe fells.");
        fellingPerTick = c.getInt("fellingPerTick", s, fellingPerTick, 1, 64, "Logs felled a tick per player.");
        scytheRadius = c.getInt("scytheRadius", s, scytheRadius, 0, 4, "The scythe's reach (1 = 3x3).");
        scytheRadiusLuv = c.getInt("scytheRadiusLuv", s, scytheRadiusLuv, 0, 4, "The scythe's reach from LuV heads.");
        masteryBlocks = c.getInt("masteryBlocks", s, masteryBlocks, 1, 100000, "Blocks for mastery level 1.");
        masteryHits = c.getInt("masteryHits", s, masteryHits, 1, 100000, "Hits for mastery level 1.");
        masteryHearts = c.getInt("masteryHearts", s, masteryHearts, 1, 100000, "Hearts of blows taken for level 1.");
        masteryArrows = c.getInt("masteryArrows", s, masteryArrows, 1, 100000, "Arrows that hit for level 1.");
        masteryLevels = c.getInt("masteryLevels", s, masteryLevels, 1, 20, "The top mastery level.");
        forgeEmberPerStep = c.get(s, "forgeEmberPerStep", forgeEmberPerStep, "Grand Forge: ember per anvil step.")
            .getDouble();
        forgeFoldEmber = c.get(s, "forgeFoldEmber", forgeFoldEmber, "Grand Forge: ember per fold (x1.6 a grade).")
            .getDouble();
        forgeFoldStarlight = c
            .get(s, "forgeFoldStarlight", forgeFoldStarlight, "Grand Forge: starlight per fold (x1.6 a grade).")
            .getDouble();
        forgeTicks = c.getInt("forgeTicks", s, forgeTicks, 1, 1200, "Grand Forge: ticks per step.");
    }
}
