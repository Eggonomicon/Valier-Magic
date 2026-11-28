package com.valier.embers.tile;

import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.embers.EmbersConfig;
import com.valier.embers.recipe.MeltingRecipes;

/**
 * Melter top: one item slot (right-click, hoppers, or items dropped onto it) and a 4000 mB tank of molten metal that
 * pipes drain from any side.
 */
public class TileMelterTop extends TileInventory implements IFluidHandler {

    public final FluidTank tank = new FluidTank(EmbersConfig.melterTank);

    public TileMelterTop() {
        super(1);
    }

    @Override
    protected void serverTick() {
        if (ticks % 10 != 0) return;
        @SuppressWarnings("unchecked")
        List<EntityItem> items = worldObj.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 1.25, zCoord + 1));
        for (EntityItem e : items) {
            if (e.isDead) continue;
            ItemStack rest = insert(e.getEntityItem(), new int[] { 0 }, false);
            if (rest == null) e.setDead();
            else e.setEntityItemStack(rest);
        }
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return MeltingRecipes.get(stack) != null;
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
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return false;
    }

    // ---- fluids: drain only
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
        if (d != null && doDrain) syncSoon();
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
