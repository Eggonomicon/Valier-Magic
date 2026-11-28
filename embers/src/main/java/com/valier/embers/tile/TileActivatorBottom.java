package com.valier.embers.tile;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.embers.EmbersConfig;
import com.valier.embers.ValierEmbers;
import com.valier.embers.net.EmbersNet;
import com.valier.embers.recipe.EmberValues;

/**
 * Ember Activator bottom: every {@code activator.ticksPerItem} ticks burns one Ember Shard or Crystal into the top's
 * ember, if the top has room for all of it (Embers' TileEntityActivatorBottom).
 */
public class TileActivatorBottom extends TileInventory {

    private int progress;
    /** Self-tests: items burnt. */
    public int burnt;

    public TileActivatorBottom() {
        super(1);
    }

    @Override
    protected void serverTick() {
        ItemStack in = slots[0];
        if (in == null) return;
        TileEntity t = worldObj.getTileEntity(xCoord, yCoord + 1, zCoord);
        if (!(t instanceof TileActivatorTop top)) return;
        if (++progress < EmbersConfig.activatorTime) return;
        progress = 0;
        double value = EmberValues.get(in);
        if (value <= 0 || top.getEmber() + value > top.getEmberCapacity()) return;
        top.addEmber(value, false);
        in.stackSize--;
        if (in.stackSize <= 0) slots[0] = null;
        burnt++;
        markDirty();
        worldObj.playSoundEffect(
            xCoord + 0.5,
            yCoord + 1.5,
            zCoord + 0.5,
            ValierEmbers.MODID + ":block.activator.plume",
            1f,
            1f);
        EmbersNet.fx(worldObj, 0, xCoord + 0.5, yCoord + 1.5, zCoord + 0.5);
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return EmberValues.get(stack) > 0;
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
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return false;
    }

    @Override
    protected void onSlotsChanged() {
        markDirty();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Progress", progress);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        progress = tag.getInteger("Progress");
    }
}
