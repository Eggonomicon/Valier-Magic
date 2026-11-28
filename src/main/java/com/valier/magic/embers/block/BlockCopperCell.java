package com.valier.magic.embers.block;

import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.tile.TileCopperCell;

/** Copper Cell: stores 24000 ember; emitters pull from it, receptors push into it. */
public class BlockCopperCell extends BlockModelBase {

    public BlockCopperCell() {
        super(Material.iron, "copper_cell", "copper_cell", "copper_column_side");
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileCopperCell();
    }
}
