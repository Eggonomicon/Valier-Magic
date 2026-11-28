package com.valier.magic.embers.block;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.embers.tile.TileActivatorBottom;
import com.valier.magic.embers.tile.TileActivatorTop;
import com.valier.magic.embers.tile.TileInventory;

/** Ember Activator: burns Ember Shards and Crystals put in the bottom into ember held by the top. */
public class BlockActivator extends BlockTwoPart {

    public BlockActivator() {
        super(Material.iron, "ember_activator", "activator_bottom", "activator_top", "activator_base_siding");
    }

    @Override
    protected TileEntity tile(int meta) {
        return meta == 1 ? new TileActivatorTop() : new TileActivatorBottom();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        int by = w.getBlockMetadata(x, y, z) == 1 ? y - 1 : y;
        return TileInventory.handClick(w, x, by, z, p);
    }
}
