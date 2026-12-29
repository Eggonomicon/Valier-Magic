package com.valier.magic.embers.uev;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.entity.EntityEmberPacket;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.tile.IEmberLinkSource;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Heart of the Forge (UEV, a 3x3 multiblock over a cradle of Starforged Frames): the last ember source, an Ancient
 * Motive Core reawakened in Starforged Infinity. It wakes only with {@code heartFrames} Starforged Frames in the 3x3
 * under it. Awake, it makes {@code heartRate} ember a tick (no more, however it is fed) while a Heartfire Catalyst
 * burns: each catalyst gives {@code catalystTicks} ticks of output and is only spent while ember is made. Its ember
 * goes
 * into the ember stores beside any of its blocks (an Ember Singularity on it, a Crystal Cell), at most
 * {@code heartPush}
 * a tick; emitters pull from it; linked with the Tinker's Hammer it sends bursts of up to {@code heartBurst} (a UEV
 * relay
 * burst) once a second to its target. It never takes ember in.
 * <p>
 * Works in 10-tick steps while it burns and sleeps when it has no catalyst, no cradle, or a full store and nowhere to
 * put it; a catalyst, a neighbour (a frame placed or broken), a link or ember taken out wake it. Pipes put catalysts in
 * on any side of the centre.
 */
public class TileHeartForge extends TileInventory implements IEmberStorage, IEmberLinkSource {

    public static final int SLOTS = 4;
    /** Ticks of the catalyst burning now. */
    private double burnLeft;
    /** Why it stopped last time ("" burning or idle): "cradle" (frames missing), "full" (store full). */
    private String stop = "";
    private int[] target;
    private long lastBurst = -20; // not Long.MIN_VALUE: now - lastBurst would overflow and the first burst never go
    /** Self-tests: ember made and pushed out, catalysts started, bursts sent. */
    public double made, pushed;
    public int catalysts, bursts;
    /** The blocks beside the Heart (not its own), as {x, y, z, face of that block}; null = look again. */
    private List<int[]> around;
    /** Starforged Frames under it; -1 = count again. */
    private int frames = -1;

    public TileHeartForge() {
        super(SLOTS);
        ember = new EmberStorage(UevConfig.heartBuffer);
    }

    public static boolean isCatalyst(ItemStack s) {
        return s != null && s.getItem() != null && s.getItem() == UevContent.catalyst;
    }

    private int catalystSlot() {
        for (int i = 0; i < SLOTS; i++) if (isCatalyst(slots[i])) return i;
        return -1;
    }

    // ---- the cradle and the blocks around it

    /** Starforged Frames in the 3x3 under the Heart (cached until a neighbour changes). */
    public int frames() {
        if (frames >= 0) return frames;
        int n = 0;
        if (yCoord > 0) {
            if (isFrame(xCoord, yCoord - 1, zCoord)) n++;
            for (int[] e : BlockEmberBore.EDGES) if (isFrame(xCoord + e[0], yCoord - 1, zCoord + e[1])) n++;
        }
        frames = n;
        return n;
    }

    private boolean isFrame(int x, int y, int z) {
        return worldObj.blockExists(x, y, z) && worldObj.getBlock(x, y, z) == UevContent.frame;
    }

    /** Is the cradle whole (enough frames under it)? */
    public boolean cradled() {
        return frames() >= Math.min(9, UevConfig.heartFrames);
    }

    /** Positions beside the Heart's nine blocks that aren't part of it. */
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
        frames = -1;
        super.neighborChanged();
    }

    /** The ember stores beside it (one entry per store: a Singularity's edges count once), with the face touched. */
    List<Object[]> stores() {
        List<Object[]> l = new ArrayList<>();
        Map<Object, Boolean> seen = new IdentityHashMap<>();
        for (int[] a : around()) {
            if (a[1] < 0 || a[1] > 255 || !worldObj.blockExists(a[0], a[1], a[2])) continue;
            TileEntity te = worldObj.getTileEntity(a[0], a[1], a[2]);
            if (!(te instanceof IEmberStorage s) || te instanceof TileHeartForge) continue;
            Object key = te;
            if (te instanceof TileUevEdge e && e.centre() != null) key = e.centre();
            else if (te instanceof com.valier.magic.embers.uhv.TileUhvEdge e && e.centre() != null) key = e.centre();
            if (key == this || seen.put(key, Boolean.TRUE) != null || !s.acceptsEmberFrom(a[3])) continue;
            l.add(new Object[] { s, a[3] });
        }
        return l;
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
        boolean changed = false;
        if (!cradled()) stop = "cradle";
        else while (ticks > 0) {
            if (burnLeft <= 1e-9) {
                burnLeft = 0;
                int f = catalystSlot();
                if (f < 0) break;
                if (--slots[f].stackSize <= 0) slots[f] = null; // not decrStackSize: that wakes it, already at work
                burnLeft = UevConfig.catalystTicks;
                catalysts++;
                changed = true;
            }
            double room = ember.getEmberCapacity() - ember.getEmber();
            if (room <= 1e-6) {
                stop = "full";
                break;
            }
            double t = Math.min(ticks, burnLeft);
            double want = UevConfig.heartRate * t;
            double make = Math.min(want, room);
            ember.addEmber(make, false);
            artWork(30);
            countIn(make);
            burnLeft -= make / UevConfig.heartRate;
            made += make;
            changed = true;
            if (make + 1e-9 < want) {
                stop = "full";
                break;
            }
            ticks -= (int) Math.ceil(t - 1e-9);
        }
        if (burnLeft <= 1e-9) burnLeft = 0;
        double out = push(elapsed(now, 20));
        boolean burst = burst(now);
        if (changed || out > 0 || burst) markDirty();
        boolean fuelLeft = burnLeft > 0 || catalystSlot() >= 0;
        if (stop.isEmpty() && fuelLeft) {
            if (now % 40 == 0) EmbersNet.fx(worldObj, 0, xCoord + 0.5, yCoord + 1.2, zCoord + 0.5);
            return 10;
        }
        if (ember.getEmber() > 0) {
            if (liveTarget() != null) return 20; // the next burst
            if (!stores().isEmpty()) return out > 0 ? 10 : 40;
        }
        return MagicScheduler.SLEEP; // no catalyst, no cradle, or nothing to put its ember into (ember out wakes it)
    }

    /**
     * Pushes ember into the stores beside it, at most {@code heartPush} a tick; returns what went. While it is linked
     * to a target that wants bursts it keeps half of what it holds back, so a big store beside it never starves the
     * link (or an emitter pulling from an edge).
     */
    double push(int ticks) {
        double held = ember.getEmber(), keep = liveTarget() != null ? held / 2 : 0;
        double budget = Math.min(held - keep, UevConfig.heartPush * Math.max(1, ticks)), sent = 0;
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

    // ---- bursts to a linked target
    @Override
    public boolean link(int x, int y, int z) {
        if (x == xCoord && y == yCoord && z == zCoord) return false;
        if (y == yCoord && Math.abs(x - xCoord) <= 1 && Math.abs(z - zCoord) <= 1) return false; // its own edge
        target = new int[] { x, y, z };
        markDirty();
        wake();
        return true;
    }

    /** The linked target, or null. */
    public int[] target() {
        return target;
    }

    private IEmberPacketTarget liveTarget() {
        if (target == null || !worldObj.blockExists(target[0], target[1], target[2])) return null;
        TileEntity te = worldObj.getTileEntity(target[0], target[1], target[2]);
        if (!(te instanceof IEmberPacketTarget t) || te == this || te instanceof TileUevEdge) return null;
        return t.wantsPacket() ? t : null;
    }

    /** Sends one burst if a second has passed and the target wants it; true if it went. */
    boolean burst(long now) {
        if (target == null || now - lastBurst < 20 || ember.getEmber() <= 0) return false;
        IEmberPacketTarget t = liveTarget();
        if (t == null) return false;
        double v = Math.min(UevConfig.heartBurst, ember.getEmber());
        ember.removeEmber(v, false);
        countOut(v);
        lastBurst = now;
        double dx = target[0] - xCoord, dy = target[1] - yCoord, dz = target[2] - zCoord,
            len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) len = 1;
        worldObj.spawnEntityInWorld(
            new EntityEmberPacket(
                worldObj,
                xCoord + 0.5,
                yCoord + 1.2,
                zCoord + 0.5,
                0.5 * dx / len,
                0.5 * dy / len,
                0.5 * dz / len,
                target[0],
                target[1],
                target[2],
                v));
        worldObj.playSoundEffect(
            xCoord + 0.5,
            yCoord + 1,
            zCoord + 0.5,
            EmbersModule.SOUND + "block.ember_transfer.emit.big",
            0.7f,
            0.7f);
        bursts++;
        return true;
    }

    // ---- inventory: catalysts in, nothing out by pipe
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot >= 0 && slot < SLOTS && isCatalyst(s);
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
        return isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return false;
    }

    // ---- ember: out only
    /** Nothing goes in through the ember API: the Heart only makes ember. */
    @Override
    public double addEmber(double amount, boolean simulate) {
        return 0;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return true;
    }

    /** "burning", "cradle", "full" or "idle". */
    public String state() {
        if (!stop.isEmpty()) return stop;
        return burnLeft > 0 ? "burning" : "idle";
    }

    /** Ticks of output left in the catalyst burning now. */
    public double burnLeft() {
        return burnLeft;
    }

    @Override
    protected boolean showContents() {
        return true;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("BurnLeft", burnLeft);
        tag.setString("Stop", stop);
        if (target != null) tag.setIntArray("Target", target);
        tag.setDouble("Made", made);
        tag.setInteger("Catalysts", catalysts);
        tag.setInteger("Bursts", bursts);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        burnLeft = tag.getDouble("BurnLeft");
        stop = tag.getString("Stop");
        int[] t = tag.getIntArray("Target");
        target = t.length == 3 ? t : null;
        made = tag.getDouble("Made");
        catalysts = tag.getInteger("Catalysts");
        bursts = tag.getInteger("Bursts");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setString("St", state());
        t.setInteger("Fr", worldObj == null ? 0 : frames());
        t.setInteger("FrN", Math.min(9, UevConfig.heartFrames));
        t.setDouble("Left", burnLeft);
        t.setDouble("Rate", UevConfig.heartRate);
        t.setInteger("Stores", worldObj == null ? 0 : stores().size());
        if (target != null) t.setIntArray("T", target);
        t.setDouble("Made", made);
        t.setInteger("Bursts", bursts);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String st = t.getString("St");
        if ("cradle".equals(st)) tip.add(EmbersWaila.tr("uev.heart.cradle", t.getInteger("Fr"), t.getInteger("FrN")));
        else tip.add(EmbersWaila.tr("uev.heart." + (st.isEmpty() ? "idle" : st)));
        if (t.getDouble("Left") > 0)
            tip.add(EmbersWaila.tr("uev.heart.catalyst", fmt(t.getDouble("Left") / 20.0), fmt(t.getDouble("Rate"))));
        tip.add(EmbersWaila.tr("uev.heart.stores", t.getInteger("Stores")));
        int[] a = t.getIntArray("T");
        if (a.length == 3) tip.add(EmbersWaila.tr("uev.heart.linked", a[0], a[1], a[2]));
        if (sneaking) {
            tip.add(EmbersWaila.tr("uev.heart.cap", fmt(t.getDouble("Rate"))));
            tip.add(EmbersWaila.tr("uev.heart.made", fmt(t.getDouble("Made")), t.getInteger("Bursts")));
        }
        super.wailaLines(t, tip, sneaking);
    }
}
