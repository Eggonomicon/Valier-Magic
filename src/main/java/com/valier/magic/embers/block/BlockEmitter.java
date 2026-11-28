package com.valier.magic.embers.block;

import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.tile.TileEmitter;

/** Ember Emitter: pulls ember from the block behind it and, while powered by redstone, fires bursts at its receptor. */
public class BlockEmitter extends BlockFacing {

    public BlockEmitter() {
        super(Material.iron, "ember_emitter", "ember_emitter", "puff_plating", 0.25f, 0.75f, FACE_X, FACE_Y);
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileEmitter();
    }
}
