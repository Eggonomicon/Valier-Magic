package com.valier.magic.forgecraft;

import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;

/**
 * Dyeing forged armour in a crafting grid (1.7.1), shapeless: one piece and one to eight dyes, mixed as vanilla mixes
 * them into leather.
 * <ul>
 * <li>Dyes alone colour the plate (the base).</li>
 * <li>With a gold nugget they colour the trim.</li>
 * <li>With a string they colour the cloth.</li>
 * </ul>
 * Everything in the grid is used up. A cauldron washes the dyes out again ({@link ArmourLook#wash}, in
 * {@link ForgeEvents}).
 */
public final class RecipeForgeDye implements IRecipe {

    @Override
    public boolean matches(InventoryCrafting inv, World w) {
        return result(inv) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        return result(inv);
    }

    @Override
    public int getRecipeSize() {
        return 10;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return null;
    }

    /** Which channel the extras pick: the plate with none, the trim with a gold nugget, the cloth with a string. */
    static int channel(int nuggets, int strings) {
        return nuggets == 1 ? ArmourLook.DYE_TRIM : strings == 1 ? ArmourLook.DYE_CLOTH : ArmourLook.DYE_BASE;
    }

    static boolean isGoldNugget(ItemStack s) {
        if (s.getItem() == Items.gold_nugget) return true;
        for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(s))
            if ("nuggetGold".equals(net.minecraftforge.oredict.OreDictionary.getOreName(id))) return true;
        return false;
    }

    /** The dyed piece for what's in the grid, or null if it isn't a dyeing. */
    public static ItemStack result(IInventory inv) {
        ItemStack piece = null;
        int[] dyes = new int[9];
        int n = 0, nuggets = 0, strings = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s == null) continue;
            if (ForgedGear.isArmour(s)) {
                if (piece != null) return null;
                piece = s;
                continue;
            }
            int c = ArmourLook.dyeColour(s);
            if (c >= 0) dyes[n++] = c;
            else if (s.getItem() == Items.string) strings++;
            else if (isGoldNugget(s)) nuggets++;
            else return null;
        }
        if (piece == null || n == 0 || nuggets + strings > 1 || ForgedGear.tag(piece) == null) return null;
        int ch = channel(nuggets, strings);
        ItemStack out = piece.copy();
        out.stackSize = 1;
        ArmourLook.setDye(out, ch, ArmourLook.mix(ArmourLook.dye(piece, ch), dyes, n));
        return out;
    }
}
