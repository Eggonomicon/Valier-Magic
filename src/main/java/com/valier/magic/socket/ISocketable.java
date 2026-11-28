package com.valier.magic.socket;

import net.minecraft.item.ItemStack;

/**
 * An item that goes into an equipment socket: an Embers augment, a Sorcery crystal or constellation gem, a rune. The
 * stack's damage value is its GregTech tier by default (0 = Steam, 1 = LV, ... 14 = MAX), so a GT machine recipe can
 * raise it a tier exactly; its grade (I-V) and growth live in its NBT ({@link SocketHosts#GRADE},
 * {@link SocketHosts#XP}).
 * A socketable of tier T only fits a socket of tier T or higher. Items that are not {@code ISocketable} can still be
 * socketables by registering them with {@link SocketTypes} (tier = damage, all factors 1).
 * <p>
 * The factors below are read once, when the item is socketed, and kept with it in the host.
 */
public interface ISocketable {

    /** Equipment keeps its sockets, heat and level under this item NBT key. */
    String NBT_KEY = "ValierMagic.Sockets";

    /** School-prefixed id of its {@link SocketType}, e.g. {@code embers.superheater}. */
    String socketId(ItemStack stack);

    /** GregTech tier this socketable is made at (0 = Steam, 1 = LV, ... 14 = MAX). */
    default int gtTier(ItemStack stack) {
        return stack.getItemDamage();
    }

    /**
     * This socketable at another tier, keeping its own NBT (the Socketing Table's tier-up with a Socket Frame). The
     * default sets the damage value; items that keep their tier elsewhere (in NBT) override it.
     */
    default ItemStack withTier(ItemStack stack, int tier) {
        ItemStack s = stack.copy();
        s.stackSize = 1;
        s.setItemDamage(tier);
        return s;
    }

    /** Multiplies its power (Sorcery crystals: 0.5 + size / 400). */
    default double quality(ItemStack stack) {
        return 1.0;
    }

    /** Multiplies the Xp it gains from the host's use (Sorcery crystals: their cut). */
    default double growth(ItemStack stack) {
        return 1.0;
    }

    /**
     * Share of the Xp a tempering would take that it keeps: 1 = loses nothing (the default); 0 = loses 20% of its Xp
     * each time the host is tempered (Sorcery crystals: their purity).
     */
    default double xpKeptOnTemper(ItemStack stack) {
        return 1.0;
    }
}
