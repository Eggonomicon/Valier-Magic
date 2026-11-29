package com.valier.magic.sorcery.confluence.sky;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingFallEvent;

import com.valier.magic.sorcery.ValierSorcery;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The sky Vigils' server side, cheap and on timers:
 * <ul>
 * <li><b>Skyward:</b> twice a second, a player of the owner's team inside a Skyward zone may fly; leaving it (or the
 * Vigil ending) takes the flight away again and spares them the fall. Only flight Skyward gave is taken (a flag in the
 * player's saved data, so it survives logging out inside the zone); creative players and flight from other sources are
 * left alone.</li>
 * <li><b>Clearsky:</b> its zones are sent to the players of that dimension whenever they change, and on login or a
 * dimension change.</li>
 * <li>Zones whose Vigil stopped refreshing them expire.</li>
 * </ul>
 */
public final class SkyRiteEvents {

    static final String FLAG = "ValierSkyward", FALL = "ValierSkywardFall";
    private int sentVersion = -1;

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote || e.world.getTotalWorldTime() % 20 != 0) return;
        SkyZones.CLEARSKY.expire(e.world);
        SkyZones.SKYWARD.expire(e.world);
        if (SkyZones.CLEARSKY.version != sentVersion) {
            sentVersion = SkyZones.CLEARSKY.version;
            for (Object o : net.minecraft.server.MinecraftServer.getServer()
                .getConfigurationManager().playerEntityList) send((EntityPlayerMP) o);
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP p) send(p);
    }

    @SubscribeEvent
    public void onChangedDim(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.player instanceof EntityPlayerMP p) send(p);
    }

    static void send(EntityPlayerMP p) {
        if (p.playerNetServerHandler == null) return; // fake players
        int dim = p.worldObj.provider.dimensionId;
        List<SkyZones.Zone> l = SkyZones.CLEARSKY.inDim(dim);
        int[] z = new int[l.size() * 3];
        for (int i = 0; i < l.size(); i++) {
            z[i * 3] = l.get(i).x;
            z[i * 3 + 1] = l.get(i).z;
            z[i * 3 + 2] = l.get(i).r;
        }
        ValierSorcery.NET.sendTo(new ClearskyMessage(dim, z), p);
    }

    // ------------------------------------------------------------------ Skyward

    /** The player's team key, as circles store their owner's: "team:<uid>", else "player:<uuid>". */
    public static String teamOf(EntityPlayer p) {
        String t = null;
        if (Loader.isModLoaded("serverutilities"))
            t = com.valier.magic.sorcery.compat.ServerUtilitiesTeams.key(p.getUniqueID());
        return t != null ? t : "player:" + p.getUniqueID();
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote || e.player.ticksExisted % 10 != 0) return;
        update(e.player);
    }

    /** Grants or takes back Skyward's flight for one player (also the self-test's entry point). */
    public static void update(EntityPlayer p) {
        World w = p.worldObj;
        NBTTagCompound d = p.getEntityData();
        boolean granted = d.getBoolean(FLAG);
        boolean in = SkyZones.SKYWARD.at(w, p.posX, p.posY, p.posZ, teamOf(p)) != null;
        if (in && !granted && !p.capabilities.allowFlying) {
            p.capabilities.allowFlying = true;
            d.setBoolean(FLAG, true);
            sendAbilities(p);
        } else if (!in && granted) {
            d.removeTag(FLAG);
            if (!p.capabilities.isCreativeMode) {
                if (p.capabilities.isFlying) d.setLong(FALL, w.getTotalWorldTime() + 200);
                p.capabilities.allowFlying = false;
                p.capabilities.isFlying = false;
                sendAbilities(p);
            }
        }
    }

    private static void sendAbilities(EntityPlayer p) {
        if (p instanceof EntityPlayerMP mp && mp.playerNetServerHandler == null) return; // fake players
        p.sendPlayerAbilities();
    }

    @SubscribeEvent
    public void onFall(LivingFallEvent e) {
        if (!(e.entityLiving instanceof EntityPlayer p) || p.worldObj.isRemote) return;
        long until = p.getEntityData()
            .getLong(FALL);
        if (until > 0 && p.worldObj.getTotalWorldTime() <= until) {
            e.distance = 0;
            p.getEntityData()
                .removeTag(FALL);
        }
    }
}
