package com.valier.magic.embers.umv;

import net.minecraftforge.common.config.Configuration;

/**
 * The UMV age's settings: config category {@code embers.umv} of valiermagic.cfg. UMV is GT tier 12, so a socketable's
 * power is about 1.6^12 = 281 times a Steam one's (x grade and host): every effect below is capped well before that.
 */
public final class UmvConfig {

    private UmvConfig() {}

    // Rift Bore: ember from the void between dimensions, at any height in any dimension, for EU or a catalyst
    public static int riftDigTicks = 20, riftCellEvery = 4, riftAmps = 4, catalystDigs = 256;
    public static double riftEmberPerDig = 10_485_760, riftEuPerEmber = 7, riftBuffer = 41_943_040,
        riftPush = 1_048_576, voidCellEmber = 16_000;

    // per-power steps: a grade-I UMV socketable (power about 281 and up) reaches every cap; lower tiers get a share
    // spacetime runes
    public static double beforePerPower = 0.002, beforeCap = 0.6, afterPerPower = 0.001, afterCap = 0.3;
    public static int beforeSeconds = 5, beforeCooldown = 2400, afterDelay = 10;

    // the four spacetime sets and the fifth bonus they wake together
    public static double hindsightPerPower = 0.001, hindsightCap = 0.25, foresightPerPower = 0.001, foresightCap = 0.3,
        intervalEmber = 64, continuumFireCut = 0.5, worldlineCut = 0.15;
    public static int hindsightDelay = 40, intervalSpeed = 1, intervalHaste = 1, worldlineRegen = 0;

    // forged tools: SpaceTime Astralite's trait
    public static double starbornPerPower = 0.002, starbornCap = 0.6, starbornDayShare = 0.5;
    public static int starbornLevel = 13;

    public static void load(Configuration c) {
        String k = "embers.umv";
        c.setCategoryComment(
            k,
            "Valier Embers, UMV age: the Rift Bore, the spacetime runes (Before, After), socket tier XIII, the Spacetime armour and its set of sets, SpaceTime Astralite forged parts (starborn).");
        riftDigTicks = c.getInt("riftDigTicks", k, riftDigTicks, 1, 1200, "Ticks between two digs of a Rift Bore.");
        riftEmberPerDig = c.get(k, "riftEmberPerDig", riftEmberPerDig, "Ember one dig brings out of the rift.")
            .getDouble();
        riftEuPerEmber = c.get(
            k,
            "riftEuPerEmber",
            riftEuPerEmber,
            "EU a dig costs for each ember it brings (keep above the Ember Turbine's EU per ember, so ember never pays its EU back).")
            .getDouble();
        riftBuffer = c.get(k, "riftBuffer", riftBuffer, "Ember a Rift Bore holds before it stops digging.")
            .getDouble();
        riftPush = c.get(k, "riftPush", riftPush, "Most ember a tick it pushes into the ember stores beside it.")
            .getDouble();
        riftCellEvery = c
            .getInt("riftCellEvery", k, riftCellEvery, 1, 10000, "Digs for each Void Ember Cell it condenses.");
        riftAmps = c.getInt("riftAmps", k, riftAmps, 1, 64, "Most amps a tick a Rift Bore takes (any voltage).");
        catalystDigs = c
            .getInt("catalystDigs", k, catalystDigs, 1, 100000, "Digs one Spacetime Catalyst pays for instead of EU.");
        voidCellEmber = c
            .get(
                k,
                "voidCellEmber",
                voidCellEmber,
                "Ember a Void Ember Cell gives in an Ember Activator or Dawn Reactor.")
            .getDouble();
        beforePerPower = c
            .get(k, "beforePerPower", beforePerPower, "Rune of Before: share of full health a point of power restores.")
            .getDouble();
        beforeCap = c
            .get(
                k,
                "beforeCap",
                beforeCap,
                "Most share of full health a rewind gives back (it never gives more than you had then).")
            .getDouble();
        beforeSeconds = c
            .getInt("beforeSeconds", k, beforeSeconds, 1, 30, "How many seconds back the Rune of Before reaches.");
        beforeCooldown = c.getInt("beforeCooldown", k, beforeCooldown, 20, 72000, "Ticks between two rewinds.");
        afterPerPower = c
            .get(k, "afterPerPower", afterPerPower, "Rune of After: share of a blow a point of power echoes.")
            .getDouble();
        afterCap = c.get(k, "afterCap", afterCap, "Most share of a blow that lands again.")
            .getDouble();
        afterDelay = c.getInt("afterDelay", k, afterDelay, 1, 100, "Ticks before the echo lands.");
        hindsightCap = c
            .get(k, "hindsightCap", hindsightCap, "Hindsight set: most share of a blow taken that is undone later.")
            .getDouble();
        hindsightDelay = c.getInt("hindsightDelay", k, hindsightDelay, 1, 200, "Ticks before Hindsight heals.");
        foresightCap = c
            .get(k, "foresightCap", foresightCap, "Foresight set: most share of a blow the attacker takes back.")
            .getDouble();
        intervalSpeed = c.getInt("intervalSpeed", k, intervalSpeed, 0, 3, "Interval set: Speed level (0 = I).");
        intervalHaste = c.getInt("intervalHaste", k, intervalHaste, 0, 3, "Interval set: Haste level (0 = I).");
        intervalEmber = c
            .get(k, "intervalEmber", intervalEmber, "Interval set: ember a second it takes from carried ember items.")
            .getDouble();
        continuumFireCut = c
            .get(k, "continuumFireCut", continuumFireCut, "Continuum set: share of fire and lava damage taken away.")
            .getDouble();
        worldlineCut = c
            .get(
                k,
                "worldlineCut",
                worldlineCut,
                "Worldline (all four Spacetime sets worn at once): share of every blow taken away.")
            .getDouble();
        worldlineRegen = c.getInt("worldlineRegen", k, worldlineRegen, 0, 2, "Worldline: Regeneration level (0 = I).");
        starbornCap = c
            .get(
                k,
                "starbornCap",
                starbornCap,
                "Starborn trait: most extra mining speed (open night sky, or no sky at all; by day a share).")
            .getDouble();
        starbornDayShare = c
            .get(k, "starbornDayShare", starbornDayShare, "Starborn trait: share of the bonus under an open day sky.")
            .getDouble();
        starbornLevel = c.getInt("starbornLevel", k, starbornLevel, 1, 14, "Trait level of SpaceTime Astralite parts.");
    }

    /** EU one dig costs. */
    public static long euPerDig() {
        return (long) Math.ceil(riftEmberPerDig * riftEuPerEmber);
    }
}
