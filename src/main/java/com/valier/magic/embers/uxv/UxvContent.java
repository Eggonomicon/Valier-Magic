package com.valier.magic.embers.uxv;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;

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

import cpw.mods.fml.common.FMLCommonHandler;

/**
 * The UXV age's blocks, items, socketables and the Confluence Ascendant's events (preInit, after
 * {@link Content#register}
 * and the earlier ages). UXV is the last tier: socket tier XIV, runes of tier 13, every augment raised to 13.
 */
public final class UxvContent {

    private UxvContent() {}

    /** GregTech's voltage tier of UXV (the last). */
    public static final int TIER = 13;
    public static final String NOVA_ID = "embers.rune_nova", HEARTH_ID = "embers.rune_hearth",
        ETERNITY_ID = "embers.rune_eternity";
    /** GT's star matter and magmatter plates, which cut tier-13 runes. */
    public static final String PLATE_STAR_MATTER = "plateMagnetohydrodynamicallyConstrainedStarMatter",
        PLATE_MAGMATTER = "plateMagmatter";

    public static Block forge, forgeEdge, hearth, hearthEdge;
    public static Item runeNova, runeHearth, runeEternity, eternalSpark, stellarHeart, helm, chest, legs, boots;
    public static SocketType novaType, hearthType, eternityType;
    public static int stencilNova, stencilHearth, stencilEternity;

    public static final UxvEffects.Nova NOVA = new UxvEffects.Nova();
    public static final UxvEffects.Hearth HEARTH = new UxvEffects.Hearth();
    public static final UxvEffects.Eternity ETERNITY = new UxvEffects.Eternity();

    public static void register() {
        // the shared registries, to the last tier: UXV augments, tier-13 runes, the tier-13 (socket tier XIV) frame
        ItemAugment.CRAFTED_TIERS = Math.max(ItemAugment.CRAFTED_TIERS, TIER + 1);
        ItemRune.maxTier = Math.max(ItemRune.maxTier, TIER);
        ItemSocketFrame.CRAFTED.add(TIER);
        TileRuneScribe.PLATES.put(PLATE_STAR_MATTER, TIER);
        TileRuneScribe.PLATES.put(PLATE_MAGMATTER, TIER);

        // runes of Nova, Hearth and Eternity
        runeNova = Content.item(new ItemRune("rune_nova", NOVA_ID, 0xFFD27A));
        runeHearth = Content.item(new ItemRune("rune_hearth", HEARTH_ID, 0xFF6A3A));
        runeEternity = Content.item(new ItemRune("rune_eternity", ETERNITY_ID, 0x9A7BFF));
        stencilNova = ItemRuneStencil.add("nova", 0xFFD27A, () -> runeNova);
        stencilHearth = ItemRuneStencil.add("hearth", 0xFF6A3A, () -> runeHearth);
        stencilEternity = ItemRuneStencil.add("eternity", 0x9A7BFF, () -> runeEternity);
        novaType = SocketTypes.register(new SocketType(NOVA_ID, SocketKind.RUNE, runeNova, NOVA));
        hearthType = SocketTypes.register(new SocketType(HEARTH_ID, SocketKind.RUNE, runeHearth, HEARTH));
        eternityType = SocketTypes.register(new SocketType(ETERNITY_ID, SocketKind.RUNE, runeEternity, ETERNITY));

        // parts: the Eternal Spark (the forge's and the armour's magmatter heart), the Stellar Heart (the hearth's)
        eternalSpark = Content.item(new ItemSimple("eternal_spark"));
        stellarHeart = Content.item(new ItemSimple("stellar_heart"));

        // the Confluence Ascendant
        helm = Content.item(new ItemConfluenceArmor("confluence_helm", 0));
        chest = Content.item(new ItemConfluenceArmor("confluence_chest", 1));
        legs = Content.item(new ItemConfluenceArmor("confluence_legs", 2));
        boots = Content.item(new ItemConfluenceArmor("confluence_boots", 3));
        MinecraftForge.EVENT_BUS.register(Ascendant.EVENTS);
        FMLCommonHandler.instance()
            .bus()
            .register(Ascendant.EVENTS);

        // the multiblocks
        BlockUxvCore f = new BlockUxvCore("eternal_forge", "eternal_forge", "dawnstone_plate", TileEternalForge::new);
        BlockUxvCore.Edge fe = new BlockUxvCore.Edge(
            "eternal_edge",
            "eternal_edge_straight",
            "eternal_edge_corner",
            "archaic_bricks");
        f.setEdge(fe);
        forge = Content.block(f, null);
        forgeEdge = Content.block(fe, null);
        fe.setCreativeTab(null);
        BlockUxvCore h = new BlockUxvCore("stellar_hearth", "stellar_hearth", "ashen_brick", TileStellarHearth::new);
        BlockUxvCore.Edge he = new BlockUxvCore.Edge(
            "hearth_edge",
            "hearth_edge_straight",
            "hearth_edge_corner",
            "ashen_tile");
        h.setEdge(he);
        hearth = Content.block(h, null);
        hearthEdge = Content.block(he, null);
        he.setCreativeTab(null);
        Content.tile(TileEternalForge.class, "eternal_forge");
        Content.tile(TileStellarHearth.class, "stellar_hearth");
        Content.tile(TileUxvEdge.class, "uxv_edge");

        UxvForged.register();
    }
}
