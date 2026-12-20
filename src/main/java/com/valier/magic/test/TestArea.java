package com.valier.magic.test;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

/**
 * Helpers for self-tests that build in an empty corner of the test world. Each school picks its own chunk area so steps
 * never overlap: core uses chunks x 600..660, Valier Embers x 700..760, Valier Sorcery x 800..860 (all at z 600..660).
 */
public final class TestArea {

    private TestArea() {}

    public static WorldServer overworld() {
        return DimensionManager.getWorld(0);
    }

    /** Loads (or keeps loaded) every chunk in the range; loading again also takes a chunk off the unload queue. */
    public static void keepLoaded(WorldServer w, int cx0, int cz0, int cx1, int cz1) {
        for (int cx = cx0; cx <= cx1; cx++)
            for (int cz = cz0; cz <= cz1; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
        // an empty world stops ticking entities and tile entities after 1,200 ticks: keep it awake while a step runs
        w.resetUpdateEntityTick();
    }

    /** Saves and unloads one chunk now (unless a player is near it); true when it is gone. */
    public static boolean unloadChunk(WorldServer w, int cx, int cz) {
        for (int k = 0; k < 64 && w.theChunkProviderServer.chunkExists(cx, cz); k++) {
            w.theChunkProviderServer.unloadChunksIfNotNearSpawn(cx, cz);
            w.theChunkProviderServer.unloadQueuedChunks();
        }
        return !w.theChunkProviderServer.chunkExists(cx, cz);
    }

    /**
     * The block kinds ("modid:name@meta") in the n x n chunks from (cx0, cz0), y0 to y1, that
     * {@link com.valier.magic.worldgen.NaturalBlocks} calls unnatural, with counts, most first (at most 60). In land
     * nobody has touched these are world-gen structures or terrain the natural list doesn't know yet. Loaded chunks
     * only.
     */
    public static String unnatural(WorldServer w, int cx0, int cz0, int n, int y0, int y1) {
        java.util.Map<String, Integer> count = new java.util.HashMap<>();
        for (int cx = cx0; cx < cx0 + n; cx++) for (int cz = cz0; cz < cz0 + n; cz++) {
            if (!w.theChunkProviderServer.chunkExists(cx, cz)) continue;
            net.minecraft.world.chunk.Chunk c = w.getChunkFromChunkCoords(cx, cz);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = y0; y <= y1; y++) {
                Block b = c.getBlock(x, y, z);
                if (b == Blocks.air) continue;
                int meta = c.getBlockMetadata(x, y, z);
                if (com.valier.magic.worldgen.NaturalBlocks.isNatural(b, meta)) continue;
                count.merge(Block.blockRegistry.getNameForObject(b) + "@" + meta, 1, Integer::sum);
            }
        }
        java.util.List<java.util.Map.Entry<String, Integer>> l = new java.util.ArrayList<>(count.entrySet());
        l.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < Math.min(60, l.size()); i++) sb.append(i == 0 ? "" : ", ")
            .append(
                l.get(i)
                    .getKey())
            .append('=')
            .append(
                l.get(i)
                    .getValue());
        return sb.append(l.size() > 60 ? ", ... " + (l.size() - 60) + " more}" : "}")
            .toString();
    }

    public static int loadedChunks(WorldServer w) {
        return w.theChunkProviderServer.getLoadedChunkCount();
    }

    /** Fills a box (inclusive) with one block, flag 2 (no neighbour updates, so nothing falls or flows mid-test). */
    public static void fill(WorldServer w, int x0, int y0, int z0, int x1, int y1, int z1, Block block, int meta) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) {
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof IInventory inv)
                for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
            w.setBlock(x, y, z, block, meta, 2);
        }
    }

    public static void clear(WorldServer w, int x0, int y0, int z0, int x1, int y1, int z1) {
        fill(w, x0, y0, z0, x1, y1, z1, Blocks.air, 0);
        killEntities(w, x0, y0, z0, x1, y1, z1);
    }

    /**
     * Clears the box, and everything above it up to the highest block over its columns (trees grown in earlier runs).
     */
    public static void clearToSky(WorldServer w, int x0, int y0, int z0, int x1, int y1, int z1) {
        int top = y1;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) top = Math.max(top, w.getHeightValue(x, z));
        clear(w, x0, y0, z0, x1, Math.min(255, top), z1);
    }

    /** Removes dropped items and non-player entities in the box. */
    public static void killEntities(WorldServer w, int x0, int y0, int z0, int x1, int y1, int z1) {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x0 - 1, y0 - 1, z0 - 1, x1 + 2, y1 + 2, z1 + 2);
        @SuppressWarnings("unchecked")
        List<Entity> list = w.getEntitiesWithinAABB(Entity.class, box);
        for (Entity e : list) if (!(e instanceof EntityPlayer)) e.setDead();
    }

    public static int countItems(WorldServer w, int x0, int y0, int z0, int x1, int y1, int z1) {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x0, y0, z0, x1 + 1, y1 + 1, z1 + 1);
        int n = 0;
        @SuppressWarnings("unchecked")
        List<EntityItem> list = w.getEntitiesWithinAABB(EntityItem.class, box);
        for (EntityItem e : list) if (!e.isDead) n += e.getEntityItem().stackSize;
        return n;
    }

    /**
     * A real GregTech iron hammer (with its tool stats), by reflection: GregTech's tool class names interfaces of mods
     * that aren't on the compile path.
     */
    /**
     * A GregTech tool ({@code IDMetaTool01} field name, e.g. "PICKAXE") with a head of {@code head} and a wood handle.
     */
    public static net.minecraft.item.ItemStack gtTool(String tool, gregtech.api.enums.Materials head) {
        try {
            Class<?> c = Class.forName("gregtech.common.items.MetaGeneratedTool01");
            Object inst = c.getField("INSTANCE")
                .get(null);
            Class<?> ids = Class.forName("gregtech.common.items.IDMetaTool01");
            Object which = ids.getField(tool)
                .get(null);
            int id = ids.getField("ID")
                .getInt(which);
            return (net.minecraft.item.ItemStack) c
                .getMethod(
                    "getToolWithStats",
                    int.class,
                    int.class,
                    gregtech.api.enums.Materials.class,
                    gregtech.api.enums.Materials.class,
                    long[].class)
                .invoke(inst, id, 1, head, gregtech.api.enums.Materials.Wood, null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("GregTech tool " + tool, e);
        }
    }

    public static net.minecraft.item.ItemStack gtHammer() {
        try {
            Class<?> c = Class.forName("gregtech.common.items.MetaGeneratedTool01");
            Object tool = c.getField("INSTANCE")
                .get(null);
            Class<?> ids = Class.forName("gregtech.common.items.IDMetaTool01");
            Object hammer = ids.getField("HARDHAMMER")
                .get(null);
            int id = ids.getField("ID")
                .getInt(hammer);
            return (net.minecraft.item.ItemStack) c
                .getMethod(
                    "getToolWithStats",
                    int.class,
                    int.class,
                    gregtech.api.enums.Materials.class,
                    gregtech.api.enums.Materials.class,
                    long[].class)
                .invoke(tool, id, 1, gregtech.api.enums.Materials.Iron, gregtech.api.enums.Materials.Wood, null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("GregTech hammer", e);
        }
    }
}
