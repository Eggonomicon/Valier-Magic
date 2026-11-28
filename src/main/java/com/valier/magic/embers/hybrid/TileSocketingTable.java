package com.valier.magic.embers.hybrid;

import net.minecraft.item.ItemStack;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketTypes;

/**
 * Socketing Table (LV, both schools): where anything above Steam tier is socketed, sockets are raised, and socketed
 * items come out, each for ember and starlight.
 * <ul>
 * <li>Slot 0: the host (heat-bearing tool, weapon or armour). Slot 1: a socketable, or a Socket Frame.</li>
 * <li>Socketable: goes into a free socket of its tier; {@code socketEmber} ember and {@code socketStarlight} starlight
 * x 1.6^tier.</li>
 * <li>Socket Frame of tier T: raises a socket below T to T; twice that cost.</li>
 * <li>With a redstone signal: takes the host's last socketed item out instead (half the cost of its tier), grade and
 * NBT kept.</li>
 * <li>A socketable alone in slot 0 with a Socket Frame one tier above it: raised to the frame's tier, its own NBT
 * kept (by hand).</li>
 * <li>The host goes to slot 2, a removed item to slot 3. Pipes put hosts and socketables in and take slots 2 and 3
 * out.</li>
 * </ul>
 * It works only when something changes (an item, ember or starlight arriving, a neighbour) and sleeps otherwise.
 */
public class TileSocketingTable extends TileHybrid {

    public static final int HOST = 0, PART = 1, OUT = 2, REMOVED = 3;
    /** Self-tests: jobs done. */
    public int socketed, raised, removed, tuned;

    public TileSocketingTable() {
        super(4, 8000, 400);
    }

    public static double emberCost(int tier) {
        return EmbersConfig.socketEmber * SocketPower.tierBase(tier);
    }

    public static double starlightCost(int tier) {
        return EmbersConfig.socketStarlight * SocketPower.tierBase(tier);
    }

    @Override
    protected int serverWork(long now) {
        if (slots[HOST] != null && !SocketHosts.hasHeat(slots[HOST]) && SocketTypes.of(slots[HOST]) != null)
            return tune();
        ItemStack host = slots[HOST];
        if (host == null || slots[OUT] != null || !SocketHosts.hasHeat(host)) return MagicScheduler.SLEEP;
        boolean unsocket = worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord);
        double e, s;
        int job; // 0 socket, 1 raise, 2 remove
        ItemStack part = slots[PART];
        if (unsocket) {
            int t = SocketHosts.lastTier(host);
            if (t < 0 || slots[REMOVED] != null) return MagicScheduler.SLEEP;
            e = emberCost(t) / 2;
            s = starlightCost(t) / 2;
            job = 2;
        } else if (part != null && part.getItem() instanceof ItemSocketFrame) {
            int t = part.getItemDamage();
            if (!canRaise(host, t)) return MagicScheduler.SLEEP;
            e = emberCost(t) * 2;
            s = starlightCost(t) * 2;
            job = 1;
        } else if (part != null && SocketTypes.of(part) != null) {
            if (!SocketHosts.canInsert(host, part)) return MagicScheduler.SLEEP;
            int t = SocketHosts.tierOf(part);
            e = emberCost(t);
            s = starlightCost(t);
            job = 0;
        } else return MagicScheduler.SLEEP;
        boolean neighbours = pullStarlight(s);
        if (!pay(e, s)) return neighbours ? 20 : MagicScheduler.SLEEP; // waits for ember (wakes) or starlight (polls)
        ItemStack out = host.copy();
        switch (job) {
            case 0 -> {
                SocketHosts.insert(out, part);
                decrStackSize(PART, 1);
                socketed++;
            }
            case 1 -> {
                SocketHosts.raiseSocket(out, part.getItemDamage());
                decrStackSize(PART, 1);
                raised++;
            }
            default -> {
                slots[REMOVED] = SocketHosts.removeLast(out);
                removed++;
            }
        }
        slots[HOST] = null;
        slots[OUT] = out;
        onSlotsChanged();
        return MagicScheduler.SLEEP;
    }

    /**
     * Tier-up: a socketable alone in slot 0 and a Socket Frame one tier above it in slot 1 = the socketable at the
     * frame's tier, its own NBT (grade, crystal stats) kept; the frame's cost.
     */
    private int tune() {
        ItemStack gem = slots[HOST], frame = slots[PART];
        if (slots[OUT] != null || frame == null || !(frame.getItem() instanceof ItemSocketFrame))
            return MagicScheduler.SLEEP;
        int t = frame.getItemDamage();
        if (SocketHosts.tierOf(gem) != t - 1) return MagicScheduler.SLEEP;
        boolean neighbours = pullStarlight(starlightCost(t) * 2);
        if (!pay(emberCost(t) * 2, starlightCost(t) * 2)) return neighbours ? 20 : MagicScheduler.SLEEP;
        slots[OUT] = SocketHosts.withTier(gem, t);
        decrStackSize(HOST, 1);
        decrStackSize(PART, 1);
        tuned++;
        onSlotsChanged();
        return MagicScheduler.SLEEP;
    }

    static boolean canRaise(ItemStack host, int tier) {
        for (int i = 0; i < SocketHosts.slots(host); i++) if (SocketHosts.socketTier(host, i) < tier) return true;
        return false;
    }

    @Override
    public void neighborChanged() {
        wake(); // redstone switches between socketing and taking out
    }

    // ---- hands and pipes
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        // slot 0 also takes a lone socketable by hand, for a tier-up with a frame
        if (slot == HOST) return SocketHosts.hasHeat(s) || SocketTypes.of(s) != null;
        if (slot == PART) return s.getItem() instanceof ItemSocketFrame || SocketTypes.of(s) != null;
        return false;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { HOST, PART };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, REMOVED, HOST, PART };
    }

    @Override
    public int getInventoryStackLimit() {
        return 16;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { HOST, PART, OUT, REMOVED };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        if (slot == HOST) return SocketHosts.hasHeat(s); // pipes: hosts into slot 0, socketables and frames into slot 1
        return slot == PART && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == OUT || slot == REMOVED;
    }
}
