package com.valier.magic.worldgen;

import java.util.Locale;
import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;

import com.valier.magic.config.MagicConfig;

/** Small world helpers that never load a chunk. */
public final class WorldUtil {

    private WorldUtil() {}

    public static long key(int cx, int cz) {
        return (long) cx & 0xffffffffL | ((long) cz & 0xffffffffL) << 32;
    }

    public static int keyX(long key) {
        return (int) key;
    }

    public static int keyZ(long key) {
        return (int) (key >>> 32);
    }

    /** True when chunk (cx, cz) is loaded. Never loads it. */
    public static boolean loaded(World w, int cx, int cz) {
        return w instanceof WorldServer ws ? ws.theChunkProviderServer.chunkExists(cx, cz)
            : w.getChunkProvider()
                .chunkExists(cx, cz);
    }

    /** The loaded chunk, or null. Never loads it. */
    public static Chunk chunkIfLoaded(World w, int cx, int cz) {
        return loaded(w, cx, cz) ? w.getChunkFromChunkCoords(cx, cz) : null;
    }

    /** True when every chunk within {@code reach} of (cx, cz) is loaded. */
    public static boolean areaLoaded(World w, int cx, int cz, int reach) {
        for (int x = cx - reach; x <= cx + reach; x++)
            for (int z = cz - reach; z <= cz + reach; z++) if (!loaded(w, x, z)) return false;
        return true;
    }

    /** Seeded per world, chunk and feature, so the result is the same whatever order chunks are visited in. */
    public static Random random(World w, int cx, int cz, String featureId) {
        long s = w.getSeed();
        s ^= cx * 0x5DEECE66DL + cz * 0xB4B82E39L;
        s ^= featureId.hashCode() * 0x9E3779B97F4A7C15L;
        return new Random(mix(s));
    }

    static long mix(long z) {
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    /** Personal Space dimensions never get Valier Magic world-gen. */
    public static boolean isPersonalSpace(World w) {
        return w.provider.getClass()
            .getName()
            .toLowerCase(Locale.ROOT)
            .contains("personalspace");
    }

    /** Galacticraft and GalaxySpace planets, moons and asteroids. */
    public static boolean isSpace(World w) {
        String n = w.provider.getClass()
            .getName()
            .toLowerCase(Locale.ROOT);
        return n.contains("galacticraft") || n.contains("galaxyspace") || n.contains("micdoodle");
    }

    /** {@link #retrogenAllowed(World)} for a dimension that may not be loaded, from its provider. */
    public static boolean retrogenAllowed(int dim, net.minecraft.world.WorldProvider p) {
        String n = p.getClass()
            .getName()
            .toLowerCase(Locale.ROOT);
        if (n.contains("personalspace")) return false;
        boolean space = n.contains("galacticraft") || n.contains("galaxyspace") || n.contains("micdoodle");
        for (String s : MagicConfig.retrogenDimensions) {
            String t = s.trim();
            if ("space".equalsIgnoreCase(t) ? space : t.equals(String.valueOf(dim))) return true;
        }
        return false;
    }

    /** Retro-gen dimensions from the core config (never Personal Spaces). */
    public static boolean retrogenAllowed(World w) {
        if (isPersonalSpace(w)) return false;
        int dim = w.provider.dimensionId;
        for (String s : MagicConfig.retrogenDimensions) {
            String t = s.trim();
            if ("space".equalsIgnoreCase(t)) {
                if (isSpace(w)) return true;
            } else {
                try {
                    if (Integer.parseInt(t) == dim) return true;
                } catch (NumberFormatException ignored) {}
            }
        }
        return false;
    }
}
