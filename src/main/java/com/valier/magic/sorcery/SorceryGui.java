package com.valier.magic.sorcery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.sorcery.altar.ContainerLuminousTable;
import com.valier.magic.sorcery.altar.TileLuminousTable;

import cpw.mods.fml.common.network.IGuiHandler;

/**
 * Menu ids (Sorcery's range 50..99 in the one mod): 50 = Luminous Crafting Table. (51 was the Astral Tome's own screen;
 * the Tome opens the Codex now.)
 */
public final class SorceryGui implements IGuiHandler {

    public static final int TABLE = 50;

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
