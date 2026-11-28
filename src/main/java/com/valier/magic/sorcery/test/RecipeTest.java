package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;
import com.valier.magic.sorcery.recipe.SorceryRecipes;

import cpw.mods.fml.common.Loader;

/**
 * {@code vsorcery selftest recipes}: every crafting recipe is there; the Luminous Crafting Table needs an LV circuit
 * and steel plates; every ore dictionary name the recipes use has items in GTNH; marble is cut from GregTech's Marble;
 * the macerator has both ores; each Luminous Crafting Table recipe can be laid out from real items.
 */
final class RecipeTest {

    private RecipeTest() {}

    static void run() {
        List<IRecipe> all = new ArrayList<>();
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) all.add((IRecipe) o);
        check(hasOutput(all, new ItemStack(SorceryItems.tome)), "Astral Tome recipe");
        check(hasOutput(all, new ItemStack(SorceryItems.wand)), "Resonating Wand recipe");
        check(hasOutput(all, new ItemStack(SorceryBlocks.luminousTable)), "Luminous Crafting Table recipe");
        int shapes = 0;
        for (int m = 0; m < SorceryBlocks.marble.variants.length; m++)
            if (hasOutput(all, new ItemStack(SorceryBlocks.marble, 1, m))) shapes++;
        check(shapes == SorceryBlocks.marble.variants.length, "every marble shape has a recipe (" + shapes + ")");
        int sooty = 0;
        for (int m = 0; m < SorceryBlocks.sootyMarble.variants.length; m++)
            if (hasOutput(all, new ItemStack(SorceryBlocks.sootyMarble, 1, m))) sooty++;
        check(
            sooty == SorceryBlocks.sootyMarble.variants.length,
            "every sooty marble shape has a recipe (" + sooty + ")");
        check(
            hasOutput(all, new ItemStack(SorceryBlocks.marbleStairs))
                && hasOutput(all, new ItemStack(SorceryBlocks.marbleSlab)),
            "marble stairs and slabs");

        ShapedOreRecipe table = null;
        for (IRecipe r : all) {
            if (r instanceof ShapedOreRecipe && r.getRecipeOutput() != null
                && r.getRecipeOutput()
                    .getItem() == Item.getItemFromBlock(SorceryBlocks.luminousTable))
                table = (ShapedOreRecipe) r;
        }
        check(
            table != null && usesOre(table, "circuitBasic") && usesOre(table, "plateSteel"),
            "the Luminous Crafting Table needs an LV circuit and steel plates (the LV gate)");

        String[] ores = { "circuitBasic", "plateSteel", "stickSteel", "paneGlassColorless", "enderpearl",
            "gemAquamarine", "crystalRock", "blockMarbleBricks" };
        for (String o : ores) check(
            !OreDictionary.getOres(o)
                .isEmpty(),
            "ore dictionary has " + o
                + " ("
                + OreDictionary.getOres(o)
                    .size()
                + ")");

        ItemStack gt = SorceryRecipes.gtMarble();
        Block b = Block.getBlockFromItem(gt.getItem());
        check(
            b != Blocks.stone && "gregtech:gt.blockstones".equals(Block.blockRegistry.getNameForObject(b)),
            "marble is cut from GregTech Marble (" + Block.blockRegistry.getNameForObject(b)
                + ":"
                + gt.getItemDamage()
                + ")");

        if (Loader.isModLoaded("gregtech")) {
            check(Gt.macerates(SorceryBlocks.rockCrystalOre), "the macerator takes Rock Crystal ore");
            check(Gt.macerates(SorceryBlocks.aquamarineOre), "the macerator takes Aquamarine sand ore");
        }

        check(
            AltarRecipes.all()
                .size() == 10,
            "10 Luminous Crafting Table and altar recipes");
        for (AltarRecipe r : AltarRecipes.all()) {
            ItemStack[] grid = new ItemStack[9];
            boolean ok = true;
            for (int i = 0; i < 9; i++) {
                Object c = r.cell(i);
                if (c instanceof ItemStack) grid[i] = ((ItemStack) c).copy();
                else if (c instanceof String) {
                    List<ItemStack> list = OreDictionary.getOres((String) c);
                    if (list.isEmpty()) ok = false;
                    else {
                        grid[i] = list.get(0)
                            .copy();
                        if (grid[i].getItemDamage() == OreDictionary.WILDCARD_VALUE) grid[i].setItemDamage(0);
                    }
                }
            }
            check(
                ok && r.matches(grid) && AltarRecipes.find(grid) == r,
                "table recipe " + r.id + " can be laid out from real items");
        }
        log(all.size() + " crafting recipes in the game");
    }

    static boolean hasOutput(List<IRecipe> all, ItemStack want) {
        for (IRecipe r : all) {
            ItemStack o = r.getRecipeOutput();
            if (o != null && o.getItem() == want.getItem()
                && (o.getItemDamage() == want.getItemDamage() || !want.getHasSubtypes())) return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    static boolean usesOre(ShapedOreRecipe r, String ore) {
        List<ItemStack> wanted = OreDictionary.getOres(ore);
        for (Object in : r.getInput())
            if (in instanceof List && ((List<ItemStack>) in).equals(wanted) && !wanted.isEmpty()) return true;
        return false;
    }

    static final class Gt {

        static boolean macerates(Block ore) {
            for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.maceratorRecipes.getAllRecipes()) {
                if (r.mInputs != null && r.mInputs.length > 0
                    && r.mInputs[0] != null
                    && r.mInputs[0].getItem() == Item.getItemFromBlock(ore)) return true;
            }
            return false;
        }
    }
}
