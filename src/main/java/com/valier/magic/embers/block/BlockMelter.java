package com.valier.magic.embers.block;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.embers.tile.TileMelterBottom;
import com.valier.magic.embers.tile.TileMelterTop;

/**
 * Melter: the bottom takes ember, the top takes one item (by hand, hopper or dropped on it) and holds the molten metal
 * (GregTech's molten fluids), drained by pipes.
 */
public class BlockMelter extends BlockTwoPart {

    public BlockMelter() {
        super(Material.rock, "melter", "melter_bottom", "melter_top", "furnace_bottom");
    }

    @Override
    protected TileEntity tile(int meta) {
        return meta == 1 ? new TileMelterTop() : new TileMelterBottom();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        int ty = w.getBlockMetadata(x, y, z) == 1 ? y : y + 1;
        return TileInventory.handClick(w, x, ty, z, p);
    }
}
