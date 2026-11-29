package com.valier.magic.embers.umv;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.IEmberStorage;

import gregtech.api.interfaces.tileentity.IEnergyConnected;

/**
 * An edge of the Rift Bore: holds nothing and does no work, only hands ember, GregTech power, items, neighbour changes
 * and WAILA on to its centre (found from its metadata, the positions of {@link BlockEmberBore#EDGES}). So a cable, an
 * emitter or a pipe on any block of the bore reaches it.
 */
public class TileRiftEdge extends TileBase implements IEmberStorage, IEnergyConnected, ISidedInventory {

    private static final int[] NONE = new int[0];
    private byte colour = -1;

    /** The centre's tile entity, or null (not loaded, or the edge is alone). */
    public TileRiftBore centre() {
        if (worldObj == null) return null;
        int[] e = BlockEmberBore.EDGES[getBlockMetadata() & 7];
        int cx = xCoord - e[0], cz = zCoord - e[1];
        if (!worldObj.blockExists(cx, yCoord, cz)) return null;
        TileEntity te = worldObj.getTileEntity(cx, yCoord, cz);
        return te instanceof TileRiftBore b ? b : null;
    }

    // ---- ember
    @Override
    public double getEmber() {
        TileRiftBore c = centre();
        return c == null ? 0 : c.getEmber();
    }

    @Override
    public double getEmberCapacity() {
        TileRiftBore c = centre();
        return c == null ? 0 : c.getEmberCapacity();
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        TileRiftBore c = centre();
        return c == null ? 0 : c.addEmber(amount, simulate);
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        TileRiftBore c = centre();
        return c == null ? 0 : c.removeEmber(amount, simulate);
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        TileRiftBore c = centre();
        return c != null && c.acceptsEmberFrom(side);
    }

    @Override
    public boolean givesEmberTo(int side) {
        TileRiftBore c = centre();
        return c != null && c.givesEmberTo(side);
    }

    // ---- GregTech power
    @Override
    public long injectEnergyUnits(ForgeDirection side, long voltage, long amperage) {
        TileRiftBore c = centre();
        return c == null ? 0 : c.injectEnergyUnits(side, voltage, amperage);
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return true;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return false;
    }

    @Override
    public byte getColorization() {
        return colour;
    }

    @Override
    public byte setColorization(byte c) {
        return colour = c;
    }

    // ---- items: the centre's slots and rules
    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        TileRiftBore c = centre();
        return c == null ? NONE : c.getAccessibleSlotsFromSide(side);
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        TileRiftBore c = centre();
        return c != null && c.canInsertItem(slot, s, side);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        TileRiftBore c = centre();
        return c != null && c.canExtractItem(slot, s, side);
    }

    @Override
    public int getSizeInventory() {
        TileRiftBore c = centre();
        return c == null ? 0 : c.getSizeInventory();
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        TileRiftBore c = centre();
        return c == null ? null : c.getStackInSlot(i);
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        TileRiftBore c = centre();
        return c == null ? null : c.decrStackSize(i, n);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        TileRiftBore c = centre();
        if (c != null) c.setInventorySlotContents(i, s);
    }

    @Override
    public String getInventoryName() {
        TileRiftBore c = centre();
        return c == null ? "tile.valiermagic.rift_bore.name" : c.getInventoryName();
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
        TileRiftBore c = centre();
        return c != null && c.isItemValidForSlot(i, s);
    }

    // ---- neighbours and WAILA
    @Override
    public void neighborChanged() {
        TileRiftBore c = centre();
        if (c != null) c.neighborChanged();
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        TileRiftBore c = centre();
        if (c != null) c.wailaData(t);
        else super.wailaData(t);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        TileRiftBore c = centre();
        if (c != null) c.wailaLines(t, tip, sneaking);
        else super.wailaLines(t, tip, sneaking);
    }
}
