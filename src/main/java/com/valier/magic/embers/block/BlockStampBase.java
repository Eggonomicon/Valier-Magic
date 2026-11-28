package com.valier.magic.embers.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.embers.tile.TileStampBase;

/**
 * Stamp Base: what a Stamper stamps. Holds one item (right-click, hopper) and up to 1500 mB of molten metal (pipes).
 * Metadata = the direction it rests on, matching the Stamper's facing.
 */
public class BlockStampBase extends BlockFacing {

    public BlockStampBase() {
        super(Material.rock, "stamp_base", "stamp_base", "plates", 0.5f, 1f, BlockStamper.ROT_X, BlockStamper.ROT_Y);
    }

    @Override
    public int onBlockPlaced(World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) {
        return side ^ 1;
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileStampBase();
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
