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
    /** The Arcane Bower's shard slot, and the target button (an item icon) above the arrow. */
    public static final int FUEL_X = 70, FUEL_Y = 55, TARGET_X = 69, TARGET_Y = 16;
    /** Buttons (Container.enchantItem ids): the target on, and back. */
    public static final int BUTTON_NEXT = 0, BUTTON_BACK = 1;
    /** Bower slots in this menu (11; 12 with the Arcane Bower's shard slot). */
    public final int own;

    public final TileFaeBower bower;
    private int sentLife = -1, sentMax = -1, sentLeft = -1, sentStatus = -1, sentTarget = -1, sentMet = -1,
        sentFuel = -1;
    @SideOnly(Side.CLIENT)
    public int life, maxLife, left, status, target, metNow, fuel;

    public ContainerFaeBower(InventoryPlayer inv, TileFaeBower bower) {
        this.bower = bower;
        addSlotToContainer(new Filtered(bower, TileFaeBower.QUEEN, QUEEN_X, QUEEN_Y));
        addSlotToContainer(new Filtered(bower, TileFaeBower.MATE, MATE_X, MATE_Y));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++)
            addSlotToContainer(new Output(bower, TileFaeBower.OUT + c + r * 3, OUT_X + c * 18, OUT_Y + r * 18));
        if (bower.kind() != TileFaeBower.ELECTRIC)
            addSlotToContainer(new Filtered(bower, TileFaeBower.FUEL, FUEL_X, FUEL_Y));
        own = inventorySlots.size();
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
        int tg = bower.targetIndex();
        if (com.valier.magic.fae.mirror.Mirror.available() && MirrorRun.sovereign(q)) {
            l = MirrorRun.health(q, false);
            m = MirrorRun.health(q, true);
        }
        int mt = bower.targetMet() ? 1 : 0;
        int fu = fuelShown();
        for (Object o : crafters) {
            ICrafting c = (ICrafting) o;
            if (l != sentLife) c.sendProgressBarUpdate(this, 0, l);
            if (m != sentMax) c.sendProgressBarUpdate(this, 1, m);
            if (left != sentLeft) c.sendProgressBarUpdate(this, 2, left);
            if (st != sentStatus) c.sendProgressBarUpdate(this, 3, st);
            if (tg != sentTarget) c.sendProgressBarUpdate(this, 4, tg);
            if (mt != sentMet) c.sendProgressBarUpdate(this, 5, mt);
            if (fu != sentFuel) c.sendProgressBarUpdate(this, 6, fu);
        }
        sentTarget = tg;
        sentMet = mt;
        sentFuel = fu;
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
        else if (id == 4) target = value;
        else if (id == 5) metNow = value;
        else if (id == 6) fuel = value;
    }

    /**
     * What the menu shows for fuel: the Electric Bower's charge in hundredths of a cycle; the Arcane's shard cycles.
     */
    int fuelShown() {
        if (bower instanceof TileFaeBowerElectric e)
            return (int) Math.min(Short.MAX_VALUE, e.eu * 100 / Math.max(1, TileFaeBowerElectric.perCycle()));
        if (bower instanceof TileFaeBowerArcane a) return Math.min(Short.MAX_VALUE, a.shardCycles);
        return bower.storedWork;
    }

    /** The target buttons (sent by the client as an enchant click). */
    @Override
    public boolean enchantItem(EntityPlayer p, int id) {
        if (id == BUTTON_NEXT || id == BUTTON_BACK) {
            bower.stepTarget(id == BUTTON_NEXT ? 1 : -1);
            return true;
        }
        return false;
    }

    /** The cycle's progress, 0 to 1 (client). */
    @SideOnly(Side.CLIENT)
    public double progress() {
        int c = Math.max(1, FaeConfig.cycleTicks);
        if (com.valier.magic.fae.mirror.Mirror.available()
            && MirrorRun.sovereign(bower.getStackInSlot(TileFaeBower.QUEEN)))
            c = Math.max(1, com.valier.magic.fae.mirror.MirrorConfig.cycleTicks);
        return maxLife <= 0 || (status & TileFaeBower.STOPS) != 0 ? 0 : Math.max(0, Math.min(1, 1 - left / (double) c));
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack stack = slot.getStack(), copy = stack.copy();
        if (index < own) {
            if (!mergeItemStack(stack, own, own + 36, true)) return null;
        } else if (bower.isItemValidForSlot(TileFaeBower.QUEEN, stack)) {
            if (bower.getStackInSlot(TileFaeBower.QUEEN) != null || !mergeItemStack(stack, 0, 1, false)) return null;
        } else if (bower.isItemValidForSlot(TileFaeBower.MATE, stack)) {
            if (!mergeItemStack(stack, 1, 2, false)) return null;
        } else if (own > TileFaeBower.FUEL && bower.fuelItem(stack)) {
            if (!mergeItemStack(stack, TileFaeBower.FUEL, TileFaeBower.FUEL + 1, false)) return null;
        } else return null;
        if (stack.stackSize == 0) slot.putStack(null);
        else slot.onSlotChanged();
        return copy;
    }
}
