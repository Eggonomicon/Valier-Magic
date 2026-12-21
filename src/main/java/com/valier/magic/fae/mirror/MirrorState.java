package com.valier.magic.fae.mirror;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * A Bower's mirrored-fairy state, saved under "Mirror" in the tile: the error shown (a Forestry error state's unique
 * name, or ""), the flower last found (re-checked only when it goes), cycles worked, and offspring and products that
 * did not fit yet (given out first on the next cycle, as Forestry does; at most 128 kept).
 */
public final class MirrorState {

    public String error = "";
    /** The last brood's mutation (a bee species UID; not saved), for the self-tests. */
    public String lastMutation = "";
    public boolean hasFlower;
    public int flowerX, flowerY, flowerZ;
    public int sinceFlowerLook;
    public int cyclesWorked;
    public int productsMade;
    public final List<ItemStack> pending = new ArrayList<>();
    /** The housing, built on first use (not saved). */
    transient BowerHousing housing;

    public void write(NBTTagCompound parent) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("Error", error);
        t.setBoolean("Flower", hasFlower);
        t.setIntArray("FlowerAt", new int[] { flowerX, flowerY, flowerZ });
        t.setInteger("Cycles", cyclesWorked);
        t.setInteger("Made", productsMade);
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < pending.size() && i < 128; i++) {
            NBTTagCompound s = new NBTTagCompound();
            pending.get(i)
                .writeToNBT(s);
            l.appendTag(s);
        }
        t.setTag("Pending", l);
        parent.setTag("Mirror", t);
    }

    public void read(NBTTagCompound parent) {
        if (!parent.hasKey("Mirror")) return;
        NBTTagCompound t = parent.getCompoundTag("Mirror");
        error = t.getString("Error");
        hasFlower = t.getBoolean("Flower");
        int[] f = t.getIntArray("FlowerAt");
        if (f.length == 3) {
            flowerX = f[0];
            flowerY = f[1];
            flowerZ = f[2];
        }
        cyclesWorked = t.getInteger("Cycles");
        productsMade = t.getInteger("Made");
        pending.clear();
        NBTTagList l = t.getTagList("Pending", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            ItemStack s = ItemStack.loadItemStackFromNBT(l.getCompoundTagAt(i));
            if (s != null) pending.add(s);
        }
    }
}
