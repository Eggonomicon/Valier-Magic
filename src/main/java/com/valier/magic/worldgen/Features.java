package com.valier.magic.worldgen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.valier.magic.ValierMagic;

/** The registry of {@link Feature}s, and how a chunk being generated now runs them. */
public final class Features {

    private Features() {}

    private static final Map<String, Feature> FEATURES = new LinkedHashMap<>();
    private static final Map<String, long[]> COUNTS = new LinkedHashMap<>(); // per feature: [new, retro] x [placed,
                                                                             // nothing, rejected, wait]

    /** True while a feature runs from GregTech's world generation (the GT bridge). */
    public static boolean viaGt;

    /** Register in preInit or init. Ids are school-prefixed ({@code embers.}, {@code sorcery.}, {@code core.}). */
    public static synchronized void register(Feature f) {
        if (FEATURES.containsKey(f.id)) throw new IllegalStateException("Duplicate Valier Magic feature " + f.id);
        FEATURES.put(f.id, f);
        COUNTS.put(f.id, new long[8]);
    }

    public static Feature get(String id) {
        return FEATURES.get(id);
    }

    public static List<Feature> all() {
        return Collections.unmodifiableList(new ArrayList<>(FEATURES.values()));
    }

    /** Features this chunk still needs: allowed here, and the chunk's marker holds an older version (or none). */
    public static List<Feature> pending(World w, int cx, int cz, NBTTagCompound markers) {
        List<Feature> out = null;
        if (WorldUtil.isPersonalSpace(w)) return Collections.emptyList();
        for (Feature f : FEATURES.values()) {
            if (!f.allowedIn(w) || !f.appliesTo(w, cx, cz)) continue;
            if (markers != null && markers.getInteger(f.id) >= f.version()) continue;
            if (out == null) out = new ArrayList<>(2);
            out.add(f);
        }
        return out == null ? Collections.emptyList() : out;
    }

    /** Runs the features a chunk being generated now needs, and marks them done. */
    public static void generateNew(World w, int cx, int cz, boolean fromGt) {
        if (w.isRemote || FEATURES.isEmpty()) return;
        NBTTagCompound markers = ChunkMarkers.INSTANCE.get(w, cx, cz);
        List<Feature> todo = pending(w, cx, cz, markers);
        if (todo.isEmpty()) return;
        boolean old = viaGt;
        viaGt = fromGt;
        try {
            for (Feature f : todo) {
                Feature.Result r;
                try {
                    r = f.generate(w, cx, cz, WorldUtil.random(w, cx, cz, f.id), false);
                } catch (Throwable t) {
                    ValierMagic.LOG.error("Feature " + f.id + " failed in new chunk " + cx + "," + cz, t);
                    r = Feature.Result.NOTHING;
                }
                count(f, false, r);
                if (r != Feature.Result.WAIT) ChunkMarkers.INSTANCE.mark(w, cx, cz, f.id, f.version());
            }
        } finally {
            viaGt = old;
        }
    }

    static void count(Feature f, boolean retro, Feature.Result r) {
        long[] c = COUNTS.get(f.id);
        if (c != null) c[(retro ? 4 : 0) + r.ordinal()]++;
    }

    /** [placed, nothing, rejected, wait] counts for new chunks (retro = false) or old ones. */
    public static long[] counts(String id, boolean retro) {
        long[] c = COUNTS.get(id), out = new long[4];
        if (c != null) System.arraycopy(c, retro ? 4 : 0, out, 0, 4);
        return out;
    }

    public static List<String> describe() {
        List<String> lines = new ArrayList<>();
        lines.add("Valier Magic features: " + FEATURES.size());
        for (Feature f : FEATURES.values()) {
            long[] n = counts(f.id, false), r = counts(f.id, true);
            lines.add(
                " " + f.id
                    + " v"
                    + f.version()
                    + " | new chunks: "
                    + n[0]
                    + " placed, "
                    + n[1]
                    + " empty, "
                    + n[2]
                    + " rejected | retro-gen: "
                    + r[0]
                    + " placed, "
                    + r[1]
                    + " empty, "
                    + r[2]
                    + " rejected, "
                    + r[3]
                    + " waits");
        }
        return lines;
    }

    /** For callers that need a random for a feature outside generate (tests). */
    public static Random random(World w, int cx, int cz, String id) {
        return WorldUtil.random(w, cx, cz, id);
    }
}
