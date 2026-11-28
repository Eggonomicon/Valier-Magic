package com.valier.magic.energy.ember;

import net.minecraft.item.ItemStack;

/**
 * An item that carries ember (Embers' Mantle Jar): equipment and socket effects that need ember draw from such items
 * anywhere in the player's inventory ({@link EmberItems}). Ember lives in the stack's NBT.
 */
public interface IEmberItem {

    double getEmber(ItemStack stack);

    double getEmberCapacity(ItemStack stack);

    /** Puts up to {@code amount} in; returns what was (or would be) accepted. */
    double addEmber(ItemStack stack, double amount, boolean simulate);

    /** Takes up to {@code amount} out; returns what was (or would be) taken. */
    double removeEmber(ItemStack stack, double amount, boolean simulate);
}
