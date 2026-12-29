package com.valier.magic.embers.ev;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.tile.Accelerators;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Injector (EV): grows Ember Crystals from an Ember Crystal Cluster with ember. One crystal takes
 * {@code injectorTicks} ticks and {@code injectorEmber} ember (more than the 2400 an Activator gets back from it, so
 * it never makes ember) and wears the cluster by one; a cluster grows {@code clusterUses} crystals. Accelerators speed
 * it up. Pipes put clusters in and take the crystals.
 */
public class TileEmberInjector extends TileInventory implements IEmberStorage {

    public static final int CLUSTER = 0, OUT = 1;
    private int progress;
    /** Self-tests: crystals grown. */
    public int grown;

    public TileEmberInjector() {
        super(2);
        ember = new EmberStorage(EvConfig.injectorCapacity);
    }

    /** Why it can't work now ("" when it can): a lang key suffix for WAILA. */
    public String state() {
        ItemStack c = slots[CLUSTER];
        if (c == null || c.getItem() != EvContent.crystalCluster) return "empty";
        ItemStack o = slots[OUT];
        if (o != null && o.stackSize >= o.getMaxStackSize()) return "full";
        return "";
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    protected int serverWork(long now) {
        if (!state().isEmpty()) {
            if (progress != 0) {
                progress = 0;
                markDirty();
            }
            return MagicScheduler.SLEEP;
        }
        int time = Accelerators.time(this, EvConfig.injectorTime);
        if (progress >= time) progress = time - 1;
        double perTick = EvConfig.injectorEmber / time;
        int k = Math.min(elapsed(now, 10), time - progress);
        k = (int) Math.min(k, Math.floor(ember.getEmber() / perTick + 1e-9));
        if (k <= 0) return 10; // waiting for ember (arriving ember wakes it)
        ember.removeEmber(k * perTick, false);
        countOut(k * perTick);
        progress += k;
        artWork(15, time < EvConfig.injectorTime);
        if (time < EvConfig.injectorTime) Accelerators.run(this, k);
        if (progress < time) {
            markDirty();
            return Math.min(10, time - progress);
        }
        progress = 0;
        ItemStack c = slots[CLUSTER];
        c.setItemDamage(c.getItemDamage() + 1);
        if (c.getItemDamage() >= c.getMaxDamage()) slots[CLUSTER] = null; // spent
        if (slots[OUT] == null) slots[OUT] = new ItemStack(Content.crystalEmber);
        else slots[OUT].stackSize++;
        grown++;
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.orb", 0.6f, 1.4f);
        EmbersNet.fx(worldObj, 1, xCoord + 0.5, yCoord + 1.1, zCoord + 0.5);
        onSlotsChanged();
        return 1;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot == CLUSTER && s != null && s.getItem() == EvContent.crystalCluster;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { CLUSTER };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, CLUSTER };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { CLUSTER, OUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slot == CLUSTER && slots[CLUSTER] == null && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == OUT;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return true;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Progress", progress);
        tag.setInteger("Grown", grown);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        progress = tag.getInteger("Progress");
        grown = tag.getInteger("Grown");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setString("St", state());
        t.setFloat("P", progress / (float) Math.max(1, EvConfig.injectorTime));
        ItemStack c = slots[CLUSTER];
        if (c != null && c.getItem() == EvContent.crystalCluster) t.setInteger("Uses", ItemCrystalCluster.usesLeft(c));
        t.setInteger("Grown", grown);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String st = t.getString("St");
        if (st.isEmpty()) tip.add(EmbersWaila.tr("ev.injector.growing", pct(t.getFloat("P")), t.getInteger("Uses")));
        else tip.add(EmbersWaila.tr("ev.injector." + st));
        tip.add(
            EmbersWaila.tr("ev.injector.cost", fmt(EvConfig.injectorEmber), Math.round(EvConfig.injectorTime / 20.0)));
        if (sneaking) tip.add(EmbersWaila.tr("ev.injector.grown", t.getInteger("Grown")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
