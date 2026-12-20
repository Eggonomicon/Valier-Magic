package com.valier.magic.fae.mirror;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Glamouring a bee: any one bee (drone, princess or queen) and one Fairy Dust of any kind, shapeless, make the fairy
 * of that very bee (Sprite, Heir or Sovereign), every gene, its mate and its life kept. So a beekeeper's whole line
 * can move to fairies at once, and every species a bee mod adds has a way in even if no wild fairy carries it. One
 * bee a craft: a stack of drones glamours one at a time.
 */
public final class GlamourRecipe implements IRecipe {

    private static boolean isDust(ItemStack s) {
        if (s == null) return false;
        for (int id : OreDictionary.getOreIDs(s)) if ("dustFairy".equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    private static ItemStack[] find(InventoryCrafting inv) {
        ItemStack bee = null, dust = null;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s == null) continue;
            if (bee == null && MirrorFairies.isBee(s) && !MirrorFairies.isMirror(s)) bee = s;
            else if (dust == null && isDust(s)) dust = s;
            else return null;
        }
        return bee == null || dust == null ? null : new ItemStack[] { bee, dust };
    }

    @Override
    public boolean matches(InventoryCrafting inv, World w) {
        ItemStack[] f = find(inv);
        if (f == null) return false;
        ItemStack one = f[0].copy();
        one.stackSize = 1;
        return MirrorFairies.fromBee(one) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        ItemStack[] f = find(inv);
        if (f == null) return null;
        ItemStack one = f[0].copy();
        one.stackSize = 1;
        return MirrorFairies.fromBee(one);
    }

    @Override
    public int getRecipeSize() {
        return 2;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return null;
    }
}
