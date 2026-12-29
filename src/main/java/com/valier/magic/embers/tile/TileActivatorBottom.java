package com.valier.magic.embers.tile;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.compat.EmbersWaila;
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
    /** Ember made here, ever (research thresholds). */
    public double produced;
    static final long[] THRESHOLDS = { 1000, 10000, 100000, 1000000 };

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
        if (EmberValues.get(in) > 0 && worldObj.getTileEntity(xCoord, yCoord + 1, zCoord) instanceof TileActivatorTop a
            && a.getEmber() + EmberValues.get(in) <= a.getEmberCapacity()) artWork((int) Math.max(left, EmbersConfig.activatorTime) + 5);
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
        double before = produced;
        produced += value;
        if (burnt <= 3) ownerEvent("embers.first.activator");
        for (long n : THRESHOLDS) if (before < n && produced >= n) ownerEvent("embers.ember." + n);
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
        tag.setDouble("Produced", produced);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        startedAt = 0; // the scheduler's clock restarts with the server; begin the item again
        produced = tag.getDouble("Produced");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setInteger("Burnt", burnt);
        if (slots[0] == null) return;
        long since = startedAt > 0 ? MagicScheduler.INSTANCE.now() - startedAt : 0;
        t.setFloat("P", (float) (since / (double) Math.max(1, EmbersConfig.activatorTime)));
        t.setTag("Burn", stackTag(slots[0]));
        t.setDouble("V", EmberValues.get(slots[0]));
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (t.hasKey("Burn")) tip.add(
            EmbersWaila.tr(
                "activator.burning",
                stackName(t.getCompoundTag("Burn")),
                pct(t.getFloat("P")),
                fmt(t.getDouble("V"))));
        else tip.add(EmbersWaila.tr("activator.idle"));
        if (sneaking) tip.add(EmbersWaila.tr("activator.burnt", t.getInteger("Burnt")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
