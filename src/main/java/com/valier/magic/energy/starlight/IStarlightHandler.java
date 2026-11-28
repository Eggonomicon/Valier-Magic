package com.valier.magic.energy.starlight;

import net.minecraftforge.common.util.ForgeDirection;

/**
 * A tile entity that holds starlight. Neighbours (lenses, converters, the ember bridge) ask it for the store on a side;
 * null means nothing goes in or out on that side. Use {@link StarlightApi#storage} to look one up next to a block.
 */
public interface IStarlightHandler {

    /** The store reachable from {@code side} ({@link ForgeDirection#UNKNOWN}: from inside), or null. */
    IStarlightStorage getStarlightStorage(ForgeDirection side);
}
