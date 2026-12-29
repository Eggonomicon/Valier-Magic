package com.valier.magic.embers.uxv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.hybrid.TileHybrid;
import com.valier.magic.energy.FlowMeter;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.SorceryConfig;

import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.tileentity.IEnergyConnected;

/**
 * The Stellar Hearth (UXV, both arts, a 3x3 multiblock): ember and starlight fused at star scale. Ember (receptors and
 * emitters on any of its blocks, bursts aimed at it, an Eternal Forge beside it) and starlight (pushed into any block,
 * or pulled from the starlight stores touching it) become GregTech power at UXV, 536,870,912 V, at most
 * {@code hearthAmps} amps a tick (one by default), out of the centre's top and bottom into any GT cable, machine or
 * Valier Grid Plug that takes it.
 * <ul>
 * <li><b>Never the cheaper route:</b> each EU costs {@code hearthEmberShare / euPerEmber} ember and
 * {@code (1 - share) / euPerStarlight} starlight (the Ember Dynamo's and the Starlight Generator's own rates), divided
 * by an efficiency of at most 1 (0.8), plus a containment upkeep of both for every tick it sends. One amp of UXV a tick
 * at most: GregTech's own UXV generators give more.</li>
 * <li><b>Whole amps only:</b> it saves both energies until it can pay for an amp, then sends it; it stops when either
 * runs short (no meltdown).</li>
 * <li><b>Performance:</b> nothing ticks; it works each tick only while sending, polls its starlight stores once a
 * second while short, and sleeps otherwise. Starlight stores around it are found again only after a neighbour
 * changes.</li>
 * </ul>
 */
public class TileStellarHearth extends TileHybrid implements IEmberPacketTarget, IEnergyConnected {

    /** GregTech tier and voltage: UXV. */
    public static final int TIER = 13;
    public static final long VOLTS = GTValues.V[TIER];

    /** Self-tests: EU and amps sent since placed, the most amps sent in one tick, the neighbour scans made. */
    public long euOut, ampsOut, maxAmpsTick;
    public int scans;
    /** Both energies burnt since placed (self-tests: never cheaper than the two routes). */
    public double emberSpent, starlightSpent;
    /** Why it isn't sending: 0 running, 1 short of ember, 2 short of starlight, 3 nothing takes the power. */
    public int state = 1;
    private final List<int[]> starlightPorts = new ArrayList<>();
    private boolean rescan = true;
    private byte colour = -1;
    private final FlowMeter euFlow = new FlowMeter(), starlightFlow = new FlowMeter();

    public TileStellarHearth() {
        super(0, UxvConfig.hearthEmberCapacity, UxvConfig.hearthStarlightCapacity);
    }

    // ---- the price of power

    /** Ember for one amp-tick at UXV. */
    public static double emberPerAmp() {
        return VOLTS * UxvConfig.hearthEmberShare / EmbersConfig.euPerEmber / UxvConfig.hearthEfficiency;
    }

    /** Starlight for one amp-tick at UXV. */
    public static double starlightPerAmp() {
        return VOLTS * (1 - UxvConfig.hearthEmberShare) / SorceryConfig.euPerStarlight / UxvConfig.hearthEfficiency;
    }

    /** EU the same ember and starlight would make through the Ember Dynamo and the Starlight Generator. */
    public static double routesEu(double ember, double starlight) {
        return ember * EmbersConfig.euPerEmber + starlight * SorceryConfig.euPerStarlight;
    }

    /** Whole amps both stores pay for now, upkeep included (0 = stopped). */
    public long affordableAmps() {
        double e = ember.getEmber() - UxvConfig.hearthUpkeepEmber,
            s = starlight.getStarlight() - UxvConfig.hearthUpkeepStarlight;
        if (e < 0 || s < 0) return 0;
        long byE = (long) Math.floor(e / emberPerAmp() + 1e-9), byS = (long) Math.floor(s / starlightPerAmp() + 1e-9);
        return Math.max(0, Math.min(UxvConfig.hearthAmps, Math.min(byE, byS)));
    }

    // ---- work

    @Override
    public void neighborChanged() {
        rescan = true;
        wake();
    }

    /** The starlight stores touching any part of it (its outer faces, above and below it); not its own edges. */
    void scan() {
        rescan = false;
        scans++;
        starlightPorts.clear();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = -1; dy <= 1; dy++) {
            boolean inside = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
            boolean ring = !inside && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1);
            if (dy == 0 ? !ring : !inside) continue;
            int x = xCoord + dx, y = yCoord + dy, z = zCoord + dz;
            if (y < 0 || y > 255 || !worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (!(te instanceof IStarlightHandler h) || te instanceof TileUxvEdge || te == this) continue;
            ForgeDirection face = dy > 0 ? ForgeDirection.DOWN
                : dy < 0 ? ForgeDirection.UP
                    : dx == 2 ? ForgeDirection.WEST
                        : dx == -2 ? ForgeDirection.EAST : dz == 2 ? ForgeDirection.NORTH : ForgeDirection.SOUTH;
            if (h.getStarlightStorage(face) != null) starlightPorts.add(new int[] { x, y, z, face.ordinal() });
        }
    }

    /** Starlight stores found by the last scan. */
    public int starlightPorts() {
        return starlightPorts.size();
    }

    /** Pulls starlight from the stores around it, up to {@code want} held. */
    private void pullPorts(double want) {
        for (int[] p : starlightPorts) {
            double room = Math.min(want, starlight.getMaxStarlight()) - starlight.getStarlight();
            if (room <= 0) return;
            if (!worldObj.blockExists(p[0], p[1], p[2])) continue;
            TileEntity te = worldObj.getTileEntity(p[0], p[1], p[2]);
            if (!(te instanceof IStarlightHandler h)) continue;
            IStarlightStorage s = h.getStarlightStorage(ForgeDirection.getOrientation(p[3]));
            // straight into the store: its own add would wake the hearth, which is already at work
            StarlightApi.transfer(s, starlightRaw, room);
        }
    }

    /** A plain view of the starlight store, so pulling into it doesn't wake the hearth again. */
    private final IStarlightStorage starlightRaw = new IStarlightStorage() {

        @Override
        public double getStarlight() {
            return starlight.getStarlight();
        }

        @Override
        public double getMaxStarlight() {
            return starlight.getMaxStarlight();
        }

        @Override
        public double addStarlight(double add, boolean simulate) {
            double a = Math.max(0, Math.min(add, starlight.getMaxStarlight() - starlight.getStarlight()));
            if (!simulate && a > 0) starlight.setStarlight(starlight.getStarlight() + a);
            return a;
        }

        @Override
        public double removeStarlight(double take, boolean simulate) {
            return 0;
        }
    };

    @Override
    protected int serverWork(long now) {
        if (rescan) scan();
        double ePerAmp = emberPerAmp(), sPerAmp = starlightPerAmp();
        if (!starlightPorts.isEmpty()) pullPorts(UxvConfig.hearthAmps * sPerAmp + UxvConfig.hearthUpkeepStarlight);
        long amps = affordableAmps();
        if (amps <= 0) {
            boolean shortEmber = ember.getEmber() < ePerAmp + UxvConfig.hearthUpkeepEmber;
            setState(shortEmber ? 1 : 2);
            // ember or pushed starlight wakes it; with starlight stores around it, it looks once a second
            return starlightPorts.isEmpty() ? MagicScheduler.SLEEP : 20;
        }
        long sent = 0;
        for (ForgeDirection d : new ForgeDirection[] { ForgeDirection.UP, ForgeDirection.DOWN }) {
            if (sent >= amps) break;
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (y < 0 || y > 255 || !worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (!(te instanceof IEnergyConnected c)) continue;
            ForgeDirection from = d.getOpposite();
            if (!c.inputEnergyFrom(from)) continue;
            long took = c.injectEnergyUnits(from, VOLTS, amps - sent);
            if (took > 0) sent += took;
        }
        if (sent <= 0) {
            setState(3);
            return 20;
        }
        double e = sent * ePerAmp + UxvConfig.hearthUpkeepEmber, s = sent * sPerAmp + UxvConfig.hearthUpkeepStarlight;
        ember.removeEmber(e, false);
        starlight.setStarlight(starlight.getStarlight() - s);
        countOut(e);
        starlightFlow.add(now, s);
        euFlow.add(now, sent * VOLTS);
        euOut += sent * VOLTS;
        ampsOut += sent;
        artWork(30);
        maxAmpsTick = Math.max(maxAmpsTick, sent);
        emberSpent += e;
        starlightSpent += s;
        setState(0);
        markDirty();
        return 1;
    }

    private void setState(int s) {
        if (state != s) {
            state = s;
            markDirty();
        }
    }

    // ---- ember in: receptors, emitters, bursts; never out
    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return ember.getEmber() < ember.getEmberCapacity();
    }

    /** Nothing on a player's computer shows its stores (WAILA asks the server): it only saves, never sends. */
    @Override
    public void syncSoon() {
        markDirty();
    }

    // ---- no item slots
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return false;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[0];
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return false;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return false;
    }

    // ---- GregTech: a source out of the centre's top and bottom
    @Override
    public long injectEnergyUnits(ForgeDirection side, long voltage, long amperage) {
        return 0;
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return false;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return side == ForgeDirection.UP || side == ForgeDirection.DOWN;
    }

    @Override
    public byte getColorization() {
        return colour;
    }

    @Override
    public byte setColorization(byte c) {
        return colour = c;
    }

    // ---- saving
    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("State", (byte) state);
        tag.setLong("EUOut", euOut);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        state = tag.getByte("State");
        euOut = tag.getLong("EUOut");
    }

    // ---- WAILA (the edges show the same)
    @Override
    protected String idleKey() {
        return "uxv.hearth.hybrid";
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        long now = MagicScheduler.INSTANCE.now();
        t.setDouble("EUt", euFlow.perTick(now));
        t.setByte("St", (byte) state);
        t.setDouble("EA", emberPerAmp());
        t.setDouble("SA", starlightPerAmp());
        t.setLong("Tot", euOut);
        t.setInteger("Ports", starlightPorts.size());
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        int st = t.getByte("St");
        if (st == 0) tip.add(
            EmbersWaila.tr(
                "uxv.hearth.running",
                fmt(t.getDouble("EUt") / VOLTS),
                VOLTS,
                fmt(t.getDouble("EUt")),
                UxvConfig.hearthAmps));
        else tip.add(EmbersWaila.tr("uxv.hearth.stopped." + st));
        tip.add(EmbersWaila.tr("uxv.hearth.cost", fmt(t.getDouble("EA")), fmt(t.getDouble("SA")), VOLTS));
        if (sneaking) {
            tip.add(
                EmbersWaila.tr(
                    "uxv.hearth.upkeep",
                    fmt(UxvConfig.hearthUpkeepEmber),
                    fmt(UxvConfig.hearthUpkeepStarlight),
                    Math.round(UxvConfig.hearthEfficiency * 100)));
            tip.add(EmbersWaila.tr("uxv.hearth.ports", t.getInteger("Ports")));
            tip.add(EmbersWaila.tr("eu.total", t.getLong("Tot")));
        }
        super.wailaLines(t, tip, sneaking);
    }
}
