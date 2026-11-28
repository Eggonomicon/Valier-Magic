package com.valier.magic.embers.hybrid;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketPower;

/**
 * Starforge (MV, both schools): tempers hosts to levels 3 and 4, with ember for the heat and starlight for the quench.
 * The Dawnstone Anvil only reaches level 2; the Inferno Forge (HV) will take levels 5 and 6. Slot 0: a heat-full host;
 * slot 1: the tempered host. A temper from level L costs {@code forgeEmber}/{@code forgeStarlight} x 1.6^(L - 2).
 * Pipes put hosts in and take them out. It works when a host, ember or starlight arrives and sleeps otherwise. Other
 * packages add job kinds through {@link #EXTRA_JOBS} (forged tools: folding a tool head).
 */
public class TileStarforge extends TileHybrid {

    public static final int HOST = 0, OUT = 1, FIRST_LEVEL = 2, LAST_LEVEL = 3;
    /** Self-tests: tempers done. */
    public int tempered;

    public TileStarforge() {
        super(2, 16000, 800);
    }

    /** Can this forge temper a host from {@code level}? (levels 2 -> 3 and 3 -> 4) */
    public static boolean handles(int level) {
        return level >= FIRST_LEVEL && level <= LAST_LEVEL;
    }

    public static double emberCost(int level) {
        return EmbersConfig.forgeEmber * SocketPower.tierBase(level - FIRST_LEVEL);
    }

    public static double starlightCost(int level) {
        return EmbersConfig.forgeStarlight * SocketPower.tierBase(level - FIRST_LEVEL);
    }

    /**
     * Job kinds other packages add (forged tools: folding a head in the host slot); see {@link TileHybrid.ExtraJob}.
     */
    public static final java.util.List<ExtraJob> EXTRA_JOBS = new java.util.ArrayList<>();

    /** The temper it would do now, else an extra job's (folding), or null. */
    @Override
    public Job job() {
        Job j = temperJob();
        if (j != null) return j;
        ExtraJob x = extraFor(EXTRA_JOBS);
        return x == null ? null : x.job(this);
    }

    /** The temper it would do now (a host at level 2 or 3 with enough heat, the output empty), or null. */
    private Job temperJob() {
        ItemStack host = slots[HOST];
        if (host == null || slots[OUT] != null || !SocketHosts.canTemper(host)) return null;
        int lv = SocketHosts.level(host);
        if (!handles(lv)) return null;
        return new Job("temper", host, lv + 1, emberCost(lv), starlightCost(lv));
    }

    @Override
    protected String idleKey() {
        return "forge.idle";
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        EmbersWaila.putHost(t, slots[HOST]);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        EmbersWaila.hostLines(t, tip, sneaking);
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected int serverWork(long now) {
        Job j = temperJob();
        if (j == null) {
            ExtraJob x = extraFor(EXTRA_JOBS);
            return x == null ? MagicScheduler.SLEEP : runExtra(x, x.job(this), MagicScheduler.SLEEP);
        }
        boolean neighbours = pullStarlight(j.starlight);
        if (!pay(j.ember, j.starlight)) return neighbours ? 20 : MagicScheduler.SLEEP;
        ItemStack host = slots[HOST];
        ItemStack out = host.copy();
        SocketHosts.temper(out);
        slots[HOST] = null;
        slots[OUT] = out;
        tempered++;
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.fizz", 0.6f, 0.8f);
        onSlotsChanged();
        return MagicScheduler.SLEEP;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot == HOST && (SocketHosts.hasHeat(s) || extraAccepts(EXTRA_JOBS, slot, s));
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { HOST };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, HOST };
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { HOST, OUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slot == HOST && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == OUT;
    }
}
