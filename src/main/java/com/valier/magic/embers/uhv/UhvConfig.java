package com.valier.magic.embers.uhv;

import net.minecraftforge.common.config.Configuration;

import com.valier.magic.socket.SocketCooldowns;

/**
 * The UHV age's settings: config category {@code embers.uhv} of valiermagic.cfg. UHV is GT tier 9, so a socketable's
 * power is about 1.6^9 = 69 times a Steam one's (x grade and host): every effect below is capped well before that.
 */
public final class UhvConfig {

    private UhvConfig() {}

    // Ember Singularity: one store of a billion ember, with a capped throughput each way
    public static double singularityCapacity = 1e9, singularityRate = 1_310_720, singularityBurst = 655_360;
    public static int singularityCells = 16;

    // Dawn Reactor Mk II: Wildfire Cores and Ember Crystal Clusters burnt for ember, cooled with starlight
    public static double reactorBuffer = 4_000_000, reactorStarlight = 20_000, coreEmber = 655_360, coreRate = 16_384,
        clusterEmber = 163_840, clusterRate = 8_192, emberPerStarlight = 256, reactorPush = 32_768;

    // per-power steps: a grade-I UHV socketable (power about 69 and up) reaches every cap; lower tiers get a share
    // cosmic runes
    public static double aeonPerPower = 0.008, aeonMin = 0.5, hollowPerPower = 0.008, hollowCap = 0.5,
        hollowMaxMult = 2.0;

    // constellation sets
    public static double supernovaPerPower = 0.008, supernovaCap = 0.5, supernovaSplash = 0.3, horizonPerPower = 0.005,
        horizonCap = 0.3, meridianPerPower = 0.008, meridianCap = 0.5, auroraFallCut = 0.5;
    public static int supernovaTargets = 6, supernovaCooldown = 40, horizonSlowTicks = 60, auroraSpeed = 1,
        auroraJump = 1;

    // forged tools: Cosmic Sunsteel's trait and the starlight core
    public static double cosmicPerPower = 0.008, cosmicMiningCap = 0.5, cosmicDamageCap = 0.3, coreCapacity = 4000,
        coreDrainBlock = 2, coreDrainHit = 6, corePerPower = 0.005, coreSpeedCap = 0.3, coreDamageCap = 0.3;
    public static int coreLevel = 10;

    public static void load(Configuration c) {
        String k = "embers.uhv";
        c.setCategoryComment(
            k,
            "Valier Embers, UHV age: Ember Singularity, Dawn Reactor Mk II, cosmic runes (Aeon, Hollow), constellation sets, socket tier X, Cosmic Sunsteel forged parts and the starlight core.");
        singularityCapacity = c.get(k, "singularityCapacity", singularityCapacity, "Ember an Ember Singularity holds.")
            .getDouble();
        singularityRate = c
            .get(
                k,
                "singularityRate",
                singularityRate,
                "Most ember a second that goes into a Singularity, and the most that comes out (each way).")
            .getDouble();
        singularityBurst = c
            .get(
                k,
                "singularityBurst",
                singularityBurst,
                "Ember per burst a powered Singularity sends to its linked target (once a second).")
            .getDouble();
        singularityCells = c
            .getInt("singularityCells", k, singularityCells, 1, 64, "Crystal Cells compressed into one Singularity.");
        reactorBuffer = c.get(k, "reactorBuffer", reactorBuffer, "Ember a Dawn Reactor Mk II holds.")
            .getDouble();
        reactorStarlight = c.get(k, "reactorStarlight", reactorStarlight, "Starlight (coolant) it holds.")
            .getDouble();
        coreEmber = c.get(k, "wildfireCoreEmber", coreEmber, "Ember from one Wildfire Core.")
            .getDouble();
        coreRate = c.get(k, "wildfireCoreRate", coreRate, "Ember a tick while a Wildfire Core burns.")
            .getDouble();
        clusterEmber = c
            .get(k, "clusterEmber", clusterEmber, "Ember from a fresh Ember Crystal Cluster (less if worn).")
            .getDouble();
        clusterRate = c.get(k, "clusterRate", clusterRate, "Ember a tick while a cluster burns.")
            .getDouble();
        emberPerStarlight = c
            .get(k, "emberPerStarlight", emberPerStarlight, "Ember made for each starlight of coolant it burns.")
            .getDouble();
        reactorPush = c.get(k, "reactorPush", reactorPush, "Most ember a tick it pushes into the stores beside it.")
            .getDouble();
        aeonPerPower = c
            .get(
                k,
                "aeonPerPower",
                aeonPerPower,
                "Rune of Aeon: share a point of power takes off the host's cooldowns.")
            .getDouble();
        aeonMin = c
            .get(
                k,
                "aeonMin",
                aeonMin,
                "Least share of a cooldown that is left, however many Runes of Aeon (0.5 = half).")
            .getDouble();
        hollowPerPower = c
            .get(k, "hollowPerPower", hollowPerPower, "Rune of Hollow: share of armour and absorption a point ignores.")
            .getDouble();
        hollowCap = c.get(k, "hollowCap", hollowCap, "Most share of armour and absorption it ignores.")
            .getDouble();
        hollowMaxMult = c.get(k, "hollowMaxMult", hollowMaxMult, "Most it multiplies a blow by to get through.")
            .getDouble();
        supernovaCap = c.get(k, "supernovaCap", supernovaCap, "Supernova set: most extra damage (0.5 = +50%).")
            .getDouble();
        supernovaSplash = c
            .get(k, "supernovaSplash", supernovaSplash, "Share of the blow its burst deals to monsters around.")
            .getDouble();
        supernovaTargets = c.getInt("supernovaTargets", k, supernovaTargets, 0, 32, "Most monsters a burst hits.");
        supernovaCooldown = c.getInt("supernovaCooldown", k, supernovaCooldown, 1, 1200, "Ticks between bursts.");
        horizonCap = c.get(k, "eventHorizonCap", horizonCap, "Event Horizon set: most damage taken away (0.3 = 30%).")
            .getDouble();
        horizonSlowTicks = c
            .getInt("eventHorizonSlowTicks", k, horizonSlowTicks, 0, 600, "Ticks an attacker is slowed.");
        meridianCap = c.get(k, "meridianCap", meridianCap, "Meridian set: most extra mining speed.")
            .getDouble();
        auroraSpeed = c.getInt("auroraSpeed", k, auroraSpeed, 0, 3, "Aurora set: Speed level (0 = I).");
        auroraJump = c.getInt("auroraJump", k, auroraJump, 0, 3, "Aurora set: Jump Boost level (0 = I).");
        auroraFallCut = c.get(k, "auroraFallCut", auroraFallCut, "Aurora set: share of fall damage taken away.")
            .getDouble();
        cosmicMiningCap = c
            .get(k, "cosmicMiningCap", cosmicMiningCap, "Cosmic trait: most extra mining speed under an open sky.")
            .getDouble();
        cosmicDamageCap = c
            .get(k, "cosmicDamageCap", cosmicDamageCap, "Cosmic trait: most extra damage under an open sky.")
            .getDouble();
        coreCapacity = c.get(k, "starlightCoreCapacity", coreCapacity, "Starlight a starlight core holds.")
            .getDouble();
        coreDrainBlock = c.get(k, "starlightCoreDrainBlock", coreDrainBlock, "Starlight a block broken takes.")
            .getDouble();
        coreDrainHit = c.get(k, "starlightCoreDrainHit", coreDrainHit, "Starlight a strengthened hit takes.")
            .getDouble();
        coreSpeedCap = c.get(k, "starlightCoreSpeedCap", coreSpeedCap, "Most extra mining speed while charged.")
            .getDouble();
        coreDamageCap = c.get(k, "starlightCoreDamageCap", coreDamageCap, "Most extra damage while charged.")
            .getDouble();
        coreLevel = c.getInt("starlightCoreLevel", k, coreLevel, 1, 14, "Trait level of the starlight core.");
        SocketCooldowns.minFactor = Math.max(0.05, Math.min(1, aeonMin));
    }
}
