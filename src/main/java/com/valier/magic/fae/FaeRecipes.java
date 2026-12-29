package com.valier.magic.fae;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.item.ItemFaeLens;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * The fae's crafting, by ore names (a recipe whose ore name the pack lacks simply never matches). Hearth age (bronze
 * and Dawnstone, the design's Steam row): the Fairy Bower and the Fairy Lens.
 * Each
 * species' Fairy Dust makes a simple thing now (its row in {@code FaeSpecies}); Magi-Tech's Separation seal gives it
 * its
 * real use later. A Lens crafted with glowstone or redstone dust is filled with their glimmer.
 */
public final class FaeRecipes {

    private FaeRecipes() {}

    static void shaped(ItemStack out, Object... recipe) {
        GameRegistry.addRecipe(new ShapedOreRecipe(out, recipe));
    }

    static void shapeless(ItemStack out, Object... in) {
        GameRegistry.addRecipe(new ShapelessOreRecipe(out, in));
    }

    /** The dust-to-product recipes, kept so loadComplete can put back any that GregTech's removals took. */
    private static final java.util.List<IRecipe> PRODUCT_RECIPES = new java.util.ArrayList<>();

    /**
     * loadComplete (after GregTech, which is required-after): GT removes crafting recipes by output (slime ball,
     * glowstone, lapis, ender pearl...) at load, and took the dust crafts with them; register again each one missing.
     */
    @SuppressWarnings("unchecked")
    public static int loadComplete() {
        java.util.List<IRecipe> list = net.minecraft.item.crafting.CraftingManager.getInstance()
            .getRecipeList();
        int back = 0;
        for (IRecipe r : PRODUCT_RECIPES) {
            if (list.contains(r)) continue;
            GameRegistry.addRecipe(r);
            back++;
        }
        if (back > 0)
            com.valier.magic.ValierMagic.LOG.info("Fairy Dust crafts put back after GregTech's removals: " + back);
        return back;
    }

    /** init. */
    public static void crafting() {
        shaped(
            new ItemStack(FaeContent.bower),
            "LTL",
            "BDB",
            "LPL",
            'L',
            "logWood",
            'T',
            new ItemStack(net.minecraft.init.Blocks.glass),
            'B',
            "ingotBronze",
            'D',
            "ingotDawnstone",
            'P',
            "plankWood");
        // Rebuild only an ordinary line from its own dust. Higher kinds still require a cross.
        for (FaeSpecies base : new FaeSpecies[] { FaeSpecies.SYLVAN, FaeSpecies.MEADOW,
            FaeSpecies.RIME, FaeSpecies.BRINE }) {
            for (int caste : new int[] { 1, 2 }) {
                ItemStack result = com.valier.magic.fae.item.ItemFae.make(caste, base.template(), false);
                if (caste == com.valier.magic.fae.item.ItemFae.HEIR)
                    shaped(result, "N", "D", 'N', "nuggetDawnstone", 'D', FaeContent.dust(base, 1));
                else shaped(result, "ND", 'N', "nuggetDawnstone", 'D', FaeContent.dust(base, 1));
            }
        }
        // 1.9: the powered Bowers, each made from a Fairy Bower.
        if (FaeContent.bowerArcane != null) {
            net.minecraft.item.Item shard = GameRegistry.findItem("Thaumcraft", "ItemShard");
            if (shard != null) shaped(
                new ItemStack(FaeContent.bowerArcane),
                "IAI",
                "ABA",
                "IAI",
                'I',
                "ingotThaumium",
                'A',
                new ItemStack(shard, 1, 6), // a Balanced Shard
                'B',
                new ItemStack(FaeContent.bower));
        }
        if (FaeContent.bowerElectric != null) shaped(
            new ItemStack(FaeContent.bowerElectric),
            "PCP",
            "WBW",
            "PHP",
            'P',
            "plateAluminium",
            'C',
            "circuitGood",
            'W',
            "cableGt01AnnealedCopper",
            'B',
            new ItemStack(FaeContent.bower),
            'H',
            gregtech.api.enums.ItemList.Hull_MV.get(1));
        shaped(
            new ItemStack(FaeContent.lens),
            " N ",
            "BGB",
            " S ",
            'N',
            "nuggetDawnstone",
            'B',
            "ingotBronze",
            'G',
            "paneGlass",
            'S',
            "stickWood");
        // the Fairy Net (any age: a fae is a player's first find): a ring of string on a stick
        shaped(
            new ItemStack(FaeContent.net),
            " SS",
            " SS",
            "T  ",
            'S',
            new ItemStack(net.minecraft.init.Items.string),
            'T',
            "stickWood");
        for (FaeSpecies s : FaeSpecies.all()) {
            if (s.product == null || s.productDust <= 0) continue;
            ItemStack out = s.product.get();
            if (out == null || out.getItem() == null) continue;
            Object[] in = new Object[s.productDust];
            for (int i = 0; i < in.length; i++) in[i] = FaeContent.dust(s, 1);
            ShapelessOreRecipe r = new ShapelessOreRecipe(out, in);
            PRODUCT_RECIPES.add(r);
            GameRegistry.addRecipe(r);
        }
        GameRegistry.addRecipe(new LensFill());
        RecipeSorter.register(
            "valiermagic:fairy_lens_fill",
            LensFill.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
    }

    /** Whether the stack refills a Lens: glowstone dust or redstone. */
    public static boolean glimmer(ItemStack s) {
        return ItemFaeLens.glimmerOf(s) > 0;
    }

    /** A Fairy Lens and up to eight glowstone or redstone dusts: the Lens, filled with their glimmer. */
    public static final class LensFill implements IRecipe {

        @Override
        public boolean matches(InventoryCrafting inv, World w) {
            return getCraftingResult(inv) != null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack lens = null;
            int plants = 0;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s == null) continue;
                if (s.getItem() == FaeContent.lens) {
                    if (lens != null) return null;
                    lens = s;
                } else if (glimmer(s)) plants += ItemFaeLens.glimmerOf(s);
                else return null;
            }
            if (lens == null || plants == 0) return null;
            ItemStack out = lens.copy();
            ItemFaeLens.setVerdure(out, ItemFaeLens.verdure(lens) + plants);
            return out;
        }

        @Override
        public int getRecipeSize() {
            return 9;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return new ItemStack(FaeContent.lens);
        }
    }
}
