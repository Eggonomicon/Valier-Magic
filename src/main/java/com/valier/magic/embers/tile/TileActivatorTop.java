package com.valier.magic.embers.tile;

import java.util.Random;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;

/**
 * Ember Activator top: holds the ember (16000); emitters on it pull from it. No server work at all; on the client it
 * glows while it holds ember.
 * <p>
 * 1.7.2: its inventory is the bottom's. A hand click on the top already fed the bottom; now pipes, hoppers and other
 * mods' transport beside or above the top feed it too (before, only the bottom took items, so a pipe on the top
 * never joined).
 */
public class TileActivatorTop extends TileBase implements IEmberStorage, ISidedInventory {

    private static final int[] NONE = {};

    private final Random rand = new Random();

    public TileActivatorTop() {
        ember = new EmberStorage(EmbersConfig.activatorCapacity);
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    /** The bottom below, whose slot this top passes on to, or null. */
    private TileActivatorBottom bottom() {
        if (worldObj == null) return null;
        TileEntity t = worldObj.getTileEntity(xCoord, yCoord - 1, zCoord);
        return t instanceof TileActivatorBottom b ? b : null;
    }

    @Override
    public int getSizeInventory() {
        TileActivatorBottom b = bottom();
        return b == null ? 0 : b.getSizeInventory();
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        TileActivatorBottom b = bottom();
        return b == null ? null : b.getStackInSlot(i);
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        TileActivatorBottom b = bottom();
        return b == null ? null : b.decrStackSize(i, n);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack stack) {
        TileActivatorBottom b = bottom();
        if (b != null) b.setInventorySlotContents(i, stack);
    }

    @Override
    public String getInventoryName() {
        TileActivatorBottom b = bottom();
        return b == null ? "container.valiermagic.activator" : b.getInventoryName();
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        TileActivatorBottom b = bottom();
        return b == null ? 64 : b.getInventoryStackLimit();
    }

    @Override
    public void markDirty() {
        super.markDirty();
        TileActivatorBottom b = bottom();
        if (b != null) b.markDirty();
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        TileActivatorBottom b = bottom();
        return b != null && b.isUseableByPlayer(p);
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        TileActivatorBottom b = bottom();
        return b != null && b.isItemValidForSlot(slot, stack);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        TileActivatorBottom b = bottom();
        return b == null ? NONE : b.getAccessibleSlotsFromSide(side);
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        TileActivatorBottom b = bottom();
        return b != null && b.canInsertItem(slot, stack, side);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return false;
    }

    @Override
    protected boolean clientTicks() {
        return true;
    }

    @Override
    protected void clientTick() {
        double e = getEmber();
        if (e <= 0) return;
        for (int i = 0; i < Math.ceil(e / 500.0); i++) EmbersModule.proxy.glow(
            worldObj,
            xCoord + 0.25 + rand.nextFloat() * 0.5,
            yCoord + 0.25 + rand.nextFloat() * 0.5,
            zCoord + 0.25 + rand.nextFloat() * 0.5,
            0,
            0,
            0,
            1f,
            0.25f,
            0.0625f,
            2f,
            24);
    }
}
