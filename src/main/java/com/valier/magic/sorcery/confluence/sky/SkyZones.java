package com.valier.magic.sorcery.confluence.sky;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.world.World;

/**
 * Areas around Confluence Stones where a Vigil holds: Clearsky (no rain falls) or Skyward (the owner's team flies).
 * Each Vigil step refreshes its zone; a zone not refreshed for 3 seconds is gone (a stone broken mid-Vigil, a world
 * unloaded). Server side; Clearsky's zones are sent to clients by {@link SkyRiteEvents}.
 */
public final class SkyZones {

    public static final SkyZones CLEARSKY = new SkyZones(), SKYWARD = new SkyZones();

    public static final class Zone {

        public final int dim, x, y, z, r;
        public final String team;
        long until;

        Zone(int dim, int x, int y, int z, int r, String team, long until) {
            this.dim = dim;
            this.x = x;
            this.y = y;
            this.z = z;
            this.r = r;
            this.team = team;
            this.until = until;
        }
    }

    private final Map<String, Zone> zones = new HashMap<>();
    /** Bumped on every add or removal, so the sync knows when to send. */
    public int version;

    private SkyZones() {}

    private static String key(int dim, int x, int y, int z) {
        return dim + ":" + x + "," + y + "," + z;
    }

    /** Adds or refreshes the zone of the stone at (x, y, z) for the next 3 seconds. */
    public void hold(World w, int x, int y, int z, int r, String team) {
        String k = key(w.provider.dimensionId, x, y, z);
        long until = w.getTotalWorldTime() + 60;
        Zone old = zones.get(k);
        if (old != null && old.r == r && old.team.equals(team)) {
            old.until = until;
            return;
        }
        zones.put(k, new Zone(w.provider.dimensionId, x, y, z, r, team, until));
        version++;
    }

    public void remove(World w, int x, int y, int z) {
        if (zones.remove(key(w.provider.dimensionId, x, y, z)) != null) version++;
    }

    /** Drops zones whose Vigil stopped refreshing them. */
    void expire(World w) {
        long now = w.getTotalWorldTime();
        for (Iterator<Zone> it = zones.values()
            .iterator(); it.hasNext();) {
            Zone z = it.next();
            if (z.dim == w.provider.dimensionId && z.until < now) {
                it.remove();
                version++;
            }
        }
    }

    /** The zone covering (x, y, z) in this world, for this team (null team: any); null if none. */
    public Zone at(World w, double x, double y, double z, String team) {
        int dim = w.provider.dimensionId;
        long now = w.getTotalWorldTime();
        for (Zone zn : zones.values()) {
            if (zn.dim != dim || zn.until < now) continue;
            if (team != null && !team.equals(zn.team)) continue;
            double dx = x - (zn.x + 0.5), dz = z - (zn.z + 0.5), dy = y - zn.y;
            if (dx * dx + dz * dz <= (double) zn.r * zn.r && Math.abs(dy) <= zn.r) return zn;
        }
        return null;
    }

    /** The zones of one dimension, for the client sync. */
    public List<Zone> inDim(int dim) {
        List<Zone> out = new ArrayList<>();
        for (Zone z : zones.values()) if (z.dim == dim) out.add(z);
        return out;
    }

    public int size() {
        return zones.size();
    }

    public void clear() {
        zones.clear();
        version++;
    }
}
