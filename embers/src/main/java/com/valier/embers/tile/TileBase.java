package com.valier.embers.tile;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.energy.ember.EmberStorage;

/**
 * Shared tile entity plumbing: an optional ember buffer (subclasses that hold ember declare {@code implements
 * IEmberStorage}; the methods are here), full-NBT client sync, and rate-limited syncing ({@link #syncSoon()}: at most
 * every 10 ticks).
 */
public abstract class TileBase extends TileEntity {

    protected EmberStorage ember;
    protected long ticks;
    private boolean syncPending;

    @Override
    public void updateEntity() {
        ticks++;
        if (worldObj != null && !worldObj.isRemote) {
            serverTick();
            if (syncPending && ticks % 10 == 0) sync();
        } else clientTick();
    }

    protected void serverTick() {}

    protected void clientTick() {}

    /** Saves and sends the full state to watching players now. */
    public void sync() {
        syncPending = false;
        markDirty();
        if (worldObj != null && !worldObj.isRemote) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    /** Saves now and sends the state within 10 ticks. */
    public void syncSoon() {
        syncPending = true;
        markDirty();
    }

    // IEmberStorage, for subclasses that implement it
    public double getEmber() {
        return ember == null ? 0 : ember.getEmber();
    }

    public double getEmberCapacity() {
        return ember == null ? 0 : ember.getEmberCapacity();
    }

    public double addEmber(double amount, boolean simulate) {
        if (ember == null) return 0;
        double a = ember.addEmber(amount, simulate);
        if (a > 0 && !simulate) syncSoon();
        return a;
    }

    public double removeEmber(double amount, boolean simulate) {
        if (ember == null) return 0;
        double r = ember.removeEmber(amount, simulate);
        if (r > 0 && !simulate) syncSoon();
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
}
