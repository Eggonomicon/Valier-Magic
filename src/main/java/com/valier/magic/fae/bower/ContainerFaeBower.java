package com.valier.magic.fae.bower;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.item.ItemFae;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Fairy Bower's menu (176 x 166; the art's positions are in docs/art-specs/phase2-fae.md): the Heir or Sovereign
 * slot
 * and the Sprite slot on the left, a column of five status lamps (haunt, fancy, hours, weather, room), the Sovereign's
 * life bar, the cycle's progress and nine output slots; the player's inventory below. Life, its maximum, the ticks
 * left in the cycle and the status bits go to the client as progress-bar values, only while the menu is open.
 */
public class ContainerFaeBower extends Container {

    /** Slot positions (the menu sheet matches them). */
    public static final int QUEEN_X = 26, QUEEN_Y = 22, MATE_X = 26, MATE_Y = 48, OUT_X = 98, OUT_Y = 17;

    public final TileFaeBower bower;
    private int sentLife = -1, sentMax = -1, sentLeft = -1, sentStatus = -1;
    @SideOnly(Side.CLIENT)
    public int life, maxLife, left, status;

    public ContainerFaeBower(InventoryPlayer inv, TileFaeBower bower) {
        this.bower = bower;
        addSlotToContainer(new Filtered(bower, TileFaeBower.QUEEN, QUEEN_X, QUEEN_Y));
        addSlotToContainer(new Filtered(bower, TileFaeBower.MATE, MATE_X, MATE_Y));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++)
            addSlotToContainer(new Output(bower, TileFaeBower.OUT + c + r * 3, OUT_X + c * 18, OUT_Y + r * 18));
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(inv, c, 8 + c * 18, 142));
    }

    static final class Filtered extends Slot {

        Filtered(TileFaeBower b, int i, int x, int y) {
            super(b, i, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack s) {
            return inventory.isItemValidForSlot(getSlotIndex(), s);
        }

        @Override
        public int getSlotStackLimit() {
            return getSlotIndex() == TileFaeBower.QUEEN ? 1 : 64;
        }
    }

    static final class Output extends Slot {

        Output(TileFaeBower b, int i, int x, int y) {
            super(b, i, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack s) {
            return false;
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        return bower.isUseableByPlayer(p);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        ItemStack q = bower.getStackInSlot(TileFaeBower.QUEEN);
        int l = bower.sovereign() == null ? 0 : bower.life(), m = ItemFae.maxLife(q), left = bower.ticksToCycle(),
            st = bower.status;
        for (Object o : crafters) {
            ICrafting c = (ICrafting) o;
            if (l != sentLife) c.sendProgressBarUpdate(this, 0, l);
            if (m != sentMax) c.sendProgressBarUpdate(this, 1, m);
            if (left != sentLeft) c.sendProgressBarUpdate(this, 2, left);
            if (st != sentStatus) c.sendProgressBarUpdate(this, 3, st);
        }
        sentLife = l;
        sentMax = m;
        sentLeft = left;
        sentStatus = st;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int value) {
        if (id == 0) life = value;
        else if (id == 1) maxLife = value;
        else if (id == 2) left = value;
        else if (id == 3) status = value;
    }

    /** The cycle's progress, 0 to 1 (client). */
    @SideOnly(Side.CLIENT)
    public double progress() {
        int c = Math.max(1, FaeConfig.cycleTicks);
        return maxLife <= 0 ? 0 : Math.max(0, Math.min(1, 1 - left / (double) c));
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack stack = slot.getStack(), copy = stack.copy();
        int own = TileFaeBower.SIZE;
        if (index < own) {
            if (!mergeItemStack(stack, own, own + 36, true)) return null;
        } else if (ItemFae.is(stack, ItemFae.HEIR) || ItemFae.is(stack, ItemFae.SOVEREIGN)) {
            if (bower.getStackInSlot(TileFaeBower.QUEEN) != null || !mergeItemStack(stack, 0, 1, false)) return null;
        } else if (ItemFae.is(stack, ItemFae.SPRITE)) {
            if (!mergeItemStack(stack, 1, 2, false)) return null;
        } else return null;
        if (stack.stackSize == 0) slot.putStack(null);
        else slot.onSlotChanged();
        return copy;
    }
}
