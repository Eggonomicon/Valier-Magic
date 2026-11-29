package com.valier.magic.embers.uiv;

import net.minecraft.block.Block;
import net.minecraft.item.Item;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * The UIV age's blocks, items and socketables (preInit, after {@link Content#register} and the earlier ages): the
 * Lattice Node and Tuner, the Chrono Forge and its edge, Time Crystals, Lattice Shards, the Transcendent Ember Jar, the
 * transcendent runes (Stillfall, Kindling), two UIV augments (Lattice Link, Chrono Charm), socket tier XII (the
 * tier-11 Socket Frame) and Transcendent Sunsteel's forged trait.
 */
public final class UivContent {

    private UivContent() {}

    /** GregTech's voltage tier of UIV. */
    public static final int TIER = 11;

    public static Block latticeNode, chronoForge, chronoEdge;
    public static Item latticeTuner, latticeShard, timeCrystal, transcendentJar, runeStillfall, runeKindling,
        latticeLink, chronoCharm;
    public static SocketType stillfallType, kindlingType, latticeLinkType, chronoCharmType;
    public static int stencilStillfall, stencilKindling;

    public static final UivEffects.Stillfall STILLFALL = new UivEffects.Stillfall();
    public static final UivEffects.Kindling KINDLING = new UivEffects.Kindling();
    public static final UivEffects.LatticeLink LINK = new UivEffects.LatticeLink();
    public static final UivEffects.ChronoCharm CHARM = new UivEffects.ChronoCharm();

    public static void register() {
        // the shared registries the ages open: UIV augments, transcendent runes, the tier-11 (socket tier XII) frame
        ItemAugment.CRAFTED_TIERS = Math.max(ItemAugment.CRAFTED_TIERS, TIER + 1);
        ItemRune.maxTier = Math.max(ItemRune.maxTier, TIER);
        ItemSocketFrame.CRAFTED.add(TIER);
        TileRuneScribe.PLATES.put("plateTranscendentMetal", TIER);

        // items
        latticeShard = Content.item(new ItemSimple("lattice_shard", "alchemic_shard"));
        timeCrystal = Content.item(new ItemSimple("time_crystal", "fulgurite"));
        latticeTuner = Content.item(new ItemLatticeTuner());
        transcendentJar = Content.item(new ItemTranscendentJar());

        // transcendent runes
        runeStillfall = Content.item(new ItemRune("rune_stillfall", "embers.rune_stillfall", 0x80D8FF));
        runeKindling = Content.item(new ItemRune("rune_kindling", "embers.rune_kindling", 0xFF7A20));
        stencilStillfall = ItemRuneStencil.add("stillfall", 0x80D8FF, () -> runeStillfall);
        stencilKindling = ItemRuneStencil.add("kindling", 0xFF7A20, () -> runeKindling);
        stillfallType = SocketTypes
            .register(new SocketType("embers.rune_stillfall", SocketKind.RUNE, runeStillfall, STILLFALL));
        kindlingType = SocketTypes
            .register(new SocketType("embers.rune_kindling", SocketKind.RUNE, runeKindling, KINDLING));

        // UIV augments (made at UIV, tier 11)
        latticeLink = Content.item(new ItemAugment("lattice_link", "embers.lattice_link", TIER))
            .setTextureName("valiermagic:embers/ember_ring");
        chronoCharm = Content.item(new ItemAugment("chrono_charm", "embers.chrono_charm", TIER))
            .setTextureName("valiermagic:embers/glimmer_charm");
        latticeLinkType = SocketTypes
            .register(new SocketType("embers.lattice_link", SocketKind.AUGMENT, latticeLink, LINK));
        chronoCharmType = SocketTypes
            .register(new SocketType("embers.chrono_charm", SocketKind.AUGMENT, chronoCharm, CHARM));

        // blocks
        latticeNode = Content.block(new BlockLatticeNode(), null);
        chronoForge = Content.block(new BlockChronoForge(), null);
        chronoEdge = Content.block(new BlockChronoForge.Edge(), null);
        chronoEdge.setCreativeTab(null); // placed by the forge
        Content.tile(TileLatticeNode.class, "lattice_node");
        Content.tile(TileChronoForge.class, "chrono_forge");

        UivForged.register();
    }
}
