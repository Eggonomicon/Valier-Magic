package com.valier.magic.embers.ev;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileInventory;

/**
 * Alchemy Pedestal (EV): holds one stack of Aspect Ash for an Exchange Tablet within {@code tabletRadius} blocks on
 * the same level. Changing its ash wakes the tablets around it. No work of its own.
 */
public class TileAlchemyPedestal extends TileInventory {

    public TileAlchemyPedestal() {
        super(1);
    }

    /** The aspect of the ash on it, or -1. */
    public int aspect() {
        ItemStack s = slots[0];
        return s != null && s.getItem() == EvContent.aspectAsh ? ItemAspectAsh.aspect(s) : -1;
    }

    public int amount() {
        return slots[0] == null ? 0 : slots[0].stackSize;
    }

    @Override
    protected void onSlotsChanged() {
        super.onSlotsChanged();
        if (worldObj == null || worldObj.isRemote) return;
        int r = EvConfig.tabletRadius;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            int x = xCoord + dx, z = zCoord + dz;
            if ((dx != 0 || dz != 0) && worldObj.blockExists(x, yCoord, z)) {
                TileEntity te = worldObj.getTileEntity(x, yCoord, z);
                if (te instanceof TileExchangeTablet t) t.wake();
            }
        }
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return s != null && s.getItem() == EvContent.aspectAsh;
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
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { 0 };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return true;
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setInteger("Aspect", aspect());
        t.setInteger("N", amount());
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        int a = t.getInteger("Aspect");
        if (a < 0) tip.add(EmbersWaila.tr("ev.pedestal.empty"));
        else tip.add(
            EmbersWaila.tr(
                "ev.pedestal.holds",
                t.getInteger("N"),
                EmbersWaila.tr("ev.aspect." + ItemAspectAsh.ASPECTS[Math.min(a, ItemAspectAsh.ASPECTS.length - 1)])));
        super.wailaLines(t, tip, sneaking);
    }
}
