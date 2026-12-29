package com.valier.magic.confluence.automata;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * The Automaton Dock (1.4): workers in a workplace that holds it top up their ember and starlight from it every 5 s,
 * and use its 27 slots (seeds in, harvests and dug blocks out). Ember comes in by emitters, starlight by lenses or the
 * Starlight Network; items by hand (it opens like a chest), hoppers and pipes. It has no work of its own.
 */
public class TileAutomatonDock extends TileBase
    implements IEmberStorage, IEmberPacketTarget, IStarlightHandler, IInventory {

    public final StarlightStorage starlight = new StarlightStorage(50_000);
    final ItemStack[] slots = new ItemStack[27];

    public TileAutomatonDock() {
        ember = new EmberStorage(100_000);
    }

    @Override
    public String costPart() {
        return "Automata";
    }

    @Override
    protected int serverWork(long now) {
        return MagicScheduler.SLEEP;
    }

    @Override
    protected void onEmberChanged() {}

    /** Gives up to {@code want} ember (or starlight); returns how much. */
    public double give(double want, boolean isEmber) {
        if (want <= 0) return 0;
        if (isEmber) return removeEmber(Math.min(want, getEmber()), false);
        double n = Math.min(want, starlight.getStarlight());
        starlight.removeStarlight(n, false);
        return n;
    }

    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return getEmber() < getEmberCapacity();
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    // ---- inventory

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
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        ItemStack s = slots[i];
        slots[i] = null;
        return s;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        slots[i] = s;
        if (s != null && s.stackSize > getInventoryStackLimit()) s.stackSize = getInventoryStackLimit();
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return "tile.valiermagic.automaton_dock.name";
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
        return worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && p.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        return true;
    }

    // ---- WAILA and NBT

    @Override
    public void wailaData(NBTTagCompound t) {
        t.setDouble("Star", starlight.getStarlight());
        super.wailaData(t);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(StatCollector.translateToLocalFormatted("valiermagic.lantern.starlight", (int) t.getDouble("Star")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("Star", starlight.getStarlight());
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < slots.length; i++) if (slots[i] != null) {
            NBTTagCompound t = slots[i].writeToNBT(new NBTTagCompound());
            t.setByte("Slot", (byte) i);
            l.appendTag(t);
        }
        tag.setTag("Items", l);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        starlight.setStarlight(tag.getDouble("Star"));
        java.util.Arrays.fill(slots, null);
        NBTTagList l = tag.getTagList("Items", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            int s = t.getByte("Slot") & 255;
            if (s < slots.length) slots[s] = ItemStack.loadItemStackFromNBT(t);
        }
    }

    /** Client: the ember last seen, and until when it shows as charging. */
    private double seen;
    private long chargingUntil;

    /** It lost ember: it is recharging an automaton. */
    @Override
    protected void clientState() {
        double e = getEmber();
        if (e < seen - 0.5 && worldObj != null) chargingUntil = worldObj.getTotalWorldTime() + 60;
        seen = e;
    }

    public boolean shownWorking() {
        return worldObj != null && worldObj.getTotalWorldTime() < chargingUntil;
    }

}
