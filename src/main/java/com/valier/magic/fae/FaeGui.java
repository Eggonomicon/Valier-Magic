package com.valier.magic.fae;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.fae.bower.ContainerFaeBower;
import com.valier.magic.fae.bower.TileFaeBower;

import cpw.mods.fml.common.network.IGuiHandler;

/** The fae's menus, ids 160-169 of the mod's one GUI handler: 160 = the Fairy Bower. */
public final class FaeGui implements IGuiHandler {

    public static final int FIRST = 160, LAST = 169, BOWER = 160;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (id == BOWER && te instanceof TileFaeBower b) return new ContainerFaeBower(player.inventory, b);
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return FaeModule.proxy.clientGui(id, player, world, x, y, z);
    }
}
