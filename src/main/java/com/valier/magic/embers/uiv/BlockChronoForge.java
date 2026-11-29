package com.valier.magic.embers.uiv;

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
import com.valier.magic.embers.uhv.TileUhvEdge;

/**
 * The Chrono Forge: the centre of a 3x3 multiblock, as the Inferno Forge. Placing it builds its eight edges around it
 * (it needs the room); breaking any part breaks the whole, dropping what it holds. The edges carry the UHV proxy tile
 * entity ({@link TileUhvEdge}), so ember, starlight and WAILA work on every block. Right-click puts in or takes out by
 * hand.
 */
public class BlockChronoForge extends BlockModelBase {

    public BlockChronoForge() {
        super(Material.iron, "chrono_forge", "chrono_forge", "archaic_tile");
        setHardness(8f);
        setResistance(120f);
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileChronoForge();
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
        if (!w.isRemote && placer instanceof EntityPlayer p && w.getTileEntity(x, y, z) instanceof TileBase b)
            b.owner = p.getUniqueID();
    }

    /** Builds the eight edges around a centre at x, y, z (self-tests and dev shots place centres directly). */
    public static void placeEdges(World w, int x, int y, int z) {
        for (int i = 0; i < 8; i++)
            w.setBlock(x + BlockEmberBore.EDGES[i][0], y, z + BlockEmberBore.EDGES[i][1], UivContent.chronoEdge, i, 3);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileInventory inv) inv.dropAll();
        super.breakBlock(w, x, y, z, block, meta);
        for (int[] e : BlockEmberBore.EDGES)
            if (w.getBlock(x + e[0], y, z + e[1]) == UivContent.chronoEdge) w.setBlockToAir(x + e[0], y, z + e[1]);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        return TileInventory.handClick(w, x, y, z, p);
    }

    /** An edge of the forge (metadata 0-7, the positions of {@link BlockEmberBore#EDGES}). Drops nothing itself. */
    public static class Edge extends BlockModelBase {

        private static final int[] ROT_Y = { 0, 270, 270, 180, 180, 90, 90, 0 };

        public Edge() {
            super(Material.iron, "chrono_edge", "chrono_edge_straight", "archaic_tile");
            setHardness(8f);
            setResistance(120f);
            setCreativeTab(null);
        }

        @Override
        public String model(int meta) {
            return (meta & 1) == 0 ? "chrono_edge_straight" : "chrono_edge_corner";
        }

        @Override
        public int rotY(int meta) {
            return ROT_Y[meta & 7];
        }

        @Override
        public String[] models() {
            return new String[] { "chrono_edge_straight", "chrono_edge_corner" };
        }

        @Override
        protected TileEntity tile(int meta) {
            return new TileUhvEdge();
        }

        static int[] center(int x, int y, int z, int meta) {
            int[] e = BlockEmberBore.EDGES[meta & 7];
            return new int[] { x - e[0], y, z - e[1] };
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
            super.breakBlock(w, x, y, z, block, meta);
            int[] c = center(x, y, z, meta);
            if (w.getBlock(c[0], c[1], c[2]) == UivContent.chronoForge) w.func_147480_a(c[0], c[1], c[2], true);
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
            float hz) {
            int[] c = center(x, y, z, w.getBlockMetadata(x, y, z));
            return w.getBlock(c[0], c[1], c[2]) == UivContent.chronoForge
                && UivContent.chronoForge.onBlockActivated(w, c[0], c[1], c[2], p, side, hx, hy, hz);
        }

        @Override
        public Item getItemDropped(int meta, Random r, int fortune) {
            return null;
        }

        @Override
        public ItemStack getPickBlock(MovingObjectPosition target, World w, int x, int y, int z) {
            return new ItemStack(UivContent.chronoForge);
        }
    }
}
