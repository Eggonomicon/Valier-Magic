package com.valier.magic.confluence.realm;

import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

/**
 * Builds the Confluence Realm's chunks from {@link RealmLayout}: isles of realm stone with a turf top, the riverbed
 * with its rivers of liquid ember far below, and nothing else. No ores, no structures, no creatures of its own (the
 * realm's dwellers are placed, not spawned), and no other mod's decoration (its biome is the sky).
 */
public class RealmChunkProvider implements IChunkProvider {

    final World world;
    /** Self-tests: chunks built. */
    public static long built;

    public RealmChunkProvider(World world) {
        this.world = world;
    }

    @Override
    public Chunk provideChunk(int cx, int cz) {
        Block[] blocks = new Block[65536];
        byte[] metas = new byte[65536];
        fill(cx, cz, blocks, metas);
        Chunk c = new Chunk(world, blocks, metas, cx, cz);
        // through the EndlessIDs-safe setter: GTNH refuses the vanilla biome array
        for (int i = 0; i < 256; i++)
            com.valier.magic.confluence.rite.WorldRites.BiomeShaping.setBiome(c, i, BiomeGenBase.sky.biomeID);
        c.generateSkylightMap();
        built++;
        return c;
    }

    static int index(int x, int y, int z) {
        return (x * 16 + z) * 256 + y;
    }

    /** Fills one chunk's blocks (also used by the self-tests). */
    public static void fill(int cx, int cz, Block[] blocks, byte[] metas) {
        int x0 = cx << 4, z0 = cz << 4;
        Block stone = RealmBlocks.stone, ember = RealmBlocks.liquidEmber;
        // the floor and its rivers
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int bx = x0 + x, bz = z0 + z;
            double d = Math.hypot(bx, bz);
            if (d > RealmLayout.FLOOR_RADIUS) continue;
            int under = RealmLayout.FLOOR - 4 - (int) (3 * (d / RealmLayout.FLOOR_RADIUS));
            for (int y = Math.max(1, under); y <= RealmLayout.FLOOR; y++) {
                blocks[index(x, y, z)] = stone;
                metas[index(x, y, z)] = RealmBlocks.BED;
            }
            if (RealmLayout.river(bx, bz)) for (int y = RealmLayout.FLOOR - 1; y <= RealmLayout.FLOOR; y++) {
                blocks[index(x, y, z)] = ember;
                metas[index(x, y, z)] = 0;
            }
            blocks[index(x, 0, z)] = Blocks.bedrock;
        }
        // the isles
        for (RealmLayout.Isle is : RealmLayout.ISLES) {
            if (!is.near(x0, z0, x0 + 15, z0 + 15)) continue;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int bx = x0 + x, bz = z0 + z, top = is.surface(bx, bz);
                if (top < 0) continue;
                int bottom = Math.min(top - 1, is.bottom(bx, bz));
                for (int y = Math.max(1, bottom); y <= top; y++) {
                    blocks[index(x, y, z)] = stone;
                    metas[index(x, y, z)] = y == top ? RealmBlocks.TURF
                        : y >= top - 2 ? RealmBlocks.SOIL : RealmBlocks.STONE;
                }
            }
        }
    }

    @Override
    public Chunk loadChunk(int cx, int cz) {
        return provideChunk(cx, cz);
    }

    @Override
    public boolean chunkExists(int cx, int cz) {
        return true;
    }

    @Override
    public void populate(IChunkProvider p, int cx, int cz) {
        RealmFeatures.populate(world, cx, cz);
    }

    @Override
    public boolean saveChunks(boolean all, IProgressUpdate progress) {
        return true;
    }

    @Override
    public boolean unloadQueuedChunks() {
        return false;
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public String makeString() {
        return "ValierRealm";
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List getPossibleCreatures(EnumCreatureType type, int x, int y, int z) {
        return Collections.emptyList();
    }

    @Override
    public ChunkPosition func_147416_a(World w, String name, int x, int y, int z) {
        return null;
    }

    @Override
    public int getLoadedChunkCount() {
        return 0;
    }

    @Override
    public void recreateStructures(int cx, int cz) {}

    @Override
    public void saveExtraData() {}
}
