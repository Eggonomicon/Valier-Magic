package com.valier.magic.embers.umv;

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
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileInventory;

/**
 * The Rift Bore's centre (UMV, a 3x3 multiblock), as the Inferno Forge: placing it builds its eight edges around it
 * (it needs the room); breaking any part breaks the whole, dropping what it holds. The edges carry a proxy tile entity
 * ({@link TileRiftEdge}), so GregTech cables, emitters, pipes and WAILA work on every block of it.
 */
public class BlockRiftBore extends BlockModelBase {

    private Edge edge;

    public BlockRiftBore() {
        super(Material.iron, "rift_bore", "rift_bore", "archaic_bricks");
        setHardness(6f);
        setResistance(60f);
    }

    /** Pairs the centre with its edge block (both registered). */
    void setEdge(Edge e) {
        edge = e;
        e.core = this;
    }

    public Edge edge() {
        return edge;
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileRiftBore();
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
        if (w.isRemote) return;
        if (w.getTileEntity(x, y, z) instanceof TileBase b && placer instanceof EntityPlayer p)
            b.owner = p.getUniqueID();
    }

    /** Builds the eight edges around a centre at x, y, z (self-tests and dev shots place centres directly). */
    public void placeEdges(World w, int x, int y, int z) {
        for (int i = 0; i < 8; i++)
            w.setBlock(x + BlockEmberBore.EDGES[i][0], y, z + BlockEmberBore.EDGES[i][1], edge, i, 3);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        if (w.getTileEntity(x, y, z) instanceof TileInventory inv) inv.dropAll();
        super.breakBlock(w, x, y, z, block, meta);
        for (int[] e : BlockEmberBore.EDGES)
            if (w.getBlock(x + e[0], y, z + e[1]) == edge) w.setBlockToAir(x + e[0], y, z + e[1]);
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        return TileInventory.handClick(w, x, y, z, p);
    }

    /** An edge (metadata 0-7, the positions of {@link BlockEmberBore#EDGES}). Drops nothing itself. */
    public static class Edge extends BlockModelBase {

        private static final int[] ROT_Y = { 0, 270, 270, 180, 180, 90, 90, 0 };
        BlockRiftBore core;

        public Edge() {
            super(Material.iron, "rift_edge", "rift_edge_straight", "archaic_bricks");
            setHardness(6f);
            setResistance(60f);
            setCreativeTab(null);
        }

        @Override
        public String model(int meta) {
            return (meta & 1) == 0 ? "rift_edge_straight" : "rift_edge_corner";
        }

        @Override
        public int rotY(int meta) {
            return ROT_Y[meta & 7];
        }

        @Override
        public String[] models() {
            return new String[] { "rift_edge_straight", "rift_edge_corner" };
        }

        @Override
        protected TileEntity tile(int meta) {
            return new TileRiftEdge();
        }

        static int[] center(int x, int y, int z, int meta) {
            int[] e = BlockEmberBore.EDGES[meta & 7];
            return new int[] { x - e[0], y, z - e[1] };
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
            super.breakBlock(w, x, y, z, block, meta);
            int[] c = center(x, y, z, meta);
            if (w.getBlock(c[0], c[1], c[2]) == core) w.func_147480_a(c[0], c[1], c[2], true);
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
            float hz) {
            int[] c = center(x, y, z, w.getBlockMetadata(x, y, z));
            return w.getBlock(c[0], c[1], c[2]) == core
                && core.onBlockActivated(w, c[0], c[1], c[2], p, side, hx, hy, hz);
        }

        @Override
        public Item getItemDropped(int meta, Random r, int fortune) {
            return null;
        }

        @Override
        public ItemStack getPickBlock(MovingObjectPosition target, World w, int x, int y, int z) {
            return new ItemStack(core);
        }
    }
}
