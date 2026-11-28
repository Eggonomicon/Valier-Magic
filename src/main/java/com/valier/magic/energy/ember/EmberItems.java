package com.valier.magic.energy.ember;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Ember carried in a player's inventory ({@link IEmberItem}s: Mantle Jars), for effects that cost ember. */
public final class EmberItems {

    private EmberItems() {}

    /** All ember the player carries. */
    public static double available(EntityPlayer p) {
        double sum = 0;
        for (ItemStack s : p.inventory.mainInventory)
            if (s != null && s.getItem() instanceof IEmberItem e) sum += e.getEmber(s);
        return sum;
    }

    /**
     * Takes {@code amount} from the player's ember items, all or nothing; true if it was there (and taken unless
     * simulating). Creative players pay nothing.
     */
    public static boolean take(EntityPlayer p, double amount, boolean simulate) {
        if (p.capabilities.isCreativeMode) return true;
        if (available(p) + 1e-9 < amount) return false;
        if (simulate) return true;
        double left = amount;
        for (ItemStack s : p.inventory.mainInventory) {
            if (left <= 1e-9) break;
            if (s != null && s.getItem() instanceof IEmberItem e) left -= e.removeEmber(s, left, false);
        }
        return true;
    }
}
