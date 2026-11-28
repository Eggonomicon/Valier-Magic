package com.valier.magic.embers.hv;

import com.valier.magic.embers.Content;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * Batch 3 (HV) socketables and the hybrid sets (preInit, after the items exist). The sets pair an Embers socketable
 * with one of Sorcery's constellation gems ({@code sorcery.gem.<name>}, from its Attunement Altar); a set only shows
 * once both member types are registered.
 */
public final class HvContent {

    private HvContent() {}

    public static SocketType resonatingBell, windingGears, rocketBooster, lumen, tracking;
    public static SocketSet forgefire, starbore, emberward, comet, kindledGrowth;

    public static final HvEffects.ResonatingBell BELL = new HvEffects.ResonatingBell();
    public static final HvEffects.RocketBooster ROCKET = new HvEffects.RocketBooster();
    public static final HvEffects.Starbore STARBORE = new HvEffects.Starbore();
    public static final HvEffects.KindledGrowth GROWTH = new HvEffects.KindledGrowth();

    public static void registerTypes() {
        resonatingBell = SocketTypes
            .register(new SocketType("embers.resonating_bell", SocketKind.AUGMENT, Content.resonatingBell, BELL));
        windingGears = SocketTypes.register(
            new SocketType(
                "embers.winding_gears",
                SocketKind.AUGMENT,
                Content.windingGears,
                new HvEffects.WindingGears()));
        rocketBooster = SocketTypes
            .register(new SocketType("embers.rocket_booster", SocketKind.AUGMENT, Content.rocketBooster, ROCKET));
        lumen = SocketTypes
            .register(new SocketType("embers.rune_lumen", SocketKind.RUNE, Content.runeLumen, new HvEffects.Lumen()));
        tracking = SocketTypes.register(
            new SocketType("embers.rune_tracking", SocketKind.RUNE, Content.runeTracking, new HvEffects.Tracking()));

        forgefire = SocketSets.register(
            new SocketSet("embers.forgefire", new HvEffects.Forgefire(), "embers.superheater", "sorcery.gem.fornax"));
        starbore = SocketSets
            .register(new SocketSet("embers.starbore", STARBORE, "embers.blasting_core", "sorcery.gem.evorsio"));
        emberward = SocketSets.register(
            new SocketSet("embers.emberward", new HvEffects.Emberward(), "embers.rune_warding", "sorcery.gem.armara"));
        comet = SocketSets
            .register(new SocketSet("embers.comet", new HvEffects.Comet(), "embers.caster_orb", "sorcery.gem.ulteria"));
        kindledGrowth = SocketSets.register(
            new SocketSet(
                "embers.kindled_growth",
                GROWTH,
                com.valier.magic.embers.hybrid.ItemKindledCrystal.ID,
                "sorcery.gem.pelotrum"));
    }
}
