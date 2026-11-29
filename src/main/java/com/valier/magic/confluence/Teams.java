package com.valier.magic.confluence;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import cpw.mods.fml.common.Loader;
import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.Universe;

/**
 * A player's team key, the same form Sorcery's Throne and the core claim helpers use: "team:&lt;uid&gt;" for a
 * ServerUtilities team, else "player:&lt;uuid&gt;".
 */
public final class Teams {

    private Teams() {}

    /** Self-tests: players put in one team without ServerUtilities (uuid to team key). */
    public static final Map<UUID, String> TEST_TEAMS = new HashMap<>();

    private static final boolean SU = Loader.isModLoaded("serverutilities");

    public static String of(UUID player) {
        if (player == null) return null;
        String test = TEST_TEAMS.get(player);
        if (test != null) return test;
        if (SU) {
            try {
                String t = Su.key(player);
                if (t != null) return t;
            } catch (Throwable ignored) {
                // no team data yet
            }
        }
        return "player:" + player;
    }

    public static boolean same(UUID a, UUID b) {
        if (a == null || b == null) return false;
        if (a.equals(b)) return true;
        String ta = of(a);
        return ta != null && ta.equals(of(b));
    }

    private static final class Su {

        static String key(UUID player) {
            if (!Universe.loaded()) return null;
            ForgePlayer fp = Universe.get()
                .getPlayer(player);
            if (fp == null || !fp.hasTeam() || fp.team == null || !fp.team.isValid()) return null;
            return "team:" + fp.team.getUIDCode();
        }
    }
}
