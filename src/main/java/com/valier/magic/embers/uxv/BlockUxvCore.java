package com.valier.magic.embers.uxv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.tile.TileInventory;

/**
 * The centre of a UXV 3x3 multiblock (the Eternal Forge, the Stellar Hearth), as the Inferno Forge: placing it builds
 * its eight edges around it (it needs the room); breaking any part breaks the whole, dropping what it holds. The edges
 * carry a small proxy tile entity ({@link TileUxvEdge}), so receptors, emitters, starlight stores and WAILA work on
 * every block. A centre whose tile entity {@link Keeps} something keeps it in its item when broken (the Eternal
 * Store's ember).
 */
public class BlockUxvCore extends BlockModelBase {

    /** A tile entity that keeps part of its state in its block's item when broken. */
    public interface Keeps {

        /** What the item keeps (null: nothing). */
        NBTTagCompound keep();

        /** Back from a placed item's tag. */
        void restore(NBTTagCompound tag);
    }

    private final Supplier<TileEntity> tile;
    private Edge edge;
    /** Kept tags of centres just broken, until their drops are made (same tick). */
    private static final Map<String, NBTTagCompound> BROKEN = new HashMap<>();

    public BlockUxvCore(String name, String model, String particle, Supplier<TileEntity> tile) {
        super(Material.iron, name, model, particle);
        this.tile = tile;
        setHardness(8f);
        setResistance(120f);
    }

    /** Pairs the centre with its edge block (both registered). */
    public void setEdge(Edge e) {
        edge = e;
        e.core = this;
    }

    public Edge edge() {
        return edge;
    }

    @Override
    protected TileEntity tile(int meta) {
        return tile.get();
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
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof com.valier.magic.embers.tile.TileBase b && placer instanceof EntityPlayer p)
            b.owner = p.getUniqueID();
        if (te instanceof Keeps k && stack.hasTagCompound()) k.restore(stack.getTagCompound());
    }

    /** Builds the eight edges around a centre at x, y, z (self-tests and dev shots place centres directly). */
    public void placeEdges(World w, int x, int y, int z) {
        for (int i = 0; i < 8; i++)
            w.setBlock(x + BlockEmberBore.EDGES[i][0], y, z + BlockEmberBore.EDGES[i][1], edge, i, 3);
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof com.valier.magic.embers.tile.TileBase b) b.neighborChanged();
    }

    private static String key(World w, int x, int y, int z) {
        return w.provider.dimensionId + ":" + x + ":" + y + ":" + z;
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!w.isRemote && te instanceof Keeps k) {
            NBTTagCompound kept = k.keep();
            if (kept != null) {
                if (BROKEN.size() > 64) BROKEN.clear(); // removed without drops (creative, commands)
                BROKEN.put(key(w, x, y, z), kept);
            }
        }
        if (te instanceof TileInventory inv) inv.dropAll();
        super.breakBlock(w, x, y, z, block, meta);
        for (int[] e : BlockEmberBore.EDGES)
            if (w.getBlock(x + e[0], y, z + e[1]) == edge) w.setBlockToAir(x + e[0], y, z + e[1]);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> l = new ArrayList<>();
        ItemStack s = new ItemStack(this);
        // a player's harvest breaks the block first (breakBlock noted it); explosions and destroyBlock drop first
        NBTTagCompound kept = BROKEN.remove(key(w, x, y, z));
        if (kept == null && w.getTileEntity(x, y, z) instanceof Keeps k) kept = k.keep();
        if (kept != null) s.setTagCompound(kept);
        l.add(s);
        return l;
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
        private final String straight, corner;
        BlockUxvCore core;

        public Edge(String name, String straight, String corner, String particle) {
            super(Material.iron, name, straight, particle);
            this.straight = straight;
            this.corner = corner;
            setHardness(8f);
            setResistance(120f);
            setCreativeTab(null);
        }

        @Override
        public String model(int meta) {
            return (meta & 1) == 0 ? straight : corner;
        }

        @Override
        public int rotY(int meta) {
            return ROT_Y[meta & 7];
        }

        @Override
        public String[] models() {
            return new String[] { straight, corner };
        }

        @Override
        protected TileEntity tile(int meta) {
            return new TileUxvEdge();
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
