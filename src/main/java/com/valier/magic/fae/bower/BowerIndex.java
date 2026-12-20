package com.valier.magic.fae.bower;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.util.ChunkLists;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Which Bowers stand in which chunks, so a block placed or broken near one tells only the Bowers whose fancy box holds
 * it to look again (the design: "haunt and fancy are checked when placed and when a nearby block changes"). A Bower is
 * listed while it is loaded. A block event costs one map lookup per chunk it might reach.
 */
public final class BowerIndex {

    private BowerIndex() {}

    private static final Map<World, HashMap<Long, List<TileFaeBower>>> BY_WORLD = new WeakHashMap<>();
    public static final Events EVENTS = new Events();

    static long key(int cx, int cz) {
        return ((long) cx & 0xFFFFFFFFL) | ((long) cz << 32);
    }

    static void add(TileFaeBower b) {
        World w = b.getWorldObj();
        if (w == null || w.isRemote) return;
        List<TileFaeBower> l = ChunkLists
            .at(BY_WORLD.computeIfAbsent(w, k -> new HashMap<>()), key(b.xCoord >> 4, b.zCoord >> 4), 2);
        if (!l.contains(b)) l.add(b);
    }

    static void remove(TileFaeBower b) {
        World w = b.getWorldObj();
        if (w == null) return;
        HashMap<Long, List<TileFaeBower>> m = BY_WORLD.get(w);
        if (m == null) return;
        long k = key(b.xCoord >> 4, b.zCoord >> 4);
        List<TileFaeBower> l = m.get(k);
        if (l == null) return;
        l.remove(b);
        if (l.isEmpty()) m.remove(k);
    }

    /** Bowers loaded in the world (the perf self-test). */
    public static int count(World w) {
        HashMap<Long, List<TileFaeBower>> m = BY_WORLD.get(w);
        int n = 0;
        if (m != null) for (List<TileFaeBower> l : m.values()) n += l.size();
        return n;
    }

    /**
     * Whether a loaded Bower stands within r blocks of (x, y, z) (Verdance's dewberry wants one): one map lookup per
     * chunk in reach, no block read.
     */
    public static boolean near(World w, int x, int y, int z, int r) {
        if (w == null || w.isRemote) return false;
        HashMap<Long, List<TileFaeBower>> m = BY_WORLD.get(w);
        if (m == null) return false;
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) {
            List<TileFaeBower> l = m.get(key(cx, cz));
            if (l == null) continue;
            for (TileFaeBower b : l) if (Math.abs(b.xCoord - x) <= r && Math.abs(b.zCoord - z) <= r
                && Math.abs(b.yCoord - y) <= r
                && !b.isInvalid()) return true;
        }
        return false;
    }

    /** A block changed at (x, y, z): Bowers whose fancy box holds it look again next cycle. */
    public static void changed(World w, int x, int y, int z) {
        if (w == null || w.isRemote) return;
        HashMap<Long, List<TileFaeBower>> m = BY_WORLD.get(w);
        if (m == null) return;
        int r = FaeConfig.fancyRadius;
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) {
            List<TileFaeBower> l = m.get(key(cx, cz));
            if (l == null) continue;
            for (TileFaeBower b : l) if (Math.abs(b.xCoord - x) <= r && Math.abs(b.zCoord - z) <= r
                && y >= b.yCoord - 2
                && y <= b.yCoord + 3) b.lookAgain();
        }
    }

    /** Public for Forge's event bus. */
    public static final class Events {

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onPlace(BlockEvent.PlaceEvent e) {
            if (!e.isCanceled()) changed(e.world, e.x, e.y, e.z);
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onBreak(BlockEvent.BreakEvent e) {
            if (!e.isCanceled()) changed(e.world, e.x, e.y, e.z);
        }

        @SubscribeEvent
        public void onWorldUnload(WorldEvent.Unload e) {
            BY_WORLD.remove(e.world);
        }
    }
}
