package com.valier.magic.embers.hv;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Heat Coil (HV): smelts with ember instead of fuel. Any furnace recipe, one item every {@code heatCoilTime} ticks for
 * {@code heatCoilEmber} ember, never faster than GregTech's HV electric furnace. Pipes put items in (any side) and take
 * the output; ember comes in from a receptor or anything that pushes it.
 */
public class TileHeatCoil extends TileInventory implements IEmberStorage {

    public static final int IN = 0, OUT = 1;
    private int progress;
    /** Self-tests: items smelted. */
    public int smelted;

    public TileHeatCoil() {
        super(2);
        ember = new EmberStorage(EmbersConfig.heatCoilCapacity);
    }

    /** The smelting result for the input, or null. */
    public ItemStack result() {
        return slots[IN] == null ? null
            : FurnaceRecipes.smelting()
                .getSmeltingResult(slots[IN]);
    }

    private boolean fits(ItemStack out) {
        ItemStack o = slots[OUT];
        return o == null || o.isItemEqual(out) && ItemStack.areItemStackTagsEqual(o, out)
            && o.stackSize + out.stackSize <= o.getMaxStackSize();
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    protected int serverWork(long now) {
        ItemStack out = result();
        if (out == null || !fits(out)) {
            if (progress != 0) {
                progress = 0;
                markDirty();
            }
            return MagicScheduler.SLEEP;
        }
        // accelerators (EV) shorten the time; the ember per item stays the same
        int time = com.valier.magic.embers.tile.Accelerators.time(this, EmbersConfig.heatCoilTime);
        if (progress >= time) progress = time - 1;
        double perTick = EmbersConfig.heatCoilEmber / (double) time;
        int k = Math.min(elapsed(now, 10), time - progress);
        if (perTick > 0) k = (int) Math.min(k, Math.floor(ember.getEmber() / perTick + 1e-9));
        if (k <= 0) return 10; // waiting for ember
        ember.removeEmber(k * perTick, false);
        countOut(k * perTick);
        progress += k;
        artWork(15, time < EmbersConfig.heatCoilTime);
        if (time < EmbersConfig.heatCoilTime) com.valier.magic.embers.tile.Accelerators.run(this, k);
        if (progress >= time) {
            progress = 0;
            if (slots[OUT] == null) slots[OUT] = out.copy();
            else slots[OUT].stackSize += out.stackSize;
            decrStackSize(IN, 1);
            smelted++;
            onSlotsChanged();
        } else markDirty();
        return 5;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot == IN && FurnaceRecipes.smelting()
            .getSmeltingResult(s) != null;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { IN };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, IN };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { IN, OUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slot == IN && isItemValidForSlot(slot, s);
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
        tag.setInteger("Smelted", smelted);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        progress = tag.getInteger("Progress");
        smelted = tag.getInteger("Smelted");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        ItemStack out = result();
        if (out != null) t.setTag("Make", stackTag(out));
        t.setFloat("P", progress / (float) Math.max(1, EmbersConfig.heatCoilTime));
        t.setInteger("Made", smelted);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String out = stackName(t.getCompoundTag("Make"));
        if (out != null) tip.add(EmbersWaila.tr("coil.smelting", out, pct(t.getFloat("P"))));
        else tip.add(EmbersWaila.tr("coil.idle"));
        if (sneaking) tip.add(EmbersWaila.tr("coil.made", t.getInteger("Made")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
