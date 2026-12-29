package com.valier.magic.forgecraft;

import net.minecraft.entity.player.EntityPlayer;

/**
 * Optional server-side veto for a dimension's WorldProvider. Most dimensions need no changes.
 * Providers with dynamic restrictions should perform a cheap, read-only test. A static dimension
 * ban can instead use forgecraft.regaliaNoFlightDimensions in the server configuration.
 */
public interface RegaliaFlightPolicy {
    boolean disablesRegaliaFlight(EntityPlayer player);

    static boolean blocked(EntityPlayer player) {
        for (int id : ForgeConfig.regaliaNoFlightDimensions)
            if (player.dimension == id) return true;
        return player.worldObj != null && player.worldObj.provider instanceof RegaliaFlightPolicy policy
            && policy.disablesRegaliaFlight(player);
    }
}
