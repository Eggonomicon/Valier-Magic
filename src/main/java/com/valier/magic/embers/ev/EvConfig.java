package com.valier.magic.embers.ev;

import net.minecraftforge.common.config.Configuration;

/** The EV age's settings: config category {@code embers.ev} of valiermagic.cfg. */
public final class EvConfig {

    private EvConfig() {}

    // Crystal Cell: a growing ember store
    public static double cellBase = 1_000_000, cellPerCrystal = 20_000;
    public static int cellMaxCrystals = 50;

    // Ember Injector: Ember Crystals from a cluster with ember
    public static double injectorCapacity = 16000, injectorEmber = 6000;
    public static int injectorTime = 400, clusterUses = 8;

    // Exchange Tablet
    public static double tabletCapacity = 32000;
    public static int tabletTime = 200, tabletRadius = 3;

    // Wildfire Core in the Activator (its top holds 16000)
    public static double wildfireEmber = 14000;

    // accelerators
    public static double combustionSpeed = 1.5, catalyticSpeed = 1.5, accelCap = 2.0, combustionFuelDivisor = 4;
    public static int ashPerBurn = 3200;

    // weapons
    public static double rayEmber = 40, rayDamage = 10, rayRange = 24, staffEmber = 150, staffDamage = 8,
        staffRadius = 3, staffRange = 20;
    public static int rayCooldown = 10, staffCooldown = 30, staffCharge = 20;

    // augments and runes
    public static double focalEmber = 30, scalesMax = 12, apparatusMax = 1.0;
    public static int insigniaMobs = 8, flightCooldown = 60;

    public static void load(Configuration c) {
        String k = "embers.ev";
        c.setCategoryComment(
            k,
            "Valier Embers, EV age: Crystal Cell, Ember Injector, Exchange Tablet, accelerators, Ashen gear, weapons, EV augments and titanium runes.");
        cellBase = c.get(k, "crystalCellBase", cellBase, "Ember a fresh Crystal Cell holds.")
            .getDouble();
        cellPerCrystal = c.get(k, "crystalCellPerCrystal", cellPerCrystal, "Capacity each Ember Crystal fed adds.")
            .getDouble();
        cellMaxCrystals = c.getInt("crystalCellMaxCrystals", k, cellMaxCrystals, 0, 100000, "Crystals a cell takes.");
        injectorCapacity = c.get(k, "injectorCapacity", injectorCapacity, "")
            .getDouble();
        injectorEmber = c
            .get(k, "injectorEmber", injectorEmber, "Ember per Ember Crystal grown (an Activator burns one for 2400).")
            .getDouble();
        injectorTime = c.getInt("injectorTicks", k, injectorTime, 1, 72000, "Ticks per Ember Crystal grown.");
        clusterUses = c.getInt("clusterUses", k, clusterUses, 1, 1000, "Crystals one Ember Crystal Cluster grows.");
        tabletCapacity = c.get(k, "tabletCapacity", tabletCapacity, "")
            .getDouble();
        tabletTime = c.getInt("tabletTicks", k, tabletTime, 1, 72000, "Ticks per transmutation.");
        tabletRadius = c.getInt("tabletRadius", k, tabletRadius, 1, 5, "Pedestals count this far around the tablet.");
        wildfireEmber = c
            .get(
                k,
                "wildfireEmber",
                wildfireEmber,
                "Ember from a Wildfire Core in the Activator (its top holds 16000).")
            .getDouble();
        combustionSpeed = c.get(k, "combustionSpeed", combustionSpeed, "Speed factor of a burning Combustion Chamber.")
            .getDouble();
        catalyticSpeed = c.get(k, "catalyticSpeed", catalyticSpeed, "Speed factor of a fed Catalytic Plug.")
            .getDouble();
        accelCap = c.get(k, "acceleratorCap", accelCap, "Most speed all accelerators on one machine give together.")
            .getDouble();
        combustionFuelDivisor = c
            .get(
                k,
                "combustionFuelDivisor",
                combustionFuelDivisor,
                "A fuel's furnace burn time over this = machine ticks it speeds up (coal: 400).")
            .getDouble();
        ashPerBurn = c.getInt("ashPerBurn", k, ashPerBurn, 1, 1000000, "Furnace burn ticks per ash (coal: 1600).");
        rayEmber = c.get(k, "blazingRayEmber", rayEmber, "Ember per Blazing Ray shot (from Mantle Jars).")
            .getDouble();
        rayDamage = c.get(k, "blazingRayDamage", rayDamage, "")
            .getDouble();
        rayRange = c.get(k, "blazingRayRange", rayRange, "Blocks (a Focal Lens adds to it).")
            .getDouble();
        rayCooldown = c.getInt("blazingRayCooldown", k, rayCooldown, 1, 1200, "Ticks between shots.");
        staffEmber = c.get(k, "cinderStaffEmber", staffEmber, "Ember per fully charged Cinder Staff blast.")
            .getDouble();
        staffDamage = c.get(k, "cinderStaffDamage", staffDamage, "Damage of a fully charged blast.")
            .getDouble();
        staffRadius = c.get(k, "cinderStaffRadius", staffRadius, "Blast radius at full charge.")
            .getDouble();
        staffRange = c.get(k, "cinderStaffRange", staffRange, "")
            .getDouble();
        staffCooldown = c.getInt("cinderStaffCooldown", k, staffCooldown, 1, 1200, "Ticks between blasts.");
        staffCharge = c.getInt("cinderStaffCharge", k, staffCharge, 1, 200, "Ticks of holding for a full charge.");
        focalEmber = c.get(k, "focalLensEmber", focalEmber, "Ember per Focal Lens beam.")
            .getDouble();
        scalesMax = c.get(k, "shiftingScalesMax", scalesMax, "Most damage a Shifting Scales shield holds.")
            .getDouble();
        apparatusMax = c.get(k, "intelligentApparatusMax", apparatusMax, "Most extra Xp (1 = double).")
            .getDouble();
        insigniaMobs = c.getInt("eldritchInsigniaMobs", k, insigniaMobs, 1, 64, "Monsters pushed away a second.");
        flightCooldown = c.getInt("flightStepCooldown", k, flightCooldown, 1, 1200, "Ticks between air steps.");
    }
}
