package com.valier.magic.embers.tile;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * A tile entity with a few item slots and no GUI (as in Embers): hoppers and pipes use the sided rules, players use
 * {@link #handClick}: holding an item puts it in, an empty hand takes the item out.
 */
public abstract class TileInventory extends TileBase implements ISidedInventory {

    protected final ItemStack[] slots;

    protected TileInventory(int size) {
        slots = new ItemStack[size];
    }

    /** Slots a player's held item may go into. */
    protected int[] handInsertSlots() {
        return new int[0];
    }

    /** Slots an empty hand takes from (in order). */
    protected int[] handTakeSlots() {
        return new int[0];
    }

    /** Right-click: insert the held item, or with an empty hand take one slot's contents. Server side does the work. */
    public static boolean handClick(World w, int x, int y, int z, EntityPlayer p) {
        if (w.isRemote) return true;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileInventory inv)) return false;
        ItemStack held = p.getCurrentEquippedItem();
        if (held != null) {
            for (int s : inv.handInsertSlots()) {
                if (!inv.isItemValidForSlot(s, held)) continue;
                ItemStack in = inv.slots[s];
                int limit = Math.min(inv.getInventoryStackLimit(), held.getMaxStackSize());
                if (in == null) {
                    int n = Math.min(limit, held.stackSize);
                    inv.slots[s] = held.splitStack(n);
                } else if (in.isItemEqual(held) && ItemStack.areItemStackTagsEqual(in, held) && in.stackSize < limit) {
                    int n = Math.min(limit - in.stackSize, held.stackSize);
                    in.stackSize += n;
                    held.stackSize -= n;
                } else continue;
                if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                inv.onSlotsChanged();
                return true;
            }
            return false;
        }
        for (int s : inv.handTakeSlots()) {
            if (inv.slots[s] == null) continue;
            ItemStack out = inv.slots[s];
            inv.slots[s] = null;
            if (!p.inventory.addItemStackToInventory(out)) p.dropPlayerItemWithRandomChoice(out, false);
            p.inventoryContainer.detectAndSendChanges();
            inv.onSlotsChanged();
            return true;
        }
        return false;
    }

    /** Called when slots change; syncs to clients (renderers show the items). */
    protected void onSlotsChanged() {
        syncSoon();
        wake();
    }

    public void dropAll() {
        if (worldObj == null || worldObj.isRemote) return;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) continue;
            EntityItem e = new EntityItem(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, slots[i]);
            worldObj.spawnEntityInWorld(e);
            slots[i] = null;
        }
    }

    // ---- IInventory
    @Override
    public int getSizeInventory() {
        return slots.length;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return slots[i];
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (slots[i] == null) return null;
        ItemStack out;
        if (slots[i].stackSize <= n) {
            out = slots[i];
            slots[i] = null;
        } else out = slots[i].splitStack(n);
        onSlotsChanged();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack stack) {
        slots[i] = stack;
        if (stack != null && stack.stackSize > getInventoryStackLimit()) stack.stackSize = getInventoryStackLimit();
        onSlotsChanged();
    }

    @Override
    public String getInventoryName() {
        return getBlockType().getUnlocalizedName() + ".name";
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
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) continue;
            NBTTagCompound t = new NBTTagCompound();
            t.setByte("Slot", (byte) i);
            slots[i].writeToNBT(t);
            list.appendTag(t);
        }
        tag.setTag("Items", list);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        java.util.Arrays.fill(slots, null);
        NBTTagList list = tag.getTagList("Items", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            int s = t.getByte("Slot") & 255;
            if (s < slots.length) slots[s] = ItemStack.loadItemStackFromNBT(t);
        }
    }

    /** Inserts into the given slots (respecting validity); returns what didn't fit, or null. */
    public ItemStack insert(ItemStack stack, int[] into, boolean simulate) {
        return insert(stack, into, simulate, true);
    }

    /** As above; {@code checkValid} false for a machine filling its own output slots. */
    public ItemStack insert(ItemStack stack, int[] into, boolean simulate, boolean checkValid) {
        if (stack == null) return null;
        ItemStack rest = stack.copy();
        for (int s : into) {
            if (rest.stackSize <= 0) break;
            if (checkValid && !isItemValidForSlot(s, rest)) continue;
            int limit = Math.min(getInventoryStackLimit(), rest.getMaxStackSize());
            ItemStack in = slots[s];
            if (in == null) {
                int n = Math.min(limit, rest.stackSize);
                if (!simulate) {
                    slots[s] = rest.copy();
                    slots[s].stackSize = n;
                }
                rest.stackSize -= n;
            } else if (in.isItemEqual(rest) && ItemStack.areItemStackTagsEqual(in, rest) && in.stackSize < limit) {
                int n = Math.min(limit - in.stackSize, rest.stackSize);
                if (!simulate) in.stackSize += n;
                rest.stackSize -= n;
            }
        }
        if (!simulate && rest.stackSize != stack.stackSize) onSlotsChanged();
        return rest.stackSize <= 0 ? null : rest;
    }
}
