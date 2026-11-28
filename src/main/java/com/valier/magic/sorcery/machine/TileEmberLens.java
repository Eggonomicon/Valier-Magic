package com.valier.magic.sorcery.machine;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;

/**
 * The Ember-charged lens's ember store: Valier Embers' emitters fire into it and receptors fill it like any ember
 * holder. It never ticks; gatherers below it draw its ember when they gather
 * ({@link com.valier.magic.sorcery.sky.Gathering}).
 */
public class TileEmberLens extends TileEntity implements IEmberStorage, IEmberPacketTarget {

    public static final double CAPACITY = 4000;
    public final EmberStorage ember = new EmberStorage(CAPACITY);

    @Override
    public boolean canUpdate() {
        return false;
    }

    // ---- ember in (it gives none out)

    @Override
    public double getEmber() {
        return ember.getEmber();
    }

    @Override
    public double getEmberCapacity() {
        return ember.getEmberCapacity();
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        double ok = ember.addEmber(amount, simulate);
        if (!simulate && ok > 0) markDirty();
        return ok;
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        return 0;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return !ember.isFull();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        ember.writeToNBT(tag, "Ember");
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        ember.readFromNBT(tag, "Ember");
    }
}
