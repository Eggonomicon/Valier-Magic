package com.valier.magic.embers.uv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.FlowMeter;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.SorceryConfig;

import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.tileentity.IEnergyConnected;

/**
 * Starfire Reactor (UV, both arts): the centre of a 3x3 ring. Ember (receptors and emitters on any part, bursts aimed
 * at it) and starlight (pushed into any part, or pulled from starlight stores touching it) are fused into GregTech
 * power
 * at UV, 524,288 V, at most {@code reactorAmps} amps a tick, out of the centre's top and bottom into any GT cable,
 * machine or Valier Grid Plug that takes it.
 * <ul>
 * <li><b>Never cheaper than the two routes it joins:</b> each EU costs {@code reactorEmberShare / euPerEmber} ember and
 * {@code (1 - share) / euPerStarlight} starlight (the Ember Dynamo's and the Starlight Generator's own rates), divided
 * by an efficiency of at most 1, plus a containment upkeep of both energies for every tick it sends.</li>
 * <li><b>No meltdown:</b> it sends only whole amps it has both energies for, so it simply stops when either runs
 * out.</li>
 * <li><b>Performance:</b> nothing ticks; it works every tick only while sending, polls its starlight stores once a
 * second while short, and sleeps otherwise. Starlight stores around it are found again only after a neighbour
 * changes.</li>
 * </ul>
 */
public class TileStarfireReactor extends TileBase
    implements IEmberStorage, IEmberPacketTarget, IStarlightHandler, IEnergyConnected {

    /** GregTech tier and voltage: UV. */
    public static final int TIER = 8;
    public static final long VOLTS = GTValues.V[TIER];

    public final StarlightStorage starlight;
    /** Self-tests: EU and amps sent since placed, and the neighbour scans made. */
    public long euOut, ampsOut;
    public int scans;
    /** Why it isn't sending: 0 running, 1 short of ember, 2 short of starlight, 3 nothing takes the power. */
    public int state = 1;
    private final List<int[]> starlightPorts = new ArrayList<>();
    private boolean rescan = true;
    private byte colour = -1;

    public TileStarfireReactor() {
        ember = new EmberStorage(UvConfig.reactorEmberCapacity);
        starlight = new StarlightStorage(UvConfig.reactorStarlightCapacity, Double.MAX_VALUE, 0) {

            @Override
            public double addStarlight(double add, boolean simulate) {
                double a = super.addStarlight(add, simulate);
                if (a > 0 && !simulate) {
                    syncSoon();
                    wake();
                }
                return a;
            }
        };
    }

    // ---- the price of power

    /** Ember for one amp-tick at UV. */
    public static double emberPerAmp() {
        return VOLTS * UvConfig.reactorEmberShare / EmbersConfig.euPerEmber / UvConfig.reactorEfficiency;
    }

    /** Starlight for one amp-tick at UV. */
    public static double starlightPerAmp() {
        return VOLTS * (1 - UvConfig.reactorEmberShare) / SorceryConfig.euPerStarlight / UvConfig.reactorEfficiency;
    }

    /**
     * EU the same ember and starlight would make through the Ember Dynamo and the Starlight Generator: what the reactor
     * must never beat.
     */
    public static double routesEu(double emberSpent, double starlightSpent) {
        return emberSpent * EmbersConfig.euPerEmber + starlightSpent * SorceryConfig.euPerStarlight;
    }

    /** Whole amps both stores pay for now, upkeep included (0 = stopped). */
    public long affordableAmps() {
        double e = ember.getEmber() - UvConfig.reactorUpkeepEmber,
            s = starlight.getStarlight() - UvConfig.reactorUpkeepStarlight;
        if (e < 0 || s < 0) return 0;
        long byE = (long) Math.floor(e / emberPerAmp() + 1e-9), byS = (long) Math.floor(s / starlightPerAmp() + 1e-9);
        return Math.max(0, Math.min(UvConfig.reactorAmps, Math.min(byE, byS)));
    }

    // ---- work

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    public void neighborChanged() {
        rescan = true;
        wake();
    }

    /** The starlight stores touching any part of the ring (its outer faces, above and below it). */
    void scan() {
        rescan = false;
        scans++;
        starlightPorts.clear();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = -1; dy <= 1; dy++) {
            boolean inRing = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
            boolean outerRing = !inRing && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1);
            if (dy == 0 ? !outerRing : !inRing) continue;
            int x = xCoord + dx, y = yCoord + dy, z = zCoord + dz;
            if (y < 0 || y > 255 || !worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (!(te instanceof IStarlightHandler h) || te instanceof TileStarfirePort || te == this) continue;
            // the face it touches the ring on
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
    private void pullStarlight(double want) {
        for (int[] p : starlightPorts) {
            double room = Math.min(want, starlight.getMaxStarlight()) - starlight.getStarlight();
            if (room <= 0) return;
            if (!worldObj.blockExists(p[0], p[1], p[2])) continue;
            TileEntity te = worldObj.getTileEntity(p[0], p[1], p[2]);
            if (!(te instanceof IStarlightHandler h)) continue;
            IStarlightStorage s = h.getStarlightStorage(ForgeDirection.getOrientation(p[3]));
            StarlightApi.transfer(s, starlight, room);
        }
    }

    @Override
    protected int serverWork(long now) {
        if (rescan) scan();
        double ePerAmp = emberPerAmp(), sPerAmp = starlightPerAmp();
        if (!starlightPorts.isEmpty()) pullStarlight(UvConfig.reactorAmps * sPerAmp + UvConfig.reactorUpkeepStarlight);
        long amps = affordableAmps();
        if (amps <= 0) {
            boolean shortEmber = ember.getEmber() < ePerAmp + UvConfig.reactorUpkeepEmber;
            setState(shortEmber ? 1 : 2);
            // waits for ember or pushed starlight to wake it; polls the starlight stores around it once a second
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
        double e = sent * ePerAmp + UvConfig.reactorUpkeepEmber, s = sent * sPerAmp + UvConfig.reactorUpkeepStarlight;
        ember.removeEmber(e, false);
        starlight.setStarlight(starlight.getStarlight() - s);
        countOut(e);
        starlightFlow.add(now, s);
        euFlow.add(now, sent * VOLTS);
        euOut += sent * VOLTS;
        ampsOut += sent;
        artWork(30);
        emberSpent += e;
        starlightSpent += s;
        setState(0);
        syncSoon();
        return 1;
    }

    /** Self-tests: both energies burnt since placed. */
    public double emberSpent, starlightSpent;

    private void setState(int s) {
        if (state != s) {
            state = s;
            syncSoon();
        }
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

    // ---- starlight in: pushed into any part, never out
    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    public double getStarlight() {
        return starlight.getStarlight();
    }

    // ---- GregTech: a source out of the top and bottom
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
        starlight.writeToNBT(tag, "Starlight");
        tag.setByte("State", (byte) state);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        starlight.readFromNBT(tag, "Starlight");
        state = tag.getByte("State");
    }

    /** The centre of the ring an edge at (x, y, z) with this metadata belongs to. */
    public static int[] centreOf(int x, int y, int z, int meta) {
        int[] e = BlockEmberBore.EDGES[meta & 7];
        return new int[] { x - e[0], y, z - e[1] };
    }

    // ---- WAILA (the edges show the same)
    private final FlowMeter euFlow = new FlowMeter(), starlightFlow = new FlowMeter();

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        long now = MagicScheduler.INSTANCE.now();
        t.setDouble("EUt", euFlow.perTick(now));
        t.setDouble("SlOut", starlightFlow.perSecond(now));
        t.setDouble("S", starlight.getStarlight());
        t.setDouble("SC", starlight.getMaxStarlight());
        t.setByte("St", (byte) state);
        t.setDouble("EA", emberPerAmp());
        t.setDouble("SA", starlightPerAmp());
        t.setLong("Tot", euOut);
        t.setInteger("Ports", starlightPorts.size());
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        lines(t, tip, sneaking);
        super.wailaLines(t, tip, sneaking);
    }

    /** The reactor's own WAILA lines from its data (the edges call this too). */
    static void lines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        int st = t.getByte("St");
        if (st == 0) tip.add(
            EmbersWaila.tr(
                "uv.reactor.running",
                fmt(t.getDouble("EUt") / VOLTS),
                VOLTS,
                fmt(t.getDouble("EUt")),
                UvConfig.reactorAmps));
        else tip.add(EmbersWaila.tr("uv.reactor.stopped." + st));
        tip.add(EmbersWaila.tr("uv.reactor.cost", fmt(t.getDouble("EA")), fmt(t.getDouble("SA")), VOLTS));
        tip.add(EmbersWaila.tr("starlight", fmt(t.getDouble("S")), fmt(t.getDouble("SC"))));
        if (sneaking) {
            tip.add(
                EmbersWaila.tr(
                    "uv.reactor.upkeep",
                    fmt(UvConfig.reactorUpkeepEmber),
                    fmt(UvConfig.reactorUpkeepStarlight),
                    Math.round(UvConfig.reactorEfficiency * 100)));
            tip.add(EmbersWaila.tr("uv.reactor.ports", t.getInteger("Ports")));
            tip.add(EmbersWaila.tr("eu.total", t.getLong("Tot")));
        }
    }
}
