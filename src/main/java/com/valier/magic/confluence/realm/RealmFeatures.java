package com.valier.magic.confluence.realm;

import net.minecraft.world.World;

import com.valier.magic.confluence.quintessence.Quintessence;

/**
 * What the realm's chunks get once their neighbours exist (1.5): the Return Gate on its brick dais on the Gate isle,
 * and a Quintessence spring in a brick basin on the Heart isle and on each outer isle. Placed with flag 2 (no
 * neighbour updates).
 */
public final class RealmFeatures {

    private RealmFeatures() {}

    static boolean inChunk(int x, int z, int cx, int cz) {
        return x >> 4 == cx && z >> 4 == cz;
    }

    /** An altar of this meta on a brick dais at (x, surface + 1, z), if that column is in this chunk. */
    static void altar(World w, int cx, int cz, RealmLayout.Isle is, int x, int z, int meta) {
        if (!inChunk(x, z, cx, cz)) return;
        int top = is.surface(x, z);
        if (top < 0) return;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) w.setBlock(x + dx, top, z + dz, RealmBlocks.stone, RealmBlocks.BRICK, 2);
        w.setBlock(x, top + 1, z, RealmAltars.altar, meta, 2);
        altars++;
    }

    /**
     * Where each altar stands: the three wardens' in the middle of their isles, the Heart's in its middle, the Lock on
     * the Heart's south edge.
     */
    public static int[] altarAt(int meta) {
        RealmLayout.Isle is = meta == RealmAltars.CINDER ? RealmLayout.CINDER
            : meta == RealmAltars.FORGE ? RealmLayout.FORGE
                : meta == RealmAltars.DIM ? RealmLayout.DIM : RealmLayout.HEART;
        int x = is.x, z = meta == RealmAltars.LOCK ? is.z + is.radius - 4 : is.z;
        return new int[] { x, is.surface(x, z) + 1, z };
    }

    /** Self-tests: altars placed. */
    public static long altars;

    public static void populate(World w, int cx, int cz) {
        RealmLayout.Isle[] isles = { RealmLayout.CINDER, RealmLayout.FORGE, RealmLayout.DIM, RealmLayout.HEART,
            RealmLayout.HEART };
        for (int m = 0; m < 5; m++) {
            int[] a = altarAt(m);
            altar(w, cx, cz, isles[m], a[0], a[2], m);
        }
        // ember vents: in the riverbed, and one on each warden's isle
        if (EmberVent.ventAt(cx, cz)) w.setBlock((cx << 4) + 8, RealmLayout.FLOOR, (cz << 4) + 8, EmberVent.vent, 0, 2);
        for (RealmLayout.Isle is : new RealmLayout.Isle[] { RealmLayout.CINDER, RealmLayout.FORGE, RealmLayout.DIM }) {
            int vx = is.x - is.radius / 3, vz = is.z;
            if (inChunk(vx, vz, cx, cz) && is.surface(vx, vz) > 0)
                w.setBlock(vx, is.surface(vx, vz), vz, EmberVent.vent, 0, 2);
        }
        // the earlier bosses' arenas: one on each of the first eight stepping isles
        for (int i = 0; i < RealmAltars.EARLIER.length && 5 + i < RealmLayout.ISLES.size(); i++) {
            RealmLayout.Isle is = RealmLayout.ISLES.get(5 + i);
            altar(w, cx, cz, is, is.x, is.z, RealmAltars.ARENA + i);
        }
        int[] g = RealmLayout.returnGate();
        if (inChunk(g[0], g[2], cx, cz)) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                w.setBlock(g[0] + dx, g[1] - 1, g[2] + dz, RealmBlocks.stone, RealmBlocks.BRICK, 2);
            w.setBlock(g[0], g[1], g[2], RealmBlocks.gate, 1, 2);
        }
        for (RealmLayout.Isle is : new RealmLayout.Isle[] { RealmLayout.HEART, RealmLayout.CINDER, RealmLayout.FORGE,
            RealmLayout.DIM }) {
            int sx = is.x + is.radius / 3, sz = is.z;
            if (!inChunk(sx, sz, cx, cz)) continue;
            int top = is.surface(sx, sz);
            if (top < 0) continue;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                w.setBlock(sx + dx, top, sz + dz, RealmBlocks.stone, RealmBlocks.BRICK, 2);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) w.setBlock(sx + dx, top, sz + dz, Quintessence.block, 0, 2);
            springs++;
        }
    }

    /** Self-tests: springs placed. */
    public static long springs;
}
