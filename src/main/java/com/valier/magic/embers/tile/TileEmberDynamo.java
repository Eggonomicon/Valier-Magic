package com.valier.magic.embers.tile;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.energy.FlowMeter;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

import gregtech.api.interfaces.tileentity.IEnergyConnected;

/**
 * Ember Dynamo: ember to GregTech power. Each tick it holds ember it sends up to {@code energy.dynamoAmps} amps at
 * {@code energy.dynamoVolts} (LV) into neighbouring GregTech cables, machines or Valier Grid Plugs (anything that is
 * {@code IEnergyConnected} and takes energy from that side), using one ember per {@code energy.euPerEmber} EU. It takes
 * ember from receptors and from emitters aimed at it. Sleeps without ember; looks again every second when nothing takes
 * its power.
 */
public class TileEmberDynamo extends TileBase implements IEmberStorage, IEmberPacketTarget, IEnergyConnected {

    /** Self-tests: EU sent. */
    public long euOut;
    private byte colour = -1;

    public TileEmberDynamo() {
        ember = new EmberStorage(EmbersConfig.dynamoCapacity);
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    protected int serverWork(long now) {
        long v = EmbersConfig.dynamoVolts;
        double emberPerAmp = v / EmbersConfig.euPerEmber;
        long amps = Math.min(EmbersConfig.dynamoAmps, (long) Math.floor(ember.getEmber() / emberPerAmp));
        if (amps <= 0) return MagicScheduler.SLEEP;
        long sent = 0;
        for (int s = 0; s < 6 && sent < amps; s++) {
            ForgeDirection d = ForgeDirection.getOrientation(s);
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (!worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (!(te instanceof IEnergyConnected c)) continue;
            ForgeDirection from = d.getOpposite();
            if (!c.inputEnergyFrom(from)) continue;
            long took = c.injectEnergyUnits(from, v, amps - sent);
            if (took > 0) sent += took;
        }
        if (sent <= 0) return 20;
        ember.removeEmber(sent * emberPerAmp, false);
        artWork(30);
        countOut(sent * emberPerAmp);
        euFlow.add(now, sent * v);
        euOut += sent * v;
        markDirty();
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
    public boolean givesEmberTo(int side) {
        return false;
    }

    // ---- GregTech: a source on every side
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
        return true;
    }

    @Override
    public byte getColorization() {
        return colour;
    }

    @Override
    public byte setColorization(byte c) {
        return colour = c;
    }

    // ---- WAILA
    private final FlowMeter euFlow = new FlowMeter();

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("EUt", euFlow.perTick(MagicScheduler.INSTANCE.now()));
        t.setLong("V", EmbersConfig.dynamoVolts);
        t.setLong("A", EmbersConfig.dynamoAmps);
        t.setLong("Tot", euOut);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr("eu.out", fmt(t.getDouble("EUt")), t.getLong("V"), t.getLong("A")));
        if (sneaking) tip.add(EmbersWaila.tr("eu.total", t.getLong("Tot")));
        super.wailaLines(t, tip, sneaking);
    }
}
