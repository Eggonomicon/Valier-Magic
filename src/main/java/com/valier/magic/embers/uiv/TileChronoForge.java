package com.valier.magic.embers.uiv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.hybrid.TileHybrid;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketPower;

/**
 * Chrono Forge (UIV, both arts, a 3x3 multiblock of Transcendent Sunsteel): tempers hosts from level 6 to 7 and 7 to 8,
 * after the Dawnstone Anvil (to 2), the Starforge (to 4) and the Inferno Forge (to 6). A heat-full host and
 * (level - 5) Time Crystals go in; over {@code chronoTime} ticks it burns {@code chronoEmber} x 1.6^(level - 2) ember
 * and {@code chronoStarlight} x 1.6^(level - 2) starlight, and the tempered host comes out. It never goes past the
 * socket cap ({@link SocketHosts#maxSlots}, 8 sockets): a host with no socket left to open is refused.
 * <p>
 * Ember comes in on any block of it (receptors, a taking Lattice Node beside it), starlight from any starlight store
 * beside it or pushed in. Pipes put hosts and crystals into the centre and take the tempered host out. It sleeps when
 * it has nothing to do; ember, starlight, items or a neighbour wake it.
 */
public class TileChronoForge extends TileHybrid {

    public static final int HOST = 0, CATALYST = 1, OUT = 2, FIRST_LEVEL = 6, LAST_LEVEL = 7;
    private int progress;
    /** Self-tests: tempers done, ember and starlight burnt. */
    public int tempered;
    public double burntEmber, burntStarlight;
    /** The blocks around the forge's nine as {x, y, z, own x offset, own z offset, direction}; null = look again. */
    private List<int[]> around;

    public TileChronoForge() {
        super(3, UivConfig.chronoCapacity, UivConfig.chronoStarlightCapacity);
    }

    /** Can the Chrono Forge temper a host from {@code level}? (6 -> 7 and 7 -> 8) */
    public static boolean handles(int level) {
        return level >= FIRST_LEVEL && level <= LAST_LEVEL;
    }

    public static double emberCost(int level) {
        return UivConfig.chronoEmber * SocketPower.tierBase(level - 2);
    }

    public static double starlightCost(int level) {
        return UivConfig.chronoStarlight * SocketPower.tierBase(level - 2);
    }

    /** Time Crystals a temper from {@code level} takes: 1 for level 7, 2 for level 8. */
    public static int crystals(int level) {
        return Math.max(1, level - 5);
    }

    /** Why it can't work now ("" when it can): a lang key suffix for WAILA. */
    public String state() {
        ItemStack host = slots[HOST];
        if (host == null) return "empty";
        if (slots[OUT] != null) return "full";
        int lv = SocketHosts.level(host);
        if (!handles(lv)) return "level";
        if (lv >= SocketHosts.maxSlots(host)) return "cap";
        if (!SocketHosts.canTemper(host)) return "heat";
        ItemStack c = slots[CATALYST];
        if (c == null || c.getItem() != UivContent.timeCrystal || c.stackSize < crystals(lv)) return "crystals";
        return "";
    }

    @Override
    public Job job() {
        if (!state().isEmpty()) return null;
        int lv = SocketHosts.level(slots[HOST]);
        return new Job("temper", slots[HOST], lv + 1, emberCost(lv), starlightCost(lv));
    }

    @Override
    protected String idleKey() {
        return "uiv.chrono.idle";
    }

    // ---- starlight from the stores around its nine blocks

    List<int[]> around() {
        if (around != null) return around;
        List<int[]> l = new ArrayList<>();
        int[][] own = new int[9][];
        own[0] = new int[] { 0, 0 };
        for (int i = 0; i < 8; i++) own[i + 1] = BlockEmberBore.EDGES[i];
        for (int[] o : own) for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int dx = o[0] + d.offsetX, dz = o[1] + d.offsetZ;
            if (d.offsetY == 0 && Math.abs(dx) <= 1 && Math.abs(dz) <= 1) continue; // inside the 3x3
            l.add(new int[] { xCoord + o[0], yCoord, zCoord + o[1], d.ordinal() });
        }
        around = l;
        return l;
    }

    @Override
    public void neighborChanged() {
        around = null;
        super.neighborChanged();
    }

    /** Pulls starlight from the stores beside it up to {@code want} held; true if any is there. */
    private boolean pullAround(double want) {
        boolean any = false;
        for (int[] a : around()) {
            IStarlightStorage s = StarlightApi.storage(worldObj, a[0], a[1], a[2], ForgeDirection.getOrientation(a[3]));
            if (s == null || s == starlight) continue;
            any = true;
            double room = Math.min(want, starlight.getMaxStarlight()) - starlight.getStarlight();
            // straight into the store (its add would wake the forge, which is already at work)
            if (room > 0) starlight.setStarlight(starlight.getStarlight() + s.removeStarlight(room, false));
        }
        return any;
    }

    // ---- work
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
        int time = Math.max(1, UivConfig.chronoTime);
        double perE = emberCost(lv) / time, perS = starlightCost(lv) / time;
        int k = Math.min(elapsed(now, 10), time - progress);
        boolean near = true;
        if (starlight.getStarlight() + 1e-9 < perS * k) near = pullAround(perS * Math.min(time - progress, 40));
        k = (int) Math.min(k, Math.floor(ember.getEmber() / perE + 1e-9));
        k = (int) Math.min(k, Math.floor(starlight.getStarlight() / perS + 1e-9));
        if (k <= 0) {
            // waiting: ember or starlight arriving wakes it; stores beside it are looked at again now and then
            return ember.getEmber() + 1e-9 < perE ? MagicScheduler.SLEEP : near ? 20 : MagicScheduler.SLEEP;
        }
        ember.removeEmber(k * perE, false);
        countOut(k * perE);
        starlight.setStarlight(Math.max(0, starlight.getStarlight() - k * perS));
        burntEmber += k * perE;
        burntStarlight += k * perS;
        progress += k;
        artWork(15);
        if (progress < time) {
            markDirty();
            return 5;
        }
        progress = 0;
        ItemStack out = slots[HOST].copy();
        SocketHosts.temper(out);
        slots[CATALYST].stackSize -= crystals(lv);
        if (slots[CATALYST].stackSize <= 0) slots[CATALYST] = null;
        slots[HOST] = null;
        slots[OUT] = out;
        tempered++;
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.orb", 0.8f, 0.5f);
        EmbersNet.fx(worldObj, 0, xCoord + 0.5, yCoord + 1.3, zCoord + 0.5);
        onSlotsChanged();
        return MagicScheduler.SLEEP;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        if (slot == HOST) return SocketHosts.hasHeat(s);
        return slot == CATALYST && s != null && s.getItem() == UivContent.timeCrystal;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { HOST, CATALYST };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, HOST, CATALYST };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { HOST, CATALYST, OUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return (slot == HOST && slots[HOST] == null || slot == CATALYST) && isItemValidForSlot(slot, s);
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

    // ---- WAILA: the host, its level and what the next temper costs, or why it waits
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        EmbersWaila.putHost(t, slots[HOST]);
        t.setString("St", state());
        ItemStack host = slots[HOST];
        if (host != null) {
            int lv = SocketHosts.level(host);
            t.setInteger("Lv", lv);
            t.setInteger("Need", crystals(lv));
        }
        t.setFloat("P", progress / (float) Math.max(1, UivConfig.chronoTime));
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String st = t.getString("St");
        if (st.isEmpty()) tip.add(EmbersWaila.tr("uiv.chrono.working", t.getInteger("Lv") + 1, pct(t.getFloat("P"))));
        else if (!"empty".equals(st))
            tip.add(EmbersWaila.tr("uiv.chrono." + st, t.getInteger("Need"), FIRST_LEVEL, LAST_LEVEL + 1));
        EmbersWaila.hostLines(t, tip, sneaking);
        super.wailaLines(t, tip, sneaking);
    }
}
