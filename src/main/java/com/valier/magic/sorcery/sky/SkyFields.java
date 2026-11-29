package com.valier.magic.sorcery.sky;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * The late ages' fields over the sky: a working Firmament Ward (UMV) makes every gatherer in its reach drink as under a
 * full open night sky, by day or under a roof; the Throne of Stars (UXV) doubles every gatherer in its reach and gives
 * the players near it the great constellations' perks. Fields register while they work; a gatherer asks once per
 * gather (a handful of distance checks).
 */
public final class SkyFields {

    /** A full open night sky's starlight a tick, for a gatherer under a Ward. */
    public static final double FULL = 1.0;

    public interface Field {

        /** Whether it covers (x, y, z) in {@code w} right now. */
        boolean covers(World w, int x, int y, int z);

        /** True for the Throne of Stars (doubles and gives perks), false for a Ward (full sky). */
        boolean throne();
    }

    static final Set<Field> FIELDS = Collections.newSetFromMap(new WeakHashMap<>());

    private SkyFields() {}

    public static void add(Field f) {
        FIELDS.add(f);
    }

    public static void remove(Field f) {
        FIELDS.remove(f);
    }

    /** The starlight a tick at (x, y, z) after the fields: at least a full sky under a Ward, doubled near a Throne. */
    public static double apply(World w, int x, int y, int z, double base) {
        if (FIELDS.isEmpty()) return base;
        double v = base;
        boolean throne = false;
        for (Field f : FIELDS) {
            if (!f.covers(w, x, y, z)) continue;
            if (f.throne()) throne = true;
            else v = Math.max(v, FULL);
        }
        return throne ? v * 2 : v;
    }

    /** Whether a working Throne of Stars reaches (x, y, z) in {@code w}. */
    public static boolean nearThrone(World w, int x, int y, int z) {
        for (Field f : FIELDS) if (f.throne() && f.covers(w, x, y, z)) return true;
        return false;
    }

    /** For a tile: covers if in the same world and within {@code r} blocks (cube). */
    public static boolean within(TileEntity te, World w, int x, int y, int z, int r) {
        return te.getWorldObj() == w && !te.isInvalid()
            && Math.abs(te.xCoord - x) <= r
            && Math.abs(te.yCoord - y) <= r
            && Math.abs(te.zCoord - z) <= r;
    }
}
