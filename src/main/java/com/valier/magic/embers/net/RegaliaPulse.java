package com.valier.magic.embers.net;

import net.minecraft.entity.player.EntityPlayer;
import cpw.mods.fml.common.network.NetworkRegistry;

/** Reuses the existing clientbound Embers FX envelope. Older clients ignore negative effect codes. */
public final class RegaliaPulse {
    private RegaliaPulse() {}

    public static void near(EntityPlayer p, int type) {
        if (type < -84 || type > -1 || p.worldObj.isRemote) return;
        // The three doubles transport exact integers. Location comes from the already tracked player.
        EmbersNet.NET.sendToAllAround(
            new EmbersNet.Fx(type, p.getEntityId(), p.dimension, p.getUniqueID().hashCode()),
            new NetworkRegistry.TargetPoint(p.dimension, p.posX, p.posY, p.posZ, 24));
    }
}
