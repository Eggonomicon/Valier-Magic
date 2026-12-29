package com.valier.magic.embers.uev;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.block.BlockSimple;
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
 * The UEV age's blocks, items, socketables and sets (preInit, after {@link Content#register} and the earlier ages),
 * and the shared registries it opens: the tier-10 Socket Frame (socket tier XI), infinity runes (tier 10) at the Rune
 * Scribe from infinity plates, augments raised to UEV.
 * <p>
 * Its eleven new blocks and items: the Heart of the Forge, its edge, the Starforged Frame (its cradle), the Heartfire
 * Catalyst, the Reawakened Motive Core, the Confluence Crown, the Runes of Genesis and Ending, the Starforged Jar, and
 * two UEV augments (Flame Shield, Explosion Charm). The Genesis Cycle set names two of Sorcery's constellation gems
 * ({@code sorcery.gem.<name>}); it only works once all five member types are registered.
 */
public final class UevContent {

    private UevContent() {}

    /** GregTech's voltage tier of UEV. */
    public static final int TIER = 10;

    public static Block heart, heartEdge, frame;
    public static Item catalyst, reawakenedCore, crown, runeGenesis, runeEnding, jar, flameShield, explosionCharm;
    public static SocketType genesisType, endingType, flameShieldType, explosionCharmType;
    public static SocketSet genesisCycle;
    public static int stencilGenesis, stencilEnding;

    public static final UevEffects.Genesis GENESIS = new UevEffects.Genesis();
    public static final UevEffects.Ending ENDING = new UevEffects.Ending();
    public static final UevEffects.FlameShield FLAME_SHIELD = new UevEffects.FlameShield();
    public static final UevEffects.ExplosionCharm CHARM = new UevEffects.ExplosionCharm();
    public static final UevEffects.GenesisCycle CYCLE = new UevEffects.GenesisCycle();

    /** The Genesis Cycle's five members: life and death, flame, growth and ruin. */
    public static final String[] CYCLE_TYPES = { "embers.rune_genesis", "embers.rune_ending", "embers.flame_shield",
        "sorcery.gem.aevitas", "sorcery.gem.evorsio" };

    public static void register() {
        // the shared registries the ages open: UEV augments, infinity runes, the tier-10 (socket tier XI) frame
        ItemAugment.CRAFTED_TIERS = Math.max(ItemAugment.CRAFTED_TIERS, TIER + 1);
        ItemRune.maxTier = Math.max(ItemRune.maxTier, TIER);
        ItemSocketFrame.CRAFTED.add(TIER);
        TileRuneScribe.PLATES.put("plateInfinity", TIER);

        // items
        catalyst = Content.item(new ItemSimple("heartfire_catalyst", "alchemic_seed"));
        reawakenedCore = Content.item(new ItemSimple("reawakened_core", "sigil_sun"));
        crown = Content.item(new ItemConfluenceCrown());
        jar = Content.item(new ItemStarforgedJar());

        // infinity runes
        runeGenesis = Content.item(new ItemRune("rune_genesis", "embers.rune_genesis", 0xFFF4C0));
        runeEnding = Content.item(new ItemRune("rune_ending", "embers.rune_ending", 0x5A1030));
        stencilGenesis = ItemRuneStencil.add("genesis", 0xFFF4C0, () -> runeGenesis);
        stencilEnding = ItemRuneStencil.add("ending", 0x5A1030, () -> runeEnding);
        genesisType = SocketTypes
            .register(new SocketType("embers.rune_genesis", SocketKind.RUNE, runeGenesis, GENESIS));
        endingType = SocketTypes.register(new SocketType("embers.rune_ending", SocketKind.RUNE, runeEnding, ENDING));

        // UEV augments
        flameShield = Content.item(new ItemAugment("flame_shield", "embers.flame_shield", TIER));
        explosionCharm = Content.item(new ItemAugment("explosion_charm", "embers.explosion_charm", TIER));
        flameShieldType = SocketTypes
            .register(new SocketType("embers.flame_shield", SocketKind.AUGMENT, flameShield, FLAME_SHIELD));
        explosionCharmType = SocketTypes
            .register(new SocketType("embers.explosion_charm", SocketKind.AUGMENT, explosionCharm, CHARM));

        // the hybrid set of the age
        genesisCycle = SocketSets.register(new SocketSet("embers.genesis_cycle", CYCLE, CYCLE_TYPES));

        // the Heart of the Forge, its edge and its cradle
        BlockUevCore h = new BlockUevCore(
            "heart_of_the_forge",
            "heart_of_the_forge",
            "archaic_tile",
            TileHeartForge::new);
        BlockUevCore.Edge he = new BlockUevCore.Edge(
            "heart_edge",
            "heart_edge_straight",
            "heart_edge_corner",
            "archaic_tile");
        h.setEdge(he);
        heart = Content.block(h, null);
        heartEdge = Content.block(he, null);
        he.setCreativeTab(null); // placed by the centre
        frame = Content.block(
            new BlockSimple(Material.iron, "starforged_frame", "starforged_frame", null).modelled()
                .setHardness(6f)
                .setResistance(120f)
                .setLightLevel(0.4f),
            null);
        frame.setStepSound(Block.soundTypeMetal);
        Content.tile(TileHeartForge.class, "heart_of_the_forge");
        Content.tile(TileUevEdge.class, "uev_edge");

        MinecraftForge.EVENT_BUS.register(UevCrown.EVENTS);
        UevForged.register();
    }
}
