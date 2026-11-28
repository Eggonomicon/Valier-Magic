package com.valier.magic.embers.block;

import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.tile.TileEmberKindler;

/** Ember Kindler: GregTech power in on every side, ember out to emitters. */
public class BlockEmberKindler extends BlockModelBase {

    public BlockEmberKindler() {
        super(Material.iron, "ember_kindler", "ember_kindler", "copper_cage_tex");
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileEmberKindler();
    }
}
