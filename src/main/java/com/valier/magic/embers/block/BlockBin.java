package com.valier.magic.embers.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.embers.tile.TileBin;
import com.valier.magic.embers.tile.TileInventory;

/** Bin: an open barrel that holds one stack; catches items dropped into it and what a Stamper makes above it. */
public class BlockBin extends BlockModelBase {

    public BlockBin() {
        super(Material.iron, "bin", "bin", "tank_wall");
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileBin();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        return TileInventory.handClick(w, x, y, z, p);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileInventory inv) inv.dropAll();
        super.breakBlock(w, x, y, z, block, meta);
    }
}
