package com.valier.magic.fae;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/** The fae's side helper: nothing on a server; the client's opens the Bower's screen ({@code fae.client}). */
public class FaeProxy {

    public void preInit() {}

    /** init: the client binds its renderers. */
    public void init() {}

    public Object clientGui(int id, EntityPlayer player, World world, int x, int y, int z) {
        return null;
    }
}
