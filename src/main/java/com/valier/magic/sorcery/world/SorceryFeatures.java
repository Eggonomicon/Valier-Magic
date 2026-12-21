package com.valier.magic.sorcery.world;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.worldgen.Claims;
import com.valier.magic.worldgen.Feature;
import com.valier.magic.worldgen.Features;

/**
 * Valier Sorcery's ores as Valier Magic core features. The core runs them once per chunk: in new chunks while they are
 * generated, and in older chunks through its retro-gen (marker {@code Level.ValierMagic.<id>} in the chunk save, worked
 * on only while the chunk is loaded anyway). Raising a version makes retro-gen run that feature again in every chunk.
 */
public final class SorceryFeatures {

    private SorceryFeatures() {}

    public static final String CRYSTAL = "sorcery.rock_crystal", AQUAMARINE = "sorcery.aquamarine";
    // 1.8.1: Rock Crystal 2 (the user, 20 Dec: "astral rock is rare"; config 1 chunk in 4 at y 5-16, was 1 in 16 at
    // y 2-8), so retro-gen gives every old unclaimed, little-visited chunk one more try.
    public static final int CRYSTAL_VERSION = 2, AQUAMARINE_VERSION = 1;

    public static Feature crystal, aquamarine;

    public static void register() {
        Features.register(crystal = new Crystal());
        Features.register(aquamarine = new Aquamarine());
    }

    static final class Crystal extends Feature {

        Crystal() {
            super(CRYSTAL, CRYSTAL_VERSION);
        }

        @Override
        public boolean allowedIn(World world) {
            return OreFeatures.dimAllowed(world);
        }

        @Override
        public Result generate(World world, int cx, int cz, Random rand, boolean retro) {
            if (retro && !retroAllowed(world, cx, cz)) return Result.REJECTED;
            return OreFeatures.rockCrystal(world, rand, cx, cz) > 0 ? Result.PLACED : Result.NOTHING;
        }
    }

    static final class Aquamarine extends Feature {

        Aquamarine() {
            super(AQUAMARINE, AQUAMARINE_VERSION);
        }

        @Override
        public boolean allowedIn(World world) {
            return OreFeatures.dimAllowed(world);
        }

        @Override
        public Result generate(World world, int cx, int cz, Random rand, boolean retro) {
            if (retro && !retroAllowed(world, cx, cz)) return Result.REJECTED;
            return OreFeatures.aquamarine(world, rand, cx, cz) > 0 ? Result.PLACED : Result.NOTHING;
        }
    }

    /**
     * Both ores stay out of old chunks that are claimed or that players have spent more than
     * {@link SorceryConfig#maxInhabitedTicks} in: their sand may be a build, and their deep stone may be one too (a
     * placed stone wall looks natural to the six-neighbour check). New chunks have no players' work to protect.
     */
    public static boolean retroAllowed(World w, int cx, int cz) {
        if (Claims.anyClaimed(w, cx, cz, cx, cz)) return false;
        Chunk c = w.getChunkFromChunkCoords(cx, cz);
        return c.inhabitedTime <= SorceryConfig.maxInhabitedTicks;
    }
}
