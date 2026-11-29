package com.valier.magic.embers.iv;

import java.util.Random;

import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.block.BlockModelBase;

/**
 * Archaic Geyser: an ember vent found only in the Nether (world generation). Hard to break, and breaking it spends it:
 * it drops nothing, so a geyser's ember stays where the world put it.
 */
public class BlockArchaicGeyser extends BlockModelBase {

    public BlockArchaicGeyser() {
        super(Material.rock, "archaic_geyser", "archaic_geyser", "archaic_geysir");
        setHardness(30f);
        setResistance(1200f);
        setLightLevel(0.6f);
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileArchaicGeyser();
    }

    @Override
    public Item getItemDropped(int meta, Random r, int fortune) {
        return null;
    }
}
