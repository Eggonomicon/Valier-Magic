package com.valier.magic.embers.uxv;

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
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberItem;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * The Eternal Forge (UXV, a 3x3 multiblock): the last ember source. Built once, at the cost of a great deal of
 * magmatter, it never runs dry: it burns no fuel and makes a fixed {@code forgeOutput} ember a tick (while its chunk is
 * loaded) into the Eternal Store it holds, {@code storeCapacity} ember (256 Ember Singularities' worth). What goes into
 * and out of the store any way (receptors, emitters, bursts landing on it, its push, its item slots) is capped at
 * {@code storeRate} ember a second each way; its own making doesn't count.
 * <ul>
 * <li><b>Output:</b> it pushes its ember into the ember stores beside any of its blocks, at most {@code forgePush} a
 * tick, and fills the ember items (Mantle Jars, cartridges, ember tools) in its two slots at {@code forgeChargeRate} a
 * second. Pipes put empty items in and take only full ones out.</li>
 * <li><b>Performance:</b> it never ticks to make ember: what it made is worked out from the world clock whenever its
 * store is touched. It only works while it has somewhere to push or an item to fill (every 10 ticks while ember moves,
 * once every 5 seconds while the stores beside it are full) and sleeps otherwise; a neighbour or an item wakes it.</li>
 * </ul>
 * Broken, it keeps its ember in its item.
 */
public class TileEternalForge extends TileInventory implements IEmberStorage, IEmberPacketTarget, BlockUxvCore.Keeps {

    public static final int SLOTS = 2;
    /** World tick up to which its making is counted (-1: not yet, just placed or loaded). */
    private long counted = -1;
    /** The second (world ticks / 20) the throughput window counts, and ember in and out within it. */
    private long window = Long.MIN_VALUE;
    private double inWin, outWin;
    /** The blocks beside the forge (not its own), as {x, y, z, face of that block}; null = look again. */
    private List<int[]> around;
    /** Self-tests: ember made, pushed out and put into items, and neighbour scans made. */
    public double made, pushed, charged;
    public int scans;

    public TileEternalForge() {
        super(SLOTS);
        ember = new EmberStorage(UxvConfig.storeCapacity);
    }

    // ---- its making: from the world clock, never by ticking

    /** Adds what it made since last counted (up to the store's room). Server only; cheap. */
    public void catchUp() {
        if (worldObj == null || worldObj.isRemote) return;
        long now = worldObj.getTotalWorldTime();
        if (counted < 0 || now < counted) {
            counted = now;
            return;
        }
        long dt = now - counted;
        if (dt <= 0) return;
        counted = now;
        double make = Math.min(UxvConfig.storeCapacity - ember.getEmber(), dt * UxvConfig.forgeOutput);
        if (make <= 0) return;
        ember.setEmber(ember.getEmber() + make);
        made += make;
        countIn(make);
        // the chunk is saved with it; no full markDirty (it tells comparators around) at most once a tick
        worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
    }

    /** What may still go in ({@code in}) or come out this second. */
    public double allowance(boolean in) {
        if (worldObj == null) return Double.MAX_VALUE;
        long w = worldObj.getTotalWorldTime() / 20;
        if (w != window) {
            window = w;
            inWin = outWin = 0;
        }
        return Math.max(0, UxvConfig.storeRate - (in ? inWin : outWin));
    }

    @Override
    public double getEmber() {
        catchUp();
        return super.getEmber();
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        catchUp();
        double a = super.addEmber(Math.min(amount, allowance(true)), simulate);
        if (a > 0 && !simulate) inWin += a;
        return a;
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        catchUp();
        double r = super.removeEmber(Math.min(amount, allowance(false)), simulate);
        if (r > 0 && !simulate) outWin += r;
        return r;
    }

    /** Sets the ember held directly (self-tests, a placed item): no throughput limit, no flow counted. */
    public void setEmber(double v) {
        catchUp();
        ember.setEmber(Math.max(0, Math.min(UxvConfig.storeCapacity, v)));
        markDirty();
    }

    /** Nothing on a player's computer shows its ember (WAILA asks the server): it only saves, never sends. */
    @Override
    public void syncSoon() {
        markDirty();
    }

    @Override
    protected void onEmberChanged() {
        // ember for an item waiting to be filled; otherwise its own clock or a neighbour wakes it
        if (wanted() > 1e-9) wake();
    }

    // ---- packets in
    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return getEmber() < ember.getEmberCapacity() && allowance(true) > 0;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return true;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return true;
    }

    // ---- the blocks around it

    /** Positions beside the forge's nine blocks that aren't part of it. */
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
        scans++;
        return l;
    }

    @Override
    public void neighborChanged() {
        around = null;
        super.neighborChanged();
    }

    /**
     * The ember stores beside it that take ember (one entry per store: the edges of a Singularity or of another UXV
     * multiblock count once), with the face touched. Never another Eternal Forge (they would hand ember to and fro).
     */
    List<IEmberStorage> stores() {
        List<IEmberStorage> l = new ArrayList<>();
        Map<Object, Boolean> seen = new IdentityHashMap<>();
        for (int[] a : around()) {
            if (a[1] < 0 || a[1] > 255 || !worldObj.blockExists(a[0], a[1], a[2])) continue;
            TileEntity te = worldObj.getTileEntity(a[0], a[1], a[2]);
            if (!(te instanceof IEmberStorage s)) continue;
            Object key = te;
            if (te instanceof TileUxvEdge e && e.centre() != null) key = e.centre();
            else if (te instanceof com.valier.magic.embers.uhv.TileUhvEdge e && e.centre() != null) key = e.centre();
            if (key == this || key instanceof TileEternalForge || seen.put(key, Boolean.TRUE) != null) continue;
            if (!s.acceptsEmberFrom(a[3])) continue;
            l.add(s);
        }
        return l;
    }

    // ---- work
    @Override
    protected int serverWork(long now) {
        catchUp();
        int ticks = elapsed(now, 20);
        double out = push(ticks);
        double filled = fill(ticks);
        if (out > 0 || filled > 0) artWork(30);
        if (out > 0 || filled > 0) markDirty();
        boolean items = wanted() > 1e-9;
        if (out > 0 || filled > 0) return 10;
        if (items && ember.getEmber() <= 1e-9) return 20; // its making refills it
        if (items && allowance(false) <= 1e-9) return 20; // this second's throughput spent
        if (!stores().isEmpty()) return 100; // stores beside it, all full: look again in five seconds
        return MagicScheduler.SLEEP; // nowhere to push, nothing to fill: a neighbour or an item wakes it
    }

    /** Pushes ember into the stores beside it, at most {@code forgePush} a tick; returns what went. */
    double push(int ticks) {
        double budget = Math
            .min(Math.min(ember.getEmber(), allowance(false)), UxvConfig.forgePush * Math.max(1, ticks)), sent = 0;
        if (budget <= 0) return 0;
        for (IEmberStorage s : stores()) {
            if (budget - sent <= 1e-9) break;
            double give = s.addEmber(budget - sent, false);
            if (give <= 0) continue;
            ember.removeEmber(give, false);
            outWin += give;
            countOut(give);
            sent += give;
        }
        pushed += sent;
        return sent;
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

    /** Fills the ember items in its slots at {@code forgeChargeRate} a second; returns what went in. */
    double fill(int ticks) {
        double budget = Math.min(
            Math.min(ember.getEmber(), allowance(false)),
            Math.min(wanted(), UxvConfig.forgeChargeRate * Math.max(1, ticks) / 20.0));
        if (budget <= 1e-9) return 0;
        double left = budget;
        for (ItemStack s : slots) {
            if (left <= 1e-9) break;
            IEmberItem e = emberItem(s);
            if (e != null) left -= e.addEmber(s, left, false);
        }
        double put = budget - left;
        if (put <= 0) return 0;
        ember.removeEmber(put, false);
        outWin += put;
        countOut(put);
        charged += put;
        return put;
    }

    // ---- hands and pipes: empty ember items in, full ones out
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot >= 0 && slot < SLOTS && room(s) > 1e-9;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { 0, 1 };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { 0, 1 };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { 0, 1 };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slots[slot] == null && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return emberItem(s) != null && room(s) <= 1e-9;
    }

    @Override
    protected boolean showContents() {
        return true;
    }

    // ---- kept in the item
    @Override
    public NBTTagCompound keep() {
        catchUp();
        if (ember.getEmber() <= 0) return null;
        NBTTagCompound t = new NBTTagCompound();
        t.setDouble("Ember", ember.getEmber());
        return t;
    }

    @Override
    public void restore(NBTTagCompound tag) {
        setEmber(tag.getDouble("Ember"));
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        catchUp();
        super.writeToNBT(tag);
        tag.setDouble("Made", made);
        tag.setDouble("Pushed", pushed);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        made = tag.getDouble("Made");
        pushed = tag.getDouble("Pushed");
        counted = -1; // the time it was unloaded makes nothing
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        catchUp();
        super.wailaData(t);
        t.setDouble("Make", UxvConfig.forgeOutput);
        t.setDouble("Rate", UxvConfig.storeRate);
        t.setDouble("InWin", UxvConfig.storeRate - allowance(true));
        t.setDouble("OutWin", UxvConfig.storeRate - allowance(false));
        t.setInteger("Stores", worldObj == null ? 0 : stores().size());
        t.setDouble("Made", made);
        t.setBoolean("Full", ember.getEmber() >= ember.getEmberCapacity() - 1e-6);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr(t.getBoolean("Full") ? "uxv.forge.full" : "uxv.forge.making", fmt(t.getDouble("Make"))));
        tip.add(EmbersWaila.tr("uxv.forge.rate", fmt(t.getDouble("Rate"))));
        tip.add(EmbersWaila.tr("uxv.forge.stores", t.getInteger("Stores")));
        if (sneaking) {
            tip.add(EmbersWaila.tr("uxv.forge.second", fmt(t.getDouble("InWin")), fmt(t.getDouble("OutWin"))));
            tip.add(EmbersWaila.tr("uxv.forge.made", fmt(t.getDouble("Made"))));
        }
        super.wailaLines(t, tip, sneaking);
    }
}
