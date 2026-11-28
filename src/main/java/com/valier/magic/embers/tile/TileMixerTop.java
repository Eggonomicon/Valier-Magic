package com.valier.magic.embers.tile;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;

/** Mixer Centrifuge top: holds the ember (8000) and the 8000 mB output tank, drained by pipes. */
public class TileMixerTop extends TileBase implements IEmberStorage, IFluidHandler {

    public final FluidTank tank = new FluidTank(EmbersConfig.mixerTank);

    public TileMixerTop() {
        ember = new EmberStorage(EmbersConfig.mixerCapacity);
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    protected void onEmberChanged() {
        wakeAt(xCoord, yCoord - 1, zCoord); // the bottom mixes with this ember
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return 0;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null || tank.getFluid() == null
            || !tank.getFluid()
                .isFluidEqual(resource))
            return null;
        return drain(from, resource.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        FluidStack d = tank.drain(maxDrain, doDrain);
        if (d != null && doDrain) {
            syncSoon();
            wakeAt(xCoord, yCoord - 1, zCoord); // room again
        }
        return d;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return false;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return true;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { tank.getInfo() };
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.setFluid(null);
        tank.readFromNBT(tag.getCompoundTag("Tank"));
    }
}
