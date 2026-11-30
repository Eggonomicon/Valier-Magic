package com.valier.magic.sorcery;

import java.util.HashSet;
import java.util.Set;

import net.minecraftforge.common.config.Configuration;

/**
 * Valier Sorcery's settings: the {@code sorcery.*} categories of {@code config/valiermagic.cfg}. Read once at startup.
 */
public final class SorceryConfig {

    private SorceryConfig() {}

    // sky
    /** Dimension ids with a starry sky besides the ones found by kind (Overworld, Personal Space, space). */
    public static Set<Integer> starlitDims = new HashSet<>();
    /** Dimension ids that never have starlight, even if their kind would. */
    public static Set<Integer> darkDims = new HashSet<>();
    public static boolean personalSpaceStarlit = true;
    public static boolean spaceStarlit = true;
    /** How much more starlight falls in space (no air in the way). */
    public static double spaceFactor = 1.25;
    /** Starlight in the Confluence Realm, times the Overworld's (1.5). */
    public static double realmFactor = 1.5;
    /** Client: draw the night's constellations in the sky. */
    public static boolean drawConstellations = true;

    // altar
    public static int tableBuffer = 1000;
    /** Starlight a Luminous Crafting Table gathers per tick at the best spot on a clear, full-moon midnight. */
    public static double tableRate = 1.0;

    /** The Starlight Crafting Altar holds this much and gathers this many times what the sky gives. */
    public static int altarBuffer = 4000;
    public static double altarRate = 2.0;

    // generator
    /** EU per starlight in the Starlight Generator (between Valier Embers' Hearth, 32, and Prism, 128: no loop). */
    public static double euPerStarlight = 64;
    /** A Starlight Generator gathers this many times what a Luminous Crafting Table does. */
    public static double generatorRate = 2.0;
    public static int generatorBuffer = 2000;

    // world generation
    public static boolean worldGen = true;
    /**
     * Dimensions that get Valier Sorcery's ores, both in new chunks and in chunks generated before it was installed.
     */
    public static Set<Integer> genDims = new HashSet<>();
    /** One chunk in this many gets a Rock Crystal ore (0 = none). */
    public static int crystalChance = 16;
    public static int crystalMinY = 2, crystalMaxY = 8;
    /** Tries per chunk for Aquamarine in sand next to water (0 = none). */
    public static int aquamarineTries = 12;
    public static int aquamarineMinY = 48, aquamarineMaxY = 66;
    /** Blocks Rock Crystal may replace, as registry name or name:meta. */
    public static String[] crystalHosts = { "minecraft:stone", "gregtech:gt.blockgranites:0",
        "gregtech:gt.blockgranites:8", "gregtech:gt.blockstones:0", "gregtech:gt.blockstones:8", "etfuturum:deepslate",
        "etfuturum:tuff" };
    /**
     * Hosts added to the built-in list since a config file may have been written: added to an older file's list once
     * (2: Et Futurum's deepslate and tuff, which fill y 2..8 in GTNH 2.9 worlds, so Rock Crystal had almost nowhere to
     * go).
     */
    static final int HOSTS_VERSION = 2;
    static final String[] HOSTS_ADDED = { "etfuturum:deepslate", "etfuturum:tuff" };
    /** Aquamarine and other surface features skip chunks players have spent more than this many ticks in. */
    public static long maxInhabitedTicks = 12000;

    // wand
    public static int wandRadius = 24;

    /** Reads the {@code sorcery.*} categories of the shared valiermagic.cfg (the core saves it). */
    public static void load(Configuration c) {
        starlitDims = ints(
            c.get(
                "sorcery.sky",
                "starlitDims",
                new int[0],
                "Extra dimension ids with a starry sky (the Overworld, Personal Space and space dimensions are found by kind)")
                .getIntList());
        darkDims = ints(
            c.get("sorcery.sky", "darkDims", new int[0], "Dimension ids that never get starlight")
                .getIntList());
        realmFactor = c
            .get("sorcery.sky", "realmFactor", 1.5, "Starlight in the Confluence Realm, times the Overworld's")
            .getDouble();
        personalSpaceStarlit = c
            .getBoolean("personalSpaceStarlit", "sorcery.sky", true, "Personal Space dimensions have starlight");
        spaceStarlit = c.getBoolean(
            "spaceStarlit",
            "sorcery.sky",
            true,
            "Galacticraft and GalaxySpace planets, moons and stations have starlight");
        spaceFactor = c.get("sorcery.sky", "spaceFactor", 1.25, "Starlight in space dimensions, times the Overworld's")
            .getDouble();
        drawConstellations = c.getBoolean(
            "drawConstellations",
            "sorcery.client",
            true,
            "Draw the night's visible constellations in the sky");

        tableBuffer = c
            .getInt("tableBuffer", "sorcery.altar", 1000, 100, 100000, "Starlight a Luminous Crafting Table can hold");
        tableRate = c
            .get(
                "sorcery.altar",
                "tableRate",
                1.0,
                "Starlight a Luminous Crafting Table gathers per tick at the best spot on a clear, full-moon midnight")
            .getDouble();

        altarBuffer = c.getInt(
            "altarBuffer",
            "sorcery.altar",
            4000,
            100,
            1000000,
            "Starlight a Starlight Crafting Altar can hold");
        altarRate = c
            .get(
                "sorcery.altar",
                "altarRate",
                2.0,
                "A Starlight Crafting Altar gathers this many times what the sky gives")
            .getDouble();
        euPerStarlight = c.get(
            "sorcery.generator",
            "euPerStarlight",
            64.0,
            "EU per starlight in the Starlight Generator. Keep it between Valier Embers' Starfire Hearth (32) and Ember Prism (128), or ember and starlight make free power")
            .getDouble();
        generatorRate = c
            .get(
                "sorcery.generator",
                "gatherRate",
                2.0,
                "A Starlight Generator gathers this many times what a Luminous Crafting Table does")
            .getDouble();
        generatorBuffer = c
            .getInt("buffer", "sorcery.generator", 2000, 100, 1000000, "Starlight a Starlight Generator can bank");
        worldGen = c.getBoolean(
            "worldGen",
            "sorcery.worldgen",
            true,
            "Generate Rock Crystal and Aquamarine ores in new chunks");
        genDims = ints(
            c.get(
                "sorcery.worldgen",
                "dimensions",
                new int[] { 0, -1, 1 },
                "Dimensions that get ores (new chunks, and old ones where the Valier Magic core retro-generates). Personal Space dimensions are always skipped")
                .getIntList());
        crystalChance = c.getInt(
            "crystalChance",
            "sorcery.worldgen",
            16,
            0,
            10000,
            "One chunk in this many gets a Rock Crystal ore (0 = none)");
        crystalMinY = c.getInt("crystalMinY", "sorcery.worldgen", 2, 1, 255, "Lowest Rock Crystal ore");
        crystalMaxY = c.getInt("crystalMaxY", "sorcery.worldgen", 8, 1, 255, "Highest Rock Crystal ore");
        crystalHosts = c.getStringList(
            "crystalHosts",
            "sorcery.worldgen",
            crystalHosts,
            "Blocks Rock Crystal ore may replace (registry name, or name:meta). It is only placed where all six neighbours are natural stone, ore or bedrock");
        net.minecraftforge.common.config.Property hv = c.get(
            "sorcery.worldgen",
            "crystalHostsVersion",
            1,
            "Which built-in host list this file has taken in (new built-in hosts are added to crystalHosts once); leave it alone");
        if (hv.getInt() < HOSTS_VERSION) {
            java.util.List<String> list = new java.util.ArrayList<>(java.util.Arrays.asList(crystalHosts));
            for (String h : HOSTS_ADDED) if (!list.contains(h)) list.add(h);
            crystalHosts = list.toArray(new String[0]);
            c.getCategory("sorcery.worldgen")
                .get("crystalHosts")
                .set(crystalHosts);
            hv.set(HOSTS_VERSION);
        }
        aquamarineTries = c.getInt(
            "aquamarineTries",
            "sorcery.worldgen",
            12,
            0,
            1000,
            "Tries per chunk for Aquamarine sand ore next to water (0 = none)");
        aquamarineMinY = c.getInt("aquamarineMinY", "sorcery.worldgen", 48, 1, 255, "Lowest Aquamarine sand ore");
        aquamarineMaxY = c.getInt("aquamarineMaxY", "sorcery.worldgen", 66, 1, 255, "Highest Aquamarine sand ore");
        maxInhabitedTicks = c.getInt(
            "maxInhabitedTicks",
            "sorcery.worldgen",
            12000,
            0,
            Integer.MAX_VALUE,
            "Surface ores (Aquamarine) skip chunks players have spent more than this many ticks in, and claimed chunks");
        wandRadius = c.getInt(
            "wandRadius",
            "sorcery.wand",
            24,
            4,
            64,
            "How far (blocks, sideways) a held Resonating Wand finds Rock Crystal ores");
    }

    private static Set<Integer> ints(int[] list) {
        Set<Integer> out = new HashSet<>();
        for (int i : list) out.add(i);
        return out;
    }
}
