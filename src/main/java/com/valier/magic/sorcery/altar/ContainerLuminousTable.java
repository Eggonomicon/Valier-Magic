package com.valier.magic.sorcery.altar;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Luminous Crafting Table's menu: its grid, the output slot and the player's inventory. Starlight, progress and the
 * current sky gather rate go to the client as progress-bar values.
 */
public class ContainerLuminousTable extends Container {

    public final TileLuminousTable table;
    private int sentStarlight = -1, sentProgress = -1, sentTicks = -1, sentGather = -1;
    @SideOnly(Side.CLIENT)
    public int starlight, progress, ticks, gather;

    public ContainerLuminousTable(InventoryPlayer inv, TileLuminousTable table) {
        this.table = table;
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++) addSlotToContainer(new Slot(table, c + r * 3, 30 + c * 18, 17 + r * 18));
        addSlotToContainer(new Slot(table, TileLuminousTable.OUTPUT, 124, 35) {

            @Override
            public boolean isItemValid(ItemStack s) {
                return false;
            }
        });
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(inv, c, 8 + c * 18, 142));
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        return table.isUseableByPlayer(p);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        AltarRecipe r = table.recipe();
        int s = (int) table.starlight, pr = table.progress, t = r == null ? 0 : r.ticks, g = table.lastGather;
        for (Object o : crafters) {
            ICrafting c = (ICrafting) o;
            if (s != sentStarlight) c.sendProgressBarUpdate(this, 0, s);
            if (pr != sentProgress) c.sendProgressBarUpdate(this, 1, pr);
            if (t != sentTicks) c.sendProgressBarUpdate(this, 2, t);
            if (g != sentGather) c.sendProgressBarUpdate(this, 3, g);
        }
        sentStarlight = s;
        sentProgress = pr;
        sentTicks = t;
        sentGather = g;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int value) {
        // Values travel as shorts; starlight and gather stay well inside that.
        if (id == 0) starlight = value;
        else if (id == 1) progress = value;
        else if (id == 2) ticks = value;
        else if (id == 3) gather = value;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack stack = slot.getStack(), copy = stack.copy();
        if (index < 10) {
            if (!mergeItemStack(stack, 10, 46, true)) return null;
        } else {
            return null; // the grid's pattern is placed by hand
        }
        if (stack.stackSize == 0) slot.putStack(null);
        else slot.onSlotChanged();
        slot.onPickupFromSlot(player, stack);
        return copy;
    }
}
