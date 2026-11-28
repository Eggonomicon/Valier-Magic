package com.valier.magic.worldgen;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Which feature versions each chunk already has: {@code Level.ValierMagic {featureId: version}} in the chunk's NBT.
 * <ul>
 * <li>Load: read the NBT only. The chunk isn't registered yet, so touching the world here would load it a second time
 * (the valier-loot pattern). A populated chunk that still needs a feature is offered to {@link RetroGen}.</li>
 * <li>Save: write the compound back (vanilla writes the chunk NBT fresh each time).</li>
 * <li>Unload: the copy in memory is dropped after the chunk's final save.</li>
 * </ul>
 */
public final class ChunkMarkers {

    public static final ChunkMarkers INSTANCE = new ChunkMarkers();
    public static final String TAG = "ValierMagic";

    private final Map<World, Map<Long, NBTTagCompound>> markers = new WeakHashMap<>();
    private final Map<World, Set<Long>> unloading = new WeakHashMap<>();

    private ChunkMarkers() {}

    private Map<Long, NBTTagCompound> of(World w) {
        return markers.computeIfAbsent(w, k -> new HashMap<>());
    }

    /** The chunk's marker compound (created empty if none). */
    public NBTTagCompound get(World w, int cx, int cz) {
        return of(w).computeIfAbsent(WorldUtil.key(cx, cz), k -> new NBTTagCompound());
    }

    public int version(World w, int cx, int cz, String featureId) {
        NBTTagCompound c = of(w).get(WorldUtil.key(cx, cz));
        return c == null ? 0 : c.getInteger(featureId);
    }

    /** Records that the chunk has this feature version; the chunk is saved with it. */
    public void mark(World w, int cx, int cz, String featureId, int version) {
        get(w, cx, cz).setInteger(featureId, version);
        Chunk c = WorldUtil.chunkIfLoaded(w, cx, cz);
        if (c != null) c.setChunkModified();
    }

    /** Self-tests: forget a chunk's markers, as if it came from before Valier Magic. */
    public void forget(World w, int cx, int cz) {
        of(w).put(WorldUtil.key(cx, cz), new NBTTagCompound());
        Chunk c = WorldUtil.chunkIfLoaded(w, cx, cz);
        if (c != null) c.setChunkModified();
    }

    /** Self-tests: forget one feature in a chunk. */
    public void forget(World w, int cx, int cz, String featureId) {
        get(w, cx, cz).removeTag(featureId);
        Chunk c = WorldUtil.chunkIfLoaded(w, cx, cz);
        if (c != null) c.setChunkModified();
    }

    public int size(World w) {
        Map<Long, NBTTagCompound> m = markers.get(w);
        return m == null ? 0 : m.size();
    }

    public void clear() {
        markers.clear();
        unloading.clear();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onChunkLoad(ChunkDataEvent.Load e) {
        World w = e.world;
        if (w == null || w.isRemote) return;
        Chunk chunk = e.getChunk();
        NBTTagCompound root = e.getData();
        NBTTagCompound level = root.hasKey("Level", 10) ? root.getCompoundTag("Level") : root;
        NBTTagCompound m = level.hasKey(TAG, 10) ? (NBTTagCompound) level.getCompoundTag(TAG)
            .copy() : new NBTTagCompound();
        long key = WorldUtil.key(chunk.xPosition, chunk.zPosition);
        of(w).put(key, m);
        Set<Long> u = unloading.get(w);
        if (u != null) u.remove(key);
        if (level.getBoolean("TerrainPopulated")) RetroGen.INSTANCE.offer(w, chunk.xPosition, chunk.zPosition, m);
    }

    @SubscribeEvent
    public void onChunkSave(ChunkDataEvent.Save e) {
        World w = e.world;
        if (w == null || w.isRemote) return;
        Chunk chunk = e.getChunk();
        long key = WorldUtil.key(chunk.xPosition, chunk.zPosition);
        Map<Long, NBTTagCompound> map = markers.get(w);
        NBTTagCompound m = map == null ? null : map.get(key);
        if (m != null && !m.hasNoTags()) {
            NBTTagCompound root = e.getData();
            NBTTagCompound level = root.hasKey("Level", 10) ? root.getCompoundTag("Level") : root;
            NBTTagCompound out = level.hasKey(TAG, 10) ? level.getCompoundTag(TAG) : new NBTTagCompound();
            for (Object k : m.func_150296_c()) out.setTag(
                (String) k,
                m.getTag((String) k)
                    .copy());
            level.setTag(TAG, out); // getCompoundTag returns a detached compound when missing, so always set it
        }
        Set<Long> u = unloading.get(w);
        if (u != null && u.remove(key) && map != null) map.remove(key);
    }

    @SubscribeEvent
    public void onChunkUnload(ChunkEvent.Unload e) {
        World w = e.world;
        if (w == null || w.isRemote) return;
        Chunk chunk = e.getChunk();
        unloading.computeIfAbsent(w, k -> new HashSet<>())
            .add(WorldUtil.key(chunk.xPosition, chunk.zPosition));
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload e) {
        markers.remove(e.world);
        unloading.remove(e.world);
    }
}
