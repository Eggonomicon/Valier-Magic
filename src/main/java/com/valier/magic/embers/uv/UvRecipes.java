package com.valier.magic.embers.uv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTier;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.recipe.EmbersRecipes;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;

/**
 * UV recipes (postInit, once GregTech and BartWorks have their ore names): everything is made in a UV assembler (or
 * from UV parts in the grid), from UV circuits, neutronium and Eventide ({@code plateEventide}, falling back to
 * naquadria while Eventide isn't in the build), so GregTech gates every piece at UV.
 */
public final class UvRecipes {

    private UvRecipes() {}

    static final int EUT = (int) TierEU.RECIPE_UV;
    /** Plates a forged head takes: pickaxe 3, axe 3, shovel 1, sword 2 (as the lower metals'). */
    static final int[] HEAD_PLATES = { 3, 3, 1, 2 };
    /** Self-tests: what was added. */
    static int augmentsRaised, eventideHeads;
    static final List<Item> RAISED = new ArrayList<>();

    static String uvCircuit() {
        return OrePrefixes.circuit.get(Materials.UV)
            .toString();
    }

    static String eventide(String prefix, String fallback) {
        return EmbersRecipes.ore(prefix + "Eventide", fallback);
    }

    /** init: the neutronium rune stencils (shaped, as the lower stencils). */
    static void crafting() {
        Object[][] stencils = { { UvContent.stencilEclipse, new ItemStack(Items.nether_star) },
            { UvContent.stencilNadir, new ItemStack(Items.ender_eye) } };
        for (Object[] st : stencils) EmbersRecipes.shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            "plateNeutronium",
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);
    }

    /** postInit: the UV assembler recipes. */
    static void machines() {
        String uv = uvCircuit();
        String neu = "plateNeutronium";
        String ev = eventide("plate", "plateNaquadria");

        // Eventide Socket Frame (tier 8): socket tier IX at the Celestial Socketing Altar
        EmbersRecipes.assemblerAt(new ItemStack(Content.socketFrame, 1, UvContent.UV), 30, EUT, neu, 4, ev, 2, uv, 1);

        // every augment raised to UV (ZPM 7 -> UV 8), from whichever ages are in the build
        RAISED.clear();
        for (Object key : Item.itemRegistry.getKeys()) {
            if (!(Item.itemRegistry.getObject(key) instanceof ItemAugment a) || a.firstTier > UvContent.UV - 1)
                continue;
            EmbersRecipes.assemblerAt(
                new ItemStack(a, 1, UvContent.UV),
                30,
                EUT,
                new ItemStack(a, 1, UvContent.UV - 1),
                neu,
                2,
                ev,
                1,
                uv,
                1);
            RAISED.add(a);
            augmentsRaised++;
        }

        // Starfire Core: the reactor's heart (and the charger's)
        EmbersRecipes.assemblerAt(
            new ItemStack(UvContent.starfireCore),
            40,
            EUT,
            ev,
            4,
            uv,
            2,
            ItemList.Emitter_UV.get(1),
            new ItemStack(Content.crystalEmber, 8),
            EmbersRecipes.ore("gemExquisiteAquamarine", "gemAquamarine"),
            4);

        // Starfire Reactor: a UV hull, a field generator, Eventide and neutronium, the core, an Ember Prism
        EmbersRecipes.assemblerAt(
            new ItemStack(UvContent.starfireReactor),
            60,
            EUT,
            ItemList.Hull_UV.get(1),
            ItemList.Field_Generator_UV.get(1),
            new ItemStack(UvContent.starfireCore, 2),
            new ItemStack(Content.emberPrism),
            ev,
            8,
            neu,
            8,
            uv,
            4);

        // Ember Charger Mk II: a UV hull around a Crystal Cell
        EmbersRecipes.assemblerAt(
            new ItemStack(UvContent.emberChargerMk2),
            40,
            EUT,
            ItemList.Hull_UV.get(1),
            new ItemStack(EvContent.crystalCell),
            new ItemStack(UvContent.starfireCore),
            ev,
            4,
            uv,
            2);

        // Grand Cartridge: eight Mantle Jars bound in Eventide
        EmbersRecipes.assemblerAt(
            new ItemStack(UvContent.grandCartridge),
            30,
            EUT,
            new ItemStack(Content.emberJar, 8),
            ev,
            4,
            neu,
            2,
            uv,
            1,
            new ItemStack(Blocks.glass, 4));

        eventideHeads();
    }

    /** Eventide forged heads from plates over a part stamp (the mould is kept), at UV; only with Eventide's stats. */
    static void eventideHeads() {
        String plate = "plateEventide";
        if (OreDictionary.getOres(plate)
            .isEmpty() || !ForgedMaterials.known("Eventide")) {
            EmbersModule.LOG.info("Valier Embers UV: no Eventide plates or tool stats, Eventide heads are left out");
            return;
        }
        for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) {
            GTValues.RA.stdBuilder()
                .itemInputs(new Object[] { plate, HEAD_PLATES[k] }, new ItemStack(ForgedTier.partStamp, 0, k))
                .itemOutputs(ToolParts.make(k, "Eventide"))
                .duration((10 + 5 * HEAD_PLATES[k]) * 20)
                .eut(EUT)
                .addTo(RecipeMaps.assemblerRecipes);
            eventideHeads++;
        }
    }
}
