package com.valier.magic.embers.umv;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.embers.uhv.TileUhvEdge;
import com.valier.magic.energy.FlowMeter;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.tileentity.IEnergyConnected;

/**
 * Rift Bore (UMV, a 3x3 multiblock): ember dug out of the void between dimensions. Unlike the Ember Bore it needs no
 * deep rock and no ember density: it works at any height in any dimension, at one fixed, capped rate.
 * <ul>
 * <li><b>A dig</b> every {@code riftDigTicks} brings {@code riftEmberPerDig} ember into its store, and every
 * {@code riftCellEvery} digs a Void Ember Cell into its output slots (lost if they are full, as the Ember Bore's
 * crystals).</li>
 * <li><b>Its cost</b>, each dig: {@code riftEmberPerDig x riftEuPerEmber} EU, taken by GregTech cables (or Valier Grid
 * Points) on any of its nine blocks, any voltage, up to {@code riftAmps} amps a tick while its EU buffer has room; or,
 * without EU, one of the {@code catalystDigs} digs of a Spacetime Catalyst in its catalyst slot. EU per ember stays
 * above what the Ember Turbine makes back, so ember from the rift never pays for itself.</li>
 * <li><b>Its ember</b> goes into the ember stores beside any of its blocks (a Singularity under it), at most
 * {@code riftPush} a tick, and emitters pull from any block; its cells come out by pipe from any block. It never takes
 * ember in.</li>
 * <li><b>Never idle:</b> it works only on its dig clock while it can pay and has room, keeps pushing while it holds
 * ember and a store beside takes it, and otherwise sleeps: EU enough for a dig, a catalyst, ember taken out or a
 * neighbour wake it.</li>
 * </ul>
 */
public class TileRiftBore extends TileInventory implements IEmberStorage, IEnergyConnected {

    public static final int CATALYST = 8;
    private static final int[] OUT = { 0, 1, 2, 3, 4, 5, 6, 7 }, ALL = { 0, 1, 2, 3, 4, 5, 6, 7, 8 };

    private long eu, nextDig, lastDig = -1000, tickSeen = -1;
    private int ampsThisTick, catalystLeft;
    /** Why it stopped last time ("" digging or idle): "power" (no EU, no catalyst), "full" (store full). */
    private String stop = "";
    private byte colour = -1;
    /** Self-tests: digs, cells made (and lost), catalyst digs, EU in and spent, ember made and pushed. */
    public int digs, cells, cellsLost, catalystDigsUsed;
    public long euIn, euSpent;
    public double made, pushed;
    /** The blocks beside the bore (not its own), as {x, y, z, face of that block}; null = look again. */
    private List<int[]> around;
    private final FlowMeter euFlow = new FlowMeter();

    public TileRiftBore() {
        super(9);
        ember = new EmberStorage(UmvConfig.riftBuffer);
    }

    /**
     * EU the bore buffers: four digs, and room for two amps of the highest voltage it takes (UXV), so it takes power
     * at any voltage up to the last tier.
     */
    public static long euCapacity() {
        return Math.max(4 * UmvConfig.euPerDig(), 2 * GTValues.V[Math.min(13, GTValues.V.length - 1)]);
    }

    public long getEu() {
        return eu;
    }

    public int catalystLeft() {
        return catalystLeft;
    }

    // ---- GregTech power, any side of any block (the edges hand it on)
    @Override
    public long injectEnergyUnits(ForgeDirection side, long voltage, long amperage) {
        if (worldObj == null || worldObj.isRemote || voltage <= 0 || amperage <= 0) return 0;
        long now = MagicScheduler.INSTANCE.now();
        if (now != tickSeen) {
            tickSeen = now;
            ampsThisTick = 0;
        }
        long room = euCapacity() - eu;
        long a = Math.min(Math.min(amperage, UmvConfig.riftAmps - ampsThisTick), room / voltage);
        if (a <= 0) return 0;
        boolean could = canPay();
        long got = a * voltage;
        eu += got;
        euIn += got;
        ampsThisTick += (int) a;
        euFlow.add(now, got);
        markDirty();
        if (!could && canPay()) wake();
        return a;
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return true;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return false;
    }

    @Override
    public byte getColorization() {
        return colour;
    }

    @Override
    public byte setColorization(byte c) {
        return colour = c;
    }

    // ---- the dig
    private boolean catalystHere() {
        return slots[CATALYST] != null && slots[CATALYST].getItem() == UmvContent.catalyst
            && slots[CATALYST].stackSize > 0;
    }

    /** Can it pay for a dig (EU, or a catalyst's digs)? */
    public boolean canPay() {
        return eu >= UmvConfig.euPerDig() || catalystLeft > 0 || catalystHere();
    }

    private boolean room() {
        return ember.getEmberCapacity() - ember.getEmber() + 1e-6 >= UmvConfig.riftEmberPerDig;
    }

    private void pay() {
        long cost = UmvConfig.euPerDig();
        if (eu >= cost) {
            eu -= cost;
            euSpent += cost;
            return;
        }
        if (catalystLeft <= 0) {
            // straight from the slot, not decrStackSize: that would wake the bore, already at work
            if (--slots[CATALYST].stackSize <= 0) slots[CATALYST] = null;
            catalystLeft = UmvConfig.catalystDigs;
        }
        catalystLeft--;
        catalystDigsUsed++;
    }

    private void dig(long now) {
        ember.addEmber(UmvConfig.riftEmberPerDig, false);
        countIn(UmvConfig.riftEmberPerDig);
        made += UmvConfig.riftEmberPerDig;
        digs++;
        lastDig = now;
        artWork(2 * Math.max(1, UmvConfig.riftDigTicks) + 5);
        if (digs % Math.max(1, UmvConfig.riftCellEvery) == 0) {
            if (putOut(new ItemStack(UmvContent.voidCell))) cells++;
            else cellsLost++;
        }
    }

    /** Into the output slots without waking itself (it is at work); false if there is no room. */
    private boolean putOut(ItemStack s) {
        for (int i : OUT) {
            ItemStack in = slots[i];
            if (in == null) {
                slots[i] = s;
                return true;
            }
            if (in.isItemEqual(s) && ItemStack.areItemStackTagsEqual(in, s)
                && in.stackSize + s.stackSize <= Math.min(in.getMaxStackSize(), getInventoryStackLimit())) {
                in.stackSize += s.stackSize;
                return true;
            }
        }
        return false;
    }

    @Override
    protected int serverWork(long now) {
        boolean changed = false;
        if (now >= nextDig && canPay() && room()) {
            pay();
            dig(now);
            nextDig = now + Math.max(1, UmvConfig.riftDigTicks);
            changed = true;
        }
        double out = push(elapsed(now, 40));
        if (changed || out > 0) markDirty();
        // no syncSoon here: nothing on the client draws its state, and WAILA asks the server
        if (changed && digs % 4 == 1) EmbersNet.fx(worldObj, 0, xCoord + 0.5, yCoord + 1.2, zCoord + 0.5);
        boolean pay = canPay(), space = room();
        if (pay && space) {
            stop = "";
            return (int) Math.max(1, nextDig - now);
        }
        stop = pay ? "full" : "power";
        if (ember.getEmber() > 1e-6 && !stores().isEmpty()) return 20; // pushing makes room again
        return MagicScheduler.SLEEP;
    }

    // ---- the blocks around it

    /** Positions beside the bore's nine blocks that aren't part of it. */
    List<int[]> around() {
        if (around != null) return around;
        List<int[]> l = new ArrayList<>();
        int[][] own = new int[9][];
        own[0] = new int[] { 0, 0 };
        for (int i = 0; i < 8; i++) own[i + 1] = BlockEmberBore.EDGES[i];
        for (int[] o : own) for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int dx = o[0] + d.offsetX, dz = o[1] + d.offsetZ;
            if (d.offsetY == 0 && Math.abs(dx) <= 1 && Math.abs(dz) <= 1) continue; // inside the 3x3
            l.add(
                new int[] { xCoord + dx, yCoord + d.offsetY, zCoord + dz, d.getOpposite()
                    .ordinal() });
        }
        around = l;
        return l;
    }

    @Override
    public void neighborChanged() {
        around = null;
        super.neighborChanged();
    }

    /** The ember stores beside it that take ember (one entry per store: a Singularity's edges count once). */
    public List<IEmberStorage> stores() {
        List<IEmberStorage> l = new ArrayList<>();
        Map<Object, Boolean> seen = new IdentityHashMap<>();
        for (int[] a : around()) {
            if (a[1] < 0 || a[1] > 255 || !worldObj.blockExists(a[0], a[1], a[2])) continue;
            TileEntity te = worldObj.getTileEntity(a[0], a[1], a[2]);
            if (!(te instanceof IEmberStorage s)) continue;
            Object key = te;
            if (te instanceof TileUhvEdge e && e.centre() != null) key = e.centre();
            else if (te instanceof TileRiftEdge e && e.centre() != null) key = e.centre();
            if (key == this || key instanceof TileRiftBore
                || seen.put(key, Boolean.TRUE) != null
                || !s.acceptsEmberFrom(a[3])) continue;
            l.add(s);
        }
        return l;
    }

    /** Pushes ember into the stores beside it, at most {@code riftPush} a tick; returns what went. */
    double push(int ticks) {
        double budget = Math.min(ember.getEmber(), UmvConfig.riftPush * Math.max(1, ticks)), sent = 0;
        if (budget <= 1e-9) return 0;
        for (IEmberStorage s : stores()) {
            if (budget - sent <= 1e-9) break;
            double give = s.addEmber(budget - sent, false);
            if (give <= 0) continue;
            ember.removeEmber(give, false);
            countOut(give);
            sent += give;
        }
        pushed += sent;
        return sent;
    }

    @Override
    protected void onEmberChanged() {
        if ("full".equals(stop)) wake(); // an emitter took ember: room again
    }

    // ---- inventory: catalysts in, cells out
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot == CATALYST && s != null && s.getItem() == UmvContent.catalyst;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { CATALYST };
    }

    @Override
    protected int[] handTakeSlots() {
        return OUT;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ALL;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot != CATALYST;
    }

    // ---- ember: out only
    @Override
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return true;
    }

    /** "digging", "power", "full" or "idle". */
    public String state() {
        if (!stop.isEmpty()) return stop;
        return MagicScheduler.INSTANCE.now() - lastDig <= 2L * Math.max(1, UmvConfig.riftDigTicks) ? "digging" : "idle";
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setLong("EU", eu);
        tag.setInteger("CatLeft", catalystLeft);
        tag.setString("Stop", stop);
        tag.setInteger("Digs", digs);
        tag.setInteger("Cells", cells);
        tag.setDouble("Made", made);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        eu = tag.getLong("EU");
        catalystLeft = tag.getInteger("CatLeft");
        stop = tag.getString("Stop");
        digs = tag.getInteger("Digs");
        cells = tag.getInteger("Cells");
        made = tag.getDouble("Made");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setString("St", state());
        t.setLong("EU", eu);
        t.setLong("EUC", euCapacity());
        t.setLong("Dig", UmvConfig.euPerDig());
        t.setDouble("EUt", euFlow.perTick(MagicScheduler.INSTANCE.now()));
        t.setInteger("Cat", catalystLeft);
        t.setDouble("Per", UmvConfig.riftEmberPerDig);
        t.setInteger("Every", UmvConfig.riftCellEvery);
        t.setInteger("Stores", worldObj == null ? 0 : stores().size());
        t.setInteger("Digs", digs);
        t.setInteger("Cells", cells);
        t.setDouble("Made", made);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr("umv.rift." + t.getString("St")));
        tip.add(EmbersWaila.tr("umv.rift.anywhere"));
        tip.add(
            EmbersWaila.tr(
                "umv.rift.eu",
                fmt(t.getLong("EU")),
                fmt(t.getLong("EUC")),
                fmt(t.getLong("Dig")),
                fmt(t.getDouble("EUt"))));
        if (t.getInteger("Cat") > 0) tip.add(EmbersWaila.tr("umv.rift.catalyst", t.getInteger("Cat")));
        tip.add(EmbersWaila.tr("umv.rift.dig", fmt(t.getDouble("Per")), t.getInteger("Every")));
        tip.add(EmbersWaila.tr("umv.rift.stores", t.getInteger("Stores")));
        if (sneaking) tip.add(
            EmbersWaila.tr("umv.rift.made", t.getInteger("Digs"), fmt(t.getDouble("Made")), t.getInteger("Cells")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
