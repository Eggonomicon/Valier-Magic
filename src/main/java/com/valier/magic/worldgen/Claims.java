package com.valier.magic.worldgen;

import net.minecraft.world.World;

import com.valier.magic.ValierMagic;

import cpw.mods.fml.common.Loader;
import serverutils.data.ClaimedChunks;
import serverutils.lib.data.ForgeTeam;
import serverutils.lib.data.Universe;
import serverutils.lib.math.ChunkDimPos;

/**
 * ServerUtilities claims, the only claim system on Valier (valierclaims only sets ServerUtilities' claim defaults, so
 * checking ServerUtilities covers it). If the check itself fails, the chunk counts as claimed: no structure is better
 * than
 * one in someone's base.
 */
public final class Claims {

    private Claims() {}

    private static final boolean SU = Loader.isModLoaded("serverutilities");
    private static boolean warned;

    /** True if any chunk in the range (inclusive) is claimed. */
    public static boolean anyClaimed(World w, int cx0, int cz0, int cx1, int cz1) {
        if (!SU) return false;
        try {
            return Su.any(w.provider.dimensionId, cx0, cz0, cx1, cz1);
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                ValierMagic.LOG
                    .warn("ServerUtilities claim check failed; treating chunks as claimed (no structures)", t);
            }
            return true;
        }
    }

    /** True if chunk (cx, cz) or any chunk within {@code radius} of it is claimed. */
    public static boolean claimedNear(World w, int cx, int cz, int radius) {
        return anyClaimed(w, cx - radius, cz - radius, cx + radius, cz + radius);
    }

    private static final class Su {

        static boolean any(int dim, int cx0, int cz0, int cx1, int cz1) {
            if (!Universe.loaded() || !ClaimedChunks.isActive()) return false;
            for (int cx = cx0; cx <= cx1; cx++) for (int cz = cz0; cz <= cz1; cz++) {
                ForgeTeam t = ClaimedChunks.instance.getChunkTeam(new ChunkDimPos(cx, cz, dim));
                if (t != null) return true;
            }
            return false;
        }
    }
}
