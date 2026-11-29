package com.valier.magic.sorcery.machine;

import net.minecraft.tileentity.TileEntity;

import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/**
 * The Starlight Collector (IV): a great crystal that drinks the open night sky at {@value #RATE} times a table (lenses
 * above help) and shares it with the starlight users in reach, collectors excepted.
 */
public class TileStarlightCollector extends TileStarlightNode {

    public static final double RATE = 100, CAPACITY = 20000;
    /** What the sky gave at the last gather, per tick (WAILA). */
    public double lastGather;

    @Override
    protected boolean gathering() {
        return lastGather > 0;
    }

    public TileStarlightCollector() {
        super(CAPACITY);
    }

    @Override
    public String costPart() {
        return "sorcery.collector";
    }

    @Override
    protected void gather(int ticks) {
        double s = Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, ticks) * RATE;
        lastGather = s;
        if (s > 0) store.addStarlight(s * ticks, false);
    }

    @Override
    protected boolean feeds(TileEntity te) {
        return !(te instanceof TileStarlightCollector);
    }
}
