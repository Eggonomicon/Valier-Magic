package com.valier.magic.embers.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.valier.magic.embers.Content;

/**
 * One of the eight edge blocks of an Ember Bore (metadata 0-7, see {@link BlockEmberBore#EDGES}). Drops nothing itself.
 */
public class BlockMechEdge extends BlockModelBase {

    private static final int[] ROT_Y = { 0, 270, 270, 180, 180, 90, 90, 0 };

    public BlockMechEdge() {
        super(Material.iron, "mech_edge", "mech_edge_straight", "block_caminite_brick");
        setCreativeTab(null);
    }

    @Override
    public String model(int meta) {
        return (meta & 1) == 0 ? "mech_edge_straight" : "mech_edge_corner";
    }

    @Override
    public int rotY(int meta) {
        return ROT_Y[meta & 7];
    }

    @Override
    public String[] models() {
        return new String[] { "mech_edge_straight", "mech_edge_corner" };
    }

    /** The bore centre for an edge: {x, y, z}. */
    public static int[] center(int x, int y, int z, int meta) {
        int[] e = BlockEmberBore.EDGES[meta & 7];
        return new int[] { x - e[0], y, z - e[1] };
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        super.breakBlock(w, x, y, z, block, meta);
        int[] c = center(x, y, z, meta);
        if (w.getBlock(c[0], c[1], c[2]) == Content.emberBore) w.func_147480_a(c[0], c[1], c[2], true); // break with
                                                                                                        // drops
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        int[] c = center(x, y, z, w.getBlockMetadata(x, y, z));
        return w.getBlock(c[0], c[1], c[2]) == Content.emberBore
            && Content.emberBore.onBlockActivated(w, c[0], c[1], c[2], p, side, hx, hy, hz);
    }

    @Override
    public Item getItemDropped(int meta, Random r, int fortune) {
        return null;
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World w, int x, int y, int z) {
        return new ItemStack(Content.emberBore);
    }
}
