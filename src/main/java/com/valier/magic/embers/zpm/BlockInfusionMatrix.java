package com.valier.magic.embers.zpm;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.tile.TileInventory;

/**
 * The Ember Infusion Matrix: the centre of a 3x3 multiblock, as the Inferno Forge. Placing it builds its eight edge
 * blocks around it (it needs the room); breaking any part breaks the whole Matrix, dropping what it holds. Right-click
 * puts in or takes out by hand, on any part of it.
 */
public class BlockInfusionMatrix extends BlockModelBase {

    public BlockInfusionMatrix() {
        super(Material.iron, "ember_infusion_matrix", "ember_infusion_matrix", "cinder_plinth");
        setHardness(5f);
        setHarvestLevel("pickaxe", 2);
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileInfusionMatrix();
    }

    @Override
    public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        if (!super.canPlaceBlockAt(w, x, y, z)) return false;
        for (int[] e : BlockEmberBore.EDGES) if (!w.getBlock(x + e[0], y, z + e[1])
            .isReplaceable(w, x + e[0], y, z + e[1])) return false;
        return true;
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        placeEdges(w, x, y, z);
        TileEntity te = w.getTileEntity(x, y, z);
        if (placer instanceof EntityPlayer p && te instanceof TileInfusionMatrix m) m.owner = p.getUniqueID();
    }

    public static void placeEdges(World w, int x, int y, int z) {
        for (int i = 0; i < 8; i++) w
            .setBlock(x + BlockEmberBore.EDGES[i][0], y, z + BlockEmberBore.EDGES[i][1], ZpmContent.infusionEdge, i, 3);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileInventory inv) inv.dropAll();
        super.breakBlock(w, x, y, z, block, meta);
        for (int[] e : BlockEmberBore.EDGES)
            if (w.getBlock(x + e[0], y, z + e[1]) == ZpmContent.infusionEdge) w.setBlockToAir(x + e[0], y, z + e[1]);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        return TileInventory.handClick(w, x, y, z, p);
    }

    /** An edge of the Matrix (metadata 0-7, the positions of {@link BlockEmberBore#EDGES}). Drops nothing itself. */
    public static class Edge extends BlockModelBase {

        /** The edge models face out from the centre as Embers' crystal cell edges do. */
        private static final int[] ROT_Y = { 0, 270, 270, 180, 180, 90, 90, 0 };

        public Edge() {
            super(Material.iron, "ember_infusion_matrix_edge", "matrix_edge_straight", "copper_coil_side");
            setHardness(5f);
            setCreativeTab(null);
        }

        @Override
        public String model(int meta) {
            return (meta & 1) == 0 ? "matrix_edge_straight" : "matrix_edge_corner";
        }

        @Override
        public int rotY(int meta) {
            return ROT_Y[meta & 7];
        }

        @Override
        public String[] models() {
            return new String[] { "matrix_edge_straight", "matrix_edge_corner" };
        }

        static int[] center(int x, int y, int z, int meta) {
            int[] e = BlockEmberBore.EDGES[meta & 7];
            return new int[] { x - e[0], y, z - e[1] };
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
            super.breakBlock(w, x, y, z, block, meta);
            int[] c = center(x, y, z, meta);
            if (w.getBlock(c[0], c[1], c[2]) == ZpmContent.infusionMatrix) w.func_147480_a(c[0], c[1], c[2], true);
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
            float hz) {
            int[] c = center(x, y, z, w.getBlockMetadata(x, y, z));
            return w.getBlock(c[0], c[1], c[2]) == ZpmContent.infusionMatrix
                && ZpmContent.infusionMatrix.onBlockActivated(w, c[0], c[1], c[2], p, side, hx, hy, hz);
        }

        @Override
        public Item getItemDropped(int meta, Random r, int fortune) {
            return null;
        }

        @Override
        public ItemStack getPickBlock(MovingObjectPosition target, World w, int x, int y, int z) {
            return new ItemStack(ZpmContent.infusionMatrix);
        }
    }
}
