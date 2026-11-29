package com.valier.magic.embers.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.entity.EntityAncientGolem;
import com.valier.magic.worldgen.Feature;
import com.valier.magic.worldgen.NaturalBlocks;
import com.valier.magic.worldgen.StructurePlacer;
import com.valier.magic.worldgen.WorldUtil;

/**
 * Embers' Small Ruin: a 7x7x6 shrine of archaic bricks with an archaic light on top and an Ancient Golem inside, set
 * into
 * underground stone next to a cave. One seeded candidate chunk per {@code world.ruinRegionChunks} square region (chance
 * {@code world.ruinChance}; Embers had one in five chunks, far too many for GTNH). It runs through the Valier Magic
 * core:
 * inside GregTech's world generation for new chunks, by retro-gen for old ones, never near claims, player blocks or
 * places players have spent time. The whole ruin stays inside its chunk.
 */
public class SmallRuinFeature extends Feature {

    public static final String ID = "embers.small_ruin";

    // Embers' layers, bottom to top (A archaic bricks, T ashen tile, B ashen brick, R archaic edge, L archaic light,
    // . air, G air + golem).
    static final String[][] LAYERS = { { "       ", " BBTBB ", " BTTTB ", " TTTTT ", " BTTTB ", " BBTBB ", "       " },
        { "  A.A  ", " AA.AA ", "AA...AA", "...G...", "AA...AA", " AA.AA ", "  A.A  " },
        { "  A.A  ", " AA.AA ", "AA...AA", ".......", "AA...AA", " AA.AA ", "  A.A  " },
        { "  AAA  ", " AAAAA ", "AA...AA", "AA...AA", "AA...AA", " AAAAA ", "  AAA  " },
        { "       ", "  RRR  ", " R...R ", " R...R ", " R...R ", "  RRR  ", "       " },
        { "       ", "       ", "  AAA  ", "  ALA  ", "  AAA  ", "       ", "       " } };

    public SmallRuinFeature() {
        super(ID, 2); // 2: the site search scans whole columns (version 1 found a site in too few real chunks)
    }

    @Override
    public int reach() {
        return 1; // the safety margin reads into neighbour chunks
    }

    @Override
    public Result generate(World w, int cx, int cz, Random rand, boolean retro) {
        if (!StructurePlacer.isCandidate(w, ID, cx, cz, EmbersConfig.ruinRegion, 1, EmbersConfig.ruinChance))
            return Result.NOTHING;
        int[] at = findSite(w, cx, cz, rand);
        if (at == null) return Result.NOTHING;
        int bx = at[0] - 3, by = at[1] - 2, bz = at[2] - 3; // the ruin's 7x7 stays inside this chunk
        return StructurePlacer
            .place(w, ID, cx, cz, bx, by, bz, bx + 6, by + 5, bz + 6, retro, ww -> build(ww, bx, by, bz));
    }

    /**
     * A site in chunk (cx, cz): {x, y, z, cave}, from y 8 up to 12 below the surface (60 at most); null if none.
     * <ol>
     * <li>Beside a cave first (Embers' rule: a stone block with air 3 or 4 blocks away along an axis). Each of 12
     * seeded
     * tries takes a column and looks along all of it from a seeded height. cave = 1.</li>
     * <li>Else buried in solid natural stone, found by mining (cave = 0): Realistic World Gen, Valier's world type, has
     * almost no caves (63 air blocks to 104,459 stone in 64 chunks at that depth), so the cave rule alone placed no
     * ruin
     * there. 12 more seeded tries for a spot whose whole 7x7x6 box is stone.</li>
     * </ol>
     * Reads only loaded chunks. The structure guard still checks the box and its margin before anything is placed.
     */
    public static int[] findSite(World w, int cx, int cz, Random rand) {
        net.minecraft.world.chunk.Chunk c = WorldUtil.chunkIfLoaded(w, cx, cz);
        if (c == null) return null;
        for (int attempt = 0; attempt < 12; attempt++) {
            int lx = 3 + rand.nextInt(10), lz = 3 + rand.nextInt(10);
            int x = (cx << 4) + lx, z = (cz << 4) + lz;
            int span = span(c, lx, lz);
            if (span <= 0) continue;
            int start = rand.nextInt(span);
            for (int i = 0; i < span; i++) {
                int y = 8 + (start + i) % span;
                if (isStone(w, x, y, z) && nearCave(w, x, y, z)) return new int[] { x, y, z, 1 };
            }
        }
        for (int attempt = 0; attempt < 12; attempt++) {
            int lx = 3 + rand.nextInt(10), lz = 3 + rand.nextInt(10);
            int x = (cx << 4) + lx, z = (cz << 4) + lz;
            int span = span(c, lx, lz);
            if (span <= 0) continue;
            int y = 8 + rand.nextInt(span);
            if (solidBox(w, x - 3, y - 2, z - 3)) return new int[] { x, y, z, 0 };
        }
        return null;
    }

    /** Heights a site may take in a column: from y 8 up to 12 below the surface, 60 at most (0 if none). */
    private static int span(net.minecraft.world.chunk.Chunk c, int lx, int lz) {
        int top = surface(c, lx, lz);
        return top < 20 ? 0 : Math.min(top - 12, 60) - 8;
    }

    /**
     * Every block of the ruin's 7x7x6 box at (bx, by, bz) is natural stone (checked on a 3-block grid and the edges).
     */
    static boolean solidBox(World w, int bx, int by, int bz) {
        for (int dx = 0; dx <= 6; dx += 3) for (int dy = 0; dy <= 5; dy += 5)
            for (int dz = 0; dz <= 6; dz += 3) if (!isStone(w, bx + dx, by + dy, bz + dz)) return false;
        for (int dy = 1; dy <= 4; dy++) if (!isStone(w, bx + 3, by + dy, bz + 3)) return false;
        return true;
    }

    /**
     * The height above the column's top opaque block. The chunk's height map is used when it has one; freshly generated
     * Realistic World Gen chunks (Valier's world type) have none yet, so then the column is scanned.
     */
    public static int surface(net.minecraft.world.chunk.Chunk c, int lx, int lz) {
        int h = c.getHeightValue(lx, lz);
        if (h > 0) return h;
        for (int y = c.getTopFilledSegment() + 15; y > 0; y--) if (c.getBlock(lx, y, lz)
            .getMaterial()
            .isOpaque()) return y + 1;
        return 0;
    }

    public static boolean isStone(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        return b == Blocks.stone || b.isReplaceableOreGen(w, x, y, z, Blocks.stone)
            || NaturalBlocks.isNatural(b, w.getBlockMetadata(x, y, z))
                && b.getMaterial() == net.minecraft.block.material.Material.rock;
    }

    /** Embers' rule: air 3 or 4 blocks away along an axis. Only looks inside loaded chunks. */
    public static boolean nearCave(World w, int x, int y, int z) {
        int[][] d = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        for (int[] o : d) for (int n = 3; n <= 4; n++) {
            int ax = x + o[0] * n, az = z + o[1] * n;
            if (WorldUtil.loaded(w, ax >> 4, az >> 4) && w.isAirBlock(ax, y, az)) return true;
        }
        return false;
    }

    /** Builds the ruin with its corner at (bx, by, bz) and spawns its golem. */
    public static void build(World w, int bx, int by, int bz) {
        for (int ly = 0; ly < LAYERS.length; ly++) for (int lz = 0; lz < 7; lz++) for (int lx = 0; lx < 7; lx++) {
            char c = LAYERS[ly][lz].charAt(lx);
            int x = bx + lx, y = by + ly, z = bz + lz;
            switch (c) {
                case 'A' -> w.setBlock(x, y, z, Content.archaicBricks, 0, 2);
                case 'T' -> w.setBlock(x, y, z, Content.ashenTile, 0, 2);
                case 'B' -> w.setBlock(x, y, z, Content.ashenBrick, 0, 2);
                case 'R' -> w.setBlock(x, y, z, Content.archaicEdge, 0, 2);
                case 'L' -> w.setBlock(x, y, z, Content.archaicLight, 0, 2);
                case '.' -> w.setBlock(x, y, z, Blocks.air, 0, 2);
                case 'G' -> {
                    w.setBlock(x, y, z, Blocks.air, 0, 2);
                    EntityAncientGolem g = new EntityAncientGolem(w);
                    g.setLocationAndAngles(x + 0.5, y, z + 0.5, 0, 0);
                    g.func_110163_bv(); // persistent
                    w.spawnEntityInWorld(g);
                }
                default -> {}
            }
        }
    }
}
