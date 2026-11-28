package com.valier.magic.embers.tile;

import java.util.Random;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;

/**
 * Ember Activator top: holds the ember (16000); emitters on it pull from it. No server work at all; on the client it
 * glows while it holds ember.
 */
public class TileActivatorTop extends TileBase implements IEmberStorage {

    private final Random rand = new Random();

    public TileActivatorTop() {
        ember = new EmberStorage(EmbersConfig.activatorCapacity);
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    @Override
    protected boolean clientTicks() {
        return true;
    }

    @Override
    protected void clientTick() {
        double e = getEmber();
        if (e <= 0) return;
        for (int i = 0; i < Math.ceil(e / 500.0); i++) EmbersModule.proxy.glow(
            worldObj,
            xCoord + 0.25 + rand.nextFloat() * 0.5,
            yCoord + 0.25 + rand.nextFloat() * 0.5,
            zCoord + 0.25 + rand.nextFloat() * 0.5,
            0,
            0,
            0,
            1f,
            0.25f,
            0.0625f,
            2f,
            24);
    }
}
