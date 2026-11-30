package com.valier.magic.confluence.alchemy;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.recipe.EmbersRecipes;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;

/**
 * Embers' crops' blocks and produce (1.2), present with or without CropsNH:
 * <ul>
 * <li>the Block of Ember Crystal ({@code blockEmberCrystal}, nine crystals), the Emberina's soil;</li>
 * <li>the Dawnstone Oreberry, which smelts into a Dawnstone nugget;</li>
 * <li>the Quintessence Petal: a GT fluid extractor draws 16 mB of Quintessence from it.</li>
 * </ul>
 * The crop cards themselves are registered with CropsNH only when it is loaded ({@code EmbersCropCards}).
 */
public final class EmbersCrops {

    private EmbersCrops() {}

    public static final int PETAL_MB = 16;
    public static Block emberCrystalBlock;
    public static Item dawnstoneOreberry, quintessencePetal;

    /** preInit. */
    public static void register() {
        emberCrystalBlock = AlchemyContent.tab(Content.block(new BlockEmberCrystal("ember_crystal_block"), null));
        dawnstoneOreberry = AlchemyContent.tab(
            Content.item(
                new Item().setUnlocalizedName("valiermagic.dawnstone_oreberry")
                    .setTextureName("valiermagic:confluence/dawnstone_oreberry")));
        quintessencePetal = AlchemyContent.tab(
            Content.item(
                new Item().setUnlocalizedName("valiermagic.quintessence_petal")
                    .setTextureName("valiermagic:confluence/quintessence_petal")));
        OreDictionary.registerOre("blockEmberCrystal", emberCrystalBlock);
        // the Quintessence Bloom's soil
        OreDictionary.registerOre("blockQuintessence", com.valier.magic.confluence.ConfluenceContent.cluster);
        // the crop cards: registered in postInit, only with CropsNH (a lambda, so the CropsNH classes load only then)
        com.valier.magic.confluence.crops.ConfluenceCrops
            .add(() -> com.valier.magic.confluence.alchemy.crops.EmbersCropCards.register());
    }

    /** init: the block's crafting both ways. */
    public static void crafting() {
        ItemStack c = new ItemStack(Content.crystalEmber);
        EmbersRecipes.shaped(new ItemStack(emberCrystalBlock), "CCC", "CCC", "CCC", 'C', c);
        GameRegistry.addShapelessRecipe(new ItemStack(Content.crystalEmber, 9), new ItemStack(emberCrystalBlock));
    }

    /** postInit (GT's materials exist): smelting and extraction. */
    public static void machines() {
        ItemStack nugget = GTOreDictUnificator.get("nuggetDawnstone", 1);
        if (nugget != null) GameRegistry.addSmelting(dawnstoneOreberry, nugget, 0.1f);
        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(quintessencePetal))
            .fluidOutputs(Quintessence.stack(PETAL_MB))
            .duration(2 * 20)
            .eut(30)
            .addTo(RecipeMaps.fluidExtractionRecipes);
    }

    public static final class BlockEmberCrystal extends Block {

        public BlockEmberCrystal(String name) {
            super(Material.glass);
            setBlockName("valiermagic." + name);
            setBlockTextureName("valiermagic:confluence/" + name);
            setHardness(3f);
            setResistance(10f);
            setStepSound(soundTypeGlass);
            setLightLevel(0.6f);
            setHarvestLevel("pickaxe", 1);
        }
    }
}
