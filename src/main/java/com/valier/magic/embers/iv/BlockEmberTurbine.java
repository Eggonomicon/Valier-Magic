package com.valier.magic.embers.iv;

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

/**
 * The Ember Turbine's centre (a 3x3 multiblock, as the Inferno Forge): placing it builds its eight edges around it (it
 * needs the room); breaking any part breaks the whole turbine. Its power leaves through the centre's bottom face.
 */
public class BlockEmberTurbine extends BlockModelBase {

    public BlockEmberTurbine() {
        super(Material.iron, "ember_turbine", "ember_turbine", "steam_engine_iron");
        setHardness(5f);
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileEmberTurbine();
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
        if (placer instanceof EntityPlayer p && w.getTileEntity(x, y, z) instanceof TileEmberTurbine t)
            t.owner = p.getUniqueID();
    }

    public static void placeEdges(World w, int x, int y, int z) {
        for (int i = 0; i < 8; i++)
            w.setBlock(x + BlockEmberBore.EDGES[i][0], y, z + BlockEmberBore.EDGES[i][1], IvContent.turbineEdge, i, 3);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        super.breakBlock(w, x, y, z, block, meta);
        for (int[] e : BlockEmberBore.EDGES)
            if (w.getBlock(x + e[0], y, z + e[1]) == IvContent.turbineEdge) w.setBlockToAir(x + e[0], y, z + e[1]);
    }

    /** An edge of the turbine (metadata 0-7, the positions of {@link BlockEmberBore#EDGES}). Drops nothing itself. */
    public static class Edge extends BlockModelBase {

        private static final int[] ROT_Y = { 0, 270, 270, 180, 180, 90, 90, 0 };

        public Edge() {
            super(Material.iron, "turbine_edge", "turbine_edge_straight", "copper_coil_side");
            setHardness(5f);
            setCreativeTab(null);
        }

        @Override
        public String model(int meta) {
            return (meta & 1) == 0 ? "turbine_edge_straight" : "turbine_edge_corner";
        }

        @Override
        public int rotY(int meta) {
            return ROT_Y[meta & 7];
        }

        @Override
        public String[] models() {
            return new String[] { "turbine_edge_straight", "turbine_edge_corner" };
        }

        static int[] center(int x, int y, int z, int meta) {
            int[] e = BlockEmberBore.EDGES[meta & 7];
            return new int[] { x - e[0], y, z - e[1] };
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
            super.breakBlock(w, x, y, z, block, meta);
            int[] c = center(x, y, z, meta);
            if (w.getBlock(c[0], c[1], c[2]) == IvContent.emberTurbine) w.func_147480_a(c[0], c[1], c[2], true);
        }

        @Override
        public Item getItemDropped(int meta, Random r, int fortune) {
            return null;
        }

        @Override
        public ItemStack getPickBlock(MovingObjectPosition target, World w, int x, int y, int z) {
            return new ItemStack(IvContent.emberTurbine);
        }
    }
}
