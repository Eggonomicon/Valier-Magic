package com.valier.magic.sorcery.confluence;

import net.minecraftforge.common.config.Configuration;

/**
 * Settings for Sorcery's side of the Confluence Circles (1.1): the sky rites and the summoned bosses. In
 * {@code valiermagic.cfg}, categories {@code sorcery.confluence_sky} and {@code sorcery.confluence_bosses}.
 */
public final class ConfluenceConfig {

    private ConfluenceConfig() {}

    // ---- sky rites
    public static boolean weatherRites = true, timeRites = true;
    public static int weatherCooldownMin = 20, timeCooldownMin = 30;
    public static int weatherMinMin = 10, weatherMaxMin = 20;
    public static int skywardRadius = 32;

    // ---- bosses
    public static boolean bosses = true;
    public static int maxAlive = 4;
    public static int arenaRadius = 24, leashRadius = 32;
    public static int despawnMinutes = 10, despawnPlayerRange = 64;
    public static double healthScale = 1.0, damageScale = 1.0;
    public static int wardMinSeconds = 10, wardMaxSeconds = 20;
    public static double wardedArt = 0.2, otherArt = 1.25;

    public static void load(Configuration c) {
        String sky = "sorcery.confluence_sky";
        c.setCategoryComment(
            sky,
            "Sorcery's sky rites at Confluence Circles. Weather and time rites reach the whole dimension, so the server keeps a cooldown per dimension; ops can also turn them off at run time with /vmagic rites weather|time on|off.");
        weatherRites = c.getBoolean(
            "weatherRites",
            sky,
            true,
            "Weathercall may set a dimension's weather (an op can override this with /vmagic rites weather on|off)");
        timeRites = c.getBoolean(
            "timeRites",
            sky,
            true,
            "Dawncall and Duskcall may move a dimension's time (an op can override this with /vmagic rites time on|off)");
        weatherCooldownMin = c.getInt(
            "weatherCooldownMinutes",
            sky,
            20,
            0,
            1440,
            "Minutes after a Weathercall before the same dimension's weather can be called again");
        timeCooldownMin = c.getInt(
            "timeCooldownMinutes",
            sky,
            30,
            0,
            1440,
            "Minutes after a Dawncall or Duskcall before the same dimension's time can be moved again");
        weatherMinMin = c.getInt("weatherMinMinutes", sky, 10, 1, 120, "Shortest weather a Weathercall sets, minutes");
        weatherMaxMin = Math.max(
            weatherMinMin,
            c.getInt("weatherMaxMinutes", sky, 20, 1, 240, "Longest weather a Weathercall sets, minutes"));
        skywardRadius = c.getInt(
            "skywardRadius",
            sky,
            32,
            8,
            128,
            "Skyward: blocks from the Confluence Stone the owner's team can fly");

        String b = "sorcery.confluence_bosses";
        c.setCategoryComment(
            b,
            "The bosses called at Confluence Circles (HV to UEV). They appear only where the summoner may build (unclaimed land or the summoner's team's claims), never break or place blocks, stay in their arena and leave when no player is near.");
        bosses = c.getBoolean("enabled", b, true, "Callings may summon bosses");
        maxAlive = c.getInt("maxAlive", b, 4, 1, 64, "Most called bosses alive at once on the server");
        arenaRadius = c
            .getInt("arenaRadius", b, 24, 8, 64, "Blocks around the Confluence Stone that must be open, allowed land");
        leashRadius = c.getInt("leashRadius", b, 32, 12, 96, "A boss further than this from its stone walks back");
        despawnMinutes = c.getInt(
            "despawnMinutes",
            b,
            10,
            1,
            120,
            "A boss leaves (without a drop) after this many minutes with no player near it");
        despawnPlayerRange = c.getInt("despawnPlayerRange", b, 64, 16, 256, "What counts as near, in blocks");
        healthScale = c.get(b, "healthScale", 1.0, "Every boss's health, times this")
            .getDouble();
        damageScale = c.get(b, "damageScale", 1.0, "Every boss's damage, times this")
            .getDouble();
        wardMinSeconds = c.getInt("wardMinSeconds", b, 10, 2, 120, "Shortest time a boss keeps one art's ward");
        wardMaxSeconds = Math
            .max(wardMinSeconds, c.getInt("wardMaxSeconds", b, 20, 2, 240, "Longest time a boss keeps one art's ward"));
        wardedArt = c.get(b, "wardedArt", 0.2, "Damage of the art a boss is warded against, times this")
            .getDouble();
        otherArt = c.get(b, "otherArt", 1.25, "Damage of the other art while a boss is warded, times this")
            .getDouble();
    }
}
