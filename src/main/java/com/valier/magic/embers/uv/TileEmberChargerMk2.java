package com.valier.magic.embers.uv;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.hybrid.BlockHybrid;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberItem;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Charger Mk II (UV): a store of {@code chargerMk2Capacity} ember (receptors, emitter bursts) that charges ember
 * items, at most {@code chargerMk2Rate} ember a second shared by everything it charges.
 * <ul>
 * <li><b>Your whole inventory at once:</b> sneak-right-click it with an empty hand and, while you stay within
 * {@code chargerMk2Range} blocks, every ember item you carry (Mantle Jars, Grand Cartridges, worn ember gear) fills
 * together, the rate split evenly among them.</li>
 * <li><b>One item by pipe or hand:</b> an ember item in slot 0 is charged and moved to slot 1 when full, where pipes
 * take it out.</li>
 * </ul>
 * Works once a second (its rate scaled to the time since) while it has something to charge; sleeps otherwise, and
 * wakes on ember, an item or a player.
 */
public class TileEmberChargerMk2 extends TileInventory
    implements IEmberStorage, IEmberPacketTarget, BlockHybrid.HandUse {

    public static final int IN = 0, OUT = 1;
    private UUID charging;
    /** Self-tests: ember given to items, items filled in the slot, and the last inventory pass's item count. */
    public double given;
    public int filled, lastCount;

    public TileEmberChargerMk2() {
        super(2);
        ember = new EmberStorage(UvConfig.chargerCapacity);
    }

    static boolean isEmberItem(ItemStack s) {
        return s != null && s.getItem() instanceof IEmberItem;
    }

    static double room(ItemStack s) {
        IEmberItem e = (IEmberItem) s.getItem();
        return Math.max(0, e.getEmberCapacity(s) - e.getEmber(s));
    }

    /** Starts charging this player's inventory (sneak-right-click with an empty hand). */
    @Override
    public boolean use(EntityPlayer p) {
        if (!p.isSneaking() || p.getCurrentEquippedItem() != null) return false;
        charging = p.getUniqueID();
        p.addChatComponentMessage(
            new ChatComponentTranslation(
                "valiermagic.embers.uv.charger.start",
                Math.round(UvConfig.chargerRate),
                UvConfig.chargerRange));
        syncSoon();
        wake();
        return true;
    }

    /** The player being charged, if still online, in this world and in range; else null (and the session ends). */
    public EntityPlayer chargingPlayer() {
        if (charging == null || worldObj == null) return null;
        for (Object o : worldObj.playerEntities) if (o instanceof EntityPlayer p && charging.equals(p.getUniqueID())) {
            double r = UvConfig.chargerRange + 0.5;
            return p.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= r * r ? p : null;
        }
        return null;
    }

    /**
     * Gives up to {@code budget} ember from the store to every ember item in the player's inventory and armour, split
     * evenly (what one item can't take goes to the others); returns what was given.
     */
    public double chargeInventory(EntityPlayer p, double budget) {
        List<ItemStack> want = new ArrayList<>();
        for (ItemStack s : p.inventory.mainInventory) if (isEmberItem(s) && room(s) > 1e-9) want.add(s);
        for (ItemStack s : p.inventory.armorInventory) if (isEmberItem(s) && room(s) > 1e-9) want.add(s);
        lastCount = want.size();
        double left = Math.min(budget, ember.getEmber()), out = 0;
        for (int pass = 0; pass < 2 && left > 1e-9 && !want.isEmpty(); pass++) {
            double share = left / want.size();
            for (ItemStack s : new ArrayList<>(want)) {
                IEmberItem e = (IEmberItem) s.getItem();
                double put = e.addEmber(s, Math.min(share, left), false);
                left -= put;
                out += put;
                if (room(s) <= 1e-9) want.remove(s);
            }
        }
        if (out > 0) {
            ember.removeEmber(out, false);
            countOut(out);
            given += out;
            artWork(30);
            p.inventoryContainer.detectAndSendChanges();
            syncSoon();
        }
        return out;
    }

    @Override
    protected int serverWork(long now) {
        double budget = UvConfig.chargerRate / 20.0 * elapsed(now, 20);
        boolean work = false;
        // the slot: charge, then move it out when full
        ItemStack in = slots[IN];
        if (isEmberItem(in)) {
            if (room(in) > 1e-9 && ember.getEmber() > 1e-9) {
                IEmberItem e = (IEmberItem) in.getItem();
                double put = e.addEmber(in, Math.min(budget, ember.getEmber()), false);
                if (put > 0) {
                    ember.removeEmber(put, false);
                    countOut(put);
                    given += put;
                    artWork(30);
                    budget -= put;
                }
            }
            if (room(in) <= 1e-9 && slots[OUT] == null) {
                slots[OUT] = in;
                slots[IN] = null;
                filled++;
                onSlotsChanged();
            } else work = room(in) > 1e-9 && ember.getEmber() > 1e-9;
        }
        // the player's inventory
        if (charging != null) {
            EntityPlayer p = chargingPlayer();
            if (p == null || ember.getEmber() <= 1e-9) charging = null;
            else {
                chargeInventory(p, Math.max(0, budget));
                if (lastCount == 0) charging = null; // all full
                else work = true;
            }
            if (charging == null) syncSoon();
        }
        return work ? 20 : MagicScheduler.SLEEP;
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    // ---- ember in
    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return ember.getEmber() < ember.getEmberCapacity();
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    // ---- items
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot == IN && isEmberItem(s);
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { IN };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, IN };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { IN, OUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slot == IN && isEmberItem(s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == OUT;
    }

    @Override
    protected boolean showContents() {
        return true;
    }

    // ---- saving
    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (charging != null) tag.setString("Charging", charging.toString());
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        try {
            charging = tag.hasKey("Charging") ? UUID.fromString(tag.getString("Charging")) : null;
        } catch (IllegalArgumentException e) {
            charging = null;
        }
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        EntityPlayer p = chargingPlayer();
        if (charging != null && p != null) {
            t.setString("Who", p.getCommandSenderName());
            t.setInteger("N", lastCount);
        }
        ItemStack in = slots[IN];
        if (isEmberItem(in)) {
            IEmberItem e = (IEmberItem) in.getItem();
            t.setFloat("P", (float) (e.getEmber(in) / Math.max(1, e.getEmberCapacity(in))));
        }
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (t.hasKey("Who")) tip.add(EmbersWaila.tr("uv.charger.player", t.getString("Who"), t.getInteger("N")));
        else tip.add(EmbersWaila.tr("uv.charger.idle"));
        if (t.hasKey("P")) tip.add(EmbersWaila.tr("uv.charger.slot", pct(t.getFloat("P"))));
        tip.add(EmbersWaila.tr("uv.charger.rate", Math.round(UvConfig.chargerRate), UvConfig.chargerRange));
        super.wailaLines(t, tip, sneaking);
    }
}
