package com.valier.magic.confluence.engine;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.confluence.IConfluencePool;

/**
 * One Confluence Engine per team (1.5), saved with the world: which team's Engine stands where, and the ones loaded now
 * (the pool lookup is a map read, never a scan).
 */
public final class EngineRegistry extends WorldSavedData {

    public static final String NAME = "valiermagic_engines";
    /** team -> {dim, x, y, z}. */
    final Map<String, int[]> engines = new HashMap<>();
    /** team -> its Engine while loaded (server side). */
    static final Map<String, TileConfluenceEngine> LIVE = new HashMap<>();

    public EngineRegistry(String name) {
        super(name);
    }

    public static EngineRegistry get() {
        WorldServer w = DimensionManager.getWorld(0);
        EngineRegistry r = (EngineRegistry) w.mapStorage.loadData(EngineRegistry.class, NAME);
        if (r == null) {
            r = new EngineRegistry(NAME);
            w.mapStorage.setData(NAME, r);
        }
        return r;
    }

    /** The team's running Engine in this world, as a pool, or null. */
    public static IConfluencePool poolFor(World w, String team) {
        if (team == null || LIVE.isEmpty()) return null;
        TileConfluenceEngine e = LIVE.get(team);
        return e != null && !e.isInvalid() && e.getWorldObj() == w && e.running() ? e : null;
    }

    /** The team's loaded Engine, or null (Sorcery's day length and starlight read it). */
    public static TileConfluenceEngine engineOf(String team) {
        TileConfluenceEngine e = team == null ? null : LIVE.get(team);
        return e != null && !e.isInvalid() ? e : null;
    }

    static int[] pos(TileConfluenceEngine e) {
        return new int[] { e.getWorldObj().provider.dimensionId, e.xCoord, e.yCoord, e.zCoord };
    }

    /** Claims the team's one Engine for this one; null if it is (now) theirs, else the lang key why not. */
    static String claim(TileConfluenceEngine e, String team) {
        EngineRegistry r = get();
        int[] here = pos(e), there = r.engines.get(team);
        if (there != null && !java.util.Arrays.equals(here, there)) {
            WorldServer w = DimensionManager.getWorld(there[0]);
            // the old one is gone only if we can see its place and no Engine stands there
            boolean seen = w != null && w.getChunkProvider()
                .chunkExists(there[1] >> 4, there[3] >> 4);
            if (!seen || w.getTileEntity(there[1], there[2], there[3]) instanceof TileConfluenceEngine)
                return "valiermagic.engine.why.second";
        }
        if (there == null || !java.util.Arrays.equals(here, there)) {
            r.engines.put(team, here);
            r.markDirty();
        }
        LIVE.put(team, e);
        return null;
    }

    /** The Engine was broken: its team may build another. */
    static void released(TileConfluenceEngine e, String team) {
        EngineRegistry r = get();
        int[] there = r.engines.get(team);
        if (there != null && java.util.Arrays.equals(there, pos(e))) {
            r.engines.remove(team);
            r.markDirty();
        }
        LIVE.remove(team, e);
    }

    static void unloaded(TileConfluenceEngine e, String team) {
        LIVE.remove(team, e);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        engines.clear();
        NBTTagList l = tag.getTagList("Engines", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            int[] p = t.getIntArray("Pos");
            if (p.length == 4) engines.put(t.getString("Team"), p);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList l = new NBTTagList();
        for (Map.Entry<String, int[]> e : engines.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("Team", e.getKey());
            t.setIntArray("Pos", e.getValue());
            l.appendTag(t);
        }
        tag.setTag("Engines", l);
    }
}
