package com.valier.magic.embers.luv;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberItem;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Charger (LuV): fills the ember items in its four slots (Mantle Jars, Ember Cartridges, ember tools) at up to
 * {@code chargerRate} ember a second together, fifty Ember Siphons' worth, from its own store first (receptors and a
 * Dawn Reactor push into it) and then from the ember stores around it. It moves ember, it makes none. Pipes put empty
 * items in and take only full ones out.
 */
public class TileEmberCharger extends TileInventory implements IEmberStorage {

    public static final int SLOTS = 4;
    /** Self-tests: ember put into items. */
    public double charged;

    public TileEmberCharger() {
        super(SLOTS);
        ember = new EmberStorage(LuvConfig.chargerCapacity);
    }

    static IEmberItem emberItem(ItemStack s) {
        return s != null && s.getItem() instanceof IEmberItem e ? e : null;
    }

    static double room(ItemStack s) {
        IEmberItem e = emberItem(s);
        return e == null ? 0 : Math.max(0, e.getEmberCapacity(s) - e.getEmber(s));
    }

    /** Ember still to go into the items in its slots. */
    public double wanted() {
        double sum = 0;
        for (ItemStack s : slots) sum += room(s);
        return sum;
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    protected int serverWork(long now) {
        double want = Math.min(wanted(), LuvConfig.chargerRate * elapsed(now, 20) / 20.0);
        if (want <= 1e-9) return MagicScheduler.SLEEP; // nothing to fill: a new item wakes it
        // what it can give: its own store, then the stores around it
        double got = ember.removeEmber(want, false);
        boolean around = false;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (got >= want - 1e-9) break;
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (y < 0 || y > 255 || !worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (te instanceof TileEmberCharger || !(te instanceof IEmberStorage src)
                || !src.givesEmberTo(
                    d.getOpposite()
                        .ordinal()))
                continue;
            around = true;
            got += src.removeEmber(want - got, false);
        }
        double left = got;
        for (ItemStack s : slots) {
            if (left <= 1e-9) break;
            IEmberItem e = emberItem(s);
            if (e == null) continue;
            left -= e.addEmber(s, left, false);
        }
        if (left > 1e-9) ember.addEmber(left, false); // back into its store (it was taken from there or around)
        double put = got - left;
        if (put > 0) {
            charged += put;
            artWork(30);
            countOut(put);
            syncSoon();
        }
        if (wanted() <= 1e-9) return MagicScheduler.SLEEP; // all full: pipes take them out, a new item wakes it
        if (put > 0) return 5;
        return around ? 40 : MagicScheduler.SLEEP; // ember arriving in its store wakes it
    }

    // ---- hands and pipes: empty ember items in, full ones out
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return emberItem(s) != null && room(s) > 1e-9;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { 0, 1, 2, 3 };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { 0, 1, 2, 3 };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { 0, 1, 2, 3 };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slots[slot] == null && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return s != null && room(s) <= 1e-9;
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
        tag.setDouble("Charged", charged);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        charged = tag.getDouble("Charged");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        int items = 0, full = 0;
        double sum = 0, cap = 0;
        for (ItemStack s : slots) {
            IEmberItem e = emberItem(s);
            if (e == null) continue;
            items++;
            sum += e.getEmber(s);
            cap += e.getEmberCapacity(s);
            if (room(s) <= 1e-9) full++;
        }
        t.setInteger("N", items);
        t.setInteger("Full", full);
        t.setDouble("Sum", sum);
        t.setDouble("Cap", cap);
        t.setDouble("Charged", charged);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        int n = t.getInteger("N");
        if (n == 0) tip.add(EmbersWaila.tr("luv.charger.empty"));
        else tip.add(
            EmbersWaila
                .tr("luv.charger.items", n, t.getInteger("Full"), fmt(t.getDouble("Sum")), fmt(t.getDouble("Cap"))));
        tip.add(EmbersWaila.tr("luv.charger.rate", fmt(LuvConfig.chargerRate)));
        if (sneaking) tip.add(EmbersWaila.tr("luv.charger.charged", fmt(t.getDouble("Charged"))));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
