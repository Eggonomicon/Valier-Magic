package com.valier.magic.embers.hv;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.IEmberItem;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Siphon (HV): draws ember out of the stores around it (Copper Cells, Activators, a Hearth: anything that gives
 * ember on that side) into the ember item in its slot (a Mantle Jar, an ember tool), up to {@code siphonRate} ember a
 * second. Pipes put items in and take them out when full.
 */
public class TileEmberSiphon extends TileInventory {

    /** Self-tests: ember moved into items. */
    public double moved;

    public TileEmberSiphon() {
        super(1);
    }

    private IEmberItem item() {
        return slots[0] != null && slots[0].getItem() instanceof IEmberItem e ? e : null;
    }

    @Override
    protected int serverWork(long now) {
        IEmberItem it = item();
        if (it == null) return MagicScheduler.SLEEP;
        ItemStack s = slots[0];
        double room = it.getEmberCapacity(s) - it.getEmber(s);
        if (room <= 1e-9) return MagicScheduler.SLEEP; // full: taking it out (or a new item) wakes it
        double want = Math.min(room, EmbersConfig.siphonRate * elapsed(now, 20) / 20.0);
        double got = 0;
        boolean any = false;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (got >= want) break;
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (!worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (!(te instanceof IEmberStorage src) || !src.givesEmberTo(
                d.getOpposite()
                    .ordinal()))
                continue;
            any = true;
            double r = src.removeEmber(want - got, false);
            got += it.addEmber(s, r, false);
        }
        if (got > 0) {
            moved += got;
            artWork(30);
            countIn(got);
            countOut(got);
            markDirty();
        }
        return any ? 10 : MagicScheduler.SLEEP;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return s != null && s.getItem() instanceof IEmberItem;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { 0 };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { 0 };
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { 0 };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        IEmberItem it = item();
        return it == null || it.getEmber(s) >= it.getEmberCapacity(s) - 1e-9;
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        IEmberItem it = item();
        if (it != null) {
            t.setDouble("IE", it.getEmber(slots[0]));
            t.setDouble("IC", it.getEmberCapacity(slots[0]));
        }
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (t.hasKey("IE")) tip.add(EmbersWaila.tr("siphon.filling", fmt(t.getDouble("IE")), fmt(t.getDouble("IC"))));
        else tip.add(EmbersWaila.tr("siphon.idle"));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
