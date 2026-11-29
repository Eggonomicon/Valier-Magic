package com.valier.magic.confluence;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.World;

import cpw.mods.fml.common.Loader;
import serverutils.data.ClaimedChunks;
import serverutils.lib.data.ForgeTeam;
import serverutils.lib.data.Universe;
import serverutils.lib.math.ChunkDimPos;

/**
 * Who may change a chunk: unclaimed land, or land claimed by the acting team (ServerUtilities claims, the only claim
 * system on Valier). If the check itself fails, the answer is no.
 */
public final class ClaimCheck {

    private ClaimCheck() {}

    private static final boolean SU = Loader.isModLoaded("serverutilities");
    /** Self-tests: chunk claims without ServerUtilities ("dim:cx:cz" to team key). */
    public static final Map<String, String> TEST_CLAIMS = new HashMap<>();

    /** The team key that claimed chunk (cx, cz), or null if unclaimed. */
    public static String teamAt(World w, int cx, int cz) {
        String t = TEST_CLAIMS.get(w.provider.dimensionId + ":" + cx + ":" + cz);
        if (t != null) return t;
        if (!SU) return null;
        return Su.teamAt(w.provider.dimensionId, cx, cz);
    }

    /** True if chunk (cx, cz) is unclaimed or claimed by {@code team}. */
    public static boolean allowed(World w, int cx, int cz, String team) {
        try {
            String t = teamAt(w, cx, cz);
            return t == null || t.equals(team);
        } catch (Throwable e) {
            return false;
        }
    }

    /** True if every chunk in the range (inclusive) is unclaimed or claimed by {@code team}. */
    public static boolean allowed(World w, int cx0, int cz0, int cx1, int cz1, String team) {
        for (int cx = cx0; cx <= cx1; cx++)
            for (int cz = cz0; cz <= cz1; cz++) if (!allowed(w, cx, cz, team)) return false;
        return true;
    }

    private static final class Su {

        static String teamAt(int dim, int cx, int cz) {
            if (!Universe.loaded() || !ClaimedChunks.isActive()) return null;
            ForgeTeam t = ClaimedChunks.instance.getChunkTeam(new ChunkDimPos(cx, cz, dim));
            return t == null ? null : "team:" + t.getUIDCode();
        }
    }
}
