package com.valier.magic.embers.luv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.recipe.EmberValues;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Dawn Reactor (LuV, both arts): the centre of a 3x3 multiblock that burns Ember Crystals (anything the Activator
 * burns) in a starlight-cooled core.
 * <ul>
 * <li>Each item gives its Activator worth plus {@code reactorBonus} (a quarter), at most {@code reactorRate} ember a
 * tick, into a store of {@code reactorCapacity}.</li>
 * <li>Each item takes {@code reactorCoolant} starlight per ember of its worth before it burns (an Ember Crystal: 60),
 * from the starlight stores touching any of its nine blocks (or pushed in). The bonus (600 for a crystal) is 10 ember a
 * starlight, a little above a Starfire Hearth's 8 but only as much as the fuel burnt allows; an Ember Prism would need
 * 1,920 ember to make that starlight and a starlight generator pays more EU for it than the bonus would, so there is
 * no loop. Without coolant it waits.</li>
 * <li>Ember goes out to emitters on any of its blocks and is pushed, up to {@code reactorPush} a tick, into ember
 * stores touching it (cells, machines, an Ember Charger). It takes no ember in.</li>
 * </ul>
 * It sleeps with nothing to burn and nothing to give; fuel, coolant, a neighbour or an emitter taking ember wakes it.
 */
public class TileDawnReactor extends TileInventory implements IEmberStorage, IStarlightHandler {

    public static final int FUEL = 0;

    final StarlightStorage coolant;
    /** Ember the burning item still has to give, and that item (for WAILA). */
    double pending;
    private ItemStack burning;
    /** Positions around the structure: {x, y, z, side of the neighbour facing the reactor}; null until looked up. */
    private int[][] around;
    /** Self-tests: items burnt, ember made and pushed out. */
    public int burnt;
    public double produced, pushed;

    public TileDawnReactor() {
        super(1);
        ember = new EmberStorage(LuvConfig.reactorCapacity);
        coolant = new StarlightStorage(LuvConfig.reactorStarlight, Double.MAX_VALUE, 0) {

            @Override
            public double addStarlight(double add, boolean simulate) {
                double a = super.addStarlight(add, simulate);
                if (a > 0 && !simulate) wake();
                return a;
            }
        };
    }

    /** Starlight an item of {@code value} ember needs to burn. */
    public static double coolantFor(double value) {
        return value * LuvConfig.reactorCoolant;
    }

    /** Ember an item of {@code value} gives here. */
    public static double yieldOf(double value) {
        return value * (1 + LuvConfig.reactorBonus);
    }

    public double getCoolant() {
        return coolant.getStarlight();
    }

    /** Why it isn't burning ("" while it is): a lang key suffix for WAILA. */
    public String state() {
        if (pending > 0) return ember.getEmber() >= ember.getEmberCapacity() - 1e-9 ? "full" : "";
        double v = EmberValues.get(slots[FUEL]);
        if (v <= 0) return "fuel";
        return coolant.getStarlight() + 1e-9 < coolantFor(v) ? "coolant" : "";
    }

    @Override
    public void neighborChanged() {
        around = null; // a new neighbour may be a store
        wake();
    }

    @Override
    protected void onEmberChanged() {
        wake(); // an emitter took ember: there is room again
    }

    // ---- the structure's surroundings

    /** The 30 positions touching the reactor's nine blocks (above, below and around), each with the side facing it. */
    int[][] around() {
        if (around != null) return around;
        List<int[]> l = new ArrayList<>();
        int[][] parts = new int[9][];
        parts[0] = new int[] { 0, 0 };
        for (int i = 0; i < 8; i++) parts[i + 1] = BlockEmberBore.EDGES[i];
        for (int[] p : parts) {
            int x = xCoord + p[0], z = zCoord + p[1];
            l.add(new int[] { x, yCoord + 1, z, ForgeDirection.DOWN.ordinal() });
            l.add(new int[] { x, yCoord - 1, z, ForgeDirection.UP.ordinal() });
        }
        for (int d = -1; d <= 1; d++) {
            l.add(new int[] { xCoord + d, yCoord, zCoord - 2, ForgeDirection.SOUTH.ordinal() });
            l.add(new int[] { xCoord + d, yCoord, zCoord + 2, ForgeDirection.NORTH.ordinal() });
            l.add(new int[] { xCoord - 2, yCoord, zCoord + d, ForgeDirection.EAST.ordinal() });
            l.add(new int[] { xCoord + 2, yCoord, zCoord + d, ForgeDirection.WEST.ordinal() });
        }
        around = l.toArray(new int[0][]);
        return around;
    }

    private TileEntity at(int[] p) {
        if (p[1] < 0 || p[1] > 255 || !worldObj.blockExists(p[0], p[1], p[2])) return null;
        TileEntity te = worldObj.getTileEntity(p[0], p[1], p[2]);
        return te instanceof TileDawnReactor || te instanceof TileDawnEdge ? null : te;
    }

    /**
     * Does it push ember into this neighbour? Any ember store that takes ember on that side, except a starlight store
     * (an Ember Prism or a hybrid machine beside it is its coolant supply or gets ember from a receptor, not its load).
     */
    static boolean isLoad(TileEntity te, int side) {
        return te instanceof IEmberStorage s && !(te instanceof IStarlightHandler) && s.acceptsEmberFrom(side);
    }

    /** {ember stores it can push into, starlight stores} around it: a full scan of its 30 neighbours. */
    public int[] stores() {
        int e = 0, s = 0;
        for (int[] p : around()) {
            TileEntity te = at(p);
            if (isLoad(te, p[3])) e++;
            if (te instanceof IStarlightHandler h && h.getStarlightStorage(ForgeDirection.getOrientation(p[3])) != null)
                s++;
        }
        return new int[] { e, s };
    }

    /** Pulls coolant from the starlight stores around it, up to {@code want} held; true if there is any store. */
    boolean pullCoolant(double want) {
        boolean any = false;
        for (int[] p : around()) {
            double room = Math.min(want, coolant.getMaxStarlight()) - coolant.getStarlight();
            TileEntity te = at(p);
            if (!(te instanceof IStarlightHandler h)) continue;
            IStarlightStorage s = h.getStarlightStorage(ForgeDirection.getOrientation(p[3]));
            if (s == null || s == coolant) continue;
            any = true;
            if (room <= 1e-9) break;
            StarlightApi.transfer(s, coolant, room);
        }
        return any;
    }

    /** Pushes up to {@code max} ember into the stores around it; returns {pushed, stores that took or could take}. */
    double[] push(double max) {
        double done = 0;
        int stores = 0;
        for (int[] p : around()) {
            TileEntity te = at(p);
            if (!isLoad(te, p[3])) continue;
            IEmberStorage s = (IEmberStorage) te;
            if (s.getEmber() >= s.getEmberCapacity() - 1e-9) continue;
            stores++;
            double give = Math.min(max - done, ember.getEmber());
            if (give <= 1e-9) break;
            double took = s.addEmber(give, false);
            if (took > 0) {
                ember.removeEmber(took, false);
                countOut(took);
                done += took;
            }
        }
        pushed += done;
        return new double[] { done, stores };
    }

    @Override
    protected int serverWork(long now) {
        int dt = elapsed(now, 20);
        boolean changed = false;
        // the burning item's ember, at most reactorRate a tick, as long as there is room
        if (pending > 0) {
            double room = ember.getEmberCapacity() - ember.getEmber();
            double make = Math.min(pending, Math.min(room, LuvConfig.reactorRate * dt));
            if (make > 0) {
                ember.addEmber(make, false);
                artWork(30);
                pending -= make;
                produced += make;
                countIn(make);
                changed = true;
            }
            if (pending < 1e-6) {
                pending = 0;
                burning = null;
            }
        }
        // the next item, once its coolant is there
        boolean coolantNear = false;
        if (pending <= 0) {
            double v = EmberValues.get(slots[FUEL]);
            if (v > 0) {
                double need = coolantFor(v);
                if (coolant.getStarlight() + 1e-9 < need) coolantNear = pullCoolant(need);
                if (coolant.getStarlight() + 1e-9 >= need) {
                    coolant.setStarlight(coolant.getStarlight() - need);
                    pending = yieldOf(v);
                    burning = slots[FUEL].copy();
                    burning.stackSize = 1;
                    burnt++;
                    decrStackSize(FUEL, 1);
                    worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "fire.ignite", 0.8f, 0.7f);
                    EmbersNet.fx(worldObj, 0, xCoord + 0.5, yCoord + 1.2, zCoord + 0.5);
                    changed = true;
                }
            }
        }
        // out to the stores around it
        double[] out = ember.getEmber() > 0 ? push(LuvConfig.reactorPush * dt) : new double[] { 0, 0 };
        if (changed || out[0] > 0) syncSoon();
        boolean full = ember.getEmber() >= ember.getEmberCapacity() - 1e-9;
        if (pending > 0 && !full) return 10;
        if (pending <= 0 && EmberValues.get(slots[FUEL]) > 0) {
            if (coolant.getStarlight() + 1e-9 >= coolantFor(EmberValues.get(slots[FUEL])) && !full) return 1;
            if (coolantNear) return 20; // waiting for the stores around it to fill
        }
        if (ember.getEmber() > 0 && out[1] > 0) return out[0] > 0 ? 10 : 40;
        return MagicScheduler.SLEEP; // an emitter taking ember, fuel, coolant or a neighbour wakes it
    }

    // ---- hands and pipes: fuel in, nothing out
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot == FUEL && EmberValues.get(s) > 0;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { FUEL };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { FUEL };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { FUEL };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return false;
    }

    // ---- energies
    @Override
    public double addEmber(double amount, boolean simulate) {
        return 0; // it makes ember, it takes none in
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return true;
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return coolant;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("Coolant", coolant.getStarlight());
        tag.setDouble("Pending", pending);
        if (burning != null) tag.setTag("Burning", burning.writeToNBT(new NBTTagCompound()));
        tag.setInteger("Burnt", burnt);
        tag.setDouble("Produced", produced);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        coolant.setStarlight(tag.getDouble("Coolant"));
        pending = tag.getDouble("Pending");
        burning = tag.hasKey("Burning") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Burning")) : null;
        burnt = tag.getInteger("Burnt");
        produced = tag.getDouble("Produced");
    }

    // ---- WAILA (the edges show the same)
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setString("St", state());
        t.setDouble("S", coolant.getStarlight());
        t.setDouble("SC", coolant.getMaxStarlight());
        t.setDouble("Pend", pending);
        if (burning != null) t.setTag("Burn", stackTag(burning));
        double v = EmberValues.get(slots[FUEL]);
        if (v > 0) {
            t.setDouble("Need", coolantFor(v));
            t.setDouble("Yield", yieldOf(v));
        }
        t.setInteger("Burnt", burnt);
        t.setIntArray("Stores", stores());
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String st = t.getString("St");
        String name = stackName(t.getCompoundTag("Burn"));
        if (t.getDouble("Pend") > 0 && name != null)
            tip.add(EmbersWaila.tr("luv.reactor.burning", name, fmt(t.getDouble("Pend"))));
        if (!st.isEmpty()) tip.add(EmbersWaila.tr("luv.reactor." + st, fmt(t.getDouble("Need"))));
        if (t.hasKey("Yield"))
            tip.add(EmbersWaila.tr("luv.reactor.next", fmt(t.getDouble("Yield")), fmt(t.getDouble("Need"))));
        tip.add(EmbersWaila.tr("luv.reactor.coolant_held", fmt(t.getDouble("S")), fmt(t.getDouble("SC"))));
        if (sneaking) {
            tip.add(EmbersWaila.tr("luv.reactor.rate", fmt(LuvConfig.reactorRate), fmt(LuvConfig.reactorPush)));
            tip.add(EmbersWaila.tr("luv.reactor.burnt", t.getInteger("Burnt")));
            int[] st2 = t.getIntArray("Stores");
            if (st2.length == 2) tip.add(EmbersWaila.tr("luv.reactor.stores", st2[0], st2[1]));
        }
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
