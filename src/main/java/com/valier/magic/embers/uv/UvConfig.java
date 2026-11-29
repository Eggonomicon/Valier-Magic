package com.valier.magic.embers.uv;

import net.minecraftforge.common.config.Configuration;

/** The UV age's settings: config category {@code embers.uv} of valiermagic.cfg. */
public final class UvConfig {

    private UvConfig() {}

    // Starfire Reactor: ember and starlight fused into EU at UV (524,288 V)
    public static int reactorAmps = 2;
    /** Share of each EU paid in ember (the rest in starlight), and how well the fusion works (at most 1). */
    public static double reactorEmberShare = 0.5, reactorEfficiency = 0.9;
    /** Containment upkeep for every tick it sends power. */
    public static double reactorUpkeepEmber = 2048, reactorUpkeepStarlight = 128;
    public static double reactorEmberCapacity = 8_000_000, reactorStarlightCapacity = 500_000;

    // Ember Charger Mk II and the Grand Cartridge
    public static double chargerCapacity = 2_000_000, chargerRate = 40_000, cartridgeCapacity = 400_000;
    public static int chargerRange = 4;

    // neutronium runes
    public static double eclipseDamageStep = 0.008, eclipseDamageCap = 0.5, eclipseSpeedEmber = 20;
    public static int nadirCooldown = 6000;

    // nightfall (Eventide forged parts)
    public static double nightfallStep = 0.0008, nightfallStackCap = 0.05;
    public static int nightfallMaxStacks = 10, nightfallDecaySeconds = 60, nightfallLevel = 9;

    // cosmic sets
    public static double cosmicEmber = 40, umbralCap = 0.4, horizonCap = 0.3, forgeCap = 0.5, strideFallCut = 0.5;

    public static void load(Configuration c) {
        String k = "embers.uv";
        c.setCategoryComment(
            k,
            "Valier Embers, UV age: Starfire Reactor, Ember Charger Mk II and Grand Cartridge, neutronium runes, cosmic sets and the Eventide nightfall trait.");
        reactorAmps = c.getInt(
            "reactorAmps",
            k,
            reactorAmps,
            1,
            16,
            "Most amps a tick the Starfire Reactor sends at UV (524,288 V), out of its top and bottom.");
        reactorEmberShare = clamp(
            c.get(k, "reactorEmberShare", reactorEmberShare, "Share of each EU paid in ember (the rest in starlight).")
                .getDouble(),
            0.05,
            0.95);
        reactorEfficiency = clamp(
            c.get(
                k,
                "reactorEfficiency",
                reactorEfficiency,
                "1 = each energy at the Ember Dynamo's and the Starlight Generator's own rate; never above 1, so the reactor is never cheaper than those two routes together.")
                .getDouble(),
            0.1,
            1.0);
        reactorUpkeepEmber = Math.max(
            0,
            c.get(k, "reactorUpkeepEmber", reactorUpkeepEmber, "Ember the containment burns each tick it sends power.")
                .getDouble());
        reactorUpkeepStarlight = Math.max(
            0,
            c.get(
                k,
                "reactorUpkeepStarlight",
                reactorUpkeepStarlight,
                "Starlight the containment burns each tick it sends power.")
                .getDouble());
        reactorEmberCapacity = c.get(k, "reactorEmberCapacity", reactorEmberCapacity, "")
            .getDouble();
        reactorStarlightCapacity = c.get(k, "reactorStarlightCapacity", reactorStarlightCapacity, "")
            .getDouble();
        chargerCapacity = c.get(k, "chargerMk2Capacity", chargerCapacity, "Ember the Ember Charger Mk II holds.")
            .getDouble();
        chargerRate = c
            .get(
                k,
                "chargerMk2Rate",
                chargerRate,
                "Most ember a second the Ember Charger Mk II gives, shared by everything it charges.")
            .getDouble();
        chargerRange = c.getInt("chargerMk2Range", k, chargerRange, 1, 8, "Blocks a player may stand from it.");
        cartridgeCapacity = c.get(k, "grandCartridgeCapacity", cartridgeCapacity, "Ember a Grand Cartridge holds.")
            .getDouble();
        eclipseDamageStep = c
            .get(
                k,
                "eclipseDamageStep",
                eclipseDamageStep,
                "Rune of Eclipse: extra damage at night per point of power.")
            .getDouble();
        eclipseDamageCap = c.get(k, "eclipseDamageCap", eclipseDamageCap, "Rune of Eclipse: most extra damage.")
            .getDouble();
        eclipseSpeedEmber = c
            .get(k, "eclipseSpeedEmber", eclipseSpeedEmber, "Rune of Eclipse: ember a second for its speed at night.")
            .getDouble();
        nadirCooldown = c.getInt(
            "nadirCooldown",
            k,
            nadirCooldown,
            20,
            720000,
            "Rune of Nadir: ticks between two rescues from the void.");
        nightfallStep = c
            .get(k, "nightfallStep", nightfallStep, "Nightfall: extra damage per stack per point of trait power.")
            .getDouble();
        nightfallStackCap = c.get(k, "nightfallStackCap", nightfallStackCap, "Nightfall: most extra damage a stack.")
            .getDouble();
        nightfallMaxStacks = c.getInt(
            "nightfallMaxStacks",
            k,
            nightfallMaxStacks,
            1,
            100,
            "Nightfall: most stacks (one a kill at night).");
        nightfallDecaySeconds = c.getInt(
            "nightfallDecaySeconds",
            k,
            nightfallDecaySeconds,
            1,
            3600,
            "Nightfall: seconds of daylight (tool in hand) that take a stack away.");
        nightfallLevel = c.getInt(
            "nightfallLevel",
            k,
            nightfallLevel,
            1,
            15,
            "Trait level of Eventide parts (a grade-I socketable of tier level - 1).");
        cosmicEmber = c.get(k, "cosmicEmber", cosmicEmber, "Ember a cosmic set takes from your jars a second or a use.")
            .getDouble();
        umbralCap = c.get(k, "umbralHuntCap", umbralCap, "Umbral Hunt: most extra damage.")
            .getDouble();
        horizonCap = c.get(k, "eventHorizonCap", horizonCap, "Event Horizon: most damage turned aside.")
            .getDouble();
        forgeCap = c.get(k, "stellarForgeCap", forgeCap, "Stellar Forge: most extra mining speed.")
            .getDouble();
        strideFallCut = c.get(k, "starstrideFallCut", strideFallCut, "Starstride: share of fall damage taken off.")
            .getDouble();
    }

    static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }
}
