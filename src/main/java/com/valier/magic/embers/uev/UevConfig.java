package com.valier.magic.embers.uev;

import net.minecraftforge.common.config.Configuration;

/**
 * The UEV age's settings: config category {@code embers.uev} of valiermagic.cfg. UEV is GT tier 10, so a socketable's
 * power is about 1.6^10 = 110 times a Steam one's (x grade and host): every effect below is capped well before that,
 * and everything that makes a player faster costs ember from a carried jar.
 */
public final class UevConfig {

    private UevConfig() {}

    // Heart of the Forge: a capped ember source that burns Heartfire Catalysts, in a cradle of Starforged Frames
    public static double heartRate = 65_536, heartBuffer = 16_000_000, heartPush = 131_072, heartBurst = 2_621_440;
    public static int catalystTicks = 1200, heartFrames = 9;

    // the Starforged Jar
    public static double jarCapacity = 6_400_000;

    // the Confluence Crown: wakes with four hybrid sets on the other armour, for ember a second
    public static int crownSets = 4;
    public static double crownCut = 0.2, crownBoost = 0.2, crownEmber = 2000;

    // per-power steps: a grade-I UEV socketable (power about 110 x host) reaches every cap; lower tiers get a share
    // infinity runes
    public static double genesisRepairPerPower = 0.03, genesisRepairCap = 4, genesisHeatPerPower = 0.04,
        genesisHeatCap = 6, genesisEmberPerPoint = 500, genesisEmberPerHeat = 100, endingThreshold = 0.3,
        endingPerPower = 0.007, endingCap = 1.0, endingMaxExtra = 50, endingBossShare = 0.5;
    public static int genesisInterval = 5;

    // UEV augments and the Genesis Cycle set
    public static double flameShieldPerPower = 0.003, flameShieldCap = 0.4, flameShieldEmberPerPoint = 1000,
        charmPerPower = 0.004, charmCap = 0.6, cyclePerPower = 0.03, cycleHealCap = 4;
    public static int cycleCooldown = 40;

    // forged tools: Starforged Infinity's trait and the Grandhammer of the Confluence's reach
    public static double starforgedPerPower = 0.02, starforgedRestore = 5, starforgedDamagePerPower = 0.002,
        starforgedDamageCap = 0.25, reachPerPower = 0.08, grandhammerEmber = 1000;
    public static int starforgedLevel = 11, reachLevel = 11, grandhammerRing = 16;

    public static void load(Configuration c) {
        String k = "embers.uev";
        c.setCategoryComment(
            k,
            "Valier Embers, UEV age: Heart of the Forge, the Confluence Crown, socket tier XI, infinity runes (Genesis, Ending), UEV augments, Starforged Infinity forged parts and the Grandhammer of the Confluence.");
        heartRate = c
            .get(k, "heartRate", heartRate, "Ember a tick the Heart of the Forge makes while a catalyst burns.")
            .getDouble();
        heartBuffer = c.get(k, "heartBuffer", heartBuffer, "Ember the Heart holds.")
            .getDouble();
        heartPush = c.get(k, "heartPush", heartPush, "Most ember a tick it pushes into the stores beside it.")
            .getDouble();
        heartBurst = c
            .get(k, "heartBurst", heartBurst, "Ember per burst it sends to its linked target (once a second).")
            .getDouble();
        catalystTicks = c.getInt(
            "catalystTicks",
            k,
            catalystTicks,
            20,
            72000,
            "Ticks of full output one Heartfire Catalyst gives (only spent while ember is made).");
        heartFrames = c.getInt(
            "heartFrames",
            k,
            heartFrames,
            1,
            9,
            "Starforged Frames needed in the 3x3 under the Heart for it to wake.");
        jarCapacity = c.get(k, "starforgedJarCapacity", jarCapacity, "Ember a Starforged Jar holds.")
            .getDouble();
        crownSets = c.getInt(
            "crownSets",
            k,
            crownSets,
            1,
            12,
            "Hybrid sets that must be active on the other worn armour for the Confluence Crown to wake.");
        crownCut = c.get(k, "crownCut", crownCut, "Awake Crown: share of damage taken away (0.2 = 20%).")
            .getDouble();
        crownBoost = c.get(k, "crownBoost", crownBoost, "Awake Crown: extra melee damage (0.2 = +20%).")
            .getDouble();
        crownEmber = c
            .get(
                k,
                "crownEmber",
                crownEmber,
                "Ember a second the awake Crown takes from carried jars (none: it sleeps).")
            .getDouble();
        genesisRepairCap = c
            .get(k, "genesisRepairCap", genesisRepairCap, "Rune of Genesis: most durability a second it mends.")
            .getDouble();
        genesisHeatCap = c.get(k, "genesisHeatCap", genesisHeatCap, "Rune of Genesis: most heat a second it regrows.")
            .getDouble();
        genesisEmberPerPoint = c
            .get(
                k,
                "genesisEmberPerPoint",
                genesisEmberPerPoint,
                "Ember (from carried jars) a point of durability costs.")
            .getDouble();
        genesisEmberPerHeat = c
            .get(k, "genesisEmberPerHeat", genesisEmberPerHeat, "Ember (from carried jars) a point of heat costs.")
            .getDouble();
        genesisInterval = c.getInt(
            "genesisInterval",
            k,
            genesisInterval,
            1,
            60,
            "Seconds between mendings (it mends that many seconds' worth at once).");
        endingThreshold = c
            .get(
                k,
                "endingThreshold",
                endingThreshold,
                "Rune of Ending: health share below which a target is executed.")
            .getDouble();
        endingCap = c.get(k, "endingCap", endingCap, "Rune of Ending: most extra damage (1.0 = +100%).")
            .getDouble();
        endingMaxExtra = c.get(k, "endingMaxExtra", endingMaxExtra, "Rune of Ending: most extra damage in points.")
            .getDouble();
        endingBossShare = c
            .get(k, "endingBossShare", endingBossShare, "Rune of Ending: share of the bonus against bosses.")
            .getDouble();
        flameShieldCap = c
            .get(k, "flameShieldCap", flameShieldCap, "Flame Shield: most share of a blow it pays for with ember.")
            .getDouble();
        flameShieldEmberPerPoint = c
            .get(
                k,
                "flameShieldEmberPerPoint",
                flameShieldEmberPerPoint,
                "Flame Shield: ember (from carried jars) a point of damage costs.")
            .getDouble();
        charmCap = c
            .get(k, "explosionCharmCap", charmCap, "Explosion Charm: most share of blast and projectile damage cut.")
            .getDouble();
        cycleHealCap = c
            .get(k, "cycleHealCap", cycleHealCap, "Genesis Cycle set: most health a felling blow gives back.")
            .getDouble();
        cycleCooldown = c.getInt("cycleCooldown", k, cycleCooldown, 1, 1200, "Genesis Cycle set: ticks between heals.");
        starforgedRestore = c
            .get(
                k,
                "starforgedRestore",
                starforgedRestore,
                "Starforged trait: most it gives back of the speed lost in the air or under water (5 = all of it).")
            .getDouble();
        starforgedDamageCap = c
            .get(k, "starforgedDamageCap", starforgedDamageCap, "Starforged trait: most extra damage.")
            .getDouble();
        starforgedLevel = c.getInt("starforgedLevel", k, starforgedLevel, 1, 14, "Trait level of Starforged Infinity.");
        reachLevel = c.getInt("grandhammerReachLevel", k, reachLevel, 1, 14, "Trait level of the Grandhammer's reach.");
        grandhammerRing = c.getInt(
            "grandhammerRing",
            k,
            grandhammerRing,
            0,
            16,
            "Most blocks of the outer ring (5x5) the Grandhammer breaks beyond the hammer's 3x3.");
        grandhammerEmber = c
            .get(k, "grandhammerEmber", grandhammerEmber, "Ember (from carried jars) each outer-ring block costs.")
            .getDouble();
    }
}
