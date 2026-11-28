package com.valier.magic.embers.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.tile.TileBore;
import com.valier.magic.embers.tile.TileInventory;

/**
 * Ember Bore: a 3x3 machine (the centre plus eight {@link BlockMechEdge} blocks). It burns furnace fuel and digs Ember
 * Crystals, Shards and Grit out of the deep rock, at or below {@code bore.maxY}. Fuel goes in from hoppers, pipes or a
 * right-click; output comes out of any side. Breaking any part breaks it all.
 */
public class BlockEmberBore extends BlockModelBase {

    /** Edge offsets (x, z) by edge metadata, as in Embers: N, NW, W, SW, S, SE, E, NE. */
    public static final int[][] EDGES = { { 0, -1 }, { -1, -1 }, { -1, 0 }, { -1, 1 }, { 0, 1 }, { 1, 1 }, { 1, 0 },
        { 1, -1 } };

    public BlockEmberBore() {
        super(Material.iron, "ember_bore", "ember_bore_center", "block_caminite_brick");
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileBore();
    }

    @Override
    public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        if (!super.canPlaceBlockAt(w, x, y, z)) return false;
        for (int[] e : EDGES) if (!w.getBlock(x + e[0], y, z + e[1])
            .isReplaceable(w, x + e[0], y, z + e[1])) return false;
        return true;
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        placeEdges(w, x, y, z);
    }

    public static void placeEdges(World w, int x, int y, int z) {
        for (int i = 0; i < 8; i++) w.setBlock(x + EDGES[i][0], y, z + EDGES[i][1], Content.mechEdge, i, 3);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileInventory inv) inv.dropAll();
        super.breakBlock(w, x, y, z, block, meta);
        for (int[] e : EDGES)
            if (w.getBlock(x + e[0], y, z + e[1]) == Content.mechEdge) w.setBlockToAir(x + e[0], y, z + e[1]);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        return TileInventory.handClick(w, x, y, z, p);
    }
}
