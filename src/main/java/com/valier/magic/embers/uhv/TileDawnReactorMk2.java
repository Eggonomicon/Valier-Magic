package com.valier.magic.embers.uhv;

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
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.ev.ItemCrystalCluster;
import com.valier.magic.embers.hybrid.TileHybrid;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.perf.MagicScheduler;

/**
 * Dawn Reactor Mk II (UHV, both arts, a 3x3 multiblock): the late ember source. It burns Wildfire Cores
 * ({@code wildfireCoreEmber} each at {@code wildfireCoreRate} a tick) and Ember Crystal Clusters ({@code clusterEmber}
 * when fresh, at {@code clusterRate}) from its nine fuel slots, and its core is cooled with starlight: one for every
 * {@code emberPerStarlight} ember it makes, pulled from any starlight store beside it (or pushed in). Without coolant
 * it stops. Its ember goes into the ember stores beside any of its blocks (a Singularity under it, a Crystal
 * Cell), at most {@code reactorPush} a tick, and emitters pull from it; it never takes ember in.
 * <p>
 * Works in 10-tick steps while it burns and sleeps when it has no fuel, no coolant source, or a full store and nowhere
 * to put it; fuel, starlight, a neighbour or ember taken out wake it. Pipes put fuel in on any side of the centre.
 */
public class TileDawnReactorMk2 extends TileHybrid {

    public static final int SLOTS = 9;
    /** The fuel burning now: ember left and ember a tick. */
    private double burnLeft, burnRate;
    private ItemStack burning;
    /** Why it stopped last time ("" burning or idle): "cooling" (no starlight), "full" (store full). */
    private String stop = "";
    /** Self-tests: ember made and pushed out, fuels started. */
    public double made, pushed;
    public int fuels;
    /** The blocks beside the reactor (not its own), as {x, y, z, face of that block}; null = look again. */
    private List<int[]> around;

    public TileDawnReactorMk2() {
        super(SLOTS, UhvConfig.reactorBuffer, UhvConfig.reactorStarlight);
    }

    /** Ember a fuel gives (a worn cluster less), 0 for anything else. */
    public static double fuelEmber(ItemStack s) {
        if (s == null || s.getItem() == null) return 0;
        if (s.getItem() == EvContent.wildfireCore) return UhvConfig.coreEmber;
        if (s.getItem() == EvContent.crystalCluster)
            return UhvConfig.clusterEmber * ItemCrystalCluster.usesLeft(s) / (double) Math.max(1, s.getMaxDamage());
        return 0;
    }

    /** Ember a tick while the fuel burns. */
    public static double fuelRate(ItemStack s) {
        if (s == null || s.getItem() == null) return 0;
        if (s.getItem() == EvContent.wildfireCore) return UhvConfig.coreRate;
        if (s.getItem() == EvContent.crystalCluster) return UhvConfig.clusterRate;
        return 0;
    }

    private int fuelSlot() {
        for (int i = 0; i < SLOTS; i++) if (fuelEmber(slots[i]) > 0) return i;
        return -1;
    }

    // ---- the blocks around it

    /** Positions beside the reactor's nine blocks that aren't part of it. */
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
                    .ordinal(), o[0], o[1], d.ordinal() });
        }
        around = l;
        return l;
    }

    @Override
    public void neighborChanged() {
        around = null;
        super.neighborChanged();
    }

    /** The ember stores beside it (one entry per store: a Singularity's edges count once), with the face touched. */
    List<Object[]> stores() {
        List<Object[]> l = new ArrayList<>();
        Map<Object, Boolean> seen = new IdentityHashMap<>();
        for (int[] a : around()) {
            if (a[1] < 0 || a[1] > 255 || !worldObj.blockExists(a[0], a[1], a[2])) continue;
            TileEntity te = worldObj.getTileEntity(a[0], a[1], a[2]);
            if (!(te instanceof IEmberStorage s) || te instanceof TileDawnReactorMk2) continue;
            Object key = te instanceof TileUhvEdge e && e.centre() != null ? e.centre() : te;
            if (key == this || seen.put(key, Boolean.TRUE) != null || !s.acceptsEmberFrom(a[3])) continue;
            l.add(new Object[] { s, a[3] });
        }
        return l;
    }

    /** Pulls starlight from the stores beside it up to {@code want} held; true if any is there. */
    private boolean pullCoolant(double want) {
        boolean any = false;
        for (int[] a : around()) {
            int ox = xCoord + a[4], oz = zCoord + a[5];
            IStarlightStorage s = StarlightApi.storage(worldObj, ox, yCoord, oz, ForgeDirection.getOrientation(a[6]));
            if (s == null || s == starlight) continue;
            any = true;
            double room = Math.min(want, starlight.getMaxStarlight()) - starlight.getStarlight();
            // straight into the store (its add wakes the machine, which is already at work)
            if (room > 0) starlight.setStarlight(starlight.getStarlight() + s.removeStarlight(room, false));
        }
        return any;
    }

    // ---- work
    @Override
    protected void onEmberChanged() {
        if ("full".equals(stop)) wake(); // room again
    }

    @Override
    protected int serverWork(long now) {
        int ticks = elapsed(now, 20);
        stop = "";
        boolean coolantNear = false, changed = false;
        while (ticks > 0) {
            if (burnLeft <= 1e-9) {
                burnLeft = 0;
                int f = fuelSlot();
                if (f < 0) break;
                burning = slots[f].copy();
                burning.stackSize = 1;
                burnLeft = fuelEmber(burning);
                burnRate = fuelRate(burning);
                if (--slots[f].stackSize <= 0) slots[f] = null; // not decrStackSize: that wakes it, already at work
                fuels++;
                changed = true;
            }
            double room = ember.getEmberCapacity() - ember.getEmber();
            if (room <= 1e-6) {
                stop = "full";
                break;
            }
            int t = (int) Math.min(ticks, Math.max(1, Math.ceil(burnLeft / burnRate)));
            double want = Math.min(Math.min(burnRate * t, burnLeft), room);
            double cool = want / UhvConfig.emberPerStarlight;
            if (starlight.getStarlight() + 1e-9 < cool)
                coolantNear |= pullCoolant(cool + burnRate * 20 / UhvConfig.emberPerStarlight);
            double make = Math.min(want, starlight.getStarlight() * UhvConfig.emberPerStarlight);
            if (make <= 1e-9) {
                stop = "cooling";
                break;
            }
            ember.addEmber(make, false);
            artWork(30);
            countIn(make);
            starlight.setStarlight(starlight.getStarlight() - make / UhvConfig.emberPerStarlight);
            burnLeft -= make;
            made += make;
            changed = true;
            if (make + 1e-9 < want) {
                stop = "cooling";
                break;
            }
            ticks -= t;
        }
        if (burnLeft <= 1e-9) {
            burnLeft = 0;
            burning = null;
        }
        double out = push(elapsed(now, 20));
        boolean fuelLeft = burnLeft > 0 || fuelSlot() >= 0;
        if (changed || out > 0) markDirty();
        if (fuelLeft && stop.isEmpty()) {
            if (now % 40 == 0) EmbersNet.fx(worldObj, 0, xCoord + 0.5, yCoord + 1.2, zCoord + 0.5);
            return 10;
        }
        if ("cooling".equals(stop)) return coolantNear || pullCoolant(0) ? 20 : MagicScheduler.SLEEP;
        if (ember.getEmber() > 0 && !stores().isEmpty()) return out > 0 ? 10 : 40;
        return MagicScheduler.SLEEP; // no fuel and nothing to push, or full with nowhere to put it (ember out wakes it)
    }

    /** Pushes ember into the stores beside it, at most {@code reactorPush} a tick; returns what went. */
    double push(int ticks) {
        double budget = Math.min(ember.getEmber(), UhvConfig.reactorPush * Math.max(1, ticks)), sent = 0;
        if (budget <= 0) return 0;
        for (Object[] st : stores()) {
            if (budget - sent <= 1e-9) break;
            IEmberStorage s = (IEmberStorage) st[0];
            double give = s.addEmber(budget - sent, false);
            if (give <= 0) continue;
            ember.removeEmber(give, false);
            countOut(give);
            sent += give;
        }
        pushed += sent;
        return sent;
    }

    // ---- inventory: fuel in, nothing out by pipe
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot >= 0 && slot < SLOTS && fuelEmber(s) > 0;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { 0, 1, 2, 3, 4, 5, 6, 7, 8 };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { 0, 1, 2, 3, 4, 5, 6, 7, 8 };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { 0, 1, 2, 3, 4, 5, 6, 7, 8 };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return false;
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

    /** "burning", "cooling", "full" or "idle". */
    public String state() {
        if (!stop.isEmpty()) return stop;
        return burnLeft > 0 ? "burning" : "idle";
    }

    /** The hybrid line (its state comes from the server's data, in {@link #wailaLines}). */
    @Override
    protected String idleKey() {
        return "uhv.reactor.hybrid";
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("BurnLeft", burnLeft);
        tag.setDouble("BurnRate", burnRate);
        if (burning != null) tag.setTag("Burning", burning.writeToNBT(new NBTTagCompound()));
        tag.setString("Stop", stop);
        tag.setDouble("Made", made);
        tag.setInteger("Fuels", fuels);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        burnLeft = tag.getDouble("BurnLeft");
        burnRate = tag.getDouble("BurnRate");
        burning = tag.hasKey("Burning") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Burning")) : null;
        stop = tag.getString("Stop");
        made = tag.getDouble("Made");
        fuels = tag.getInteger("Fuels");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setString("St", state());
        if (burning != null) t.setTag("Fuel", stackTag(burning));
        t.setDouble("Left", burnLeft);
        t.setDouble("Rate", burnRate);
        t.setDouble("EPS", UhvConfig.emberPerStarlight);
        t.setInteger("Stores", worldObj == null ? 0 : stores().size());
        t.setDouble("Made", made);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr("uhv.reactor." + t.getString("St")));
        String f = stackName(t.getCompoundTag("Fuel"));
        if (f != null && t.getDouble("Left") > 0)
            tip.add(EmbersWaila.tr("uhv.reactor.fuel", f, fmt(t.getDouble("Left")), fmt(t.getDouble("Rate"))));
        tip.add(EmbersWaila.tr("uhv.reactor.coolant", fmt(t.getDouble("EPS"))));
        tip.add(EmbersWaila.tr("uhv.reactor.stores", t.getInteger("Stores")));
        if (sneaking) tip.add(EmbersWaila.tr("uhv.reactor.made", fmt(t.getDouble("Made"))));
        super.wailaLines(t, tip, sneaking);
    }
}
