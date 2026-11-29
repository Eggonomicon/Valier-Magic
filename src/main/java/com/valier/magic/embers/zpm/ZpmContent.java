package com.valier.magic.embers.zpm;

import net.minecraft.block.Block;
import net.minecraft.item.Item;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * The ZPM age's items, blocks, tile entities, socketables and forged-tool additions (preInit, after
 * {@link Content#register} and the forged age).
 */
public final class ZpmContent {

    private ZpmContent() {}

    /** Nova alloy, ZPM's hybrid material (Valier Sorcery's registrar; ore names {@code <prefix>NovaAlloy}). */
    public static final String NOVA = "NovaAlloy";
    /** The ember core's material: Nova alloy, else the first of these with tool stats (while Nova isn't built). */
    static final String[] CORE_MATERIALS = { NOVA, "NaquadahAlloy", "Naquadah", "Osmiridium", "TungstenSteel" };
    public static final String NOVA_TRAIT = "embers.nova";

    // items
    public static Item starlitPart, emberCore, runeStorm, runeStillwater;
    // blocks
    public static Block infusionMatrix, infusionEdge;
    // socketables
    public static SocketType stormType, stillwaterType;
    public static final ZpmEffects.Storm STORM = new ZpmEffects.Storm();
    public static final ZpmEffects.Stillwater STILLWATER = new ZpmEffects.Stillwater();
    public static final ZpmEffects.Nova NOVA_EFFECT = new ZpmEffects.Nova();
    /** Rune Stencil damage values of the naquadah runes. */
    public static int stencilStorm, stencilStillwater;

    public static void register() {
        // the shared registries the ages open: ZPM augments, naquadah runes, the tier-7 Socket Frame (socket tier VIII)
        ItemAugment.CRAFTED_TIERS = Math.max(ItemAugment.CRAFTED_TIERS, 8);
        ItemRune.maxTier = Math.max(ItemRune.maxTier, 7);
        ItemSocketFrame.CRAFTED.add(7);
        TileRuneScribe.PLATES.put("plateNaquadah", 7);

        starlitPart = Content.item(new ItemStarlitPart());
        emberCore = Content.item(new ItemEmberCore());
        runeStorm = Content.item(new ItemRune("rune_storm", "embers.rune_storm", 0x80B8FF));
        runeStillwater = Content.item(new ItemRune("rune_stillwater", "embers.rune_stillwater", 0x2E6FD0));
        stencilStorm = ItemRuneStencil.add("storm", 0x80B8FF, () -> runeStorm);
        stencilStillwater = ItemRuneStencil.add("stillwater", 0x2E6FD0, () -> runeStillwater);
        stormType = SocketTypes.register(new SocketType("embers.rune_storm", SocketKind.RUNE, runeStorm, STORM));
        stillwaterType = SocketTypes
            .register(new SocketType("embers.rune_stillwater", SocketKind.RUNE, runeStillwater, STILLWATER));

        infusionMatrix = Content.block(new BlockInfusionMatrix(), null);
        infusionEdge = Content.block(new BlockInfusionMatrix.Edge(), null);
        infusionEdge.setCreativeTab(null); // placed by the centre only
        Content.tile(TileInfusionMatrix.class, "ember_infusion_matrix");

        // forged tools: the ember core (the fourth part), Nova alloy heads (ZPM assembler) and Nova's trait
        ToolParts.coreItem = emberCore;
        ForgedMaterials.addAssembled(NOVA, 7);
        ForgedMaterials.addSample(NOVA);
        ToolTraits.register(NOVA_TRAIT, NOVA_EFFECT);
        ForgedMaterials.addTrait(NOVA, NOVA_TRAIT, 8, 1.0);
    }

    /** The ember core's material now: Nova alloy if it has tool stats, else a stand-in; null if none has. */
    public static String coreMaterial() {
        for (String m : CORE_MATERIALS) if (ForgedMaterials.known(m)) return m;
        return null;
    }
}
