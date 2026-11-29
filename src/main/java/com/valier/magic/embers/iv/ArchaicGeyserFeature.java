package com.valier.magic.embers.iv;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import com.valier.magic.embers.Content;
import com.valier.magic.worldgen.Feature;
import com.valier.magic.worldgen.StructurePlacer;
import com.valier.magic.worldgen.WorldUtil;

/**
 * Archaic Geysers: an ember vent set in a ring of archaic bricks on a Nether floor. One seeded candidate chunk per
 * {@code geyserRegionChunks} square region of the Nether (chance {@code geyserChance}); in it, a few seeded tries for a
 * flat netherrack floor between {@code geyserMinY} and {@code geyserMaxY} with room above. It runs through the Valier
 * Magic core as every structure does: inside GregTech's world generation for new chunks, by retro-gen for old ones,
 * through {@link StructurePlacer} (never in or near claims, player blocks or places players have spent time). The
 * whole geyser stays inside its chunk; the search reads only its own chunk.
 */
public class ArchaicGeyserFeature extends Feature {

    public static final String ID = "embers.archaic_geyser";

    public ArchaicGeyserFeature() {
        super(ID, 2); // 2: any natural Nether floor, and the natural list knows the pack's Nether terrain
    }

    @Override
    public int reach() {
        return 1; // the safety margin reads into neighbour chunks
    }

    @Override
    public boolean allowedIn(World w) {
        return w.provider.dimensionId == -1;
    }

    @Override
    public Result generate(World w, int cx, int cz, Random rand, boolean retro) {
        if (!StructurePlacer.isCandidate(w, ID, cx, cz, IvConfig.geyserRegion, 1, IvConfig.geyserChance))
            return Result.NOTHING;
        int[] at = findSite(w, cx, cz, rand, IvConfig.geyserMinY, IvConfig.geyserMaxY);
        if (at == null) return Result.NOTHING;
        final int x = at[0], y = at[1], z = at[2];
        final double strength = strength(rand);
        return StructurePlacer
            .place(w, ID, cx, cz, x - 1, y, z - 1, x + 1, y + 2, z + 1, retro, ww -> build(ww, x, y, z, strength));
    }

    /** A geyser's strength: 1 to {@code geyserMaxStrength}, from the feature's seeded random. */
    public static double strength(Random rand) {
        return 1 + rand.nextDouble() * Math.max(0, IvConfig.geyserMaxStrength - 1);
    }

    /**
     * A site in chunk (cx, cz): {x, y, z} of a floor block whose 3x3 is solid natural ground (netherrack, or the floor
     * of any Nether biome: Biomes O' Plenty's overgrown netherrack, ash, soul sand...) with two blocks of air over all
     * of
     * it, between {@code minY} and {@code maxY}; null if 12 seeded tries find none. (Until 29 Nov only plain netherrack
     * counted, which most of GTNH's Nether biomes don't have: 24 of 64 fresh Nether chunks found a site.) The floor
     * becomes the geyser's ring of archaic bricks. Reads only the chunk itself, and nothing if it isn't loaded.
     */
    public static int[] findSite(World w, int cx, int cz, Random rand, int minY, int maxY) {
        Chunk c = WorldUtil.chunkIfLoaded(w, cx, cz);
        if (c == null) return null;
        int top = Math.min(253, maxY), bottom = Math.max(1, minY);
        for (int attempt = 0; attempt < 12; attempt++) {
            int lx = 2 + rand.nextInt(12), lz = 2 + rand.nextInt(12);
            for (int y = top; y >= bottom; y--) {
                if (!floor(c, lx, y, lz) || c.getBlock(lx, y + 1, lz) != Blocks.air) continue;
                if (flat(c, lx, y, lz)) return new int[] { (cx << 4) + lx, y, (cz << 4) + lz };
            }
        }
        return null;
    }

    /** Solid, opaque ground that world generation makes (not bedrock). */
    static boolean floor(Chunk c, int lx, int y, int lz) {
        Block b = c.getBlock(lx, y, lz);
        return b != Blocks.bedrock && b.getMaterial()
            .isSolid()
            && b.isOpaqueCube()
            && com.valier.magic.worldgen.NaturalBlocks.isNatural(b, c.getBlockMetadata(lx, y, lz));
    }

    private static boolean flat(Chunk c, int lx, int y, int lz) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (!floor(c, lx + dx, y, lz + dz) || c.getBlock(lx + dx, y + 1, lz + dz) != Blocks.air
                || c.getBlock(lx + dx, y + 2, lz + dz) != Blocks.air) return false;
        }
        return true;
    }

    /** Builds a geyser of {@code strength} at x, y, z (the floor block it replaces) in its ring of archaic bricks. */
    public static void build(World w, int x, int y, int z, double strength) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            if (dx != 0 || dz != 0) w.setBlock(x + dx, y, z + dz, Content.archaicBricks, 0, 2);
        w.setBlock(x, y, z, IvContent.archaicGeyser, 0, 2);
        if (w.getTileEntity(x, y, z) instanceof TileArchaicGeyser g) {
            g.strength = strength;
            g.markDirty();
        }
    }
}
