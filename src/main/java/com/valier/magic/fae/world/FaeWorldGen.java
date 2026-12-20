package com.valier.magic.fae.world;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.FaeContent;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.genetics.Haunt;

import cpw.mods.fml.common.IWorldGenerator;

/**
 * Fairy Hollows in new chunks of the Overworld: in each themed biome its own common fae (the Faewood most, with four
 * kinds), and rarely in ordinary forests, plains, cold lands and shores the four common fae found there. One block a
 * hollow, at most one or two a chunk, written only inside the chunk's population area (block coordinates
 * {@code chunk*16+8} to {@code +23}), so no neighbour chunk is made to generate; no retro-gen. The RWG2 fork may place
 * them itself (in its hollow trees: {@code FaeApi.hollowBlock}, {@code hollowMeta}) and call
 * {@link #setPlacedByTerrain}; this decorator then stands down.
 */
public final class FaeWorldGen implements IWorldGenerator {

    /** A themed biome's hollows: species keys and the share of each, and hollows per chunk. */
    public static final Map<String, Object[]> BIOMES = new HashMap<>();

    static void biome(String name, double perChunk, FaeSpecies... kinds) {
        BIOMES.put(name, new Object[] { kinds, perChunk });
    }

    static {
        biome(
            "Faewood",
            0.6,
            FaeSpecies.SYLVAN,
            FaeSpecies.SYLVAN,
            FaeSpecies.PETAL,
            FaeSpecies.GLOAMING,
            FaeSpecies.NOCTURNE);
        biome("Enchanted Grove", 0.15, FaeSpecies.SYLVAN);
        biome("Bloomvale", 0.2, FaeSpecies.PETAL);
        biome("Mistwood", 0.15, FaeSpecies.GLOAMING);
        biome("Moonlit Fen", 0.15, FaeSpecies.NOCTURNE);
        biome("Ley Marsh", 0.15, FaeSpecies.MIRE);
        biome("Starfall Meadow", 0.15, FaeSpecies.GLINT);
        biome("Ember Vale", 0.15, FaeSpecies.KINDLE);
        biome("Glimmerwood", 0.15, FaeSpecies.ARGENT);
        biome("Crystal Steppe", 0.15, FaeSpecies.PRISM);
        biome("Arcane Highlands", 0.12, FaeSpecies.CAIRN);
        biome("Runestone Hills", 0.12, FaeSpecies.CAIRN);
        biome("Amber Coast", 0.12, FaeSpecies.BRINE);
        biome("Sunlit Steppe", 0.08, FaeSpecies.MEADOW);
        biome("Frost Glade", 0.15, FaeSpecies.RIME);
    }

    /** Hollows per chunk in ordinary biomes of the four plain haunts. */
    static final double ORDINARY = 0.03;

    private static volatile boolean placedByTerrain;

    public static void setPlacedByTerrain(boolean b) {
        placedByTerrain = b;
    }

    public static boolean active() {
        return FaeConfig.hollows && !placedByTerrain;
    }

    /** For the self-tests: chunks seen, nanoseconds spent, hollows placed. */
    public static long chunks, nanos, placed;

    @Override
    public void generate(Random r, int cx, int cz, World w, IChunkProvider gen, IChunkProvider prov) {
        if (!active() || w.provider.dimensionId != 0) return;
        decorate(w, r, cx, cz);
    }

    /** The species a hollow in this biome holds (rolled), or null for none there. */
    public static FaeSpecies pick(BiomeGenBase b, Random r) {
        if (b == null) return null;
        Object[] t = BIOMES.get(b.biomeName);
        if (t != null) {
            FaeSpecies[] kinds = (FaeSpecies[]) t[0];
            return kinds[r.nextInt(kinds.length)];
        }
        if (Haunt.themed(b)) return null;
        if (Haunt.WILDWOOD.holds(b)) return FaeSpecies.SYLVAN;
        if (Haunt.FROST.holds(b)) return FaeSpecies.RIME;
        if (Haunt.COAST.holds(b)) return FaeSpecies.BRINE;
        if (Haunt.MEADOW.holds(b)) return FaeSpecies.MEADOW;
        return null;
    }

    public static double perChunk(BiomeGenBase b) {
        if (b == null) return 0;
        Object[] t = BIOMES.get(b.biomeName);
        if (t != null) return (Double) t[1];
        return Haunt.themed(b) ? 0 : ORDINARY;
    }

    public static void decorate(World w, Random r, int cx, int cz) {
        long t0 = System.nanoTime();
        int x0 = cx * 16 + 8, z0 = cz * 16 + 8;
        BiomeGenBase b = w.getBiomeGenForCoords(x0 + 8, z0 + 8);
        double expected = perChunk(b) * FaeConfig.hollowDensity;
        int n = (int) expected + (r.nextDouble() < expected - (int) expected ? 1 : 0);
        for (int i = 0; i < n; i++) {
            FaeSpecies s = pick(b, r);
            if (s == null) break;
            int x = x0 + 2 + r.nextInt(12), z = z0 + 2 + r.nextInt(12);
            if (place(w, x, z, s)) placed++;
        }
        chunks++;
        nanos += System.nanoTime() - t0;
    }

    /** A hollow on the ground at (x, z): on solid soil or stone, in open air, not in water. */
    public static boolean place(World w, int x, int z, FaeSpecies s) {
        int meta = BlockFaeHollow.metaOf(s);
        if (meta < 0) return false;
        int y = w.getHeightValue(x, z);
        if (y < 2 || y > 250) return false;
        Block below = w.getBlock(x, y - 1, z), at = w.getBlock(x, y, z);
        Material m = below.getMaterial();
        if (!(m == Material.grass || m == Material.ground || m == Material.sand || m == Material.rock)) return false;
        if (!below.isOpaqueCube()) return false;
        if (!(at.isAir(w, x, y, z) || at.isReplaceable(w, x, y, z)) || at.getMaterial()
            .isLiquid()) return false;
        w.setBlock(x, y, z, FaeContent.hollow, meta, 2);
        return true;
    }
}
