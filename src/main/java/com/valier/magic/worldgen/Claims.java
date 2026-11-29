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

    /**
     * "team:&lt;uid&gt;" of the team that claimed chunk (cx, cz) (the key ServerUtilitiesTeams gives players), or null
     * if it is unclaimed or ServerUtilities isn't loaded. If the check itself fails it answers "?" (claimed by someone
     * unknown), so callers that compare keys say no.
     */
    public static String teamAt(World w, int cx, int cz) {
        if (!SU) return null;
        try {
            return Su.team(w.provider.dimensionId, cx, cz);
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                ValierMagic.LOG.warn("ServerUtilities claim check failed; treating chunks as claimed", t);
            }
            return "?";
        }
    }

    /**
     * True if every chunk in the range (inclusive) is unclaimed or claimed by {@code team} ("team:&lt;uid&gt;"; any
     * other
     * key, such as a player without a team, only allows unclaimed land). A failed check counts as no.
     */
    public static boolean allowedFor(World w, int cx0, int cz0, int cx1, int cz1, String team) {
        if (!SU) return true;
        for (int cx = cx0; cx <= cx1; cx++) for (int cz = cz0; cz <= cz1; cz++) {
            String t = teamAt(w, cx, cz);
            if (t != null && !t.equals(team)) return false;
        }
        return true;
    }

    private static final class Su {

        static String team(int dim, int cx, int cz) {
            if (!Universe.loaded() || !ClaimedChunks.isActive()) return null;
            ForgeTeam t = ClaimedChunks.instance.getChunkTeam(new ChunkDimPos(cx, cz, dim));
            return t == null ? null : "team:" + t.getUIDCode();
        }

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
