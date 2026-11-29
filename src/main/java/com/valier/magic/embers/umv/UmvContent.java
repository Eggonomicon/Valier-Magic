package com.valier.magic.embers.umv;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.recipe.EmberValues;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

import cpw.mods.fml.common.FMLCommonHandler;

/**
 * The UMV age's blocks, items, socketables and sets (preInit, after {@link Content#register} and the earlier ages).
 * The four Spacetime sets each name two of Sorcery's constellation gems ({@code sorcery.gem.<name>}) beside three
 * Embers socketables; a set only works once all five member types are registered.
 */
public final class UmvContent {

    private UmvContent() {}

    /** GregTech's voltage tier of UMV. */
    public static final int TIER = 12;
    /** GregTech's ore name of spacetime plates ({@code Materials.SpaceTime}). */
    public static final String SPACETIME_PLATE = "plateSpaceTime";

    public static Block riftBore, riftEdge;
    public static Item runeBefore, runeAfter, catalyst, voidCell;
    /** The Spacetime armour by armour type: helm, coat, greaves, boots. */
    public static final Item[] ARMOUR = new Item[4];
    public static SocketType beforeType, afterType;
    public static SocketSet hindsight, foresight, interval, continuum;
    public static int stencilBefore, stencilAfter;

    public static final UmvEffects.Before BEFORE = new UmvEffects.Before();
    public static final UmvEffects.After AFTER = new UmvEffects.After();
    public static final UmvEffects.Hindsight HINDSIGHT = new UmvEffects.Hindsight();
    public static final UmvEffects.Foresight FORESIGHT = new UmvEffects.Foresight();
    public static final UmvEffects.Interval INTERVAL = new UmvEffects.Interval();
    public static final UmvEffects.Continuum CONTINUUM = new UmvEffects.Continuum();

    /** The five member types of each Spacetime set, in order: Hindsight, Foresight, Interval, Continuum. */
    public static final String[][] SET_TYPES = {
        { "embers.rune_before", "embers.rune_mending", "embers.rune_vigor", "sorcery.gem.aevitas",
            "sorcery.gem.octans" },
        { "embers.rune_after", "embers.rune_sight", "embers.focal_lens", "sorcery.gem.discidia",
            "sorcery.gem.lucerna" },
        { "embers.winding_gears", "embers.rocket_booster", "embers.rune_haste", "sorcery.gem.horologium",
            "sorcery.gem.vicio" },
        { "embers.rune_aeon", "embers.rune_stillness", "embers.eldritch_insignia", "sorcery.gem.ulteria",
            "sorcery.gem.alcara" } };

    /** The four Spacetime sets, in the order of {@link #SET_TYPES}. */
    public static SocketSet[] sets() {
        return new SocketSet[] { hindsight, foresight, interval, continuum };
    }

    /** The index of a Spacetime set (0-3), or -1 for any other set. */
    public static int setIndex(SocketSet s) {
        if (s == hindsight) return 0;
        if (s == foresight) return 1;
        if (s == interval) return 2;
        if (s == continuum) return 3;
        return -1;
    }

    public static void register() {
        // the shared registries the ages open: UMV augments, spacetime runes, the tier-12 (socket tier XIII) frame
        ItemAugment.CRAFTED_TIERS = Math.max(ItemAugment.CRAFTED_TIERS, TIER + 1);
        ItemRune.maxTier = Math.max(ItemRune.maxTier, TIER);
        ItemSocketFrame.CRAFTED.add(TIER);
        TileRuneScribe.PLATES.put(SPACETIME_PLATE, TIER);

        // spacetime runes
        runeBefore = Content.item(new ItemRune("rune_before", "embers.rune_before", 0x8FE3FF));
        runeAfter = Content.item(new ItemRune("rune_after", "embers.rune_after", 0xFF9AD5));
        stencilBefore = ItemRuneStencil.add("before", 0x8FE3FF, () -> runeBefore);
        stencilAfter = ItemRuneStencil.add("after", 0xFF9AD5, () -> runeAfter);
        beforeType = SocketTypes.register(new SocketType("embers.rune_before", SocketKind.RUNE, runeBefore, BEFORE));
        afterType = SocketTypes.register(new SocketType("embers.rune_after", SocketKind.RUNE, runeAfter, AFTER));

        // the four Spacetime sets of five, across both arts (Worldline, the fifth, wakes when all four are worn)
        hindsight = SocketSets.register(new SocketSet("embers.hindsight", HINDSIGHT, SET_TYPES[0]));
        foresight = SocketSets.register(new SocketSet("embers.foresight", FORESIGHT, SET_TYPES[1]));
        interval = SocketSets.register(new SocketSet("embers.interval", INTERVAL, SET_TYPES[2]));
        continuum = SocketSets.register(new SocketSet("embers.continuum", CONTINUUM, SET_TYPES[3]));

        // items
        catalyst = Content.item(new ItemTinted.Catalyst());
        voidCell = Content.item(new ItemTinted.VoidCell());
        EmberValues.EXTRA.put(voidCell, () -> UmvConfig.voidCellEmber);
        for (int t = 0; t < 4; t++) ARMOUR[t] = Content.item(new ItemSpacetimeArmor(t));

        // the Rift Bore
        BlockRiftBore bore = new BlockRiftBore();
        BlockRiftBore.Edge edge = new BlockRiftBore.Edge();
        bore.setEdge(edge);
        riftBore = Content.block(bore, null);
        riftEdge = Content.block(edge, null);
        edge.setCreativeTab(null); // placed by the bore
        Content.tile(TileRiftBore.class, "rift_bore");
        Content.tile(TileRiftEdge.class, "rift_edge");

        UmvForged.register();
        MinecraftForge.EVENT_BUS.register(UmvEvents.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(UmvEvents.INSTANCE); // the delayed effects run on server ticks
    }
}
