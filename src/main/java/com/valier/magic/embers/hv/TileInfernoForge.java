package com.valier.magic.embers.hv;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketPower;

/**
 * Inferno Forge (HV, a 3x3 multiblock as in Embers): tempers hosts from level 4 to 5 and 5 to 6, after the Dawnstone
 * Anvil (to 2) and the Starforge (to 4). A heat-full host and (level + 1) Ember Crystals go in; the forge burns
 * {@code infernoEmber} x 1.6^(level - 4) ember over {@code infernoTime} ticks and the tempered host comes out.
 */
public class TileInfernoForge extends TileInventory implements IEmberStorage {

    public static final int HOST = 0, CRYSTALS = 1, OUT = 2, FIRST_LEVEL = 4, LAST_LEVEL = 5;
    private int progress;
    /** Self-tests: tempers done. */
    public int tempered;

    public TileInfernoForge() {
        super(3);
        ember = new EmberStorage(EmbersConfig.infernoCapacity);
    }

    public static boolean handles(int level) {
        return level >= FIRST_LEVEL && level <= LAST_LEVEL;
    }

    public static double emberCost(int level) {
        return EmbersConfig.infernoEmber * SocketPower.tierBase(level - FIRST_LEVEL);
    }

    public static int crystals(int level) {
        return level + 1;
    }

    /** Why it can't work now ("" when it can): a lang key suffix for WAILA. */
    public String state() {
        ItemStack host = slots[HOST];
        if (host == null) return "empty";
        if (slots[OUT] != null) return "full";
        int lv = SocketHosts.level(host);
        if (!handles(lv)) return "level";
        if (!SocketHosts.canTemper(host)) return "heat";
        ItemStack c = slots[CRYSTALS];
        if (c == null || c.getItem() != Content.crystalEmber || c.stackSize < crystals(lv)) return "crystals";
        return "";
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    protected int serverWork(long now) {
        if (!state().isEmpty()) {
            if (progress != 0) {
                progress = 0;
                markDirty();
            }
            return MagicScheduler.SLEEP;
        }
        int lv = SocketHosts.level(slots[HOST]);
        double perTick = emberCost(lv) / EmbersConfig.infernoTime;
        int k = Math.min(elapsed(now, 10), EmbersConfig.infernoTime - progress);
        k = (int) Math.min(k, Math.floor(ember.getEmber() / perTick + 1e-9));
        if (k <= 0) return 10; // waiting for ember (arriving ember wakes it)
        ember.removeEmber(k * perTick, false);
        countOut(k * perTick);
        progress += k;
        artWork(15);
        if (progress < EmbersConfig.infernoTime) {
            markDirty();
            return 5;
        }
        progress = 0;
        ItemStack out = slots[HOST].copy();
        SocketHosts.temper(out);
        decrStackSize(CRYSTALS, crystals(lv));
        slots[HOST] = null;
        slots[OUT] = out;
        tempered++;
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.fizz", 0.8f, 0.6f);
        EmbersNet.fx(worldObj, 0, xCoord + 0.5, yCoord + 1.3, zCoord + 0.5);
        onSlotsChanged();
        return MagicScheduler.SLEEP;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        if (slot == HOST) return SocketHosts.hasHeat(s);
        return slot == CRYSTALS && s.getItem() == Content.crystalEmber;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { HOST, CRYSTALS };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, HOST, CRYSTALS };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { HOST, CRYSTALS, OUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return (slot == HOST && slots[HOST] == null || slot == CRYSTALS) && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == OUT;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return true;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Progress", progress);
        tag.setInteger("Tempered", tempered);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        progress = tag.getInteger("Progress");
        tempered = tag.getInteger("Tempered");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        EmbersWaila.putHost(t, slots[HOST]);
        String st = state();
        t.setString("St", st);
        ItemStack host = slots[HOST];
        if (host != null) {
            int lv = SocketHosts.level(host);
            t.setInteger("Lv", lv);
            t.setInteger("Need", crystals(lv));
            if (handles(lv)) t.setDouble("Cost", emberCost(lv));
        }
        t.setFloat("P", progress / (float) Math.max(1, EmbersConfig.infernoTime));
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String st = t.getString("St");
        if (st.isEmpty()) tip.add(EmbersWaila.tr("inferno.working", t.getInteger("Lv") + 1, pct(t.getFloat("P"))));
        else tip.add(EmbersWaila.tr("inferno." + st, t.getInteger("Need"), FIRST_LEVEL, LAST_LEVEL));
        if (t.hasKey("Cost")) tip.add(EmbersWaila.tr("inferno.cost", fmt(t.getDouble("Cost")), t.getInteger("Need")));
        EmbersWaila.hostLines(t, tip, sneaking);
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
