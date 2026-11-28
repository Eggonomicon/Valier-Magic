package com.valier.magic.embers;

import net.minecraftforge.common.config.Configuration;

/**
 * {@code config/valiermagic.cfg}, categories {@code embers.*}. Balance rule (docs/DECISIONS.md): yields never above the
 * best GregTech Steam Age
 * route, and fuel per operation about the same as the GT steam route, which roughly doubles Embers' own ember costs.
 */
public final class EmbersConfig {

    private EmbersConfig() {}

    // ember values
    public static double shardEmber = 400, crystalEmber = 2400;

    // bore
    public static int boreMaxY = 7, boreTime = 200;
    public static double boreFuelPerTick = 3;
    public static int boreWeightCrystal = 20, boreWeightShard = 60, boreWeightGrit = 20;
    /** Self-tests only: when &ge; 0, the ember density everywhere. */
    public static float testDensity = -1;

    // activator
    public static int activatorTime = 40;
    public static double activatorCapacity = 16000;

    // transport
    public static double emitterCapacity = 200, emitterPull = 10, emitterBurst = 40;
    public static double receptorCapacity = 2000, receptorPush = 10;
    public static double cellCapacity = 24000;

    // melter
    public static double melterCapacity = 8000, melterEmberPerTick = 2;
    public static int melterTime = 200, melterTank = 4000;
    public static int oreMb = 288;

    // stamper
    public static double stamperCapacity = 8000, stamperEmber = 160;
    public static int stampTime = 70, retractTime = 10, stampBaseTank = 1500;
    public static int barMb = 144, plateMb = 216;

    // mixer
    public static double mixerCapacity = 8000, mixerEmberPerTick = 4;
    public static int mixerTank = 8000;

    // energy (GregTech EU)
    public static double euPerEmber = 4, euPerEmberIn = 8;
    public static long dynamoVolts = 32, dynamoAmps = 2, kindlerEuPerTick = 128;
    public static double dynamoCapacity = 8000, kindlerCapacity = 8000;

    // ember <-> starlight (the bridge to the Sorcery school)
    public static double emberPerStarlight = 8, emberPerStarlightOut = 32;
    public static double hearthEmberCapacity = 4000, hearthStarlightCapacity = 200;
    public static double prismEmberCapacity = 4000, prismStarlightCapacity = 100;
    public static double kindleEmber = 1000;

    // sockets and runes (both schools)
    public static double socketEmber = 200, socketStarlight = 10, runeEmber = 300, runeStarlight = 15;
    public static double forgeEmber = 2000, forgeStarlight = 100, jarCapacity = 2000, casterEmber = 40;

    // batch 3 (HV)
    public static double infernoEmber = 8000, infernoCapacity = 32000, heatCoilEmber = 20, heatCoilCapacity = 8000;
    public static int infernoTime = 200, heatCoilTime = 40;
    public static double relayBurst = 160, siphonRate = 200, rocketEmber = 25;
    public static int separatorAmount = 16, separatorTank = 1000;

    // world
    public static int ruinRegion = 8;
    public static double ruinChance = 0.35;
    public static int golemSpawnWeight = 8;

    public static void load(Configuration c) {
        String e = "embers.ember";
        shardEmber = c.get(e, "shardEmber", shardEmber, "Ember from one Ember Shard in the Activator.")
            .getDouble();
        crystalEmber = c.get(e, "crystalEmber", crystalEmber, "Ember from one Ember Crystal in the Activator.")
            .getDouble();

        String b = "embers.bore";
        boreMaxY = c.getInt("maxY", b, boreMaxY, 1, 255, "The Ember Bore only digs at or below this height.");
        boreTime = c.getInt("digTicks", b, boreTime, 1, 72000, "Ticks between dig attempts.");
        boreFuelPerTick = c.get(b, "fuelPerTick", boreFuelPerTick, "Furnace burn ticks used per tick (one coal: 1600).")
            .getDouble();
        boreWeightCrystal = c
            .getInt("weightCrystal", b, boreWeightCrystal, 0, 1000, "Weight of an Ember Crystal per successful dig.");
        boreWeightShard = c.getInt("weightShard", b, boreWeightShard, 0, 1000, "Weight of an Ember Shard.");
        boreWeightGrit = c.getInt("weightGrit", b, boreWeightGrit, 0, 1000, "Weight of Ember Grit.");

        String a = "embers.activator";
        activatorTime = c.getInt("ticksPerItem", a, activatorTime, 1, 72000, "Ticks to burn one shard or crystal.");
        activatorCapacity = c.get(a, "capacity", activatorCapacity, "Ember the Activator's top holds.")
            .getDouble();

        String t = "embers.transfer";
        emitterCapacity = c.get(t, "emitterCapacity", emitterCapacity, "")
            .getDouble();
        emitterPull = c
            .get(t, "emitterPull", emitterPull, "Ember an emitter pulls every 5 ticks from the block behind it.")
            .getDouble();
        emitterBurst = c
            .get(t, "emitterBurst", emitterBurst, "Ember per burst (one burst a second while powered by redstone).")
            .getDouble();
        receptorCapacity = c.get(t, "receptorCapacity", receptorCapacity, "")
            .getDouble();
        receptorPush = c
            .get(t, "receptorPush", receptorPush, "Ember a receptor pushes every 2 ticks into the block it is on.")
            .getDouble();
        cellCapacity = c.get(t, "copperCellCapacity", cellCapacity, "")
            .getDouble();

        String m = "embers.melter";
        melterEmberPerTick = c
            .get(m, "emberPerTick", melterEmberPerTick, "Upstream: 1. Valier: 2 (fuel parity with GT steam).")
            .getDouble();
        melterTime = c.getInt("ticksPerItem", m, melterTime, 1, 72000, "");
        oreMb = c.getInt(
            "oreMb",
            m,
            oreMb,
            0,
            10000,
            "Molten metal from one ore (288 = 2 ingots, the Steam Macerator's yield).");

        String s = "embers.stamper";
        stamperEmber = c.get(s, "emberPerStamp", stamperEmber, "Upstream: 80.")
            .getDouble();
        barMb = c.getInt("barMb", s, barMb, 1, 10000, "Molten metal per ingot (bar stamp).");
        plateMb = c.getInt(
            "plateMb",
            s,
            plateMb,
            1,
            10000,
            "Molten metal per plate (plate stamp). 216 = GT's Steam Age 3 ingots to 2 plates.");

        String x = "embers.mixer";
        mixerEmberPerTick = c.get(x, "emberPerTick", mixerEmberPerTick, "Upstream: 2.")
            .getDouble();

        String en = "embers.energy";
        c.setCategoryComment(
            en,
            "Ember Dynamo (ember to GregTech EU) and Ember Kindler (EU to ember). A loop through both always loses energy.");
        euPerEmber = c.get(en, "euPerEmber", euPerEmber, "EU the Dynamo makes from one ember.")
            .getDouble();
        euPerEmberIn = c
            .get(en, "euPerEmberIn", euPerEmberIn, "EU the Kindler needs for one ember (keep above euPerEmber).")
            .getDouble();
        dynamoVolts = c.getInt("dynamoVolts", en, (int) dynamoVolts, 8, 2048, "Voltage the Dynamo sends at (32 = LV).");
        dynamoAmps = c.getInt("dynamoAmps", en, (int) dynamoAmps, 1, 16, "Most amps a tick the Dynamo sends.");
        kindlerEuPerTick = c
            .getInt("kindlerEuPerTick", en, (int) kindlerEuPerTick, 1, 1 << 20, "Most EU a tick the Kindler takes.");
        String br = "embers.bridge";
        c.setCategoryComment(
            br,
            "Starfire Hearth (starlight to ember) and Ember Prism (ember to starlight), the tie to the Sorcery school. A loop "
                + "through both loses three quarters.");
        emberPerStarlight = c
            .get(br, "emberPerStarlight", emberPerStarlight, "Ember the Starfire Hearth makes from one starlight.")
            .getDouble();
        emberPerStarlightOut = c
            .get(
                br,
                "emberPerStarlightOut",
                emberPerStarlightOut,
                "Ember the Ember Prism needs for one starlight (keep above emberPerStarlight).")
            .getDouble();
        kindleEmber = c
            .get(br, "kindleEmber", kindleEmber, "Ember the Starfire Hearth spends to kindle one Rock Crystal.")
            .getDouble();
        String so = "embers.sockets";
        c.setCategoryComment(
            so,
            "Socketing Table and Rune Scribe costs, both energies, times 1.6 per GregTech tier of what is worked.");
        socketEmber = c.get(so, "socketEmber", socketEmber, "Ember to socket a Steam-tier item (x1.6 per tier).")
            .getDouble();
        socketStarlight = c.get(so, "socketStarlight", socketStarlight, "Starlight to socket a Steam-tier item.")
            .getDouble();
        runeEmber = c.get(so, "runeEmber", runeEmber, "Ember to cut a Steam-tier rune (x1.6 per tier).")
            .getDouble();
        runeStarlight = c.get(so, "runeStarlight", runeStarlight, "Starlight to cut a Steam-tier rune.")
            .getDouble();
        forgeEmber = c
            .get(
                so,
                "forgeEmber",
                forgeEmber,
                "Ember the Starforge takes to temper a host from level 2 (x1.6 from level 3).")
            .getDouble();
        forgeStarlight = c
            .get(so, "forgeStarlight", forgeStarlight, "Starlight the Starforge takes to temper from level 2.")
            .getDouble();
        jarCapacity = c.get(so, "jarCapacity", jarCapacity, "Ember a Mantle Jar holds.")
            .getDouble();
        casterEmber = c.get(so, "casterEmber", casterEmber, "Ember a Caster Orb bolt costs (from Mantle Jars).")
            .getDouble();
        String hv = "embers.hv";
        infernoEmber = c
            .get(hv, "infernoEmber", infernoEmber, "Ember the Inferno Forge burns to temper from level 4 (x1.6 at 5).")
            .getDouble();
        infernoCapacity = c.get(hv, "infernoCapacity", infernoCapacity, "Ember the Inferno Forge holds.")
            .getDouble();
        infernoTime = c.getInt("infernoTime", hv, infernoTime, 20, 2400, "Ticks the Inferno Forge takes to temper.");
        heatCoilEmber = c.get(hv, "heatCoilEmber", heatCoilEmber, "Ember the Heat Coil spends per item smelted.")
            .getDouble();
        heatCoilCapacity = c.get(hv, "heatCoilCapacity", heatCoilCapacity, "Ember the Heat Coil holds.")
            .getDouble();
        heatCoilTime = c.getInt("heatCoilTime", hv, heatCoilTime, 10, 400, "Ticks the Heat Coil takes per item.");
        relayBurst = c.get(hv, "relayBurst", relayBurst, "Most ember an Ember Relay or Beam Splitter sends in a burst.")
            .getDouble();
        siphonRate = c.get(hv, "siphonRate", siphonRate, "Ember a second the Ember Siphon moves into an item.")
            .getDouble();
        rocketEmber = c.get(hv, "rocketEmber", rocketEmber, "Ember a Rocket Booster dash costs (from Mantle Jars).")
            .getDouble();
        separatorAmount = c.getInt(
            "separatorAmount",
            hv,
            separatorAmount,
            0,
            144,
            "mB of the byproduct the Geologic Separator catches per ore melted.");
        separatorTank = c.getInt("separatorTank", hv, separatorTank, 144, 16000, "mB the Geologic Separator holds.");
        String w = "embers.world";
        ruinRegion = c
            .getInt("ruinRegionChunks", w, ruinRegion, 2, 64, "One Small Ruin candidate per this many chunks square.");
        ruinChance = c
            .get(
                w,
                "ruinChance",
                ruinChance,
                "Chance a region's candidate gets a ruin (if the site passes the checks).")
            .getDouble();
        golemSpawnWeight = c.getInt(
            "golemSpawnWeight",
            w,
            golemSpawnWeight,
            0,
            100,
            "Natural Ancient Golem spawn weight in the Overworld (0 = only at ruins).");
        if (c.hasChanged()) c.save();
    }
}
