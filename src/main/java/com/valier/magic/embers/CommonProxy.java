package com.valier.magic.embers;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Server side. The client proxy adds renderers, particles, the gauge HUD and the Codex screen. */
public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {}

    public void init(FMLInitializationEvent event) {}

    public void postInit(FMLPostInitializationEvent event) {}

    /** Glowing ember particle (client only). */
    public void glow(World w, double x, double y, double z, double vx, double vy, double vz, float r, float g, float b,
        float scale, int life) {}

    /** Effects sent from the server: 0 = activator plume, 1 = ember sparkle, 2 = stamper hit. */
    public void fx(int type, double x, double y, double z) {}

    public void openCodex(EntityPlayer player) {}

    public boolean isClient() {
        return false;
    }
}
