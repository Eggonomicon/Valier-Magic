package com.valier.magic.embers.uhv;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.entity.EntityEmberPacket;
import com.valier.magic.embers.tile.IEmberLinkSource;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Singularity (UHV, a 3x3 multiblock): a Crystal Cell network compressed into one store of
 * {@code singularityCapacity} ember (a billion). Ember goes in and out on every block of it, as with any cell:
 * receptors push in, emitters pull out, relays and emitters aimed at it land their bursts, and linked with the Tinker's
 * Hammer and powered by redstone it sends bursts of up to {@code singularityBurst} on to its target. Whatever the way,
 * at most {@code singularityRate} ember a second goes in and as much comes out.
 * <p>
 * It is a plain store: it never works or syncs on its own, so an idle Singularity costs nothing; only a linked and
 * powered one wakes, once a second, to send its burst. Broken, it keeps its ember in its item.
 */
public class TileEmberSingularity extends TileBase
    implements IEmberStorage, IEmberPacketTarget, IEmberLinkSource, BlockUhvCore.Keeps {

    /** The second (world ticks / 20) the window counts, and ember in and out within it. */
    private long window = Long.MIN_VALUE;
    private double inWin, outWin;
    private int[] target;
    private boolean powered, poweredKnown;
    /** Self-tests: bursts sent. */
    public int bursts;

    public TileEmberSingularity() {
        ember = new EmberStorage(UhvConfig.singularityCapacity);
    }

    /** What may still go in ({@code in}) or come out this second. */
    public double allowance(boolean in) {
        if (worldObj == null) return Double.MAX_VALUE;
        long w = worldObj.getTotalWorldTime() / 20;
        if (w != window) {
            window = w;
            inWin = outWin = 0;
        }
        return Math.max(0, UhvConfig.singularityRate - (in ? inWin : outWin));
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        double a = super.addEmber(Math.min(amount, allowance(true)), simulate);
        if (a > 0 && !simulate) inWin += a;
        return a;
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        double r = super.removeEmber(Math.min(amount, allowance(false)), simulate);
        if (r > 0 && !simulate) outWin += r;
        return r;
    }

    /** Sets the ember held directly (self-tests, a placed item): no throughput limit, no flow counted. */
    public void setEmber(double v) {
        ember.setEmber(v);
        markDirty();
    }

    /** Nothing on a player's computer shows its ember (WAILA asks the server): it only saves, never sends. */
    @Override
    public void syncSoon() {
        markDirty();
    }

    @Override
    protected void onEmberChanged() {
        if (target != null && powered) wake();
    }

    // ---- packets in
    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return ember.getEmber() < ember.getEmberCapacity() && allowance(true) > 0;
    }

    // ---- bursts out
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

    @Override
    public void neighborChanged() {
        poweredKnown = false;
        wake();
    }

    /** Redstone on the centre or any edge. */
    private boolean powered() {
        if (worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord)) return true;
        for (int[] e : BlockEmberBore.EDGES)
            if (worldObj.isBlockIndirectlyGettingPowered(xCoord + e[0], yCoord, zCoord + e[1])) return true;
        return false;
    }

    @Override
    protected int serverWork(long now) {
        if (!poweredKnown) {
            powered = powered();
            poweredKnown = true;
        }
        if (target == null || !powered || ember.getEmber() <= 0) return MagicScheduler.SLEEP;
        if (!worldObj.blockExists(target[0], target[1], target[2])) return 20;
        TileEntity te = worldObj.getTileEntity(target[0], target[1], target[2]);
        if (!(te instanceof IEmberPacketTarget t) || te == this || !t.wantsPacket()) return 20;
        double v = Math.min(UhvConfig.singularityBurst, Math.min(ember.getEmber(), allowance(false)));
        if (v <= 0) return 20;
        ember.removeEmber(v, false);
        outWin += v;
        countOut(v);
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
            0.8f);
        bursts++;
        artWork(30);
        markDirty();
        return 20;
    }

    // ---- kept in the item
    @Override
    public NBTTagCompound keep() {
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
        super.writeToNBT(tag);
        if (target != null) tag.setIntArray("Target", target);
        tag.setInteger("Bursts", bursts);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        int[] t = tag.getIntArray("Target");
        target = t.length == 3 ? t : null;
        bursts = tag.getInteger("Bursts");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("Rate", UhvConfig.singularityRate);
        t.setDouble("InWin", UhvConfig.singularityRate - allowance(true));
        t.setDouble("OutWin", UhvConfig.singularityRate - allowance(false));
        if (target != null) t.setIntArray("T", target);
        t.setBoolean("Pow", worldObj != null && powered());
        t.setInteger("Bursts", bursts);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr("uhv.singularity.rate", fmt(t.getDouble("Rate"))));
        int[] a = t.getIntArray("T");
        if (a.length == 3) tip.add(
            EmbersWaila
                .tr(t.getBoolean("Pow") ? "uhv.singularity.linked" : "uhv.singularity.unpowered", a[0], a[1], a[2]));
        else if (sneaking) tip.add(EmbersWaila.tr("uhv.singularity.nolink"));
        if (sneaking) {
            tip.add(EmbersWaila.tr("uhv.singularity.second", fmt(t.getDouble("InWin")), fmt(t.getDouble("OutWin"))));
            tip.add(EmbersWaila.tr("uhv.singularity.bursts", t.getInteger("Bursts")));
        }
        super.wailaLines(t, tip, sneaking);
    }
}
