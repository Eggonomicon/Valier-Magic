package com.valier.magic.socket;

import net.minecraft.item.ItemStack;

/**
 * Optional, for host items that decide their own host tier and whether their sockets work right now, instead of
 * {@link SocketHosts#hostTier} reading their harvest level or armour. Used by Embers' forged tools: their host tier
 * comes from their parts (so better parts open more sockets), and a broken forged tool's sockets rest (no effects, no
 * heat) until it is repaired, while staying in the tool. Nothing else about sockets changes for these items, and items
 * that don't implement it are not affected.
 */
public interface ISocketHost {

    /**
     * This host's tier, 0 (wood/leather) to {@link SocketPower#MAX_TIER} (hosts that don't decide their own stop at 10;
     * the late ages' armour goes higher: UMV's Spacetime armour is 12).
     */
    int hostTier(ItemStack stack);

    /** False while the host's socketed effects should do nothing (a broken forged tool); its sockets are kept. */
    default boolean socketsWork(ItemStack stack) {
        return true;
    }
}
