package com.valier.magic.sorcery.sky;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;

import com.valier.magic.sorcery.ValierSorcery;
import com.valier.magic.sorcery.codex.Knowledge;
import com.valier.magic.sorcery.net.SkyMessage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/**
 * Tells each player the sky of the dimension they are in (its sky seed and whether it has starlight) when they join,
 * change dimension or respawn, and their Astral Tome knowledge when they join. Also keeps each server world's sky seed,
 * so it is worked out once per world, not on every starlight check.
 */
public final class SkyEvents {

    private static final Map<World, Long> SEEDS = new WeakHashMap<>();

    /** The sky seed of a server world (cached). */
    public static long seed(World world) {
        Long s = SEEDS.get(world);
        if (s == null) SEEDS.put(world, s = SkyDims.skySeed(world));
        return s;
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        SEEDS.remove(event.world);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            send((EntityPlayerMP) event.player);
            Knowledge.sync((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) send((EntityPlayerMP) event.player);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP) send((EntityPlayerMP) event.player);
    }

    public static void send(EntityPlayerMP player) {
        World w = player.worldObj;
        ValierSorcery.NET.sendTo(
            new SkyMessage(
                w.provider.dimensionId,
                seed(w),
                SkyDims.isStarlit(w.provider),
                (float) SkyDims.factor(w.provider)),
            player);
    }
}
