package com.valier.magic.embers.ev;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Crystal Cell (EV): a growing ember store. It starts at {@code crystalCellBase} ember (a million) and every Ember
 * Crystal fed to it (by hand or pipe) adds {@code crystalCellPerCrystal}, up to {@code crystalCellMaxCrystals} crystals
 * (two million). Ember in and out on every side, as a Copper Cell; breaking it keeps the crystals fed (not the
 * ember).
 */
public class TileCrystalCell extends TileInventory implements IEmberStorage {

    private int crystals;

    public TileCrystalCell() {
        super(1);
        ember = new EmberStorage(capacityFor(0));
    }

    public static double capacityFor(int crystals) {
        return EvConfig.cellBase + EvConfig.cellPerCrystal * Math.max(0, Math.min(EvConfig.cellMaxCrystals, crystals));
    }

    public int crystals() {
        return crystals;
    }

    public void setCrystals(int n) {
        crystals = Math.max(0, Math.min(EvConfig.cellMaxCrystals, n));
        ember.setEmberCapacity(capacityFor(crystals));
        syncSoon();
    }

    /** Feeds the crystals in its slot into its capacity (what fits). */
    @Override
    protected int serverWork(long now) {
        ItemStack s = slots[0];
        if (s == null || s.getItem() != Content.crystalEmber) return MagicScheduler.SLEEP;
        int n = Math.min(s.stackSize, EvConfig.cellMaxCrystals - crystals);
        if (n <= 0) return MagicScheduler.SLEEP;
        setCrystals(crystals + n);
        decrStackSize(0, n);
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, "random.orb", 0.5f, 0.6f);
        return MagicScheduler.SLEEP;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return s != null && s.getItem() == Content.crystalEmber && crystals < EvConfig.cellMaxCrystals;
    }

    @Override
    protected int[] handInsertSlots() {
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
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Crystals", crystals);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        // the capacity first, so the ember read next isn't cut to a fresh cell's
        crystals = Math.max(0, Math.min(EvConfig.cellMaxCrystals, tag.getInteger("Crystals")));
        ember.setEmberCapacity(capacityFor(crystals));
        super.readFromNBT(tag);
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setInteger("Crystals", crystals);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr("ev.cell.crystals", t.getInteger("Crystals"), EvConfig.cellMaxCrystals));
        if (sneaking)
            tip.add(EmbersWaila.tr("ev.cell.grow", fmt(EvConfig.cellPerCrystal), fmt(capacityFor(Integer.MAX_VALUE))));
        super.wailaLines(t, tip, sneaking);
    }
}
