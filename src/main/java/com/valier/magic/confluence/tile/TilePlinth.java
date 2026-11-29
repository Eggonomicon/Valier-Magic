package com.valier.magic.confluence.tile;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;

import com.valier.magic.confluence.CircleIndex;
import com.valier.magic.embers.tile.TileBase;

/**
 * A focus plinth on a circle's ring: holds one item (a rite's focus), shown floating above it. Players set and take the
 * item by hand; pipes, hoppers and the Confluence Hatch through its one-slot inventory. A change wakes the stones
 * around it, so a Working that loses a focus fizzles at once. Never ticks.
 */
public class TilePlinth extends TileBase implements IInventory {

    private ItemStack item;

    public ItemStack item() {
        return item;
    }

    public void setItem(ItemStack s) {
        item = s == null || s.stackSize <= 0 ? null : s;
        changed();
    }

    private void changed() {
        syncSoon();
        if (worldObj != null && !worldObj.isRemote)
            for (TileConfluenceStone st : CircleIndex.near(worldObj, xCoord, yCoord, zCoord, 10)) st.wake();
    }

    @Override
    public String costPart() {
        return "Confluence Circles";
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (item != null) tag.setTag("Item", item.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        item = tag.hasKey("Item") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Item")) : null;
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        if (item != null) t.setTag("Item", item.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void wailaLines(NBTTagCompound t, java.util.List<String> tip, boolean sneaking) {
        ItemStack s = t.hasKey("Item") ? ItemStack.loadItemStackFromNBT(t.getCompoundTag("Item")) : null;
        tip.add(
            s == null ? net.minecraft.util.StatCollector.translateToLocal("valiermagic.confluence.waila.plinth.empty")
                : net.minecraft.util.StatCollector
                    .translateToLocalFormatted("valiermagic.confluence.waila.plinth", s.getDisplayName()));
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 2, zCoord + 1);
    }

    // ---- one slot
    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return item;
    }

    @Override
    public ItemStack decrStackSize(int slot, int n) {
        if (item == null) return null;
        ItemStack out = item.splitStack(Math.min(n, item.stackSize));
        if (item.stackSize <= 0) item = null;
        changed();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack s) {
        setItem(s);
    }

    @Override
    public String getInventoryName() {
        return "valiermagic.focus_plinth";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && p.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return item == null;
    }
}
