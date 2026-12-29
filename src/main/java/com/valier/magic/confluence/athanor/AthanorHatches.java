package com.valier.magic.confluence.athanor;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileEmberKindler;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;

/**
 * The Athanor's hatches, set in place of casings: item buses, fluid hatches (plain inventories and tanks, so AE2,
 * Valier pipes and GT pipes and covers all work), the Ember Receptor Hatch (bursts and the ember API), and the Kindling
 * Hatch (GT EU into ember at the Ember Kindler's rate). Anything that arrives wakes the controller.
 */
public final class AthanorHatches {

    private AthanorHatches() {}

    /** An item bus: 16 slots, in only (ITEM_IN) or out only (ITEM_OUT). */
    public static class Bus extends TileBase implements IAthanorHatch, ISidedInventory {

        public static final int SIZE = 16;
        private final ItemStack[] slots = new ItemStack[SIZE];
        public boolean output;

        public Bus() {}

        public Bus(boolean output) {
            this.output = output;
        }

        @Override
        public Kind hatchKind() {
            return output ? Kind.ITEM_OUT : Kind.ITEM_IN;
        }

        @Override
        public String costPart() {
            return "Athanors";
        }

        @Override
        public void onChunkUnload() {
            super.onChunkUnload();
            AthanorIndex.partChanged(worldObj, xCoord, yCoord, zCoord);
        }

        /** Puts as much of s as fits; returns what's left (null if all went in). */
        public ItemStack insert(ItemStack s, boolean simulate) {
            if (s == null) return null;
            ItemStack left = s.copy();
            for (int i = 0; i < SIZE && left != null; i++) {
                ItemStack t = slots[i];
                if (t == null) {
                    int move = Math.min(left.stackSize, Math.min(left.getMaxStackSize(), getInventoryStackLimit()));
                    if (move <= 0) continue;
                    if (!simulate) {
                        slots[i] = left.copy();
                        slots[i].stackSize = move;
                    }
                    left.stackSize -= move;
                    if (left.stackSize <= 0) left = null;
                } else if (t.isItemEqual(left) && ItemStack.areItemStackTagsEqual(t, left)) {
                    int room = Math.min(t.getMaxStackSize(), getInventoryStackLimit()) - t.stackSize;
                    int move = Math.min(left.stackSize, room);
                    if (move <= 0) continue;
                    if (!simulate) t.stackSize += move;
                    left.stackSize -= move;
                    if (left.stackSize <= 0) left = null;
                }
            }
            if (!simulate) markDirty();
            return left;
        }

        @Override
        public int[] getAccessibleSlotsFromSide(int side) {
            int[] a = new int[SIZE];
            for (int i = 0; i < SIZE; i++) a[i] = i;
            return a;
        }

        @Override
        public boolean canInsertItem(int slot, ItemStack s, int side) {
            return !output;
        }

        @Override
        public boolean canExtractItem(int slot, ItemStack s, int side) {
            return output;
        }

        @Override
        public int getSizeInventory() {
            return SIZE;
        }

        @Override
        public ItemStack getStackInSlot(int i) {
            return slots[i];
        }

        @Override
        public ItemStack decrStackSize(int i, int n) {
            if (slots[i] == null) return null;
            ItemStack out = slots[i].splitStack(Math.min(n, slots[i].stackSize));
            if (slots[i].stackSize <= 0) slots[i] = null;
            markDirty();
            if (output) AthanorIndex.partFed(worldObj, xCoord, yCoord, zCoord); // room for results
            return out;
        }

        @Override
        public ItemStack getStackInSlotOnClosing(int i) {
            return null;
        }

        @Override
        public void setInventorySlotContents(int i, ItemStack s) {
            slots[i] = s;
            markDirty();
            if (output) AthanorIndex.partFed(worldObj, xCoord, yCoord, zCoord);
        }

        /** A hopper tops a stack up in place and only calls this: an input bus wakes the Athanor here. */
        @Override
        public void markDirty() {
            super.markDirty();
            if (!output && worldObj != null && !worldObj.isRemote)
                AthanorIndex.partFed(worldObj, xCoord, yCoord, zCoord);
        }

        @Override
        public String getInventoryName() {
            return "valiermagic.athanor_bus";
        }

        @Override
        public boolean hasCustomInventoryName() {
            return false;
        }

        @Override
        public int getInventoryStackLimit() {
            return 64;
        }

        @Override
        public boolean isUseableByPlayer(EntityPlayer p) {
            return p.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64;
        }

        @Override
        public void openInventory() {}

        @Override
        public void closeInventory() {}

        @Override
        public boolean isItemValidForSlot(int i, ItemStack s) {
            return !output;
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setBoolean("Output", output);
            NBTTagList l = new NBTTagList();
            for (int i = 0; i < SIZE; i++) if (slots[i] != null) {
                NBTTagCompound t = slots[i].writeToNBT(new NBTTagCompound());
                t.setByte("Slot", (byte) i);
                l.appendTag(t);
            }
            tag.setTag("Slots", l);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            output = tag.getBoolean("Output");
            java.util.Arrays.fill(slots, null);
            NBTTagList l = tag.getTagList("Slots", 10);
            for (int i = 0; i < l.tagCount(); i++) {
                NBTTagCompound t = l.getCompoundTagAt(i);
                int s = t.getByte("Slot") & 255;
                if (s < SIZE) slots[s] = ItemStack.loadItemStackFromNBT(t);
            }
        }
    }

    /** A fluid hatch: one tank, in only (FLUID_IN) or out only (FLUID_OUT). */
    public static class Tank extends TileBase implements IAthanorHatch, IFluidHandler {

        public final FluidTank tank = new FluidTank(64_000);
        public boolean output;

        public Tank() {}

        public Tank(boolean output) {
            this.output = output;
        }

        @Override
        public Kind hatchKind() {
            return output ? Kind.FLUID_OUT : Kind.FLUID_IN;
        }

        @Override
        public String costPart() {
            return "Athanors";
        }

        @Override
        public void onChunkUnload() {
            super.onChunkUnload();
            AthanorIndex.partChanged(worldObj, xCoord, yCoord, zCoord);
        }

        @Override
        public int fill(ForgeDirection from, FluidStack res, boolean doFill) {
            if (output || res == null) return 0;
            int n = tank.fill(res, doFill);
            if (n > 0 && doFill) {
                markDirty();
                AthanorIndex.partFed(worldObj, xCoord, yCoord, zCoord);
            }
            return n;
        }

        @Override
        public FluidStack drain(ForgeDirection from, FluidStack res, boolean doDrain) {
            if (!output || res == null
                || tank.getFluid() == null
                || !tank.getFluid()
                    .isFluidEqual(res))
                return null;
            return drain(from, res.amount, doDrain);
        }

        @Override
        public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
            if (!output) return null;
            FluidStack d = tank.drain(max, doDrain);
            if (d != null && doDrain) {
                markDirty();
                AthanorIndex.partFed(worldObj, xCoord, yCoord, zCoord);
            }
            return d;
        }

        @Override
        public boolean canFill(ForgeDirection from, Fluid fluid) {
            return !output;
        }

        @Override
        public boolean canDrain(ForgeDirection from, Fluid fluid) {
            return output;
        }

        @Override
        public FluidTankInfo[] getTankInfo(ForgeDirection from) {
            return new FluidTankInfo[] { tank.getInfo() };
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setBoolean("Output", output);
            tag.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            output = tag.getBoolean("Output");
            tank.setFluid(null);
            tank.readFromNBT(tag.getCompoundTag("Tank"));
        }
    }

    /** The Ember Receptor Hatch: takes ember bursts and ember through the API; the Athanor draws it. */
    public static class EmberHatch extends TileBase implements IAthanorHatch, IEmberStorage, IEmberPacketTarget {

        public EmberHatch() {
            ember = new EmberStorage(1_000_000);
        }

        @Override
        public Kind hatchKind() {
            return Kind.EMBER;
        }

        @Override
        public String costPart() {
            return "Athanors";
        }

        @Override
        public double receivePacket(double amount) {
            return addEmber(amount, false);
        }

        @Override
        public boolean wantsPacket() {
            return ember.getEmber() < ember.getEmberCapacity();
        }

        @Override
        public boolean givesEmberTo(int side) {
            return false;
        }

        /** Only ember arriving wakes the Athanor (its own draws must not, or it would work every tick). */
        @Override
        public double addEmber(double amount, boolean simulate) {
            double a = super.addEmber(amount, simulate);
            if (a > 0 && !simulate) AthanorIndex.partFed(worldObj, xCoord, yCoord, zCoord);
            return a;
        }

        @Override
        public void onChunkUnload() {
            super.onChunkUnload();
            AthanorIndex.partChanged(worldObj, xCoord, yCoord, zCoord);
        }
    }

    /** The Kindling Hatch: GT EU into ember at the Ember Kindler's rate (8 EU an ember); the Athanor draws it. */
    public static class KindlingHatch extends TileEmberKindler implements IAthanorHatch {

        @Override
        public Kind hatchKind() {
            return Kind.EU;
        }

        @Override
        public String costPart() {
            return "Athanors";
        }

        @Override
        public void onChunkUnload() {
            super.onChunkUnload();
            AthanorIndex.partChanged(worldObj, xCoord, yCoord, zCoord);
        }
    }

    /** A WAILA line naming a hatch's kind. */
    static void kindLine(IAthanorHatch h, List<String> tip) {
        tip.add(
            net.minecraft.util.StatCollector.translateToLocal(
                "valiermagic.athanor.hatch." + h.hatchKind()
                    .name()
                    .toLowerCase()));
    }
}
