package com.valier.magic.embers.uv;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hybrid.BlockHybrid;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * The UV age's items, blocks, tile entities, socketables and sets (preInit, after {@link Content#register}), and the
 * shared registries it opens: the Eventide Socket Frame (tier 8, socket tier IX), neutronium runes (tier 8) at the Rune
 * Scribe, augments raised to UV, and the Eventide material's nightfall trait for forged tools.
 */
public final class UvContent {

    private UvContent() {}

    /** The tool trait of Eventide parts. */
    public static final String NIGHTFALL_ID = "embers.nightfall";
    /** The GT tier of everything here: UV. */
    public static final int UV = 8;

    // items
    public static Item starfireCore, grandCartridge, runeEclipse, runeNadir;
    // blocks
    public static Block starfireReactor, starfireEdge, emberChargerMk2;
    // socketables and sets
    public static SocketType eclipseType, nadirType;
    public static SocketSet umbralHunt, eventHorizon, stellarForge, starstride;
    public static final UvEffects.Eclipse ECLIPSE = new UvEffects.Eclipse();
    public static final UvEffects.Nadir NADIR = new UvEffects.Nadir();
    public static final UvEffects.UmbralHunt UMBRAL = new UvEffects.UmbralHunt();
    public static final UvEffects.EventHorizon HORIZON = new UvEffects.EventHorizon();
    public static final UvEffects.StellarForge FORGE = new UvEffects.StellarForge();
    public static final UvEffects.Starstride STRIDE = new UvEffects.Starstride();
    public static final UvEffects.Nightfall NIGHTFALL = new UvEffects.Nightfall();
    /** Rune Stencil damage values of the neutronium runes. */
    public static int stencilEclipse, stencilNadir;

    public static void register() {
        // the shared registries the ages open: UV augments, neutronium runes, the Eventide (tier-8) Socket Frame
        ItemAugment.CRAFTED_TIERS = Math.max(ItemAugment.CRAFTED_TIERS, UV + 1);
        ItemRune.maxTier = Math.max(ItemRune.maxTier, UV);
        ItemSocketFrame.CRAFTED.add(UV);
        TileRuneScribe.PLATES.put("plateNeutronium", UV);

        starfireCore = Content.item(new ItemSimple("starfire_core", "glimmer_shard"));
        grandCartridge = Content.item(new ItemGrandCartridge());
        runeEclipse = Content.item(new ItemRune("rune_eclipse", "embers.rune_eclipse", 0x5030A0));
        runeNadir = Content.item(new ItemRune("rune_nadir", "embers.rune_nadir", 0x20A0C0));
        stencilEclipse = ItemRuneStencil.add("eclipse", 0x5030A0, () -> runeEclipse);
        stencilNadir = ItemRuneStencil.add("nadir", 0x20A0C0, () -> runeNadir);

        eclipseType = SocketTypes
            .register(new SocketType("embers.rune_eclipse", SocketKind.RUNE, runeEclipse, ECLIPSE));
        nadirType = SocketTypes.register(new SocketType("embers.rune_nadir", SocketKind.RUNE, runeNadir, NADIR));

        // cosmic sets: two Embers socketables and two constellation gems each, for the four-socket hosts of UV; a set
        // only works once all four types are registered (Sorcery's gems come from its Attunement Altar)
        umbralHunt = SocketSets.register(
            new SocketSet(
                "embers.cosmic_umbral_hunt",
                UMBRAL,
                "embers.rune_eclipse",
                "embers.rune_tracking",
                "sorcery.gem.discidia",
                "sorcery.gem.vorux"));
        eventHorizon = SocketSets.register(
            new SocketSet(
                "embers.cosmic_event_horizon",
                HORIZON,
                "embers.rune_nadir",
                "embers.shifting_scales",
                "sorcery.gem.armara",
                "sorcery.gem.gelu"));
        stellarForge = SocketSets.register(
            new SocketSet(
                "embers.cosmic_stellar_forge",
                FORGE,
                "embers.superheater",
                "embers.blasting_core",
                "sorcery.gem.horologium",
                "sorcery.gem.mineralis"));
        starstride = SocketSets.register(
            new SocketSet(
                "embers.cosmic_starstride",
                STRIDE,
                "embers.winding_gears",
                "embers.rocket_booster",
                "sorcery.gem.vicio",
                "sorcery.gem.ulteria"));

        // forged tools: Eventide parts carry nightfall
        ToolTraits.register(NIGHTFALL_ID, NIGHTFALL);
        ForgedMaterials.addTrait("Eventide", NIGHTFALL_ID, UvConfig.nightfallLevel, 1.0);

        starfireReactor = Content.block(new BlockStarfireReactor(), null);
        starfireEdge = Content.block(new BlockStarfireReactor.Edge(), null);
        starfireEdge.setCreativeTab(null); // placed by the centre
        emberChargerMk2 = Content.block(
            new BlockHybrid(
                Material.iron,
                "ember_charger_mk2",
                "ember_charger_mk2",
                "dawnstone_plate",
                TileEmberChargerMk2::new).setHardness(3.5f),
            null);

        Content.tile(TileStarfireReactor.class, "starfire_reactor");
        Content.tile(TileStarfirePort.class, "starfire_port");
        Content.tile(TileEmberChargerMk2.class, "ember_charger_mk2");
    }
}
