package com.valier.embers.block;

import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;

import com.valier.embers.tile.TileEmberDynamo;

/** Ember Dynamo: ember in, GregTech LV power out on every side. */
public class BlockEmberDynamo extends BlockModelBase {

    public BlockEmberDynamo() {
        super(Material.iron, "ember_dynamo", "ember_dynamo", "stirling_top");
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileEmberDynamo();
    }
}
