package com.valier.magic.socket;

import com.valier.magic.config.MagicConfig;

import gregtech.api.enums.GTValues;

/**
 * The power factor of a socketed item, which ties sockets to GregTech progression:
 *
 * <pre>
 * power = tierBase(tier) x gradeMult(grade) x hostMult(host tier)
 * tierBase  = 1.6 ^ tier            Steam 1.0, LV 1.6, MV 2.6, HV 4.1, EV 6.6 ... UV ~43
 * gradeMult = 1 + 0.15 (grade - 1)  grade I 1.0 ... V 1.6, grown with use
 * hostMult  = 1 + 0.1 host tier     better equipment (GT tool material, armour) multiplies it
 * </pre>
 *
 * The steps are in {@code valiermagic.cfg} (category {@code sockets}). A socketable is made at a tier (its item damage
 * value) and can be raised a tier by a GregTech machine recipe at the next voltage, so it stays useful from Steam to
 * the
 * late game.
 */
public final class SocketPower {

    private SocketPower() {}

    public static final int MAX_TIER = 14, MAX_GRADE = 5;

    public static double tierBase(int tier) {
        return Math.pow(MagicConfig.socketTierStep, clamp(tier, 0, MAX_TIER));
    }

    public static double gradeMult(int grade) {
        return 1 + MagicConfig.socketGradeStep * (clamp(grade, 1, MAX_GRADE) - 1);
    }

    public static double hostMult(int hostTier) {
        return 1 + MagicConfig.socketHostStep * Math.max(0, hostTier);
    }

    public static double power(int tier, int grade, int hostTier) {
        return tierBase(tier) * gradeMult(grade) * hostMult(hostTier);
    }

    /** Growth needed to reach a grade: II 1x base, III 3x, IV 7x, V 15x. */
    public static int xpForGrade(int grade) {
        if (grade <= 1) return 0;
        return MagicConfig.socketGradeXpBase * ((1 << (Math.min(grade, MAX_GRADE) - 1)) - 1);
    }

    public static int gradeFor(int xp) {
        int g = 1;
        while (g < MAX_GRADE && xp >= xpForGrade(g + 1)) g++;
        return g;
    }

    /** "Steam", "LV", "MV", ... */
    public static String tierName(int tier) {
        if (tier <= 0) return "Steam";
        return tier < GTValues.VN.length ? GTValues.VN[tier] : "T" + tier;
    }

    public static String gradeName(int grade) {
        return switch (clamp(grade, 1, MAX_GRADE)) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> "V";
        };
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }
}
