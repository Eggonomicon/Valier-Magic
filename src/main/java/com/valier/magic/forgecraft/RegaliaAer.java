package com.valier.magic.forgecraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import cpw.mods.fml.common.registry.GameRegistry;

/** One full Aer phial per payment. Server thread only. No required dependency on the phial provider. */
public final class RegaliaAer {

    private RegaliaAer() {}

    public static boolean take(EntityPlayer player) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote || player.isDead) return false;
        return exchange(player.inventory, GameRegistry.findItem("Thaumcraft", "ItemEssence"), false);
    }

    /** Whether {@link #take} would find a full phial and room for the empty one. */
    static boolean has(EntityPlayer player) {
        return exchange(player.inventory, GameRegistry.findItem("Thaumcraft", "ItemEssence"), true);
    }

    // The 4.2.3.5 phial stores one compound in Aspects, with a string key and an integer amount.
    // Inspect the raw list, since a merged aspect map could turn two partial entries into one apparent charge.
    private static boolean fullAer(ItemStack stack) {
        if (stack.getItemDamage() != 1 || !stack.hasTagCompound()) return false;
        NBTTagList aspects = stack.getTagCompound().getTagList("Aspects", 10);
        if (aspects.tagCount() != 1) return false;
        NBTTagCompound entry = aspects.getCompoundTagAt(0);
        return entry.hasKey("key", 8) && "aer".equals(entry.getString("key"))
            && entry.hasKey("amount", 3) && entry.getInteger("amount") == 8;
    }

    /** Reserve a destination before spending. The cursor, armour, offhand and accessory slots are never storage. */
    static boolean exchange(InventoryPlayer inventory, Item phial) {
        return exchange(inventory, phial, false);
    }

    private static boolean exchange(InventoryPlayer inventory, Item phial, boolean look) {
        if (phial == null || inventory == null || inventory.mainInventory == null) return false;
        ItemStack[] slots = inventory.mainInventory;
        int empty = -1, merge = -1, source = -1;
        int limit = Math.min(36, slots.length);
        for (int i = 0; i < limit; i++) {
            ItemStack stack = slots[i];
            if (stack == null) {
                if (empty < 0) empty = i;
                continue;
            }
            if (stack.getItem() != phial || stack.stackSize <= 0) continue;
            int capacity = Math.min(stack.getMaxStackSize(), inventory.getInventoryStackLimit());
            if (stack.stackSize > capacity) continue;
            if (stack.getItemDamage() == 0 && !stack.hasTagCompound() && stack.stackSize < capacity) {
                if (merge < 0) merge = i;
            } else if (fullAer(stack)) {
                // A singleton creates its own space even if a larger stack came first in a full inventory.
                if (stack.stackSize == 1) {
                    if (look) return true;
                    slots[i] = new ItemStack(phial, 1, 0);
                    inventory.markDirty();
                    return true;
                }
                if (source < 0) source = i;
            }
        }
        if (source < 0 || (merge < 0 && empty < 0)) return false;
        if (look) return true;
        // No insertion, event or drop callback can fail halfway through the exchange.
        if (merge >= 0) slots[merge].stackSize++;
        else slots[empty] = new ItemStack(phial, 1, 0);
        slots[source].stackSize--;
        inventory.markDirty();
        return true;
    }
}
