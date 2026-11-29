package com.valier.magic.embers.uv;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.block.BlockModelBase;

/**
 * The Starfire Reactor's centre (a 3x3 ring, as the Inferno Forge and the Astral Forge): placing it builds its eight
 * edges (it needs the room); breaking any part breaks the whole reactor. GT cables or machines go on the centre's top
 * and bottom; receptors, emitters and starlight stores on any part.
 */
public class BlockStarfireReactor extends BlockModelBase {

    public BlockStarfireReactor() {
        super(Material.iron, "starfire_reactor", "starfire_reactor", "catalyzer");
        setHardness(5f);
        setResistance(30f);
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileStarfireReactor();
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
        if (placer instanceof net.minecraft.entity.player.EntityPlayer p
            && w.getTileEntity(x, y, z) instanceof TileStarfireReactor r) r.owner = p.getUniqueID();
    }

    /** Builds the eight edges around a centre at (x, y, z). */
    public static void placeEdges(World w, int x, int y, int z) {
        for (int i = 0; i < 8; i++)
            w.setBlock(x + BlockEmberBore.EDGES[i][0], y, z + BlockEmberBore.EDGES[i][1], UvContent.starfireEdge, i, 3);
        if (w.getTileEntity(x, y, z) instanceof TileStarfireReactor r) r.neighborChanged();
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        super.breakBlock(w, x, y, z, block, meta);
        for (int[] e : BlockEmberBore.EDGES)
            if (w.getBlock(x + e[0], y, z + e[1]) == UvContent.starfireEdge) w.setBlockToAir(x + e[0], y, z + e[1]);
    }

    /** An edge of the reactor (metadata 0-7, the positions of {@link BlockEmberBore#EDGES}). Drops nothing itself. */
    public static class Edge extends BlockModelBase {

        private static final int[] ROT_Y = { 0, 270, 270, 180, 180, 90, 90, 0 };

        public Edge() {
            super(Material.iron, "starfire_edge", "starfire_edge_straight", "copper_coil_side");
            setHardness(5f);
            setResistance(30f);
            setCreativeTab(null);
        }

        @Override
        protected TileEntity tile(int meta) {
            return new TileStarfirePort();
        }

        @Override
        public String model(int meta) {
            return (meta & 1) == 0 ? "starfire_edge_straight" : "starfire_edge_corner";
        }

        @Override
        public int rotY(int meta) {
            return ROT_Y[meta & 7];
        }

        @Override
        public String[] models() {
            return new String[] { "starfire_edge_straight", "starfire_edge_corner" };
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
            super.breakBlock(w, x, y, z, block, meta);
            int[] c = TileStarfireReactor.centreOf(x, y, z, meta);
            if (w.getBlock(c[0], c[1], c[2]) == UvContent.starfireReactor) w.func_147480_a(c[0], c[1], c[2], true);
        }

        @Override
        public Item getItemDropped(int meta, Random r, int fortune) {
            return null;
        }

        @Override
        public ItemStack getPickBlock(MovingObjectPosition target, World w, int x, int y, int z) {
            return new ItemStack(UvContent.starfireReactor);
        }
    }
}
