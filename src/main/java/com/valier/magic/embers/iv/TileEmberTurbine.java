package com.valier.magic.embers.iv;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.FlowMeter;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

import gregtech.api.interfaces.tileentity.IEnergyConnected;

/**
 * Ember Turbine (IV): the centre of a 3x3 multiblock that turns ember into GregTech power at IV. Its bottom face is a
 * dynamo face: each tick it holds the ember for whole amps it sends up to {@code turbineAmps} amps of 8192 V (IV) into
 * the GregTech cable, machine or Valier Grid Plug below it ({@code IEnergyConnected}), one ember for every
 * {@code turbineEuPerEmber} EU (the Ember Dynamo gives 4). It takes ember from bursts aimed at it (emitters, relays, a
 * Geyser Tap) and from receptors and cells on its other faces. Sleeps without the ember for an amp; looks again every
 * second when nothing below takes its power.
 */
public class TileEmberTurbine extends TileBase implements IEmberStorage, IEmberPacketTarget, IEnergyConnected {

    /** The dynamo face. */
    public static final ForgeDirection OUT = ForgeDirection.DOWN;
    /** Self-tests: EU sent, amps sent. */
    public long euOut, ampsOut;
    private byte colour = -1;
    private boolean noSink;
    private final FlowMeter euFlow = new FlowMeter();

    public TileEmberTurbine() {
        ember = new EmberStorage(IvConfig.turbineCapacity);
    }

    /** Ember for one amp of IV. */
    public static double emberPerAmp() {
        return IvConfig.IV_VOLTS / IvConfig.turbineEuPerEmber;
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    public void neighborChanged() {
        noSink = false;
        wake();
    }

    @Override
    protected int serverWork(long now) {
        double perAmp = emberPerAmp();
        long amps = Math.min(IvConfig.turbineAmps, (long) Math.floor(ember.getEmber() / perAmp + 1e-9));
        if (amps <= 0) return MagicScheduler.SLEEP; // arriving ember wakes it
        long sent = 0;
        int x = xCoord + OUT.offsetX, y = yCoord + OUT.offsetY, z = zCoord + OUT.offsetZ;
        if (worldObj.blockExists(x, y, z)) {
            TileEntity te = worldObj.getTileEntity(x, y, z);
            ForgeDirection from = OUT.getOpposite();
            if (te instanceof IEnergyConnected c && c.inputEnergyFrom(from))
                sent = Math.max(0, c.injectEnergyUnits(from, IvConfig.IV_VOLTS, amps));
        }
        if (sent <= 0) {
            if (!noSink) {
                noSink = true;
                markDirty();
            }
            return 20;
        }
        noSink = false;
        sent = Math.min(sent, amps);
        ember.removeEmber(sent * perAmp, false);
        countOut(sent * perAmp);
        euFlow.add(now, sent * IvConfig.IV_VOLTS);
        euOut += sent * IvConfig.IV_VOLTS;
        ampsOut += sent;
        artWork(30);
        syncSoon();
        return 1;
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
    public boolean acceptsEmberFrom(int side) {
        return side != OUT.ordinal();
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    // ---- GregTech: a source on its bottom face only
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
        return side == OUT;
    }

    @Override
    public byte getColorization() {
        return colour;
    }

    @Override
    public byte setColorization(byte c) {
        return colour = c;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setLong("EuOut", euOut);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        euOut = tag.getLong("EuOut");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("EUt", euFlow.perTick(MagicScheduler.INSTANCE.now()));
        t.setLong("V", IvConfig.IV_VOLTS);
        t.setInteger("A", IvConfig.turbineAmps);
        t.setDouble("Per", emberPerAmp());
        t.setBoolean("NoSink", noSink);
        t.setLong("Tot", euOut);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr("iv.turbine.out", fmt(t.getDouble("EUt")), t.getLong("V"), t.getInteger("A")));
        tip.add(EmbersWaila.tr("iv.turbine.amp", fmt(t.getDouble("Per"))));
        if (t.getBoolean("NoSink")) tip.add(EmbersWaila.tr("iv.turbine.nosink"));
        if (sneaking) tip.add(EmbersWaila.tr("eu.total", t.getLong("Tot")));
        super.wailaLines(t, tip, sneaking);
    }
}
