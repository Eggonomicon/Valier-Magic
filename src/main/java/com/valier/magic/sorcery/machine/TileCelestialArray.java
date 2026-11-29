package com.valier.magic.sorcery.machine;

import net.minecraft.tileentity.TileEntity;

import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/**
 * The Celestial Array (UHV): the starlight network's great collector. It drinks {@value #RATE} times a table (eight
 * Starlight Collectors) and shares with every starlight user within {@value #ARRAY_RANGE} blocks, collectors and
 * arrays excepted.
 */
public class TileCelestialArray extends TileStarlightCollector {

    public static final double RATE = 800, CAPACITY = 200000;
    public static final int ARRAY_RANGE = 16;

    public TileCelestialArray() {
        store.setMaxStarlight(CAPACITY);
    }

    @Override
    public String costPart() {
        return "sorcery.celestial_array";
    }

    @Override
    public int range() {
        return ARRAY_RANGE;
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
