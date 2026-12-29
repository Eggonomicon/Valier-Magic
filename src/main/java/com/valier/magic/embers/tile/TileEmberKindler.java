package com.valier.magic.embers.tile;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.energy.FlowMeter;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

import gregtech.api.interfaces.tileentity.IEnergyConnected;

/**
 * Ember Kindler: GregTech power to ember, at a loss. It takes power from any side (GregTech cables and machines, Valier
 * Grid Points: anything that pushes into an {@code IEnergyConnected}), at any voltage, up to
 * {@code energy.kindlerEuPerTick} EU a tick, making one ember per {@code energy.euPerEmberIn} EU. Emitters pull the
 * ember
 * from it. It has no work of its own: power arriving is turned into ember on the spot.
 */
public class TileEmberKindler extends TileBase implements IEmberStorage, IEnergyConnected {

    /** Self-tests: EU taken. */
    public long euIn;
    private long tickSeen = -1, euThisTick;
    private byte colour = -1;

    public TileEmberKindler() {
        ember = new EmberStorage(EmbersConfig.kindlerCapacity);
    }

    @Override
    public long injectEnergyUnits(ForgeDirection side, long voltage, long amperage) {
        if (worldObj == null || worldObj.isRemote || voltage <= 0 || amperage <= 0) return 0;
        long now = MagicScheduler.INSTANCE.now();
        if (now != tickSeen) {
            tickSeen = now;
            euThisTick = 0;
        }
        long roomEu = (long) Math.floor((ember.getEmberCapacity() - ember.getEmber()) * EmbersConfig.euPerEmberIn);
        long budget = Math.min(roomEu, EmbersConfig.kindlerEuPerTick - euThisTick);
        long a = Math.min(amperage, budget / voltage);
        if (a <= 0) return 0;
        long eu = a * voltage;
        euThisTick += eu;
        euIn += eu;
        countIn(ember.addEmber(eu / (double) EmbersConfig.euPerEmberIn, false));
        artWork(30);
        euFlow.add(now, eu);
        syncSoon();
        return a;
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return true;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return false;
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
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    // ---- WAILA
    private final FlowMeter euFlow = new FlowMeter();

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("EUt", euFlow.perTick(MagicScheduler.INSTANCE.now()));
        t.setLong("Max", EmbersConfig.kindlerEuPerTick);
        t.setLong("Tot", euIn);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr("eu.in", fmt(t.getDouble("EUt")), t.getLong("Max")));
        if (sneaking) tip.add(EmbersWaila.tr("eu.total", t.getLong("Tot")));
        super.wailaLines(t, tip, sneaking);
    }
}
