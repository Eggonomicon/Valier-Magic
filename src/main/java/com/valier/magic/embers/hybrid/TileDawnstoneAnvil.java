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
 * <p>
 * Other packages add anvil work through {@link #EXTENSIONS}, tried before the anvil's own (forged tools: assembling a
 * head, binding and handle, swapping a part, repairing); a third slot, {@link #EXTRA}, only takes what an extension
 * accepts (a tool's third part).
 */
public class TileDawnstoneAnvil extends TileInventory implements BlockHybrid.HandUse {

    public static final int HOST = 0, MATERIAL = 1, EXTRA = 2;
    /** The anvil tempers to level 2 at most; the Starforge (MV) goes on to levels 3 and 4. */
    public static final int MAX_LEVEL = 2;
    /** Self-tests: strikes that did something. */
    public int prepared, tempered;

    public TileDawnstoneAnvil() {
        super(3);
    }

    /**
     * Anvil work another package adds (forged tools: assembling, swapping a part, repairing). Each strike of the hammer
     * asks the extensions in order before the anvil's own preparing and tempering.
     */
    public interface Extension {

        /** Can {@code s} go into {@code slot} for this extension's work (on top of the anvil's own rules)? */
        boolean accepts(TileDawnstoneAnvil anvil, int slot, ItemStack s);

        /**
         * One strike of the hammer by {@code striker} (null when no player struck it); true if it did something (the
         * anvil then rings and syncs).
         */
        boolean strike(TileDawnstoneAnvil anvil, EntityPlayer striker);

        /** The WAILA hint ({@code valiermagic.embers.waila.anvil.<hint>}) for what is on the anvil now, or null. */
        String hint(TileDawnstoneAnvil anvil);
    }

    public static final java.util.List<Extension> EXTENSIONS = new java.util.ArrayList<>();

    private boolean extensionAccepts(int slot, ItemStack s) {
        for (Extension x : EXTENSIONS) if (x.accepts(this, slot, s)) return true;
        return false;
    }

    /** Ember Crystals a host needs to be tempered from its current level. */
    public static int crystalsToTemper(ItemStack host) {
        return SocketHosts.level(host) + 1;
    }

    @Override
    public boolean use(EntityPlayer p) {
        ItemStack held = p.getCurrentEquippedItem();
        if (held == null || held.getItem() != Content.tinkerHammer) return false;
        return strike(p);
    }

    /** One strike of the hammer, not by a player; true if it did something. */
    public boolean strike() {
        return strike(null);
    }

    /** One strike of the hammer by {@code by} (may be null): an extension's work, else prepare or temper the host. */
    public boolean strike(EntityPlayer by) {
        boolean done = false;
        for (Extension x : EXTENSIONS) if (x.strike(this, by)) {
            done = true;
            break;
        }
        ItemStack host = slots[HOST], mat = slots[MATERIAL];
        if (!done && host != null && mat != null) {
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
        }
        if (done) {
            worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.anvil_use", 0.8f, 1.1f);
            EmbersNet.fx(worldObj, 2, xCoord + 0.5, yCoord + 1.05, zCoord + 0.5);
            artWork(30);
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
        for (Extension x : EXTENSIONS) {
            String h = x.hint(this);
            if (h != null) {
                hint = h;
                break;
            }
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
        if (slot == HOST) return SocketHosts.isHostItem(s) || extensionAccepts(slot, s);
        if (slot == MATERIAL) return s.getItem() == Content.ancientMotiveCore || s.getItem() == Content.crystalEmber
            || extensionAccepts(slot, s);
        return slot == EXTRA && extensionAccepts(slot, s);
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { HOST, MATERIAL, EXTRA };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { HOST, MATERIAL, EXTRA };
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
