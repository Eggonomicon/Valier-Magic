package com.valier.magic;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;

/**
 * Moving a player within its world, server side, safely over any distance.
 * <p>
 * Minecraft 1.7.10's {@code setPlayerLocation} only moves the player. The world files the player under its new chunk
 * later, in its entity loop, and only once every chunk within 32 blocks of the new spot is loaded. After a long jump
 * the player is still filed under its old chunk, which nobody watches any more and which unloads a tick later. That
 * unload takes the player out of the world's entity list, so {@code EntityPlayerMP.onUpdate} (which sends the player
 * its chunks) never runs again: the player stands in empty sky until they log out. This moves the player, tells
 * the chunk map and files the player under its new chunk at once, as vanilla's dimension change does.
 */
public final class Teleports {

    private Teleports() {}

    /** Moves the player to (x, y, z) in its own world, keeping its facing. Other entities just move. */
    public static void move(EntityPlayer p, double x, double y, double z) {
        move(p, x, y, z, p.rotationYaw, p.rotationPitch);
    }

    public static void move(EntityPlayer p, double x, double y, double z, float yaw, float pitch) {
        // fake players (machines, tests) just move: they must never join the chunk map
        if (!(p instanceof EntityPlayerMP mp) || mp.playerNetServerHandler == null
            || p instanceof net.minecraftforge.common.util.FakePlayer
            || !(p.worldObj instanceof WorldServer w)
            || !w.playerEntities.contains(mp)) {
            p.setPositionAndRotation(x, y, z, yaw, pitch);
            return;
        }
        // the destination chunk, so the player can be filed under it (if it weren't loaded, the player would be filed
        // under no chunk, which is safe too: only a chunk unload can drop it)
        w.theChunkProviderServer.loadChunk(MathHelper.floor_double(x) >> 4, MathHelper.floor_double(z) >> 4);
        mp.playerNetServerHandler.setPlayerLocation(x, y, z, yaw, pitch);
        w.getPlayerManager()
            .updatePlayerPertinentChunks(mp);
        w.updateEntityWithOptionalForce(mp, false); // files the player under its new chunk now
    }
}
