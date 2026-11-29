package com.valier.magic.embers.uhv;

import net.minecraft.block.Block;
import net.minecraft.item.Item;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * The UHV age's blocks, items, socketables and sets (preInit, after {@link Content#register} and the earlier ages).
 * The constellation sets name one of Sorcery's constellation gems ({@code sorcery.gem.<name>}) or two beside Embers
 * socketables; a set only works once all five member types are registered.
 */
public final class UhvContent {

    private UhvContent() {}

    /** GregTech's voltage tier of UHV. */
    public static final int TIER = 9;

    public static Block singularity, singularityEdge, reactor, reactorEdge;
    public static Item runeAeon, runeHollow;
    public static SocketType aeonType, hollowType;
    public static SocketSet supernova, eventHorizon, meridian, aurora;
    public static int stencilAeon, stencilHollow;

    public static final UhvEffects.Aeon AEON = new UhvEffects.Aeon();
    public static final UhvEffects.Hollow HOLLOW = new UhvEffects.Hollow();
    public static final UhvEffects.Supernova SUPERNOVA = new UhvEffects.Supernova();
    public static final UhvEffects.EventHorizon EVENT_HORIZON = new UhvEffects.EventHorizon();
    public static final UhvEffects.Meridian MERIDIAN = new UhvEffects.Meridian();
    public static final UhvEffects.Aurora AURORA = new UhvEffects.Aurora();

    /** The five member types of each set, in order: Supernova, Event Horizon, Meridian, Aurora. */
    public static final String[][] SET_TYPES = {
        { "embers.caster_orb", "embers.focal_lens", "embers.rune_hollow", "sorcery.gem.discidia", "sorcery.gem.vorux" },
        { "embers.rune_warding", "embers.shifting_scales", "embers.rune_aeon", "sorcery.gem.armara",
            "sorcery.gem.aevitas" },
        { "embers.superheater", "embers.blasting_core", "embers.rune_haste", "sorcery.gem.horologium",
            "sorcery.gem.mineralis" },
        { "embers.winding_gears", "embers.rocket_booster", "embers.rune_flight_step", "sorcery.gem.vicio",
            "sorcery.gem.ulteria" } };

    public static void register() {
        // the shared registries the ages open: UHV augments, cosmic runes, the tier-9 (socket tier X) frame
        ItemAugment.CRAFTED_TIERS = Math.max(ItemAugment.CRAFTED_TIERS, TIER + 1);
        ItemRune.maxTier = Math.max(ItemRune.maxTier, TIER);
        ItemSocketFrame.CRAFTED.add(TIER);
        TileRuneScribe.PLATES.put("plateCosmicNeutronium", TIER);

        // cosmic runes
        runeAeon = Content.item(new ItemRune("rune_aeon", "embers.rune_aeon", 0xB8A0FF));
        runeHollow = Content.item(new ItemRune("rune_hollow", "embers.rune_hollow", 0x303048));
        stencilAeon = ItemRuneStencil.add("aeon", 0xB8A0FF, () -> runeAeon);
        stencilHollow = ItemRuneStencil.add("hollow", 0x303048, () -> runeHollow);
        aeonType = SocketTypes.register(new SocketType("embers.rune_aeon", SocketKind.RUNE, runeAeon, AEON));
        hollowType = SocketTypes.register(new SocketType("embers.rune_hollow", SocketKind.RUNE, runeHollow, HOLLOW));

        // constellation sets of five, across both arts
        supernova = SocketSets.register(new SocketSet("embers.supernova", SUPERNOVA, SET_TYPES[0]));
        eventHorizon = SocketSets.register(new SocketSet("embers.event_horizon", EVENT_HORIZON, SET_TYPES[1]));
        meridian = SocketSets.register(new SocketSet("embers.meridian", MERIDIAN, SET_TYPES[2]));
        aurora = SocketSets.register(new SocketSet("embers.aurora", AURORA, SET_TYPES[3]));

        // the multiblocks
        BlockUhvCore s = new BlockUhvCore(
            "ember_singularity",
            "ember_singularity",
            "crystal_center_top",
            TileEmberSingularity::new);
        BlockUhvCore.Edge se = new BlockUhvCore.Edge(
            "singularity_edge",
            "singularity_edge_straight",
            "singularity_edge_corner",
            "crystal_center_top");
        s.setEdge(se);
        singularity = Content.block(s, null);
        singularityEdge = Content.block(se, null);
        se.setCreativeTab(null);
        BlockUhvCore r = new BlockUhvCore(
            "dawn_reactor_mk2",
            "dawn_reactor_mk2",
            "ashen_brick",
            TileDawnReactorMk2::new);
        BlockUhvCore.Edge re = new BlockUhvCore.Edge(
            "dawn_reactor_edge",
            "dawn_reactor_edge_straight",
            "dawn_reactor_edge_corner",
            "ashen_brick");
        r.setEdge(re);
        reactor = Content.block(r, null);
        reactorEdge = Content.block(re, null);
        re.setCreativeTab(null);
        Content.tile(TileEmberSingularity.class, "ember_singularity");
        Content.tile(TileDawnReactorMk2.class, "dawn_reactor_mk2");
        Content.tile(TileUhvEdge.class, "uhv_edge");

        UhvForged.register();
    }
}
