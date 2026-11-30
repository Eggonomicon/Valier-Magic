package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.confluence.crops.ConfluenceCrops;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.block.BlockCrystalStorage;
import com.valier.magic.sorcery.item.ItemComponent;

/**
 * {@code sorcery.crops} (1.2): the storage blocks' ore names and recipes, the oreberry smelting, and, with CropsNH, the
 * three crops (registered, named, the block-under rule, bred from their parents, small drops, no ore duplication).
 */
final class CropTest {

    private CropTest() {}

    static void run() {
        ItemStack aquaBlock = new ItemStack(SorceryBlocks.crystalStorage, 1, BlockCrystalStorage.AQUAMARINE),
            crystalBlock = new ItemStack(SorceryBlocks.crystalStorage, 1, BlockCrystalStorage.ROCK_CRYSTAL);
        check(
            has("blockAquamarine", aquaBlock) && has("blockRockCrystal", crystalBlock),
            "the storage blocks carry blockAquamarine and blockRockCrystal");
        check(
            crafts(aquaBlock) && crafts(ItemComponent.make(ItemComponent.AQUAMARINE, 1)),
            "a Block of Aquamarine is crafted, and nine slivers make an Aquamarine");
        ItemStack smelt = FurnaceRecipes.smelting()
            .getSmeltingResult(ItemComponent.make(ItemComponent.STARMETAL_OREBERRY, 1));
        check(
            smelt != null && has("nuggetStarmetal", smelt),
            "a Starmetal Oreberry smelts to a Starmetal nugget (" + (smelt == null ? null : smelt.getDisplayName())
                + ")");
        boolean compressor = false;
        if (cpw.mods.fml.common.Loader.isModLoaded("gregtech"))
            for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.compressorRecipes.getAllRecipes())
                if (r.mOutputs != null && r.mOutputs.length > 0
                    && r.mOutputs[0] != null
                    && r.mOutputs[0].isItemEqual(crystalBlock)) compressor = true;
        check(compressor, "nine Rock Crystals make a Block of Rock Crystal in GT's compressor");
        check(ConfluenceCrops.available(), "CropsNH is in the pack");
        if (!ConfluenceCrops.available()) return;
        check(
            ConfluenceCrops.registered()
                .size() >= 3,
            "Valier Magic's CropsNH crops: " + ConfluenceCrops.registered());
        com.valier.magic.sorcery.crops.SorceryCrops.checks(SelfTest::check);
    }

    static boolean has(String ore, ItemStack s) {
        for (ItemStack o : OreDictionary.getOres(ore)) if (o.getItem() == s.getItem()
            && (o.getItemDamage() == OreDictionary.WILDCARD_VALUE || o.getItemDamage() == s.getItemDamage()))
            return true;
        return false;
    }

    static boolean crafts(ItemStack out) {
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack r = ((IRecipe) o).getRecipeOutput();
            if (r != null && r.isItemEqual(out)) return true;
        }
        return false;
    }
}
