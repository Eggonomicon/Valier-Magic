package com.valier.magic.embers.luv;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.TraitEffects;
import com.valier.magic.embers.hybrid.BlockHybrid;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/** The LuV age's items, blocks, tile entities and socketables (preInit, after {@link Content#register}). */
public final class LuvContent {

    private LuvContent() {}

    /** The LuV hybrid alloy's name in the forged-tool API (Valier Sorcery's Werkstoff, "Dawnforged Steel"). */
    public static final String DAWNFORGED = "DawnforgedSteel";

    // items
    public static Item emberCartridge, cinderJet, inflictorGem, runePhasing, runeRebirth, forgedHammer, forgedExcavator;
    // blocks
    public static Block dawnReactor, dawnEdge, emberCharger;
    // socketables
    public static SocketType cinderJetType, inflictorGemType, phasingType, rebirthType;
    public static final LuvEffects.CinderJet JET = new LuvEffects.CinderJet();
    public static final LuvEffects.InflictorGem INFLICTOR = new LuvEffects.InflictorGem();
    public static final LuvEffects.Phasing PHASING = new LuvEffects.Phasing();
    public static final LuvEffects.Rebirth REBIRTH = new LuvEffects.Rebirth();
    /** Rune Stencil damage values of the HSS-G runes. */
    public static int stencilPhasing, stencilRebirth;

    public static void register() {
        // the shared registries the ages open: LuV augments, HSS-G runes, the tier-6 Socket Frame (socket tier VII)
        ItemAugment.CRAFTED_TIERS = Math.max(ItemAugment.CRAFTED_TIERS, 7);
        ItemRune.maxTier = Math.max(ItemRune.maxTier, 6);
        ItemSocketFrame.CRAFTED.add(6);
        TileRuneScribe.PLATES.put("plateHSSG", 6);

        emberCartridge = Content.item(new ItemEmberCartridge());
        cinderJet = Content.item(new ItemAugment("cinder_jet", "embers.cinder_jet", 6))
            .setTextureName("valiermagic:embers/jet_augment");
        inflictorGem = Content.item(new ItemAugment("inflictor_gem", "embers.inflictor_gem", 6));
        runePhasing = Content.item(new ItemRune("rune_phasing", "embers.rune_phasing", 0x9060F0));
        runeRebirth = Content.item(new ItemRune("rune_rebirth", "embers.rune_rebirth", 0xF09040));
        stencilPhasing = ItemRuneStencil.add("phasing", 0x9060F0, () -> runePhasing);
        stencilRebirth = ItemRuneStencil.add("rebirth", 0xF09040, () -> runeRebirth);

        cinderJetType = SocketTypes.register(new SocketType("embers.cinder_jet", SocketKind.AUGMENT, cinderJet, JET));
        inflictorGemType = SocketTypes
            .register(new SocketType("embers.inflictor_gem", SocketKind.AUGMENT, inflictorGem, INFLICTOR));
        phasingType = SocketTypes
            .register(new SocketType("embers.rune_phasing", SocketKind.RUNE, runePhasing, PHASING));
        rebirthType = SocketTypes
            .register(new SocketType("embers.rune_rebirth", SocketKind.RUNE, runeRebirth, REBIRTH));

        // the forged hammer and excavator: tool kinds 4 and 5 of the forged-tool API
        forgedHammer = Content.item(new ItemForgedAoe(4));
        forgedExcavator = Content.item(new ItemForgedAoe(5));
        ForgedTools.TOOLS[4] = forgedHammer;
        ForgedTools.TOOLS[5] = forgedExcavator;
        // Dawnforged steel's traits: Dawnstone's kindling at the LuV level, and a half radiant from its forging
        ForgedMaterials.addTrait(DAWNFORGED, TraitEffects.KINDLING, 7, 1.0);
        ForgedMaterials.addTrait(DAWNFORGED, TraitEffects.RADIANT, 7, 0.5);

        dawnReactor = Content.block(new BlockDawnReactor(), null);
        dawnEdge = Content.block(new BlockDawnReactor.Edge(), null);
        dawnEdge.setCreativeTab(null); // placed by the reactor
        emberCharger = Content.block(
            new BlockHybrid(Material.iron, "ember_charger", "ember_charger", "dawnstone_plate", TileEmberCharger::new)
                .setHardness(3.5f),
            null);

        Content.tile(TileDawnReactor.class, "dawn_reactor");
        Content.tile(TileDawnEdge.class, "dawn_edge");
        Content.tile(TileEmberCharger.class, "ember_charger");
    }

    /**
     * The material the LuV heads are made of: Dawnforged steel, or HSS-G (its GregTech half) while Valier Sorcery's
     * material isn't in the build. Asked for in postInit, once the Werkstoffs exist.
     */
    public static String headMaterial() {
        return ForgedMaterials.known(DAWNFORGED) ? DAWNFORGED : "HSSG";
    }
}
