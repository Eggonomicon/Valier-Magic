package com.valier.embers.tile;

import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;

/** Bin: one stack; picks up items dropped into its top; hoppers and pipes take from below or the sides. */
public class TileBin extends TileInventory {

    public TileBin() {
        super(1);
    }

    @Override
    protected void serverTick() {
        if (ticks % 4 != 0) return;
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
        return true;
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
        return side == 1;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return side != 1;
    }
}
