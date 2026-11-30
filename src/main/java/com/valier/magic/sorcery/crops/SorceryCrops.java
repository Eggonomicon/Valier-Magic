package com.valier.magic.sorcery.crops;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.valier.magic.confluence.crops.ConfluenceCrops;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.block.BlockCrystalStorage;
import com.valier.magic.sorcery.item.ItemComponent;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Sorcery's CropsNH crops (1.2): the Starmetal Oreberry, Aquamarina and Petrastra, each needing its material's block
 * under it, bred from crops GTNH players already grow, with small yields (a slow second source, never a bypass of GT
 * processing, and no ore duplication). The storage blocks and produce exist with or without CropsNH; the crops only
 * with it ({@link SorceryCropCards}).
 */
public final class SorceryCrops {

    private SorceryCrops() {}

    /** After the blocks and items are registered. */
    public static void preInit() {
        OreDictionary.registerOre("blockAquamarine", block(BlockCrystalStorage.AQUAMARINE));
        OreDictionary.registerOre("blockRockCrystal", block(BlockCrystalStorage.ROCK_CRYSTAL));
        // a lambda, not a method reference: SorceryCropCards (which needs CropsNH) loads only when this runs
        ConfluenceCrops.add(() -> SorceryCropCards.register());
    }

    /** Recipes, once every mod's items exist (the Starmetal nugget is a BartWorks material part). */
    public static void postInit() {
        ItemStack aqua = ItemComponent.make(ItemComponent.AQUAMARINE, 1);
        GameRegistry.addRecipe(
            new ShapedOreRecipe(block(BlockCrystalStorage.AQUAMARINE), "AAA", "AAA", "AAA", 'A', "gemAquamarine"));
        GameRegistry.addRecipe(
            new ShapelessOreRecipe(
                ItemComponent.make(ItemComponent.AQUAMARINE, 9),
                block(BlockCrystalStorage.AQUAMARINE)));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                aqua,
                "SSS",
                "SSS",
                "SSS",
                'S',
                ItemComponent.make(ItemComponent.AQUAMARINE_SLIVER, 1)));
        // nine Rock Crystals of any size into a block, in GT's compressor; it doesn't give them back (their sizes are
        // gone)
        if (cpw.mods.fml.common.Loader.isModLoaded("gregtech")) gregtech.api.enums.GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(com.valier.magic.sorcery.SorceryItems.rockCrystal, 9, OreDictionary.WILDCARD_VALUE))
            .itemOutputs(block(BlockCrystalStorage.ROCK_CRYSTAL))
            .duration(300)
            .eut(2)
            .addTo(gregtech.api.recipe.RecipeMaps.compressorRecipes);
        java.util.List<ItemStack> nuggets = OreDictionary.getOres("nuggetStarmetal");
        if (!nuggets.isEmpty()) {
            ItemStack n = nuggets.get(0)
                .copy();
            n.stackSize = 1;
            GameRegistry.addSmelting(ItemComponent.make(ItemComponent.STARMETAL_OREBERRY, 1), n, 0.1F);
        }
    }

    /** The self-test's CropsNH checks (only call when CropsNH is loaded). */
    public static void checks(java.util.function.BiConsumer<Boolean, String> check) {
        CropChecks.run(check);
    }

    static ItemStack block(int meta) {
        return new ItemStack(SorceryBlocks.crystalStorage, 1, meta);
    }
}
