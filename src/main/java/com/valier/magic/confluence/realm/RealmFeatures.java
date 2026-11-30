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

    public static void populate(World w, int cx, int cz) {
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
