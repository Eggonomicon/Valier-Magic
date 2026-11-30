package com.valier.magic.confluence;

import net.minecraftforge.common.config.Configuration;

/**
 * Confluence Circles' settings: config category {@code confluence} of valiermagic.cfg (Sorcery's sky rites and bosses
 * keep theirs in {@code confluence_sky} and {@code confluence_bosses}). Costs follow the proposal: ember is worth 4 EU
 * and starlight 64 EU, so every cost pays 16 ember per starlight; a Working's Quintessence doubles each GT age and its
 * ember and starlight grow 4x.
 */
public final class ConfluenceConfig {

    private ConfluenceConfig() {}

    public static boolean enabled = true;
    /** "deep" (other magic mods' materials from EV up, as GTNH does) or "light" (Valier routes only). */
    public static String crossMod = "deep";
    public static int circlesPerChunk = 1;
    /** Magic damage (half-hearts) a fizzle deals to the owner's team in the ring. */
    public static float fizzleDamage = 4;

    // the stone's stores at LV; each GT age multiplies ember and starlight by 4 and Quintessence by 2
    public static double stoneEmber = 64_000, stoneStarlight = 4_000;
    public static int stoneQuintessence = 16_000;

    // Workings: Quintessence = quintBase * 2^(t-1); ember = workEmber * 4^(t-1); starlight = ember / 16
    public static int quintBase = 100;
    public static double workEmber = 1_600;
    public static int workTicks = 400;

    // the Fusion Working: 16 ember and 1 starlight per mB, a batch at a time
    public static int fusionBatch = 144, fusionTicks = 200;
    public static double fusionEmberPerMb = 16, fusionStarlightPerMb = 1;

    // Vigils' running cost per second at their own age (x4 per age above LV); starlight is ember / 16
    public static double vigilEmber = 8;

    // rite numbers
    public static int hearthwardReach = 16, eventideReach = 64, lodestarItems = 16, tempHeat = 4, callingMax = 8,
        callingEvery = 200, oreSeedEvery = 40, linkItems = 64, linkFluid = 16_000;
    public static double kindlingFactor = 1.25, sanctuaryCut = 0.2, stillnessSlow = 0.5;
    public static int earthshapeDepth = 8;

    public static boolean deep() {
        return !"light".equalsIgnoreCase(crossMod);
    }

    public static void load(Configuration c) {
        String k = "confluence";
        c.setCategoryComment(
            k,
            "Valier Magic 1.1, Confluence Circles: rings of ember and star inlays round a Confluence Stone; Quintessence, Workings, Vigils, the Confluence Hatch. Ember is worth 4 EU and starlight 64 EU, so costs pay 16 ember per starlight.");
        enabled = c.getBoolean("enabled", k, enabled, "Confluence Circles on or off (off: the stone runs no rite).");
        crossMod = c.getString(
            "crossMod",
            k,
            crossMod,
            "deep: from EV up some recipes need other magic mods' materials, as GTNH does (a missing mod falls back to the light recipe by itself). light: Valier Magic stands alone.",
            new String[] { "deep", "light" });
        circlesPerChunk = c.getInt("circlesPerChunk", k, circlesPerChunk, 1, 16, "Active circles allowed per chunk.");
        fizzleDamage = c.getFloat(
            "fizzleDamage",
            k,
            fizzleDamage,
            0,
            20,
            "Magic damage (half-hearts) a fizzling Working deals to the owner's team in the ring; a Ward focus takes it instead.");
        stoneEmber = c.get(k, "stoneEmber", stoneEmber, "Ember a stone holds at LV (x4 each GT age of its heartstone).")
            .getDouble();
        stoneStarlight = c.get(k, "stoneStarlight", stoneStarlight, "Starlight a stone holds at LV (x4 each GT age).")
            .getDouble();
        stoneQuintessence = c.getInt(
            "stoneQuintessence",
            k,
            stoneQuintessence,
            1000,
            Integer.MAX_VALUE / 4096,
            "Quintessence (mB) a stone holds at LV (x2 each GT age).");
        quintBase = c.getInt(
            "quintBase",
            k,
            quintBase,
            0,
            100_000,
            "Quintessence (mB) a Working of age t takes: quintBase x 2^(t-1) (LV = 1).");
        workEmber = c
            .get(k, "workEmber", workEmber, "Ember an LV Working takes (x4 each GT age; starlight is ember / 16).")
            .getDouble();
        workTicks = c.getInt("workTicks", k, workTicks, 20, 72_000, "Ticks a Working runs.");
        fusionBatch = c.getInt(
            "fusionBatch",
            k,
            fusionBatch,
            1,
            1_000_000,
            "Quintessence (mB) one Fusion batch makes at LV (x2 each GT age of the heartstone).");
        fusionTicks = c.getInt("fusionTicks", k, fusionTicks, 20, 72_000, "Ticks one Fusion batch takes.");
        fusionEmberPerMb = c.get(k, "fusionEmberPerMb", fusionEmberPerMb, "Ember per mB of Quintessence.")
            .getDouble();
        fusionStarlightPerMb = c
            .get(k, "fusionStarlightPerMb", fusionStarlightPerMb, "Starlight per mB of Quintessence.")
            .getDouble();
        vigilEmber = c
            .get(
                k,
                "vigilEmber",
                vigilEmber,
                "Ember a second an LV Vigil costs (x4 each GT age of the rite; starlight is ember / 16).")
            .getDouble();
        hearthwardReach = c.getInt("hearthwardReach", k, hearthwardReach, 4, 64, "Hearthward's reach at its own age.");
        eventideReach = c.getInt("eventideReach", k, eventideReach, 4, 64, "Eventide Watch's reach.");
        lodestarItems = c.getInt("lodestarItems", k, lodestarItems, 1, 64, "Item stacks Lodestar pulls in a second.");
        tempHeat = c.getInt("temperingHeat", k, tempHeat, 1, 1000, "Heat a second Tempering gives each socket host.");
        callingMax = c.getInt(
            "callingMax",
            k,
            callingMax,
            1,
            32,
            "The mob Calling stops while this many of its kind are within reach.");
        callingEvery = c.getInt("callingEvery", k, callingEvery, 20, 12_000, "Ticks between the mob Calling's spawns.");
        oreSeedEvery = c.getInt(
            "oreSeedEvery",
            k,
            oreSeedEvery,
            20,
            12_000,
            "Ticks between Ore Seeding's ore blocks at UV (it never beats a GT void miner of the age).");
        linkItems = c.getInt("linkItems", k, linkItems, 1, 4096, "Items Confluence Link carries a second.");
        linkFluid = c.getInt("linkFluid", k, linkFluid, 1, 1_000_000, "mB Confluence Link carries a second.");
        kindlingFactor = c.get(
            k,
            "kindlingFactor",
            kindlingFactor,
            "Speed Kindling gives Valier Magic machines within reach: Embers machines that take accelerators and Sorcery's crafting machines (never GT machines or generators).")
            .getDouble();
        sanctuaryCut = c.get(k, "sanctuaryCut", sanctuaryCut, "Damage share Sanctuary takes off the team.")
            .getDouble();
        stillnessSlow = c.get(k, "stillnessSlow", stillnessSlow, "Speed monsters keep under Stillness.")
            .getDouble();
        earthshapeDepth = c
            .getInt("earthshapeDepth", k, earthshapeDepth, 1, 32, "How deep Earthshaping fills below the stone.");
    }
}
