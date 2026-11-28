package com.valier.magic.embers.block;

import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.tile.TileReceiver;

/** Ember Receptor: catches ember bursts and pushes the ember into the block it sits on. */
public class BlockReceiver extends BlockFacing {

    public BlockReceiver() {
        super(Material.iron, "ember_receiver", "ember_receiver", "puff_plating", 0.25f, 0.5f, FACE_X, FACE_Y);
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileReceiver();
    }
}
