package com.valier.magic.embers.tile;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;

/** Copper Cell: 24000 ember, in and out on every side. No work of its own (it never ticks or runs). */
public class TileCopperCell extends TileBase implements IEmberStorage {

    public TileCopperCell() {
        ember = new EmberStorage(EmbersConfig.cellCapacity);
    }
}
