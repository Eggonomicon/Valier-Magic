package com.valier.magic.confluence.codex;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Page;
import com.valier.magic.codex.Unlock;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.alchemy.AlchemyContent;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorContent;

/**
 * Confluence Alchemy's research (1.2, Embers' part) on the Confluence tab, rows 10 and 11 by GT age: the Athanor,
 * Calcination and Fusion at LV; Conjunction, the coils and the essences at MV; Anima, the Vapour Censer and the three
 * infusion Workings at HV; the Grand Athanor at LuV. Row 12 is Sorcery's (Distillation, the Star Retort), row 13 the
 * crops.
 */
public final class AlchemyResearch {

    private AlchemyResearch() {}

    static final String P = ConfluenceResearch.P;

    static ItemStack salt(Aspect a) {
        return new ItemStack(ConfluenceContent.aspectSalt, 1, a.ordinal());
    }

    public static void register() {
        int lv = ConfluenceResearch.col(1), mv = ConfluenceResearch.col(2), hv = ConfluenceResearch.col(3),
            luv = ConfluenceResearch.col(6);
        ConfluenceResearch.entry("athanor", lv, 11, new ItemStack(AthanorContent.controller))
            .requires(P + "quintessence")
            .unlock(Unlock.gtTier(1))
            .pages(
                ConfluenceResearch.text("athanor", 1),
                ConfluenceResearch.text("athanor", 2),
                structure(),
                Page.recipe(new ItemStack(AthanorContent.controller)),
                Page.recipe(new ItemStack(AthanorContent.casing)),
                Page.recipe(new ItemStack(AthanorContent.coil, 1, 0), "Assembler"),
                ConfluenceResearch.text("athanor", 3),
                Page.recipe(new ItemStack(AthanorContent.hatch, 1, 4)),
                Page.recipe(new ItemStack(AthanorContent.hatch, 1, 5)))
            .round();
        ConfluenceResearch.entry("calcination", lv + 1, 11, salt(Aspect.IRON))
            .requires(P + "athanor")
            .unlock(Unlock.event("confluence.athanor.formed"), Unlock.gtTier(1))
            .pages(
                ConfluenceResearch.text("calcination", 1),
                Page.recipe(salt(Aspect.IRON), "Athanor: Calcination"),
                ConfluenceResearch.text("calcination", 2));
        ConfluenceResearch.entry("athanor_fusion", lv, 10, new ItemStack(ConfluenceContent.crystal))
            .requires(P + "athanor")
            .unlock(Unlock.event("confluence.athanor.formed"), Unlock.gtTier(1))
            .pages(ConfluenceResearch.text("athanor_fusion", 1), ConfluenceResearch.text("athanor_fusion", 2));
        ConfluenceResearch.entry("conjunction", mv, 11, new ItemStack(AthanorContent.emberglass))
            .requires(P + "calcination")
            .unlock(Unlock.gtTier(2))
            .pages(
                ConfluenceResearch.text("conjunction", 1),
                Page.recipe(new ItemStack(AthanorContent.emberglass), "Athanor: Conjunction"),
                ConfluenceResearch.text("conjunction", 2),
                Page.recipe(new ItemStack(AthanorContent.kindledCore, 1, 0), "Athanor: Conjunction"));
        ConfluenceResearch.entry("athanor_coils", mv, 10, new ItemStack(AthanorContent.coil, 1, 1))
            .requires(P + "conjunction")
            .unlock(Unlock.gtTier(2))
            .pages(
                ConfluenceResearch.text("athanor_coils", 1),
                Page.recipe(new ItemStack(AthanorContent.coil, 1, 1), "Athanor: Conjunction"),
                ConfluenceResearch.text("athanor_coils", 2));
        ConfluenceResearch.entry("essences", mv + 1, 11, new ItemStack(AlchemyContent.ampoule))
            .requires(P + "conjunction")
            .unlock(Unlock.gtTier(2))
            .pages(
                ConfluenceResearch.text("essences", 1),
                ConfluenceResearch.text("essences", 2),
                Page.recipe(new ItemStack(AlchemyContent.vessel)),
                ConfluenceResearch.text("essences", 3),
                Page.recipe(new ItemStack(AlchemyContent.ampoule)),
                ConfluenceResearch.text("essences", 4));
        ConfluenceResearch.entry("anima", hv, 11, new ItemStack(AthanorContent.anima))
            .requires(P + "conjunction", P + "ring_2")
            .unlock(Unlock.gtTier(3))
            .pages(ConfluenceResearch.text("anima", 1), Page.recipe(new ItemStack(AthanorContent.anima), "Athanor"));
        ConfluenceResearch.entry("vapour_censer", hv, 10, new ItemStack(AlchemyContent.censer))
            .requires(P + "essences")
            .unlock(Unlock.gtTier(3))
            .pages(ConfluenceResearch.text("vapour_censer", 1), Page.recipe(new ItemStack(AlchemyContent.censer)));
        ConfluenceResearch.entry("infusion", hv + 1, 11, new ItemStack(net.minecraft.init.Items.diamond_sword))
            .requires(P + "anima")
            .unlock(Unlock.event("confluence.infusion"), Unlock.gtTier(3))
            .pages(
                ConfluenceResearch.text("infusion", 1),
                ConfluenceResearch.text("infusion", 2),
                ConfluenceResearch.text("infusion", 3),
                ConfluenceResearch.text("infusion", 4));
        ConfluenceResearch.entry("self_infusion", hv + 1, 10, new ItemStack(AthanorContent.anima))
            .requires(P + "infusion")
            .unlock(Unlock.event("confluence.self_infusion"), Unlock.gtTier(3))
            .pages(ConfluenceResearch.text("self_infusion", 1), ConfluenceResearch.text("self_infusion", 2));
        ConfluenceResearch.entry("unbinding", hv + 2, 11, salt(Aspect.LEAD))
            .requires(P + "infusion")
            .unlock(Unlock.event("confluence.unbinding"), Unlock.gtTier(3))
            .pages(ConfluenceResearch.text("unbinding", 1));
        ConfluenceResearch.entry("grand_athanor", luv, 11, new ItemStack(AthanorContent.coil, 1, 5))
            .requires(P + "athanor_coils")
            .unlock(Unlock.gtTier(6))
            .pages(ConfluenceResearch.text("grand_athanor", 1), ConfluenceResearch.text("grand_athanor", 2));
        crops(mv, hv);
        sorcery(lv, mv, hv);
    }

    /**
     * Sorcery's 1.2 pieces (its texts, Embers' layout), row 12: Distillation with the Starlight Lens Hatch and the Star
     * Retort at LV, Attunement Lattices at MV, the GT star fractions at HV; row 13 its sky crops (CropsNH only).
     * Skipped in a build without Sorcery.
     */
    static void sorcery(int lv, int mv, int hv) {
        net.minecraft.block.Block lens = cpw.mods.fml.common.registry.GameRegistry
            .findBlock("valiermagic", "starlight_lens_hatch"),
            retort = cpw.mods.fml.common.registry.GameRegistry.findBlock("valiermagic", "star_retort");
        net.minecraft.item.Item lattice = cpw.mods.fml.common.registry.GameRegistry
            .findItem("valiermagic", "attunement_lattice"),
            component = cpw.mods.fml.common.registry.GameRegistry.findItem("valiermagic", "sorcery_component");
        if (lens == null || retort == null || lattice == null) return;
        ConfluenceResearch.entry("star_distillation", lv + 1, 12, new ItemStack(lens))
            .requires(P + "athanor")
            .unlock(Unlock.gtTier(1))
            .pages(
                ConfluenceResearch.text("star_distillation", 1),
                Page.recipe(new ItemStack(lens)),
                ConfluenceResearch.text("star_distillation", 2),
                Page.recipe(salt(Aspect.AEVITAS), "Athanor: Distillation"));
        ConfluenceResearch.entry("star_retort", lv, 12, new ItemStack(retort))
            .requires(P + "star_distillation")
            .unlock(Unlock.gtTier(1))
            .pages(ConfluenceResearch.text("star_retort", 1), Page.recipe(new ItemStack(retort)));
        ConfluenceResearch.entry("attunement_lattices", mv, 12, new ItemStack(lattice, 1, 1))
            .requires(P + "conjunction", P + "star_distillation")
            .unlock(Unlock.gtTier(2))
            .pages(
                ConfluenceResearch.text("attunement_lattices", 1),
                Page.recipe(new ItemStack(lattice, 1, 1), "Athanor: Conjunction"));
        ConfluenceResearch
            .entry("star_fractions", hv, 12, component != null ? new ItemStack(component, 1, 6) : new ItemStack(lens))
            .requires(P + "star_distillation")
            .unlock(Unlock.gtTier(3))
            .pages(ConfluenceResearch.text("star_fractions", 1), ConfluenceResearch.text("star_fractions", 2));
        if (cpw.mods.fml.common.Loader.isModLoaded("cropsnh") && component != null)
            ConfluenceResearch.entry("sky_crops", lv, 13, new ItemStack(component, 1, 5))
                .requires(P + "star_distillation")
                .unlock(Unlock.gtTier(1))
                .pages(
                    ConfluenceResearch.text("sky_crops", 1),
                    Page.item(new ItemStack(component, 1, 4), "valiermagic.research.confluence.sky_crops.starmetal"));
    }

    /** Row 13, with CropsNH only: Embers' three crops (Sorcery's sit beside them). */
    static void crops(int mv, int hv) {
        if (!cpw.mods.fml.common.Loader.isModLoaded("cropsnh")) return;
        ConfluenceResearch
            .entry(
                "embers_crops",
                mv,
                13,
                new ItemStack(com.valier.magic.confluence.alchemy.EmbersCrops.dawnstoneOreberry))
            .requires(P + "calcination")
            .unlock(Unlock.gtTier(2))
            .pages(
                ConfluenceResearch.text("embers_crops", 1),
                Page.item(
                    new ItemStack(com.valier.magic.confluence.alchemy.EmbersCrops.dawnstoneOreberry),
                    "valiermagic.research.confluence.embers_crops.dawnstone"),
                Page.item(
                    new ItemStack(com.valier.magic.confluence.alchemy.EmbersCrops.emberCrystalBlock),
                    "valiermagic.research.confluence.embers_crops.emberina"),
                Page.recipe(new ItemStack(com.valier.magic.confluence.alchemy.EmbersCrops.emberCrystalBlock)));
        ConfluenceResearch
            .entry(
                "quintessence_bloom",
                hv,
                13,
                new ItemStack(com.valier.magic.confluence.alchemy.EmbersCrops.quintessencePetal))
            .requires(P + "embers_crops")
            .unlock(Unlock.gtTier(3))
            .pages(
                ConfluenceResearch.text("quintessence_bloom", 1),
                Page.recipe(
                    new ItemStack(com.valier.magic.confluence.alchemy.EmbersCrops.quintessencePetal),
                    "Extractor"));
    }

    /** The 3x3x3 Athanor, bottom layer first: K casing or hatch, C coil, A the controller (facing you). */
    static Page structure() {
        String[][] layers = { { "KKK", "KKK", "KAK" }, { "CCC", "C C", "CCC" }, { "KKK", "KKK", "KKK" } };
        Map<Character, ItemStack> legend = new HashMap<>();
        legend.put('K', new ItemStack(AthanorContent.casing));
        legend.put('C', new ItemStack(AthanorContent.coil, 1, 0));
        legend.put('A', new ItemStack(AthanorContent.controller));
        return Page.multiblock("valiermagic.research.confluence.athanor.layers", layers, legend);
    }
}
