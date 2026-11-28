package com.valier.magic.embers.hybrid;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.socket.SocketHosts;

/**
 * Dawnstone Anvil (Steam, Embers): where hosts are prepared and tempered, as in Embers. Put the tool, weapon or armour
 * piece on it (right-click), then its material, and strike with the Tinker's Hammer:
 * <ul>
 * <li>with an Ancient Motive Core: the host learns to take heat;</li>
 * <li>with Ember Crystals, when its heat is full: tempered to the next level, for (level + 1) crystals, up to level 2
 * (the Starforge takes levels 3 and 4).</li>
 * </ul>
 * An empty hand takes the host back, then any material left. Pipes may fill both slots and take the host out once the
 * material is used up. It never ticks.
 */
public class TileDawnstoneAnvil extends TileInventory implements BlockHybrid.HandUse {

    public static final int HOST = 0, MATERIAL = 1;
    /** The anvil tempers to level 2 at most; the Starforge (MV) goes on to levels 3 and 4. */
    public static final int MAX_LEVEL = 2;
    /** Self-tests: strikes that did something. */
    public int prepared, tempered;

    public TileDawnstoneAnvil() {
        super(2);
    }

    /** Ember Crystals a host needs to be tempered from its current level. */
    public static int crystalsToTemper(ItemStack host) {
        return SocketHosts.level(host) + 1;
    }

    @Override
    public boolean use(EntityPlayer p) {
        ItemStack held = p.getCurrentEquippedItem();
        if (held == null || held.getItem() != Content.tinkerHammer) return false;
        return strike();
    }

    /** One strike of the hammer; true if it prepared or tempered the host. */
    public boolean strike() {
        ItemStack host = slots[HOST], mat = slots[MATERIAL];
        if (host == null || mat == null) return false;
        boolean done = false;
        if (mat.getItem() == Content.ancientMotiveCore && !SocketHosts.hasHeat(host)) {
            done = SocketHosts.enableHeat(host);
            if (done) {
                decrStackSize(MATERIAL, 1);
                prepared++;
            }
        } else if (mat.getItem() == Content.crystalEmber && SocketHosts.level(host) < MAX_LEVEL
            && SocketHosts.canTemper(host)
            && mat.stackSize >= crystalsToTemper(host)) {
                int n = crystalsToTemper(host);
                done = SocketHosts.temper(host);
                if (done) {
                    decrStackSize(MATERIAL, n);
                    tempered++;
                }
            }
        if (done) {
            worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.anvil_use", 0.8f, 1.1f);
            EmbersNet.fx(worldObj, 2, xCoord + 0.5, yCoord + 1.05, zCoord + 0.5);
            onSlotsChanged();
        }
        return done;
    }

    // ---- WAILA: the host, and what the next strike does or what is missing

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        ItemStack host = slots[HOST], mat = slots[MATERIAL];
        EmbersWaila.putHost(t, host);
        String hint;
        int n = 0;
        if (host == null) hint = "empty";
        else if (!SocketHosts.hasHeat(host))
            hint = mat != null && mat.getItem() == Content.ancientMotiveCore ? "prepare" : "needcore";
        else if (SocketHosts.level(host) >= MAX_LEVEL) hint = "maxed";
        else if (!SocketHosts.canTemper(host)) hint = "heat";
        else {
            n = crystalsToTemper(host);
            hint = mat != null && mat.getItem() == Content.crystalEmber && mat.stackSize >= n ? "temper" : "crystals";
        }
        t.setString("Hint", hint);
        t.setInteger("N", n);
        t.setInteger("Max", MAX_LEVEL);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String hint = t.getString("Hint");
        tip.add(EmbersWaila.tr("anvil." + hint, t.getInteger("N"), t.getInteger("Max")));
        if (!"needcore".equals(hint) && !"prepare".equals(hint)) EmbersWaila.hostLines(t, tip, sneaking);
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        if (slot == HOST) return SocketHosts.isHostItem(s);
        return slot == MATERIAL && (s.getItem() == Content.ancientMotiveCore || s.getItem() == Content.crystalEmber);
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { HOST, MATERIAL };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { HOST, MATERIAL };
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { HOST, MATERIAL };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return isItemValidForSlot(slot, s) && (slot != HOST || slots[HOST] == null);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == HOST && slots[MATERIAL] == null;
    }
}
