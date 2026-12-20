package com.valier.magic.fae.genetics;

import net.minecraft.util.StatCollector;

/**
 * The fae's ten traits (the design's decision 16): species, lifespan, glamour (output speed), brood (how many young),
 * haunt (which biome themes it thrives in), hours, weather, reach, boon (a harmless aura) and fancy (the plant it needs
 * near its bower). Each trait's alleles are small ints, indexes into this table, saved in items' NBT: the tables are
 * append-only (a new allele goes at the end), as {@link FaeSpecies} is.
 * <p>
 * Dominance: when a fae's two copies differ, the dominant one shows; when both or neither are dominant, the first copy
 * (the one from its Sovereign) shows. Short lives, steady glamour, small broods and the plain haunts and fancies are
 * dominant, so the rare good alleles need breeding to show.
 */
public enum Trait {

    SPECIES,
    LIFESPAN,
    GLAMOUR,
    BROOD,
    HAUNT,
    HOURS,
    WEATHER,
    REACH,
    BOON,
    FANCY;

    public static final Trait[] ALL = values();
    public static final int COUNT = ALL.length;

    // ---- allele tables (append-only)
    /** Lifespan: cycles a Sovereign lives (a cycle is {@code fae.cycleTicks}, about 27 s). */
    public static final String[] LIFESPANS = { "brief", "short", "normal", "long", "elder" };
    public static final int[] LIFESPAN_CYCLES = { 10, 20, 30, 45, 60 };
    static final boolean[] LIFESPAN_DOM = { true, true, true, false, false };

    /** Glamour: the factor on a species' dust chance each cycle. */
    public static final String[] GLAMOURS = { "faint", "dim", "steady", "bright", "radiant" };
    public static final double[] GLAMOUR_FACTOR = { 0.6, 0.8, 1.0, 1.3, 1.7 };
    static final boolean[] GLAMOUR_DOM = { false, true, true, false, false };

    /** Brood: Sprites a Sovereign leaves (with one Heir). */
    public static final String[] BROODS = { "one", "two", "three", "four" };
    static final boolean[] BROOD_DOM = { true, true, false, false };

    /** Hours: when the fae work. */
    public static final String[] HOURS_KEYS = { "day", "night", "twilight", "ceaseless" };
    public static final int DAY = 0, NIGHT = 1, TWILIGHT = 2, CEASELESS = 3;
    /** Share of a day each works in (catching up a chunk that was away). */
    public static final double[] HOURS_SHARE = { 0.5, 10000.0 / 24000, 6000.0 / 24000, 1.0 };
    static final boolean[] HOURS_DOM = { true, false, false, false };

    /** Weather: fair fae wait out the rain; hardy ones work through it; stormborn ones glow brighter in it. */
    public static final String[] WEATHERS = { "fair", "hardy", "stormborn" };
    public static final int FAIR = 0, HARDY = 1, STORMBORN = 2;
    static final boolean[] WEATHER_DOM = { true, false, false };

    /** Reach: blocks round the Bower a Sovereign carries pollen and spreads its boon. */
    public static final String[] REACHES = { "near", "normal", "far", "wide" };
    public static final int[] REACH_BLOCKS = { 3, 5, 8, 12 };
    static final boolean[] REACH_DOM = { true, true, false, false };

    /** Boon: a harmless aura round the Bower (phase 2 keeps them few and cheap: see {@code bower.Boons}). */
    public static final String[] BOONS = { "none", "nightsight", "vigour", "swiftness", "tending" };
    public static final int NONE = 0, NIGHTSIGHT = 1, VIGOUR = 2, SWIFTNESS = 3, TENDING = 4;
    static final boolean[] BOON_DOM = { true, false, false, false, false };

    /** How many alleles the trait has. */
    public int alleles() {
        switch (this) {
            case SPECIES:
                return FaeSpecies.count();
            case LIFESPAN:
                return LIFESPANS.length;
            case GLAMOUR:
                return GLAMOURS.length;
            case BROOD:
                return BROODS.length;
            case HAUNT:
                return Haunt.ALL.length;
            case HOURS:
                return HOURS_KEYS.length;
            case WEATHER:
                return WEATHERS.length;
            case REACH:
                return REACHES.length;
            case BOON:
                return BOONS.length;
            default:
                return Fancy.ALL.length;
        }
    }

    public int clamp(int allele) {
        return Math.max(0, Math.min(alleles() - 1, allele));
    }

    public boolean dominant(int a) {
        a = clamp(a);
        switch (this) {
            case SPECIES:
                return FaeSpecies.byIndex(a).dominant;
            case LIFESPAN:
                return LIFESPAN_DOM[a];
            case GLAMOUR:
                return GLAMOUR_DOM[a];
            case BROOD:
                return BROOD_DOM[a];
            case HAUNT:
                return Haunt.ALL[a].dominant;
            case HOURS:
                return HOURS_DOM[a];
            case WEATHER:
                return WEATHER_DOM[a];
            case REACH:
                return REACH_DOM[a];
            case BOON:
                return BOON_DOM[a];
            default:
                return Fancy.ALL[a].dominant;
        }
    }

    /** The allele's key ({@code valiermagic.fairy.allele.<trait>.<key>} in the lang file). */
    public String alleleKey(int a) {
        a = clamp(a);
        switch (this) {
            case SPECIES:
                return FaeSpecies.byIndex(a).key;
            case LIFESPAN:
                return LIFESPANS[a];
            case GLAMOUR:
                return GLAMOURS[a];
            case BROOD:
                return BROODS[a];
            case HAUNT:
                return Haunt.ALL[a].key;
            case HOURS:
                return HOURS_KEYS[a];
            case WEATHER:
                return WEATHERS[a];
            case REACH:
                return REACHES[a];
            case BOON:
                return BOONS[a];
            default:
                return Fancy.ALL[a].key;
        }
    }

    public String key() {
        return name().toLowerCase();
    }

    /** The trait's name for players. */
    public String localName() {
        return StatCollector.translateToLocal("valiermagic.fairy.trait." + key());
    }

    /** The allele's name for players. */
    public String alleleName(int a) {
        if (this == SPECIES) return FaeSpecies.byIndex(clamp(a))
            .localName();
        return StatCollector.translateToLocal("valiermagic.fairy.allele." + key() + "." + alleleKey(a));
    }
}
