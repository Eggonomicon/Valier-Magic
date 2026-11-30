package com.valier.magic.confluence;

import net.minecraft.tileentity.TileEntity;

import com.valier.magic.confluence.rite.AreaEffects;

/**
 * The Kindling Vigil's speed for Valier Magic machines: Embers machines that take accelerators (through
 * {@code Accelerators}) and Sorcery's crafting machines (Luminous Crafting Table, Starlight Crafting Altar, Celestial
 * Altar, Attunement Altar, Crystal Growth Pool) multiply their work speed by it. Never GT machines, never generators.
 * Server side, cheap (a short list of active areas), never loads a chunk; 1 outside every Kindling area.
 */
public final class Kindling {

    private Kindling() {}

    public static double factor(TileEntity machine) {
        if (machine == null || machine.getWorldObj() == null || machine.getWorldObj().isRemote) return 1;
        AreaEffects.Area a = AreaEffects.at(
            machine.getWorldObj(),
            AreaEffects.Kind.KINDLING,
            machine.xCoord + 0.5,
            machine.yCoord + 0.5,
            machine.zCoord + 0.5);
        return a == null ? 1 : ConfluenceConfig.kindlingFactor;
    }
}
