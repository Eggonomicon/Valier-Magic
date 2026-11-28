package com.valier.magic.energy.ember;

import net.minecraft.nbt.NBTTagCompound;

/** A plain ember buffer for tile entities to hold and delegate to. */
public class EmberStorage implements IEmberStorage {

    protected double ember, capacity;

    public EmberStorage(double capacity) {
        this.capacity = capacity;
    }

    @Override
    public double getEmber() {
        return ember;
    }

    @Override
    public double getEmberCapacity() {
        return capacity;
    }

    public void setEmberCapacity(double capacity) {
        this.capacity = capacity;
        if (ember > capacity) ember = capacity;
    }

    public void setEmber(double ember) {
        this.ember = Math.max(0, Math.min(capacity, ember));
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        double added = Math.max(0, Math.min(amount, capacity - ember));
        if (!simulate) ember += added;
        return added;
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        double removed = Math.max(0, Math.min(amount, ember));
        if (!simulate) ember -= removed;
        return removed;
    }

    public boolean isFull() {
        return ember >= capacity;
    }

    public void writeToNBT(NBTTagCompound tag, String key) {
        tag.setDouble(key, ember);
    }

    public void readFromNBT(NBTTagCompound tag, String key) {
        setEmber(tag.getDouble(key));
    }
}
