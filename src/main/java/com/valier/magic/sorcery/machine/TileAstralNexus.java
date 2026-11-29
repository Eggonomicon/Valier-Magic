package com.valier.magic.sorcery.machine;

import net.minecraft.entity.player.EntityPlayer;

import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Discovery;

/**
 * The Astral Nexus (UIV): an Attunement Altar that holds all sixteen constellations at once. It attunes to the target
 * (or the first constellation its attuner knows) by day or night, under a roof or not, four times as fast, for twice
 * the ember; the attuner must still have discovered the constellation.
 */
public class TileAstralNexus extends TileAttunementAltar {

    @Override
    public String costPart() {
        return "sorcery.nexus";
    }

    @Override
    public String getInventoryName() {
        return "valiersorcery.astral_nexus";
    }

    @Override
    public Constellation constellation() {
        if (target >= 0 && target < com.valier.magic.sorcery.sky.Constellations.ALL.size())
            return com.valier.magic.sorcery.sky.Constellations.ALL.get(target);
        EntityPlayer p = attunerPlayer();
        if (p == null) return null;
        for (Constellation c : com.valier.magic.sorcery.sky.Constellations.ALL) if (Discovery.knows(p, c)) return c;
        return null;
    }

    @Override
    protected boolean needsSky() {
        return false;
    }

    @Override
    protected int speed() {
        return 4;
    }

    @Override
    protected int partLevel() {
        return com.valier.magic.sorcery.socket.SorceryTraits.NEXUS_LEVEL;
    }

    @Override
    protected double emberFactor() {
        return 2;
    }
}
