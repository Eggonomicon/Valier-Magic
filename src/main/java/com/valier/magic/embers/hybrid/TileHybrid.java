package com.valier.magic.embers.hybrid;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.energy.starlight.StarlightStorage;

/**
 * Base for machines that run on both energies: ember comes in from a receptor or any ember source that pushes into it,
 * starlight is pulled from any neighbouring starlight store (or pushed in). Neither comes back out. Subclasses do their
 * work in {@link #serverWork} and use {@link #pay} for a job's cost.
 */
public abstract class TileHybrid extends TileInventory implements IEmberStorage, IStarlightHandler {

    protected final StarlightStorage starlight;

    protected TileHybrid(int slots, double emberCapacity, double starlightCapacity) {
        super(slots);
        ember = new EmberStorage(emberCapacity);
        starlight = new StarlightStorage(starlightCapacity, Double.MAX_VALUE, 0) {

            @Override
            public double addStarlight(double add, boolean simulate) {
                double a = super.addStarlight(add, simulate);
                if (a > 0 && !simulate) wake();
                return a;
            }
        };
    }

    /** Pulls starlight from the neighbours up to {@code want} held; true if any neighbour has a starlight store. */
    protected boolean pullStarlight(double want) {
        boolean any = false;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            double room = Math.min(want, starlight.getMaxStarlight()) - starlight.getStarlight();
            IStarlightStorage s = StarlightApi.storage(worldObj, xCoord, yCoord, zCoord, d);
            if (s == null) continue;
            any = true;
            if (room > 0) StarlightApi.transfer(s, starlight, room);
        }
        return any;
    }

    /** Takes both costs if both are there; false (taking nothing) otherwise. */
    protected boolean pay(double emberCost, double starlightCost) {
        if (ember.getEmber() + 1e-9 < emberCost || starlight.getStarlight() + 1e-9 < starlightCost) return false;
        ember.removeEmber(emberCost, false);
        starlight.setStarlight(starlight.getStarlight() - starlightCost);
        syncSoon();
        return true;
    }

    public double getStarlight() {
        return starlight.getStarlight();
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return true;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("Starlight", starlight.getStarlight());
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        starlight.setStarlight(tag.getDouble("Starlight"));
    }
}
