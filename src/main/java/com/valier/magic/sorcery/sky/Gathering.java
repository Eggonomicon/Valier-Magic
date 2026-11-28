package com.valier.magic.sorcery.sky;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.machine.TileEmberLens;

/**
 * What a starlight gatherer (Luminous Crafting Table, Starlight Crafting Altar, Starlight Generator, Lightwell) gets a
 * tick, lens included. A lens is the thin block right above it; it lets the sky through.
 * <ul>
 * <li>Dawnstone-framed lens: x{@link #DAWN_LENS}.</li>
 * <li>Ember-charged lens with ember in it: x{@link #EMBER_LENS} at night, and {@link #EMBER_DAY} of a night's light by
 * day; it burns {@link #EMBER_PER_TICK} ember a tick while it boosts. Without ember it works like a Dawnstone
 * lens.</li>
 * </ul>
 */
public final class Gathering {

    private Gathering() {}

    public static final double DAWN_LENS = 1.25, EMBER_LENS = 2.0, EMBER_DAY = 0.25, EMBER_PER_TICK = 0.25;

    /**
     * Starlight a tick at the gatherer at (x, y, z), averaged over the next {@code ticks} ticks; an Ember-charged lens
     * above it pays ember for those ticks.
     */
    public static double rate(World w, long skySeed, int x, int y, int z, int ticks) {
        double base = SkyFields.apply(w, x, y, z, Starlight.at(w, skySeed, x, y, z)); // Wards and the Throne
        Block above = y < 255 ? w.getBlock(x, y + 1, z) : null;
        if (above != SorceryBlocks.lens) return base;
        if (w.getBlockMetadata(x, y + 1, z) == 1) {
            TileEntity te = w.getTileEntity(x, y + 1, z);
            if (te instanceof TileEmberLens) {
                TileEmberLens lens = (TileEmberLens) te;
                double cost = EMBER_PER_TICK * ticks;
                if (base > 0 && lens.ember.removeEmber(cost, true) >= cost) {
                    lens.ember.removeEmber(cost, false);
                    lens.markDirty();
                    return base * EMBER_LENS;
                }
                if (base <= 0) {
                    double day = Starlight.dayAt(w, skySeed, x, y, z) * EMBER_DAY;
                    if (day > 0 && lens.ember.removeEmber(cost, true) >= cost) {
                        lens.ember.removeEmber(cost, false);
                        lens.markDirty();
                        return day;
                    }
                }
            }
        }
        return base * DAWN_LENS;
    }
}
