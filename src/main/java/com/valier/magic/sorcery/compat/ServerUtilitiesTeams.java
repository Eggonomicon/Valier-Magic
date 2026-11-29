package com.valier.magic.sorcery.compat;

import java.util.UUID;

import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.Universe;

/**
 * A player's ServerUtilities team. Only loaded when ServerUtilities is (callers check
 * {@code Loader.isModLoaded("serverutilities")} first).
 */
public final class ServerUtilitiesTeams {

    private ServerUtilitiesTeams() {}

    /** "team:" + the team's id code, or null if the player has no team (or ServerUtilities has no data yet). */
    public static String key(UUID player) {
        if (player == null || !Universe.loaded()) return null;
        ForgePlayer fp = Universe.get()
            .getPlayer(player);
        if (fp == null || !fp.hasTeam() || fp.team == null || !fp.team.isValid()) return null;
        return "team:" + fp.team.getUIDCode();
    }
}
