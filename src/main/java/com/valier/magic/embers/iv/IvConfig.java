package com.valier.magic.embers.iv;

import net.minecraftforge.common.config.Configuration;

/** The IV age's settings: config category {@code embers.iv} of valiermagic.cfg. */
public final class IvConfig {

    private IvConfig() {}

    // Ember Turbine: ember to EU at IV (8192 V), whole amps only
    public static double turbineEuPerEmber = 6, turbineCapacity = 64000;
    public static int turbineAmps = 2;
    public static final long IV_VOLTS = 8192;

    // Archaic Geysers and the Geyser Tap
    public static double geyserEmber = 1200, geyserMaxStrength = 2.0, tapCapacity = 24000, tapBurst = 2560;
    public static int geyserRegion = 6, geyserMinY = 32, geyserMaxY = 110;
    public static double geyserChance = 0.5;

    // Beam Cannon
    public static double cannonRange = 16, cannonDamage = 24, cannonEmber = 250, cannonCapacity = 8000;
    public static int cannonCooldown = 20, cannonScan = 20;
    public static final double CANNON_MAX_RANGE = 32, CANNON_MAX_DAMAGE = 64;

    // weapons
    public static double hammerEmber = 60, hammerSplash = 10, hammerKnock = 0.9, tyrfingEmber = 50,
        tyrfingPerArmour = 0.05, tyrfingMax = 2.0;
    public static int hammerMaxHits = 8, tyrfingArmour = 10;

    // runes and the astral trait
    public static int sightMobs = 16;
    public static double astralMining = 0.6, astralDamage = 0.4;

    public static void load(Configuration c) {
        String k = "embers.iv";
        c.setCategoryComment(
            k,
            "Valier Embers, IV age: Ember Turbine, Archaic Geysers and the Geyser Tap, Beam Cannon, Grandhammer and Tyrfing, tungstensteel runes, the astral trait.");
        turbineEuPerEmber = c.get(
            k,
            "turbineEuPerEmber",
            turbineEuPerEmber,
            "EU an Ember Turbine makes from one ember (the Ember Dynamo: 4; the Kindler takes 8 EU for one, so no loop gains).")
            .getDouble();
        turbineAmps = c.getInt("turbineAmps", k, turbineAmps, 1, 4, "Most amps of IV (8192 V) a turbine sends a tick.");
        turbineCapacity = c.get(k, "turbineCapacity", turbineCapacity, "Ember an Ember Turbine holds.")
            .getDouble();
        geyserEmber = c.get(
            k,
            "geyserEmber",
            geyserEmber,
            "Ember a second a Geyser Tap draws from an Archaic Geyser of strength 1 (geysers are 1 to geyserMaxStrength).")
            .getDouble();
        geyserMaxStrength = c.get(k, "geyserMaxStrength", geyserMaxStrength, "Strongest geyser (seeded per geyser).")
            .getDouble();
        tapCapacity = c.get(k, "tapCapacity", tapCapacity, "Ember a Geyser Tap holds.")
            .getDouble();
        tapBurst = c
            .get(k, "tapBurst", tapBurst, "Largest burst a Geyser Tap sends to its target (IV network: 40 x 4^3).")
            .getDouble();
        geyserRegion = c.getInt(
            "geyserRegionChunks",
            k,
            geyserRegion,
            3,
            64,
            "Archaic Geysers: one candidate chunk per region of this many chunks square, in the Nether.");
        geyserChance = c.get(k, "geyserChance", geyserChance, "Chance a region's candidate chunk gets a geyser.")
            .getDouble();
        geyserMinY = c.getInt("geyserMinY", k, geyserMinY, 1, 250, "Lowest Nether floor a geyser sits on.");
        geyserMaxY = c.getInt("geyserMaxY", k, geyserMaxY, 2, 254, "Highest Nether floor a geyser sits on.");
        cannonRange = Math.min(
            CANNON_MAX_RANGE,
            c.get(k, "beamCannonRange", cannonRange, "Blocks a Beam Cannon reaches (at most 32).")
                .getDouble());
        cannonDamage = Math.min(
            CANNON_MAX_DAMAGE,
            c.get(k, "beamCannonDamage", cannonDamage, "Damage of one Beam Cannon shot (at most 64).")
                .getDouble());
        cannonEmber = c.get(k, "beamCannonEmber", cannonEmber, "Ember per Beam Cannon shot.")
            .getDouble();
        cannonCapacity = c.get(k, "beamCannonCapacity", cannonCapacity, "Ember a Beam Cannon holds.")
            .getDouble();
        cannonCooldown = c.getInt("beamCannonCooldown", k, cannonCooldown, 5, 1200, "Ticks between shots.");
        cannonScan = c.getInt(
            "beamCannonScan",
            k,
            cannonScan,
            10,
            200,
            "Ticks between looks for a monster while there is ember and nothing to shoot.");
        hammerEmber = c.get(k, "grandhammerEmber", hammerEmber, "Ember (from Mantle Jars) per Grandhammer strike.")
            .getDouble();
        hammerSplash = c
            .get(k, "grandhammerSplash", hammerSplash, "Damage the strike does to each creature around the one hit.")
            .getDouble();
        hammerKnock = c.get(k, "grandhammerKnock", hammerKnock, "How far the strike knocks them back.")
            .getDouble();
        hammerMaxHits = c
            .getInt("grandhammerMaxHits", k, hammerMaxHits, 1, 32, "Most creatures around the target one strike hits.");
        tyrfingEmber = c.get(k, "tyrfingEmber", tyrfingEmber, "Ember (from Mantle Jars) per piercing Tyrfing hit.")
            .getDouble();
        tyrfingArmour = c.getInt(
            "tyrfingArmour",
            k,
            tyrfingArmour,
            1,
            30,
            "Armour points a creature needs before Tyrfing pierces it (full iron: 15, full diamond: 20).");
        tyrfingPerArmour = c
            .get(k, "tyrfingPerArmour", tyrfingPerArmour, "Extra damage per armour point of a pierced creature.")
            .getDouble();
        tyrfingMax = c.get(k, "tyrfingMax", tyrfingMax, "Most a piercing hit multiplies the damage by.")
            .getDouble();
        sightMobs = c
            .getInt("sightMobs", k, sightMobs, 1, 64, "Invisible monsters the Rune of Sight reveals a second.");
        astralMining = c
            .get(k, "astralMiningCap", astralMining, "Most extra mining speed of the astral trait (0.6 = +60%).")
            .getDouble();
        astralDamage = c.get(k, "astralDamageCap", astralDamage, "Most extra damage of the astral trait (0.4 = +40%).")
            .getDouble();
    }
}
