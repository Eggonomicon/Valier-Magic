package com.valier.magic.embers.forged;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.recipe.EmbersRecipes;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;

/**
 * Part stamps by hand (caminite blend in the part's outline, fired in a furnace), and heads of the higher metals in a
 * GregTech assembler: plates of the metal over a fired part stamp (the mould, not used up), at that metal's voltage, so
 * GregTech gates the high materials (steel LV; aluminium, Starmetal, Duskmetal MV; stainless steel HV; titanium and
 * Sunsteel EV). Bindings and handles of those metals are GT rings and rods themselves.
 */
final class ForgedRecipes {

    private ForgedRecipes() {}

    /** Plates a head takes in the assembler: pickaxe 3, axe 3, shovel 1, sword 2. */
    static final int[] HEAD_PLATES = { 3, 3, 1, 2 };
    /** Recipe EU/t by voltage tier; above EV, GregTech's own (ZPM 122880). */
    static final int[] EUT = { 8, 30, 120, 480, 1920 };
    /** Recipes added (for the self-test). */
    static int assembled;

    /** init: stamp shapes (B = caminite blend), each unlike the Bar, Plate and Flat Stamps' and unlike each other. */
    static void crafting() {
        Object[][] shapes = { { "BBB", " B " }, // pickaxe head
            { "BB", "B " }, // axe head
            { "B", "B" }, // shovel head
            { "  B", " B ", "B  " }, // sword head
            { "B B", " B " }, // binding
            { "B", "B", "B" } }; // handle
        for (int k = 0; k < ToolParts.KINDS; k++) {
            Object[] shape = shapes[k];
            Object[] recipe = new Object[shape.length + 2];
            System.arraycopy(shape, 0, recipe, 0, shape.length);
            recipe[shape.length] = 'B';
            recipe[shape.length + 1] = Content.blendCaminite;
            EmbersRecipes.shaped(new ItemStack(ForgedTier.partStampRaw, 1, k), recipe);
            GameRegistry.addSmelting(
                new ItemStack(ForgedTier.partStampRaw, 1, k),
                new ItemStack(ForgedTier.partStamp, 1, k),
                0.35f);
        }
    }

    /** postInit: GT assembler heads, for each metal whose plates exist. */
    static void machines() {
        meshes();
        for (Object[] m : ForgedMaterials.ASSEMBLED) {
            String metal = (String) m[0];
            int tier = (Integer) m[1];
            String plate = "plate" + metal;
            if (OreDictionary.getOres(plate)
                .isEmpty() || !ForgedMaterials.known(metal)) {
                EmbersModule.LOG
                    .info("Forged tools: no {} (or no tool stats), its assembler heads are left out", plate);
                continue;
            }
            for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) {
                ItemStack mould = new ItemStack(ForgedTier.partStamp, 0, k); // size 0: not used up
                GTValues.RA.stdBuilder()
                    .itemInputs(new Object[] { plate, HEAD_PLATES[k] }, mould)
                    .itemOutputs(ToolParts.make(k, metal))
                    .duration((5 + 3 * HEAD_PLATES[k]) * 20)
                    .eut(tier < EUT.length ? EUT[tier] : (int) gregtech.api.enums.GTValues.VP[tier])
                    .addTo(RecipeMaps.assemblerRecipes);
                assembled++;
            }
        }
        EmbersModule.LOG.info("Forged tools: {} assembler head recipes", assembled);
    }

    /**
     * Reinforcing Mesh I-III in GregTech assemblers at MV, HV and EV: the age's plates, a hybrid metal's and the age's
     * circuit (each guarded with a fallback while that metal isn't in the build).
     */
    static void meshes() {
        Object[][] tiers = {
            { "plateAluminium", EmbersRecipes.ore("plateDuskmetal", "plateSteel"), "circuitGood", 120 },
            { "plateStainlessSteel", EmbersRecipes.ore("plateStarmetal", "plateElectrum"), "circuitAdvanced", 480 },
            { "plateTitanium", EmbersRecipes.ore("plateSunsteel", EmbersRecipes.ore("plateDuskmetal", "plateTitanium")),
                "circuitData", 1920 } };
        for (int l = 1; l <= ForgedTools.MAX_REINFORCED; l++) {
            Object[] t = tiers[l - 1];
            EmbersRecipes.assemblerAt(
                new ItemStack(ForgedTier.reinforcingMesh, 1, l),
                20 + 10 * l,
                (Integer) t[3],
                (String) t[0],
                4,
                (String) t[1],
                2,
                (String) t[2],
                1);
        }
    }
}
