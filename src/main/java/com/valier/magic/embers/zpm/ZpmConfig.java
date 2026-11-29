package com.valier.magic.embers.zpm;

import net.minecraftforge.common.config.Configuration;

/** The ZPM age's settings: config category {@code embers.zpm} of valiermagic.cfg. */
public final class ZpmConfig {

    private ZpmConfig() {}

    // Ember Infusion Matrix
    public static double matrixCapacity = 128000, matrixEmber = 800;
    public static int matrixTime = 300, matrixParallel = 4, matrixMaxLevel = 8;

    // starlit parts in the Astral Forge (its store holds 32000 ember and 1600 starlight)
    public static double starlitEmber = 16000, starlitStarlight = 800;
    public static int starlitTicks = 400;

    // naquadah runes
    public static double stormEmber = 25, stormMaxDamage = 10, stormMaxRadius = 6, stillwaterSink = 0.04;
    public static int stormCooldown = 10;

    // Nova alloy's trait
    public static double novaEmber = 5, novaMining = 0.5, novaDamage = 0.35;

    public static void load(Configuration c) {
        String k = "embers.zpm";
        c.setCategoryComment(
            k,
            "Valier Embers, ZPM age: the Ember Infusion Matrix, starlit parts, naquadah runes, the ember core and Nova alloy tools.");
        matrixCapacity = c.get(k, "matrixCapacity", matrixCapacity, "Ember the Ember Infusion Matrix holds.")
            .getDouble();
        matrixEmber = c.get(
            k,
            "matrixEmber",
            matrixEmber,
            "Ember per item infused with a level-1 trait (x1.6 per level above 1: a level-8 trait costs about 21,500).")
            .getDouble();
        matrixTime = c.getInt("matrixTicks", k, matrixTime, 1, 72000, "Ticks per infusion (all items of one batch).");
        matrixParallel = c
            .getInt("matrixParallel", k, matrixParallel, 1, 16, "Items one catalyst infuses at once (a batch).");
        matrixMaxLevel = c.getInt(
            "matrixMaxLevel",
            k,
            matrixMaxLevel,
            1,
            14,
            "Highest trait level the Matrix gives (level L acts as a grade-I socketable of tier L - 1; 8 = ZPM).");
        starlitEmber = c.get(k, "starlitEmber", starlitEmber, "Ember per starlit part recipe in the Astral Forge.")
            .getDouble();
        starlitStarlight = c
            .get(
                k,
                "starlitStarlight",
                starlitStarlight,
                "Starlight per starlit part recipe (x2 without liquid starlight).")
            .getDouble();
        starlitTicks = c.getInt("starlitTicks", k, starlitTicks, 1, 72000, "Ticks per starlit part recipe.");
        stormEmber = c.get(k, "stormEmber", stormEmber, "Ember (from Mantle Jars) per Rune of Storm arc.")
            .getDouble();
        stormMaxDamage = c.get(k, "stormMaxDamage", stormMaxDamage, "Most damage one arc deals.")
            .getDouble();
        stormMaxRadius = c.get(k, "stormMaxRadius", stormMaxRadius, "Farthest an arc reaches from the creature hit.")
            .getDouble();
        stormCooldown = c.getInt("stormCooldown", k, stormCooldown, 1, 1200, "Ticks between arcs.");
        stillwaterSink = c
            .get(
                k,
                "stillwaterSink",
                stillwaterSink,
                "Fastest you sink in water with a Rune of Stillwater (blocks a tick; sneak to sink freely).")
            .getDouble();
        novaEmber = c.get(k, "novaEmber", novaEmber, "Ember (from Mantle Jars) per block or hit with the Nova trait.")
            .getDouble();
        novaMining = c.get(k, "novaMining", novaMining, "Most extra mining speed from the Nova trait (0.5 = +50%).")
            .getDouble();
        novaDamage = c.get(k, "novaDamage", novaDamage, "Most extra damage from the Nova trait (0.35 = +35%).")
            .getDouble();
    }
}
