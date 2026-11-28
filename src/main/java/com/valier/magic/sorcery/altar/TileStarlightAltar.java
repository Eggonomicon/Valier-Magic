package com.valier.magic.sorcery.altar;

import com.valier.magic.sorcery.SorceryConfig;

/**
 * The Starlight Crafting Altar: the second altar tier (MV). Crafts the table's recipes and its own tier-2 ones, holds
 * {@link SorceryConfig#altarBuffer} starlight and gathers {@link SorceryConfig#altarRate} times what the sky gives.
 * Everything else (grid, output, pipes, lenses, starlight API) is the Luminous Crafting Table's.
 */
public class TileStarlightAltar extends TileLuminousTable {

    @Override
    public int tier() {
        return 2;
    }

    @Override
    public double maxStarlight() {
        return SorceryConfig.altarBuffer;
    }

    @Override
    public double rateFactor() {
        return SorceryConfig.altarRate;
    }

    @Override
    public String getInventoryName() {
        return "valiersorcery.starlight_altar";
    }
}
