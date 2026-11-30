package com.valier.magic.confluence.athanor;

/**
 * On the tile entity of a block the Athanor takes as a hatch in place of a casing. The Athanor finds its hatches when
 * it
 * checks its structure (never by scanning). It reads and fills them through their own interfaces: items through
 * {@code IInventory}, fluids through {@code IFluidHandler}, ember through {@code IEmberStorage}, starlight through
 * {@code IStarlightHandler}, and EU through GT's {@code IEnergyConnected}.
 */
public interface IAthanorHatch {

    enum Kind {
        ITEM_IN,
        ITEM_OUT,
        FLUID_IN,
        FLUID_OUT,
        EMBER,
        STARLIGHT,
        EU
    }

    Kind hatchKind();
}
