package com.valier.magic.embers.ev;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * The Crystal Cell's block: its item keeps the crystals fed ({@code Crystals} in its NBT), so a moved cell keeps its
 * size. The ember in it is lost.
 */
public class BlockCrystalCell extends BlockEv {

    /** Crystals of cells just broken, until their drops are made (same tick). */
    private static final Map<String, Integer> BROKEN = new HashMap<>();

    public BlockCrystalCell() {
        super("crystal_cell", "crystal_cell", "crystal_center_top", TileCrystalCell::new, false);
    }

    private static String key(World w, int x, int y, int z) {
        return w.provider.dimensionId + ":" + x + ":" + y + ":" + z;
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!w.isRemote && te instanceof TileCrystalCell c && c.crystals() > 0) {
            if (BROKEN.size() > 64) BROKEN.clear(); // cells removed without drops (creative, commands)
            BROKEN.put(key(w, x, y, z), c.crystals());
        }
        super.breakBlock(w, x, y, z, block, meta);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> l = new ArrayList<>();
        ItemStack s = new ItemStack(this);
        // a player's harvest breaks the block first (breakBlock noted it); explosions and destroyBlock drop first
        Integer n = BROKEN.remove(key(w, x, y, z));
        if (n == null && w.getTileEntity(x, y, z) instanceof TileCrystalCell c) n = c.crystals();
        if (n != null && n > 0) {
            s.setTagCompound(new NBTTagCompound());
            s.getTagCompound()
                .setInteger("Crystals", n);
        }
        l.add(s);
        return l;
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(w, x, y, z, placer, stack);
        TileEntity te = w.getTileEntity(x, y, z);
        if (!w.isRemote && te instanceof TileCrystalCell c && stack.hasTagCompound()) c.setCrystals(
            stack.getTagCompound()
                .getInteger("Crystals"));
    }
}
