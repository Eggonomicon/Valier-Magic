package com.valier.magic.embers.recipe;

import net.minecraft.item.ItemStack;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;

/**
 * How much ember an item gives in the Ember Activator (Embers: shard 400, crystal 2400; Grit 0, it is furnace fuel).
 */
public final class EmberValues {

    private EmberValues() {}

    /** Ember sources the later ages add (EV: the Wildfire Core), item to ember. */
    public static final java.util.Map<net.minecraft.item.Item, java.util.function.DoubleSupplier> EXTRA = new java.util.IdentityHashMap<>();

    public static double get(ItemStack s) {
        if (s == null) return 0;
        if (s.getItem() == Content.shardEmber) return EmbersConfig.shardEmber;
        if (s.getItem() == Content.crystalEmber) return EmbersConfig.crystalEmber;
        java.util.function.DoubleSupplier extra = EXTRA.get(s.getItem());
        return extra == null ? 0 : extra.getAsDouble();
    }
}
