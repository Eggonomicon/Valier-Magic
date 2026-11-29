package com.valier.magic.confluence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;

import com.valier.magic.confluence.tile.TileConfluenceStone;

/**
 * The loaded Confluence Stones of each world, by chunk, so a ring block that changes can tell the stones around it (no
 * scanning) and area rites can find each other. Stones add themselves when they load and leave when they unload.
 * Server side; touched only from the server thread.
 */
public final class CircleIndex {

    private CircleIndex() {}

    private static final Map<World, Map<Long, List<TileConfluenceStone>>> STONES = new WeakHashMap<>();

    private static long key(int cx, int cz) {
        return ChunkCoordIntPair.chunkXZ2Int(cx, cz);
    }

    public static void add(TileConfluenceStone s) {
        if (s.getWorldObj() == null || s.getWorldObj().isRemote) return;
        List<TileConfluenceStone> l = STONES.computeIfAbsent(s.getWorldObj(), w -> new HashMap<>())
            .computeIfAbsent(key(s.xCoord >> 4, s.zCoord >> 4), k -> new ArrayList<>());
        if (!l.contains(s)) l.add(s);
    }

    public static void remove(TileConfluenceStone s) {
        if (s.getWorldObj() == null) return;
        Map<Long, List<TileConfluenceStone>> m = STONES.get(s.getWorldObj());
        if (m == null) return;
        long k = key(s.xCoord >> 4, s.zCoord >> 4);
        List<TileConfluenceStone> l = m.get(k);
        if (l == null) return;
        l.remove(s);
        if (l.isEmpty()) m.remove(k);
    }

    /** The loaded stones within {@code range} blocks horizontally of (x, z) (any height within 8 blocks of y). */
    public static List<TileConfluenceStone> near(World w, int x, int y, int z, int range) {
        List<TileConfluenceStone> out = new ArrayList<>();
        Map<Long, List<TileConfluenceStone>> m = STONES.get(w);
        if (m == null) return out;
        for (int cx = (x - range) >> 4; cx <= (x + range) >> 4; cx++)
            for (int cz = (z - range) >> 4; cz <= (z + range) >> 4; cz++) {
                List<TileConfluenceStone> l = m.get(key(cx, cz));
                if (l == null) continue;
                for (TileConfluenceStone s : l) {
                    if (s.isInvalid()) continue;
                    if (Math.abs(s.xCoord - x) <= range && Math.abs(s.zCoord - z) <= range
                        && Math.abs(s.yCoord - y) <= 8) out.add(s);
                }
            }
        return out;
    }

    /** The loaded stones in chunk (cx, cz). */
    public static List<TileConfluenceStone> inChunk(World w, int cx, int cz) {
        Map<Long, List<TileConfluenceStone>> m = STONES.get(w);
        List<TileConfluenceStone> l = m == null ? null : m.get(key(cx, cz));
        return l == null ? new ArrayList<>() : new ArrayList<>(l);
    }

    /** A ring block at (x, y, z) was placed or broken: the stones whose rings may pass through it check again. */
    public static void ringBlockChanged(World w, int x, int y, int z) {
        if (w == null || w.isRemote) return;
        for (TileConfluenceStone s : near(w, x, y, z, RingShape.RADIUS[RingShape.MAX_RING]))
            if (s.yCoord == y) s.ringChanged();
    }

    /** Every loaded stone in every world (self-tests and /vmagic cost). */
    public static List<TileConfluenceStone> all() {
        List<TileConfluenceStone> out = new ArrayList<>();
        for (Map<Long, List<TileConfluenceStone>> m : STONES.values())
            for (List<TileConfluenceStone> l : m.values()) out.addAll(l);
        return out;
    }
}
