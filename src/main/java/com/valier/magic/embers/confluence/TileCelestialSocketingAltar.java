package com.valier.magic.embers.confluence;

import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileSocketingTable;

/**
 * Celestial Socketing Altar (EV, both arts): the Socketing Table for socket tiers V and up (GT tier 5+), with a larger
 * store of ember and starlight for their costs (1.6^tier). Works exactly as the table does otherwise. Its store grows
 * with the dearest frame of the build (later ages add frame tiers: a UMV raise costs about 112,600 ember), so it always
 * holds one raise.
 */
public class TileCelestialSocketingAltar extends TileSocketingTable {

    public TileCelestialSocketingAltar() {
        super(Math.max(64000, 1.25 * 2 * emberCost(topFrame())), Math.max(3200, 1.25 * 2 * starlightCost(topFrame())));
    }

    /** The highest Socket Frame tier of this build. */
    static int topFrame() {
        return ItemSocketFrame.CRAFTED.isEmpty() ? 0 : ItemSocketFrame.CRAFTED.last();
    }

    @Override
    public int maxTier() {
        return 13; // up to UXV, the last tier
    }
}
