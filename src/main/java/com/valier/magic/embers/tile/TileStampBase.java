package com.valier.magic.embers.tile;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.embers.EmbersConfig;

/** Stamp Base: one item slot and a 1500 mB tank, both filled by hand, hopper or pipe; the Stamper above uses them. */
public class TileStampBase extends TileInventory implements IFluidHandler {

    public final FluidTank tank = new FluidTank(EmbersConfig.stampBaseTank);

    public TileStampBase() {
        super(1);
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return true;
    }

    /** A Stamper two blocks away facing this base is told something changed. */
    void wakeStampers() {
        if (worldObj == null || worldObj.isRemote) return;
        for (int s = 0; s < 6; s++) {
            int[] d = com.valier.magic.embers.block.BlockModelBase.DIRS[s];
            int x = xCoord - 2 * d[0], y = yCoord - 2 * d[1], z = zCoord - 2 * d[2];
            if (!worldObj.blockExists(x, y, z)) continue;
            net.minecraft.tileentity.TileEntity te = worldObj.getTileEntity(x, y, z);
            if (te instanceof TileStamper st && te.getBlockMetadata() % 6 == s) st.wake();
        }
    }

    @Override
    protected void onSlotsChanged() {
        super.onSlotsChanged();
        wakeStampers();
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { 0 };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { 0 };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { 0 };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return true;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return false;
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        int n = tank.fill(resource, doFill);
        if (n > 0 && doFill) {
            syncSoon();
            wakeStampers();
        }
        return n;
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
        if (d != null && doDrain) syncSoon();
        return d;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return true;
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

    // ---- WAILA
    @Override
    protected boolean showContents() {
        return true;
    }
}
