package com.valier.magic.embers.iv;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.worldgen.Features;

/** The IV age's items, blocks, tile entities, socketables, the astral trait and the geysers (preInit). */
public final class IvContent {

    private IvContent() {}

    // items
    public static Item grandhammer, tyrfing, astraliteRotor, runeSight, runeAnchoring;
    // blocks
    public static Block emberTurbine, turbineEdge, archaicGeyser, geyserTap, beamCannon;
    // socketables
    public static SocketType sightType, anchoringType;
    public static final IvEffects.Sight SIGHT = new IvEffects.Sight();
    public static final IvEffects.Anchoring ANCHORING = new IvEffects.Anchoring();
    public static final IvEffects.Astral ASTRAL = new IvEffects.Astral();
    /** Rune Stencil damage values of the tungstensteel runes. */
    public static int stencilSight, stencilAnchoring;
    /** Astralite's material name for forged parts (its ore dictionary suffix). */
    public static final String ASTRALITE = "Astralite";

    /**
     * IV weapons: harvest level 5, durability 10240 (EV's 5120 doubled), speed 16; the Grandhammer hits for 13, Tyrfing
     * for 10.
     */
    static Item.ToolMaterial hammerMaterial, tyrfingMaterial;

    public static void register() {
        // the shared registries the ages open: IV augments, tungstensteel runes, the tier-5 Socket Frame
        ItemAugment.CRAFTED_TIERS = Math.max(ItemAugment.CRAFTED_TIERS, 6);
        ItemRune.maxTier = Math.max(ItemRune.maxTier, 5);
        ItemSocketFrame.CRAFTED.add(5);

        hammerMaterial = EnumHelper.addToolMaterial("VALIER_GRANDHAMMER", 5, 10240, 16f, 9f, 15);
        tyrfingMaterial = EnumHelper.addToolMaterial("VALIER_TYRFING", 5, 10240, 16f, 6f, 18);
        grandhammer = Content.item(new ItemGrandhammer(hammerMaterial));
        tyrfing = Content.item(new ItemTyrfing(tyrfingMaterial));
        astraliteRotor = Content.item(new ItemSimple("astralite_rotor"));
        runeSight = Content.item(new ItemRune("rune_sight", "embers.rune_sight", 0x90E0FF));
        runeAnchoring = Content.item(new ItemRune("rune_anchoring", "embers.rune_anchoring", 0x707890));
        stencilSight = ItemRuneStencil.add("sight", 0x90E0FF, () -> runeSight);
        stencilAnchoring = ItemRuneStencil.add("anchoring", 0x707890, () -> runeAnchoring);
        sightType = SocketTypes.register(new SocketType("embers.rune_sight", SocketKind.RUNE, runeSight, SIGHT));
        anchoringType = SocketTypes
            .register(new SocketType("embers.rune_anchoring", SocketKind.RUNE, runeAnchoring, ANCHORING));

        emberTurbine = Content.block(new BlockEmberTurbine(), null);
        turbineEdge = Content.block(new BlockEmberTurbine.Edge(), null);
        turbineEdge.setCreativeTab(null); // placed by the turbine
        archaicGeyser = Content.block(new BlockArchaicGeyser(), null);
        geyserTap = Content
            .block(new BlockIv("geyser_tap", "geyser_tap", "ember_funnel_side", TileGeyserTap::new, false), null);
        beamCannon = Content
            .block(new BlockIv("beam_cannon", "beam_cannon", "beam_cannon", TileBeamCannon::new, true), null);
        Content.tile(TileEmberTurbine.class, "ember_turbine");
        Content.tile(TileArchaicGeyser.class, "archaic_geyser");
        Content.tile(TileGeyserTap.class, "geyser_tap");
        Content.tile(TileBeamCannon.class, "beam_cannon");

        // forged tools: Astralite parts carry the astral trait (level 6, as a grade-I IV socketable)
        ToolTraits.register(IvEffects.ASTRAL, ASTRAL);
        ForgedMaterials.addTrait(ASTRALITE, IvEffects.ASTRAL, 6, 1.0);

        Features.register(new ArchaicGeyserFeature());
    }

    /** An Astralite plate, or (while Astralite isn't in the build) the tungstensteel plate the recipes fall back to. */
    static boolean isAstralitePlate(ItemStack s) {
        if (s == null) return false;
        for (int id : OreDictionary.getOreIDs(s)) {
            String n = OreDictionary.getOreName(id);
            if ("plateAstralite".equals(n) || "plateTungstenSteel".equals(n)) return true;
        }
        return false;
    }

    /** Whether forged parts can be made of Astralite (the material is in the build and has tool stats). */
    public static boolean astraliteParts() {
        return ToolParts.item != null && ForgedMaterials.known(ASTRALITE);
    }
}
