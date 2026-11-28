package com.valier.magic.worldgen;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;

import com.valier.magic.ValierMagic;

import galacticgreg.api.ModDimensionDef;
import galacticgreg.api.enums.DimensionDef;
import gregtech.api.GregTechAPI;
import gregtech.api.world.GTWorldgen;

/**
 * Runs Valier Magic features for new chunks inside GregTech's own world generation: an entry in
 * {@code GregTechAPI.sWorldgenList}, which GT's generator runs once per chunk next to its stone layers and small ores.
 * Only loaded when GregTech is.
 */
public final class GtBridge {

    private GtBridge() {}

    static volatile boolean active;
    public static long calls;

    public static void install() {
        try {
            new Entry();
            active = true;
            ValierMagic.LOG.info("Valier Magic features run inside GregTech's world generation");
        } catch (Throwable t) {
            ValierMagic.LOG.warn("Could not join GregTech's world generation; using the core generator everywhere", t);
        }
    }

    public static boolean isActive() {
        return active;
    }

    /** True when GregTech's generator runs for this chunk, so the bridge covers it. */
    static boolean coversChunk(World w, int cx, int cz) {
        if (!active) return false;
        try {
            ModDimensionDef d = DimensionDef.getEffectiveDefForChunk(w, cx, cz);
            return d != null && d.generatesOre();
        } catch (Throwable t) {
            return false;
        }
    }

    static final class Entry extends GTWorldgen {

        Entry() {
            super("valiermagic.features", GregTechAPI.sWorldgenList, true);
        }

        @Override
        public boolean executeWorldgen(World world, Random random, String biome, int blockX, int blockZ,
            IChunkProvider generator, IChunkProvider provider) {
            calls++;
            Features.generateNew(world, blockX >> 4, blockZ >> 4, true);
            return false;
        }
    }
}
