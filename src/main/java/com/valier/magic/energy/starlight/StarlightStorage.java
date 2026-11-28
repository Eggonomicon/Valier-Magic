package com.valier.magic.energy.starlight;

import net.minecraft.nbt.NBTTagCompound;

/**
 * A plain starlight store with a capacity, optional in/out limits per call and NBT saving. Tiles can hold one and hand
 * it out through {@link IStarlightHandler}.
 */
public class StarlightStorage implements IStarlightStorage {

    protected double amount, capacity;
    /** Most accepted / given per call (Double.MAX_VALUE = no limit; 0 = never). */
    protected double maxIn, maxOut;

    public StarlightStorage(double capacity) {
        this(capacity, Double.MAX_VALUE, Double.MAX_VALUE);
    }

    public StarlightStorage(double capacity, double maxIn, double maxOut) {
        this.capacity = capacity;
        this.maxIn = maxIn;
        this.maxOut = maxOut;
    }

    @Override
    public double getStarlight() {
        return amount;
    }

    @Override
    public double getMaxStarlight() {
        return capacity;
    }

    public void setMaxStarlight(double max) {
        capacity = max;
        if (amount > capacity) amount = capacity;
    }

    public void setStarlight(double v) {
        amount = Math.max(0, Math.min(capacity, v));
    }

    @Override
    public double addStarlight(double add, boolean simulate) {
        if (add <= 0 || maxIn <= 0) return 0;
        double ok = Math.min(Math.min(add, maxIn), capacity - amount);
        if (ok <= 0) return 0;
        if (!simulate) amount += ok;
        return ok;
    }

    @Override
    public double removeStarlight(double take, boolean simulate) {
        if (take <= 0 || maxOut <= 0) return 0;
        double ok = Math.min(Math.min(take, maxOut), amount);
        if (ok <= 0) return 0;
        if (!simulate) amount -= ok;
        return ok;
    }

    public void writeToNBT(NBTTagCompound tag, String key) {
        tag.setDouble(key, amount);
    }

    public void readFromNBT(NBTTagCompound tag, String key) {
        setStarlight(tag.getDouble(key));
    }
}
