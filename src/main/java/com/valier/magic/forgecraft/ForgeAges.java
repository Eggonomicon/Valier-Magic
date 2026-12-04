package com.valier.magic.forgecraft;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.embers.forged.ForgedMaterials;

/**
 * A metal's age, which sets a Forgecraft piece's strength: Steam (0) for the metals the Stamper casts from the Melter
 * (bronze, iron, Dawnstone ...), else the GT age whose plates and voltage make its parts: each age's GT plate metal and
 * Valier alloy ({@link Workings#GT_MAT}, {@link Workings#ALLOY}), then the forged tools' assembler list. -1 for a metal
 * Forgecraft makes no parts of.
 * <p>
 * Also the armour curve ({@link ForgeConfig#curve}) and the braces: from HV a plating's second fold needs the brace of
 * its age's bracket (HV/EV: HV brace, IV/LuV: IV, ZPM/UV: ZPM, UHV on: UHV), as GT's frames hold their figure through
 * the next age.
 */
public final class ForgeAges {

    private ForgeAges() {}

    public static final String[] NAMES = { "Steam", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "UHV", "UEV",
        "UIV", "UMV", "UXV" };
    public static final int STEAM = 0, LV = 1, MV = 2, HV = 3, EV = 4, IV = 5, LUV = 6, ZPM = 7, UV = 8, UHV = 9,
        UEV = 10, UIV = 11, UMV = 12, UXV = 13, AGES = 14;
    /** The Melter's metals: what the Stamper casts at Steam (as {@code ForgedStamping}). */
    public static final String[] CAST_METALS = { "Copper", "Tin", "Lead", "Silver", "Nickel", "Iron", "Gold", "Bronze",
        "Electrum", "Dawnstone" };
    /** Brace tiers (the brace item's damage value + 1). */
    public static final int BRACE_HV = 1, BRACE_IV = 2, BRACE_ZPM = 3, BRACE_UHV = 4, BRACES = 4;
    /** Each brace's age. */
    public static final int[] BRACE_AGE = { -1, HV, IV, ZPM, UHV };

    private static final Map<String, Integer> CACHE = new ConcurrentHashMap<>();

    public static int age(String metal) {
        if (metal == null || metal.isEmpty()) return -1;
        Integer a = CACHE.get(metal);
        if (a == null) {
            a = find(metal);
            CACHE.put(metal, a);
        }
        return a;
    }

    private static int find(String metal) {
        for (String m : CAST_METALS) if (m.equals(metal)) return STEAM;
        for (int t = 1; t < AGES; t++)
            if (metal.equals(Workings.GT_MAT[t]) || metal.equals(Workings.ALLOY[t])) return t;
        int t = ForgedMaterials.assembledTier(metal);
        return t >= 0 ? Math.min(UXV, t) : -1;
    }

    /** Clears the cache (a later age added a metal). */
    public static void clear() {
        CACHE.clear();
    }

    /** The brace a plating of this age needs for its second fold (0: none). */
    public static int braceNeeded(int age) {
        if (age < HV) return 0;
        if (age < IV) return BRACE_HV;
        if (age < ZPM) return BRACE_IV;
        if (age < UHV) return BRACE_ZPM;
        return BRACE_UHV;
    }

    /** The curve's figure for a full set at this age (full strength). */
    public static double curve(int age) {
        double[] c = ForgeConfig.curve;
        return c[Math.max(0, Math.min(c.length - 1, age))];
    }

    /**
     * A full set's figure for a plating of {@code age}, folded {@code grade} times, with a brace of tier {@code brace}
     * (0 none): 85% of the curve plain, 95% once folded, all of it at two folds (from HV only with the brace).
     */
    public static double figure(int age, int grade, int brace) {
        if (age < 0) return 0;
        double base = curve(age);
        if (grade <= 0) return base * ForgeConfig.plainFactor;
        if (grade == 1 || braceNeeded(age) > brace) return base * ForgeConfig.foldedOnce;
        return base;
    }

    /** The Confluence Plate's figure at its core's age (LV = 1): the curve, 95% of it from HV without its brace. */
    public static double plateFigure(int age, int brace) {
        int a = Math.max(LV, Math.min(UXV, age));
        double base = curve(a);
        return braceNeeded(a) > brace ? base * ForgeConfig.foldedOnce : base;
    }

    /** A shield's share of a frontal blow: half at Steam to nine tenths at UXV, plus a little for each of two folds. */
    public static double shieldShare(int age, int grade) {
        double lo = ForgeConfig.shieldMin, hi = ForgeConfig.shieldMax;
        double s = lo + (hi - lo) * Math.max(0, Math.min(UXV, age)) / (double) UXV + 0.02 * Math.min(2, grade);
        return Math.max(0, Math.min(hi, s));
    }

    public static String name(int age) {
        return age < 0 ? "?" : NAMES[Math.min(UXV, age)];
    }
}
