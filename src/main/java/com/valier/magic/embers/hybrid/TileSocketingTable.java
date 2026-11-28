package com.valier.magic.embers.hybrid;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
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
        this(8000, 400);
    }

    /** A socketing station with its own ember and starlight store (the Celestial Socketing Altar). */
    protected TileSocketingTable(double ember, double starlight) {
        super(4, ember, starlight);
    }

    public static double emberCost(int tier) {
        return EmbersConfig.socketEmber * SocketPower.tierBase(tier);
    }

    public static double starlightCost(int tier) {
        return EmbersConfig.socketStarlight * SocketPower.tierBase(tier);
    }

    /** Job kinds. */
    public static final String SOCKET = "socket", RAISE = "raise", REMOVE = "remove", TUNE = "tune";

    /**
     * What the table would do now, from its slots and redstone: tune (a socketable alone with a frame one tier up),
     * take the last item out (redstone), raise a socket (a frame), or socket (a socketable); null if nothing fits.
     */
    /** The highest socket tier this station works (EV: 4); the Celestial Socketing Altar goes higher. */
    public int maxTier() {
        return 4;
    }

    @Override
    public Job job() {
        Job j = job0();
        return j != null && j.tier > maxTier() ? null : j;
    }

    /** True if a job would run but needs a higher station (WAILA says so). */
    public boolean needsHigherStation() {
        Job j = job0();
        return j != null && j.tier > maxTier();
    }

    private Job job0() {
        ItemStack host = slots[HOST], part = slots[PART];
        if (host == null || slots[OUT] != null) return null;
        if (!SocketHosts.hasHeat(host)) {
            if (SocketTypes.of(host) == null || part == null || !(part.getItem() instanceof ItemSocketFrame))
                return null;
            int t = part.getItemDamage();
            if (SocketHosts.tierOf(host) != t - 1) return null;
            return new Job(TUNE, host, t, emberCost(t) * 2, starlightCost(t) * 2);
        }
        if (worldObj != null && worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord)) {
            int t = SocketHosts.lastTier(host);
            if (t < 0 || slots[REMOVED] != null) return null;
            return new Job(REMOVE, host, t, emberCost(t) / 2, starlightCost(t) / 2);
        }
        if (part != null && part.getItem() instanceof ItemSocketFrame) {
            int t = part.getItemDamage();
            if (!canRaise(host, t)) return null;
            return new Job(RAISE, part, t, emberCost(t) * 2, starlightCost(t) * 2);
        }
        if (part != null && SocketTypes.of(part) != null) {
            if (!SocketHosts.canInsert(host, part)) return null;
            int t = SocketHosts.tierOf(part);
            return new Job(SOCKET, part, t, emberCost(t), starlightCost(t));
        }
        return null;
    }

    @Override
    protected int serverWork(long now) {
        Job j = job();
        if (j == null) return MagicScheduler.SLEEP;
        boolean neighbours = pullStarlight(j.starlight);
        // short: wait for ember (arriving ember wakes it) or poll the neighbours for starlight
        if (!pay(j.ember, j.starlight)) return neighbours ? 20 : MagicScheduler.SLEEP;
        ItemStack host = slots[HOST], part = slots[PART];
        if (TUNE.equals(j.kind)) {
            // tier-up: the socketable at the frame's tier, its own NBT (grade, crystal stats) kept
            slots[OUT] = SocketHosts.withTier(host, j.tier);
            decrStackSize(HOST, 1);
            decrStackSize(PART, 1);
            tuned++;
        } else {
            ItemStack out = host.copy();
            if (SOCKET.equals(j.kind)) {
                SocketHosts.insert(out, part);
                decrStackSize(PART, 1);
                socketed++;
            } else if (RAISE.equals(j.kind)) {
                SocketHosts.raiseSocket(out, j.tier);
                decrStackSize(PART, 1);
                raised++;
            } else {
                slots[REMOVED] = SocketHosts.removeLast(out);
                removed++;
            }
            slots[HOST] = null;
            slots[OUT] = out;
        }
        onSlotsChanged();
        return MagicScheduler.SLEEP;
    }

    @Override
    protected String idleKey() {
        return "table.idle";
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setBoolean("Uns", worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord));
        t.setBoolean("Higher", needsHigherStation());
        t.setInteger("Max", maxTier());
        EmbersWaila.putHost(t, slots[HOST]);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (t.getBoolean("Higher")) tip.add(EmbersWaila.tr("table.higher", t.getInteger("Max")));
        if (t.getBoolean("Uns")) tip.add(EmbersWaila.tr("table.unsocket"));
        EmbersWaila.hostLines(t, tip, sneaking);
        super.wailaLines(t, tip, sneaking);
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
