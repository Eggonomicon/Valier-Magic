package com.valier.magic.embers.tile;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.recipe.EmberValues;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Activator bottom: {@code activator.ticksPerItem} ticks after a shard or crystal is in it, burns one into the
 * top's ember if the top has room for all of it (Embers' TileEntityActivatorBottom). Works once per item; sleeps when
 * empty.
 */
public class TileActivatorBottom extends TileInventory {

    private long startedAt; // when the item now burning started (0 = none)
    /** Self-tests: items burnt. */
    public int burnt;

    public TileActivatorBottom() {
        super(1);
    }

    @Override
    protected int serverWork(long now) {
        ItemStack in = slots[0];
        if (in == null) {
            startedAt = 0;
            return MagicScheduler.SLEEP;
        }
        if (startedAt == 0) startedAt = now;
        long left = EmbersConfig.activatorTime - (now - startedAt);
        if (left > 0) return (int) left;
        startedAt = now; // the next item (or a retry) starts from here
        TileEntity t = worldObj.getTileEntity(xCoord, yCoord + 1, zCoord);
        double value = EmberValues.get(in);
        if (!(t instanceof TileActivatorTop top) || value <= 0 || top.getEmber() + value > top.getEmberCapacity())
            return EmbersConfig.activatorTime;
        top.addEmber(value, false);
        in.stackSize--;
        if (in.stackSize <= 0) slots[0] = null;
        burnt++;
        markDirty();
        worldObj.playSoundEffect(
            xCoord + 0.5,
            yCoord + 1.5,
            zCoord + 0.5,
            EmbersModule.SOUND + "block.activator.plume",
            1f,
            1f);
        EmbersNet.fx(worldObj, 0, xCoord + 0.5, yCoord + 1.5, zCoord + 0.5);
        if (slots[0] != null) return EmbersConfig.activatorTime;
        startedAt = 0; // the next item starts its own wait when it goes in
        return MagicScheduler.SLEEP;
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
        wake();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setLong("Started", startedAt);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        startedAt = 0; // the scheduler's clock restarts with the server; begin the item again
    }
}
