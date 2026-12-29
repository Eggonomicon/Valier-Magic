package com.valier.magic.embers.ev;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.tile.Accelerators;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Exchange Tablet (EV, Embers' alchemy): a centre item on the tablet, Aspect Ash on the Alchemy Pedestals within
 * {@code tabletRadius} blocks on its level, and ember from a receptor make a rare Embers part
 * ({@link ExchangeRecipes}): {@code tabletTicks} ticks, the recipe's ember spread over them. The centre item and
 * exactly the recipe's ash are used up. Pipes put centre items in and take the result. Accelerators speed it up.
 */
public class TileExchangeTablet extends TileInventory implements IEmberStorage {

    public static final int CENTER = 0, OUT = 1;
    private int progress;
    /** Self-tests: transmutations done; pedestal scans made. */
    public int made;
    public static long scans;

    public TileExchangeTablet() {
        super(2);
        ember = new EmberStorage(EvConfig.tabletCapacity);
    }

    /** The pedestals around the tablet that hold ash. */
    public List<TileAlchemyPedestal> pedestals() {
        scans++;
        List<TileAlchemyPedestal> l = new ArrayList<>();
        int r = EvConfig.tabletRadius;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (dx == 0 && dz == 0) continue;
            int x = xCoord + dx, z = zCoord + dz;
            if (!worldObj.blockExists(x, yCoord, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, yCoord, z);
            if (te instanceof TileAlchemyPedestal p && p.aspect() >= 0) l.add(p);
        }
        return l;
    }

    /** Ash per aspect on these pedestals. */
    public static int[] ash(List<TileAlchemyPedestal> ps) {
        int[] have = new int[ItemAspectAsh.ASPECTS.length];
        for (TileAlchemyPedestal p : ps) have[p.aspect()] += p.amount();
        return have;
    }

    /** The recipe it would work now, or null. */
    public ExchangeRecipes.Recipe job() {
        if (slots[CENTER] == null) return null;
        ExchangeRecipes.Recipe r = ExchangeRecipes.find(slots[CENTER], ash(pedestals()));
        if (r == null) return null;
        ItemStack o = slots[OUT];
        if (o != null && (!o.isItemEqual(r.output) || !ItemStack.areItemStackTagsEqual(o, r.output)
            || o.stackSize + r.output.stackSize > o.getMaxStackSize())) return null;
        return r;
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    protected int serverWork(long now) {
        ExchangeRecipes.Recipe r = job();
        if (r == null) {
            if (progress != 0) {
                progress = 0;
                markDirty();
            }
            return MagicScheduler.SLEEP; // a pedestal's ash, the centre or the output changing wakes it
        }
        int time = Accelerators.time(this, EvConfig.tabletTime);
        if (progress >= time) progress = time - 1;
        double perTick = r.ember / time;
        int k = Math.min(elapsed(now, 10), time - progress);
        if (perTick > 0) k = (int) Math.min(k, Math.floor(ember.getEmber() / perTick + 1e-9));
        if (k <= 0) return 10; // waiting for ember
        ember.removeEmber(k * perTick, false);
        countOut(k * perTick);
        progress += k;
        artWork(15, time < EvConfig.tabletTime);
        for (TileAlchemyPedestal p : pedestals()) if (p.amount() > 0) p.artWork(15);
        if (time < EvConfig.tabletTime) Accelerators.run(this, k);
        if (progress < time) {
            markDirty();
            return Math.min(10, time - progress);
        }
        progress = 0;
        // use exactly the recipe's ash, from the pedestals that hold it
        int[] need = r.aspects.clone();
        for (TileAlchemyPedestal p : pedestals()) {
            int a = p.aspect();
            if (a < 0 || need[a] <= 0) continue;
            int n = Math.min(need[a], p.amount());
            p.decrStackSize(0, n);
            need[a] -= n;
        }
        decrStackSize(CENTER, 1);
        if (slots[OUT] == null) slots[OUT] = r.output.copy();
        else slots[OUT].stackSize += r.output.stackSize;
        made++;
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.fizz", 0.8f, 1.2f);
        EmbersNet.fx(worldObj, 0, xCoord + 0.5, yCoord + 1.0, zCoord + 0.5);
        onSlotsChanged();
        return 1;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot == CENTER && ExchangeRecipes.forCenter(s) != null;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { CENTER };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, CENTER };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { CENTER, OUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slot == CENTER && isItemValidForSlot(slot, s);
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
        tag.setInteger("Made", made);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        progress = tag.getInteger("Progress");
        made = tag.getInteger("Made");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        List<TileAlchemyPedestal> ps = pedestals();
        t.setIntArray("Ash", ash(ps));
        t.setInteger("Peds", ps.size());
        ExchangeRecipes.Recipe r = job();
        if (r != null) {
            t.setTag("Make", stackTag(r.output));
            t.setDouble("Cost", r.ember);
        } else if (slots[CENTER] != null) {
            ExchangeRecipes.Recipe hint = ExchangeRecipes.forCenter(slots[CENTER]);
            if (hint != null) {
                t.setTag("Hint", stackTag(hint.output));
                t.setIntArray("Need", hint.aspects);
            }
        }
        t.setFloat("P", progress / (float) Math.max(1, EvConfig.tabletTime));
        t.setInteger("Made", made);
    }

    static String ashLine(int[] a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length && i < ItemAspectAsh.ASPECTS.length; i++) {
            if (a[i] <= 0) continue;
            if (b.length() > 0) b.append(", ");
            b.append(a[i])
                .append(' ')
                .append(EmbersWaila.tr("ev.aspect." + ItemAspectAsh.ASPECTS[i]));
        }
        return b.length() == 0 ? EmbersWaila.tr("ev.tablet.no_ash") : b.toString();
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String make = stackName(t.getCompoundTag("Make"));
        if (make != null) {
            tip.add(EmbersWaila.tr("ev.tablet.working", make, pct(t.getFloat("P"))));
            tip.add(EmbersWaila.tr("ev.tablet.cost", fmt(t.getDouble("Cost"))));
        } else {
            String hint = stackName(t.getCompoundTag("Hint"));
            if (hint != null) tip.add(EmbersWaila.tr("ev.tablet.needs", hint, ashLine(t.getIntArray("Need"))));
            else tip.add(EmbersWaila.tr("ev.tablet.idle"));
        }
        tip.add(EmbersWaila.tr("ev.tablet.ash", t.getInteger("Peds"), ashLine(t.getIntArray("Ash"))));
        if (sneaking) tip.add(EmbersWaila.tr("ev.tablet.made", t.getInteger("Made")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
