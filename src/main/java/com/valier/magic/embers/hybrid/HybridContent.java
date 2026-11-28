package com.valier.magic.embers.hybrid;

import com.valier.magic.embers.Content;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/** Batch 1's socketables and set on the core socket framework (preInit, after the items exist). */
public final class HybridContent {

    private HybridContent() {}

    public static SocketType kindled, mending, haste, warding, vigor, sundering, casterOrb;
    public static SocketSet hearthfire;

    public static void registerTypes() {
        kindled = SocketTypes.register(
            new SocketType(ItemKindledCrystal.ID, SocketKind.GEM, Content.kindledCrystal, new HybridEffects.Kindled()));
        mending = SocketTypes.register(
            new SocketType("embers.rune_mending", SocketKind.RUNE, Content.runeMending, new HybridEffects.Mending()));
        haste = SocketTypes.register(
            new SocketType("embers.rune_haste", SocketKind.RUNE, Content.runeHaste, new HybridEffects.Haste()));
        warding = SocketTypes.register(
            new SocketType("embers.rune_warding", SocketKind.RUNE, Content.runeWarding, new HybridEffects.Warding()));
        vigor = SocketTypes.register(
            new SocketType("embers.rune_vigor", SocketKind.RUNE, Content.runeVigor, new HybridEffects.Vigor()));
        sundering = SocketTypes.register(
            new SocketType(
                "embers.rune_sundering",
                SocketKind.RUNE,
                Content.runeSundering,
                new HybridEffects.Sundering()));
        casterOrb = SocketTypes.register(
            new SocketType(
                "embers.caster_orb",
                SocketKind.AUGMENT,
                Content.casterOrb,
                new com.valier.magic.embers.augment.CasterOrbEffect()));
        hearthfire = SocketSets.register(
            new SocketSet(
                "embers.hearthfire",
                new HybridEffects.Hearthfire(),
                "embers.superheater",
                ItemKindledCrystal.ID));
    }
}
