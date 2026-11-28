package com.valier.magic.embers.tile;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Shared tile entity plumbing, following Valier's performance rules:
 * <ul>
 * <li>Nothing ticks on the server. Each machine is a {@link MagicScheduler.Worker}: {@link #serverWork} says when it
 * next has work, or sleeps until {@link #wake()} (items, fluids or ember changing, or a neighbour changing).</li>
 * <li>Only machines with moving parts or particles tick on the client ({@link #clientTicks()}).</li>
 * <li>Client sync is the full NBT, at most once every 10 ticks ({@link #syncSoon()}).</li>
 * </ul>
 * Subclasses that hold ember declare {@code implements IEmberStorage}; the methods are here.
 */
public abstract class TileBase extends TileEntity implements MagicScheduler.Worker {

    protected EmberStorage ember;
    private boolean syncPending;
    private long lastSync = -100, lastRun;

    // ---- ticking: client only, for visuals
    protected boolean clientTicks() {
        return false;
    }

    @Override
    public boolean canUpdate() {
        return worldObj != null && worldObj.isRemote && clientTicks();
    }

    @Override
    public void updateEntity() {
        if (worldObj != null && worldObj.isRemote) clientTick();
    }

    protected void clientTick() {}

    // ---- server work through the scheduler
    /** Work due now; returns ticks until the next call or {@link MagicScheduler#SLEEP}. Server only. */
    protected int serverWork(long now) {
        return MagicScheduler.SLEEP;
    }

    /** Ticks since this machine last worked (1 the first time), capped so a long sleep doesn't count as work time. */
    protected int elapsed(long now, int cap) {
        int e = lastRun == 0 ? 1 : (int) Math.max(1, Math.min(cap, now - lastRun));
        return e;
    }

    @Override
    public final int work(long now) {
        int r;
        try {
            r = serverWork(now);
        } finally {
            lastRun = now;
        }
        if (syncPending) {
            if (now - lastSync >= 10) sync();
            else {
                int wait = (int) (10 - (now - lastSync));
                r = r == MagicScheduler.SLEEP ? wait : Math.min(r, wait);
            }
        }
        return r;
    }

    @Override
    public boolean isWorkerValid() {
        return !isInvalid() && worldObj != null;
    }

    @Override
    public String costPart() {
        return "Embers machines";
    }

    /** Makes this machine work next tick. */
    public void wake() {
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
    }

    /** A neighbouring block changed (from the block's onNeighborBlockChange). */
    public void neighborChanged() {
        wake();
    }

    /** Ember went in or out; machines that wait for ember wake here. */
    protected void onEmberChanged() {}

    @Override
    public void validate() {
        super.validate();
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.schedule(worldObj, this, 1);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    /** Saves and sends the full state to watching players now. */
    public void sync() {
        syncPending = false;
        markDirty();
        if (worldObj != null && !worldObj.isRemote) {
            lastSync = MagicScheduler.INSTANCE.now();
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    /** Saves now and sends the state within 10 ticks. */
    public void syncSoon() {
        markDirty();
        if (worldObj == null || worldObj.isRemote) return;
        long now = MagicScheduler.INSTANCE.now();
        if (now - lastSync >= 10) sync();
        else {
            syncPending = true;
            MagicScheduler.INSTANCE.soon(worldObj, this, (int) (10 - (now - lastSync)));
        }
    }

    // ---- IEmberStorage, for subclasses that implement it
    public double getEmber() {
        return ember == null ? 0 : ember.getEmber();
    }

    public double getEmberCapacity() {
        return ember == null ? 0 : ember.getEmberCapacity();
    }

    public double addEmber(double amount, boolean simulate) {
        if (ember == null) return 0;
        double a = ember.addEmber(amount, simulate);
        if (a > 0 && !simulate) {
            syncSoon();
            onEmberChanged();
        }
        return a;
    }

    public double removeEmber(double amount, boolean simulate) {
        if (ember == null) return 0;
        double r = ember.removeEmber(amount, simulate);
        if (r > 0 && !simulate) {
            syncSoon();
            onEmberChanged();
        }
        return r;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (ember != null) ember.writeToNBT(tag, "Ember");
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (ember != null) ember.readFromNBT(tag, "Ember");
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
    }

    /** Wakes the Embers machine at x, y, z, if there is one. */
    protected void wakeAt(int x, int y, int z) {
        if (worldObj == null || !worldObj.blockExists(x, y, z)) return;
        TileEntity te = worldObj.getTileEntity(x, y, z);
        if (te instanceof TileBase b) b.wake();
    }
}
