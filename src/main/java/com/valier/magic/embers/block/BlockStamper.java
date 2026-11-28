package com.valier.magic.embers.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.embers.tile.TileStamper;

/**
 * Stamper: faces away from the block it hangs on (usually down from a ceiling), with one gap block and then a
 * {@link BlockStampBase}. Holds a stamp (right-click with one; empty hand takes it out) and ember; stamps the base's
 * item or molten metal, dropping the result into a Bin under the base (or the gap).
 */
public class BlockStamper extends BlockFacing {

    public static final int[] ROT_X = { 0, 180, 90, 90, 90, 90 }, ROT_Y = { 0, 0, 180, 0, 90, 270 };

    public BlockStamper() {
        super(Material.iron, "stamper", "stamper", "plates", 0.5f, 1f, ROT_X, ROT_Y);
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileStamper();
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
