package com.valier.sorcery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.sorcery.altar.ContainerLuminousTable;
import com.valier.sorcery.altar.TileLuminousTable;

import cpw.mods.fml.common.network.IGuiHandler;

/** Menu ids: 0 = Luminous Crafting Table, 1 = Astral Tome (client only, opened locally). */
public final class SorceryGui implements IGuiHandler {

    public static final int TABLE = 0, TOME = 1;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == TABLE) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileLuminousTable)
                return new ContainerLuminousTable(player.inventory, (TileLuminousTable) te);
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return ValierSorcery.proxy.clientGui(id, player, world, x, y, z);
    }
}
