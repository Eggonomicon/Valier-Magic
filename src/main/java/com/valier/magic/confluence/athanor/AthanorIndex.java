package com.valier.magic.confluence.athanor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;

/**
 * The loaded Athanor controllers of each world, by chunk, so a casing, coil or hatch that changes tells the controllers
 * near it to check their structure (no scanning). Server side.
 */
public final class AthanorIndex {

    private AthanorIndex() {}

    private static final Map<World, Map<Long, List<TileAthanor>>> MAP = new WeakHashMap<>();

    private static long key(int cx, int cz) {
        return ChunkCoordIntPair.chunkXZ2Int(cx, cz);
    }

    public static void add(TileAthanor t) {
        if (t.getWorldObj() == null || t.getWorldObj().isRemote) return;
        List<TileAthanor> l = MAP.computeIfAbsent(t.getWorldObj(), w -> new HashMap<>())
            .computeIfAbsent(key(t.xCoord >> 4, t.zCoord >> 4), k -> new ArrayList<>());
        if (!l.contains(t)) l.add(t);
    }

    public static void remove(TileAthanor t) {
        Map<Long, List<TileAthanor>> m = t.getWorldObj() == null ? null : MAP.get(t.getWorldObj());
        if (m == null) return;
        List<TileAthanor> l = m.get(key(t.xCoord >> 4, t.zCoord >> 4));
        if (l != null) l.remove(t);
    }

    /** Controllers within {@code r} blocks of (x, y, z). */
    public static List<TileAthanor> near(World w, int x, int y, int z, int r) {
        List<TileAthanor> out = new ArrayList<>();
        Map<Long, List<TileAthanor>> m = MAP.get(w);
        if (m == null) return out;
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) {
            List<TileAthanor> l = m.get(key(cx, cz));
            if (l == null) continue;
            for (TileAthanor t : l) if (!t.isInvalid() && Math.abs(t.xCoord - x) <= r
                && Math.abs(t.yCoord - y) <= r
                && Math.abs(t.zCoord - z) <= r) out.add(t);
        }
        return out;
    }

    /** A part at (x, y, z) changed: the controllers whose structure may include it check again. */
    public static void partChanged(World w, int x, int y, int z) {
        if (w == null || w.isRemote) return;
        for (TileAthanor t : near(w, x, y, z, 5)) t.structureChanged();
        com.valier.magic.forgecraft.GrandForgeIndex.partChanged(w, x, y, z); // 1.7: the Grand Forge uses these hatches
    }

    /** Something arrived in a part at (x, y, z) (items, fluid, ember): the controllers near it wake. */
    public static void partFed(World w, int x, int y, int z) {
        if (w == null || w.isRemote) return;
        for (TileAthanor t : near(w, x, y, z, 5)) t.wake();
        com.valier.magic.forgecraft.GrandForgeIndex.partFed(w, x, y, z);
    }
}
