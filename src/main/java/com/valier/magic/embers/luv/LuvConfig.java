package com.valier.magic.embers.luv;

import net.minecraftforge.common.config.Configuration;

/** The LuV age's settings: config category {@code embers.luv} of valiermagic.cfg. */
public final class LuvConfig {

    private LuvConfig() {}

    // Dawn Reactor: fuel's ember plus a bonus, paid for in starlight coolant
    public static double reactorCapacity = 160_000, reactorStarlight = 4000, reactorBonus = 0.25,
        reactorCoolant = 0.025, reactorRate = 320, reactorPush = 640;

    // Ember Charger and Ember Cartridge
    public static double chargerRate = 10_000, chargerCapacity = 20_000, cartridgeJars = 10;

    // Cinder Jet
    public static double jetEmber = 60, jetLift = 0.9;
    public static int jetCooldown = 20, jetBursts = 3, jetHeight = 8;

    // Inflictor Gem
    public static double inflictorMax = 0.75;

    // Rune of Phasing, Rune of Rebirth
    public static double phasingShare = 0.25;
    public static int phasingCooldown = 600, phasingMaxTicks = 60, rebirthCooldown = 12_000;

    // forged hammer and excavator
    public static int hammerRadius = 1, excavatorRadius = 2, excavatorMax = 24;
    public static double aoeHardness = 1.5;

    public static void load(Configuration c) {
        String k = "embers.luv";
        c.setCategoryComment(
            k,
            "Valier Embers, LuV age: Dawn Reactor, Ember Charger and Cartridges, LuV augments, HSS-G runes, the forged hammer and excavator.");
        reactorCapacity = c.get(k, "reactorCapacity", reactorCapacity, "Ember the Dawn Reactor holds.")
            .getDouble();
        reactorStarlight = c.get(k, "reactorStarlight", reactorStarlight, "Starlight coolant the Dawn Reactor holds.")
            .getDouble();
        reactorBonus = c
            .get(
                k,
                "reactorBonus",
                reactorBonus,
                "Extra ember on top of what the fuel gives in an Activator (0.25 = a quarter more).")
            .getDouble();
        reactorCoolant = c.get(
            k,
            "reactorCoolant",
            reactorCoolant,
            "Starlight coolant per ember of fuel (an Ember Crystal, 2400: 60). Keep the bonus worth less than a Starfire Hearth would make of it.")
            .getDouble();
        reactorRate = c.get(k, "reactorRate", reactorRate, "Most ember the Dawn Reactor makes a tick.")
            .getDouble();
        reactorPush = c
            .get(k, "reactorPush", reactorPush, "Most ember a tick it pushes into the ember stores around it.")
            .getDouble();
        chargerRate = c.get(k, "chargerRate", chargerRate, "Ember a second the Ember Charger puts into its items.")
            .getDouble();
        chargerCapacity = c.get(k, "chargerCapacity", chargerCapacity, "Ember the Ember Charger holds itself.")
            .getDouble();
        cartridgeJars = c
            .get(k, "cartridgeJars", cartridgeJars, "An Ember Cartridge holds this many Mantle Jars' worth.")
            .getDouble();
        jetEmber = c.get(k, "cinderJetEmber", jetEmber, "Ember per Cinder Jet burst (from Mantle Jars, Cartridges).")
            .getDouble();
        jetLift = c.get(k, "cinderJetLift", jetLift, "Most upward speed a burst gives.")
            .getDouble();
        jetCooldown = c.getInt("cinderJetCooldown", k, jetCooldown, 1, 1200, "Ticks between bursts.");
        jetBursts = c.getInt("cinderJetBursts", k, jetBursts, 1, 10, "Bursts before you have to land again.");
        jetHeight = c.getInt("cinderJetHeight", k, jetHeight, 1, 32, "No burst this many blocks above the ground.");
        inflictorMax = c.get(k, "inflictorMax", inflictorMax, "Most of the chosen damage the Inflictor Gem takes away.")
            .getDouble();
        phasingShare = c
            .get(
                k,
                "phasingShare",
                phasingShare,
                "A hit of this share of your health (at least 6) starts the Rune of Phasing's window.")
            .getDouble();
        phasingCooldown = c.getInt("phasingCooldown", k, phasingCooldown, 20, 72000, "Ticks between phasing windows.");
        phasingMaxTicks = c.getInt("phasingMaxTicks", k, phasingMaxTicks, 1, 200, "Longest phasing window, ticks.");
        rebirthCooldown = c
            .getInt("rebirthCooldown", k, rebirthCooldown, 1200, 720000, "Ticks between Rune of Rebirth saves.");
        hammerRadius = c.getInt("hammerRadius", k, hammerRadius, 0, 2, "Blocks around the one hit (1: 3x3).");
        excavatorRadius = c.getInt("excavatorRadius", k, excavatorRadius, 0, 3, "Blocks around the one dug (2: 5x5).");
        excavatorMax = c.getInt("excavatorMax", k, excavatorMax, 0, 48, "Most extra blocks an excavator digs a swing.");
        aoeHardness = c
            .get(k, "aoeHardness", aoeHardness, "The extra blocks are no harder than this times the one hit (plus 1).")
            .getDouble();
    }
}
