package com.valier.magic.embers.confluence;

import com.valier.magic.embers.hybrid.TileSocketingTable;

/**
 * Celestial Socketing Altar (EV, both arts): the Socketing Table for socket tiers V and up (GT tier 5+), with a larger
 * store of ember and starlight for their costs (1.6^tier). Works exactly as the table does otherwise.
 */
public class TileCelestialSocketingAltar extends TileSocketingTable {

    public TileCelestialSocketingAltar() {
        super(64000, 3200);
    }

    @Override
    public int maxTier() {
        return 13; // up to UXV, the last tier
    }
}
