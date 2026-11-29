package com.valier.magic.embers.uiv;

import net.minecraftforge.common.config.Configuration;

import com.valier.magic.socket.SocketBoosts;

/**
 * The UIV age's settings: config category {@code embers.uiv} of valiermagic.cfg. UIV is GT tier 11, so a socketable's
 * power is about 1.6^11 = 176 times a Steam one's (x grade and host): every effect below is capped well before that.
 * The ember network grows x4 an age: a UIV relay burst is 40 x 4^9 = 10,485,760 ember.
 */
public final class UivConfig {

    private UivConfig() {}

    // Ember Lattice: a per-owner (per GT team) pool on the overworld, nodes in any dimension
    public static double poolCapacity = 16e9, nodeRate = 10_485_760, nodeBuffer = 10_485_760, loss = 0.02;
    public static int nodePollTicks = 100;

    // Chrono Forge: levels 6 -> 7 and 7 -> 8; costs x 1.6^(level - 2)
    public static double chronoEmber = 100_000, chronoStarlight = 5_000, chronoCapacity = 2_097_152,
        chronoStarlightCapacity = 131_072;
    public static int chronoTime = 200;

    // transcendent runes: per-power steps (a grade-I UIV rune, power ~176 and up, reaches every cap)
    public static double stillfallPerPower = 0.012, stillfallProjectileCap = 0.3, kindlingPerPower = 0.003,
        kindlingCap = 0.4, kindlingEmber = 512;
    public static int stillfallMaxLevel = 2, stillfallTicks = 60, stillfallRootTicks = 20, stillfallRootCooldown = 100,
        kindlingSeconds = 3;

    // UIV augments
    public static double linkPerPower = 64, linkRate = 16_384, charmPerPower = 0.03, charmEmber = 256;
    public static int charmMaxCut = 5;

    // forged: Transcendent Sunsteel's timeless trait
    public static double timelessPerPower = 0.003, timelessCap = 0.5;
    public static int timelessLevel = 11;

    // the Transcendent Ember Jar
    public static double jarCapacity = 16_777_216;

    public static void load(Configuration c) {
        String k = "embers.uiv";
        c.setCategoryComment(
            k,
            "Valier Embers, UIV age: the Ember Lattice (wireless ember), the Chrono Forge (host levels 7 and 8), socket tier XII, transcendent runes (Stillfall, Kindling), UIV augments, the Transcendent Ember Jar and Transcendent Sunsteel's timeless trait.");
        poolCapacity = c
            .get(k, "latticePoolCapacity", poolCapacity, "Most ember one owner's (one GT team's) Ember Lattice holds.")
            .getDouble();
        nodeRate = c
            .get(
                k,
                "latticeNodeRate",
                nodeRate,
                "Most ember a second one Lattice Node moves into or out of the lattice.")
            .getDouble();
        nodeBuffer = c.get(k, "latticeNodeBuffer", nodeBuffer, "Ember a Lattice Node holds on its way in or out.")
            .getDouble();
        loss = c
            .get(k, "latticeLoss", loss, "Share of the ember put into the lattice that is lost on the way (0.02 = 2%).")
            .getDouble();
        nodePollTicks = c.getInt(
            "latticePollTicks",
            k,
            nodePollTicks,
            20,
            1200,
            "Ticks a drawing node waits before looking again at full ember stores beside it.");
        chronoEmber = c
            .get(
                k,
                "chronoEmber",
                chronoEmber,
                "Chrono Forge: ember base; a temper from level L costs this x 1.6^(L - 2).")
            .getDouble();
        chronoStarlight = c
            .get(k, "chronoStarlight", chronoStarlight, "Chrono Forge: starlight base, x 1.6^(L - 2) as the ember.")
            .getDouble();
        chronoCapacity = c.get(k, "chronoCapacity", chronoCapacity, "Ember the Chrono Forge holds.")
            .getDouble();
        chronoStarlightCapacity = c
            .get(k, "chronoStarlightCapacity", chronoStarlightCapacity, "Starlight the Chrono Forge holds.")
            .getDouble();
        chronoTime = c.getInt("chronoTime", k, chronoTime, 20, 12000, "Ticks one temper at the Chrono Forge takes.");
        stillfallPerPower = c
            .get(k, "stillfallPerPower", stillfallPerPower, "Rune of Stillfall: Slowness levels a point of power adds.")
            .getDouble();
        stillfallMaxLevel = c
            .getInt("stillfallMaxLevel", k, stillfallMaxLevel, 0, 4, "Highest Slowness it puts on (0 = I, 2 = III).");
        stillfallTicks = c.getInt("stillfallTicks", k, stillfallTicks, 0, 600, "Ticks a struck target is slowed.");
        stillfallRootTicks = c.getInt(
            "stillfallRootTicks",
            k,
            stillfallRootTicks,
            0,
            100,
            "Ticks a target is rooted (Slowness VI) by the first blow after the cooldown.");
        stillfallRootCooldown = c
            .getInt("stillfallRootCooldown", k, stillfallRootCooldown, 1, 2400, "Ticks between roots (Aeon shortens).");
        stillfallProjectileCap = c
            .get(
                k,
                "stillfallProjectileCap",
                stillfallProjectileCap,
                "Worn: most share of a projectile's damage turned aside.")
            .getDouble();
        kindlingPerPower = c
            .get(
                k,
                "kindlingPerPower",
                kindlingPerPower,
                "Rune of Kindling: power share a point of its power adds to the host's other effects while lit.")
            .getDouble();
        kindlingCap = c
            .get(k, "kindlingCap", kindlingCap, "Most it raises the others' power (0.4 = +40%), however many.")
            .getDouble();
        kindlingEmber = c
            .get(k, "kindlingEmber", kindlingEmber, "Ember a second it burns from your ember jars to stay lit.")
            .getDouble();
        kindlingSeconds = c
            .getInt("kindlingSeconds", k, kindlingSeconds, 1, 60, "Seconds it stays lit after its last ember.");
        linkPerPower = c
            .get(k, "latticeLinkPerPower", linkPerPower, "Lattice Link: ember a second a point of power draws.")
            .getDouble();
        linkRate = c
            .get(k, "latticeLinkRate", linkRate, "Most ember a second it moves from your lattice into your jars.")
            .getDouble();
        charmPerPower = c
            .get(k, "chronoCharmPerPower", charmPerPower, "Chrono Charm: ticks of a target's guard a point cuts.")
            .getDouble();
        charmMaxCut = c.getInt(
            "chronoCharmMaxCut",
            k,
            charmMaxCut,
            0,
            9,
            "Most ticks it cuts from the 10-tick guard after a blow (5 = half).");
        charmEmber = c.get(k, "chronoCharmEmber", charmEmber, "Ember a hit costs from your ember jars.")
            .getDouble();
        timelessPerPower = c
            .get(k, "timelessPerPower", timelessPerPower, "Timeless trait: share of wear a point of power saves.")
            .getDouble();
        timelessCap = c.get(k, "timelessCap", timelessCap, "Most share of a tool's wear it saves (0.5 = half).")
            .getDouble();
        timelessLevel = c.getInt("timelessLevel", k, timelessLevel, 1, 14, "Trait level of Transcendent Sunsteel.");
        jarCapacity = c.get(k, "transcendentJarCapacity", jarCapacity, "Ember a Transcendent Ember Jar holds.")
            .getDouble();
        SocketBoosts.maxFactor = 1 + Math.max(0, kindlingCap);
    }
}
