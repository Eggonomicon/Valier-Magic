package com.valier.magic.confluence;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.confluence.item.ItemConfluenceFocus;
import com.valier.magic.confluence.item.ItemHeartstone;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.confluence.rite.ConfluenceRite;
import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.recipe.EmbersRecipes;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.recipe.RecipeMaps;

/**
 * Confluence Circles' recipes. Every crafted part takes GT plates and circuits of its age (GT shaped recipes, tool
 * letters allowed); Quintessence crystals and clusters go through GT's Fluid Solidifier and Fluid Extractor at 100%.
 * Heartstones from MV up are Workings at a circle ({@link Workings.Heartstone}).
 */
public final class ConfluenceRecipes {

    private ConfluenceRecipes() {}

    static final int WILD = OreDictionary.WILDCARD_VALUE;

    /** init: crafting-grid recipes. */
    public static void crafting() {
        ItemStack kindled = new ItemStack(Content.kindledCrystal);
        // the stone, inlays, plinths, joints, hatch
        EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.stone),
            "BDB",
            "CKC",
            "BSB",
            'B',
            new ItemStack(Content.archaicBricks),
            'D',
            "plateDawnstone",
            'C',
            "circuitBasic",
            'K',
            kindled,
            'S',
            "plateSteel");
        EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.emberInlay, 6, 0),
            "DGD",
            'D',
            "plateDawnstone",
            'G',
            new ItemStack(Content.dustEmber));
        EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.emberInlay, 6, 1),
            "AEA",
            'A',
            "plateAstralite",
            'E',
            new ItemStack(Content.crystalEmber));
        EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.plinth),
            " P ",
            "BSB",
            "BBB",
            'P',
            "plateSteel",
            'S',
            "stickSteel",
            'B',
            new ItemStack(Blocks.stonebrick));
        EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.joint, 4, 0),
            "PSP",
            'P',
            "plateStarmetal",
            'S',
            "screwStainlessSteel");
        EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.joint, 4, 2),
            "PSP",
            'P',
            "plateNovaAlloy",
            'S',
            "screwNaquadahAlloy");
        EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.joint, 4, 3),
            "PSP",
            'P',
            "plateCosmicSunsteel",
            'S',
            "screwCosmicNeutronium");
        EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.hatch),
            "PRP",
            "CKC",
            "PRP",
            'P',
            "plateSteel",
            'R',
            "pipeSmallSteel",
            'C',
            "circuitBasic",
            'K',
            new ItemStack(Blocks.chest));
        // the LV heartstone is crafted; the later ones are Workings
        EmbersRecipes.shaped(
            ((ItemHeartstone) ConfluenceContent.heartstone).ofTier(1),
            "SDS",
            "RKR",
            "SCS",
            'S',
            "plateSteel",
            'D',
            "plateDawnstone",
            'R',
            "crystalRock",
            'K',
            kindled,
            'C',
            "circuitBasic");
        // sigils: both arts round the rite's own thing, with the age's alloy and circuit
        Object[] thing = { kindled, new ItemStack(Blocks.torch), new ItemStack(Blocks.anvil, 1, WILD),
            new ItemStack(Blocks.sapling, 1, WILD), new ItemStack(Items.compass), new ItemStack(Items.blaze_powder),
            new ItemStack(Items.ender_eye), new ItemStack(Items.ender_pearl), new ItemStack(Blocks.soul_sand),
            new ItemStack(Items.golden_apple, 1, WILD), new ItemStack(Items.diamond_shovel),
            new ItemStack(Blocks.grass), new ItemStack(Items.nether_star), "gemDiamond",
            new ItemStack(Items.nether_star), new ItemStack(Items.skull, 1, WILD), new ItemStack(Blocks.ender_chest),
            new ItemStack(Blocks.beacon) };
        for (int i = 0; i < ConfluenceContent.SIGILS.length; i++) {
            ConfluenceRite r = (ConfluenceRite) ConfluenceRites.get("confluence." + ConfluenceContent.SIGILS[i]);
            int t = r == null ? 1 : r.tier();
            EmbersRecipes.shaped(
                new ItemStack(ConfluenceContent.sigil, 1, i),
                "EAS",
                "TCT",
                "SAE",
                'E',
                new ItemStack(Content.crystalEmber),
                'S',
                "crystalRock",
                'A',
                "plate" + Workings.ALLOY[t],
                'C',
                Workings.CIRCUIT[t],
                'T',
                thing[i]);
        }
        // foci
        focus(ItemConfluenceFocus.SOUL_LENS, new ItemStack(Blocks.glass));
        focus(ItemConfluenceFocus.SHAPING, new ItemStack(Items.iron_shovel));
        focus(ItemConfluenceFocus.BIOME, new ItemStack(Blocks.sapling, 1, WILD));
        focus(ItemConfluenceFocus.LINK, new ItemStack(Items.ender_pearl));
        focus(ItemConfluenceFocus.ORE, new ItemStack(Items.iron_pickaxe));
        EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.wardFocus),
            " D ",
            "DXD",
            " S ",
            'D',
            "plateDawnstone",
            'X',
            new ItemStack(Items.iron_chestplate),
            'S',
            "crystalRock");
        // nine crystals make a cluster and back
        net.minecraft.item.crafting.CraftingManager.getInstance()
            .addShapelessRecipe(new ItemStack(ConfluenceContent.cluster), crystals(9));
        net.minecraft.item.crafting.CraftingManager.getInstance()
            .addShapelessRecipe(new ItemStack(ConfluenceContent.crystal, 9), new ItemStack(ConfluenceContent.cluster));
    }

    private static Object[] crystals(int n) {
        Object[] o = new Object[n];
        for (int i = 0; i < n; i++) o[i] = new ItemStack(ConfluenceContent.crystal);
        return o;
    }

    private static void focus(int meta, ItemStack thing) {
        EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.focus, 1, meta),
            " D ",
            "SXS",
            " D ",
            'D',
            "plateDawnstone",
            'S',
            "crystalRock",
            'X',
            thing);
    }

    /** postInit: GT machine recipes, and the recipes with a deep tie (the other mods' ore names exist now). */
    public static void machines() {
        Object terrasteel = CrossMod.tie("ingotTerrasteel");
        if (terrasteel != null) EmbersRecipes
            .shaped(new ItemStack(ConfluenceContent.joint, 4, 1), "PTP", 'P', "plateAstralite", 'T', terrasteel);
        else EmbersRecipes.shaped(
            new ItemStack(ConfluenceContent.joint, 4, 1),
            "PSP",
            'P',
            "plateAstralite",
            'S',
            "screwTungstenSteel");
        Item crystal = ConfluenceContent.crystal;
        ItemStack cluster = new ItemStack(ConfluenceContent.cluster);
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Shape_Mold_Ball.get(0))
            .fluidInputs(Quintessence.stack(Quintessence.CRYSTAL))
            .itemOutputs(new ItemStack(crystal))
            .duration(5 * 20)
            .eut(30)
            .addTo(RecipeMaps.fluidSolidifierRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Shape_Mold_Block.get(0))
            .fluidInputs(Quintessence.stack(Quintessence.CLUSTER))
            .itemOutputs(cluster)
            .duration(30 * 20)
            .eut(30)
            .addTo(RecipeMaps.fluidSolidifierRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(crystal))
            .fluidOutputs(Quintessence.stack(Quintessence.CRYSTAL))
            .duration(5 * 20)
            .eut(30)
            .addTo(RecipeMaps.fluidExtractionRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(cluster)
            .fluidOutputs(Quintessence.stack(Quintessence.CLUSTER))
            .duration(30 * 20)
            .eut(30)
            .addTo(RecipeMaps.fluidExtractionRecipes);
    }
}
