package com.valier.magic.confluence.gear;

import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.rite.Workings;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Combined gear's recipes (1.3): every piece of every age at a crafting table, from that age's Valier alloy (plates,
 * and rods for the glaive) around a Kindled Core of the same age. The piece takes the core: its age (the piece's tier)
 * and its ember aspect. 13 ages x 7 pieces.
 */
public final class GearRecipes {

    private GearRecipes() {}

    /** A shaped recipe whose result carries the Kindled Core found in the grid. */
    public static final class CoreRecipe extends ShapedOreRecipe {

        final int age;

        public CoreRecipe(ItemStack out, int age, Object... recipe) {
            super(out, recipe);
            this.age = age;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting grid) {
            ItemStack out = getRecipeOutput().copy();
            Aspect aspect = Aspect.IRON;
            for (int i = 0; i < grid.getSizeInventory(); i++) {
                ItemStack s = grid.getStackInSlot(i);
                if (s != null && s.getItem() == AthanorContent.kindledCore && s.hasTagCompound()) {
                    Aspect a = Aspect.byId(
                        s.getTagCompound()
                            .getString("Aspect"));
                    if (a != null) aspect = a;
                }
            }
            ConfluenceGear.setCore(out, age, aspect);
            return out;
        }
    }

    /** init. */
    public static void crafting() {
        for (int t = 1; t <= 13; t++) {
            String p = "plate" + Workings.ALLOY[t], rod = "stick" + Workings.ALLOY[t];
            ItemStack core = new ItemStack(AthanorContent.kindledCore, 1, t - 1);
            add(GearContent.helmet, t, "PCP", "P P", 'P', p, 'C', core);
            add(GearContent.chestplate, t, "P P", "PCP", "PPP", 'P', p, 'C', core);
            add(GearContent.leggings, t, "PCP", "P P", "P P", 'P', p, 'C', core);
            add(GearContent.boots, t, "P P", "PCP", 'P', p, 'C', core);
            add(GearContent.blade, t, " P ", " P ", " C ", 'P', p, 'C', core);
            add(GearContent.glaive, t, " PP", " CP", "R  ", 'P', p, 'C', core, 'R', rod);
            add(GearContent.bow, t, " PS", "C S", " PS", 'P', p, 'C', core, 'S', new ItemStack(Items.string));
            add(GearContent.gauntlet, t, "PLP", "PCP", 'P', p, 'C', core, 'L', new ItemStack(Items.leather));
        }
    }

    static void add(Item piece, int age, Object... recipe) {
        ItemStack out = new ItemStack(piece);
        ConfluenceGear.setCore(out, age, Aspect.IRON); // shown in NEI; the real result takes the grid's core
        GameRegistry.addRecipe(new CoreRecipe(out, age, recipe));
    }
}
