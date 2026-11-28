package com.valier.magic.worldgen;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import gregtech.api.enums.StoneType;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.common.ores.OreManager;

/**
 * Places GregTech-family ores (GT {@code Materials}, BartWorks {@code Werkstoff}, GT++ {@code Material}) the way GT's
 * own generation does, through {@code OreManager}: the ore takes the stone type it replaces (granite, marble,
 * netherrack,
 * planet stones...). Never in a chunk that isn't loaded, and only into stone whose six neighbours are natural (with
 * {@code enclosed}, also not air or liquid), so it never shows up in a wall or a mined-out tunnel. Only loaded with
 * GregTech.
 */
public final class OreHelper {

    private OreHelper() {}

    private static final int[][] SIDES = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 },
        { 0, 0, -1 } };

    public static boolean placeOre(World w, int x, int y, int z, IOreMaterial mat, boolean small, boolean enclosed) {
        if (y < 1 || y > 254 || !WorldUtil.loaded(w, x >> 4, z >> 4)) return false;
        StoneType stone = StoneType.findStoneType(w, x, y, z);
        if (stone == null) return false;
        for (int[] s : SIDES) {
            int nx = x + s[0], ny = y + s[1], nz = z + s[2];
            if (!WorldUtil.loaded(w, nx >> 4, nz >> 4)) return false;
            Block b = w.getBlock(nx, ny, nz);
            int meta = w.getBlockMetadata(nx, ny, nz);
            if (!NaturalBlocks.isNatural(b, meta)) return false;
            if (enclosed && StoneType.findStoneType(b, meta) == null
                && !OreManager.isOre(b, meta)
                    .orElse(false))
                return false;
        }
        return OreManager.setOreForWorldGen(w, x, y, z, stone, mat, small);
    }

    /**
     * Small-ore style scatter: {@code attempts} random spots in chunk (cx, cz) between minY and maxY. Returns how many
     * ores
     * were placed.
     */
    public static int scatter(World w, int cx, int cz, Random r, IOreMaterial mat, int attempts, int minY, int maxY,
        boolean small, boolean enclosed) {
        int n = 0;
        for (int i = 0; i < attempts; i++) {
            int x = (cx << 4) + r.nextInt(16), z = (cz << 4) + r.nextInt(16);
            int y = minY + r.nextInt(Math.max(1, maxY - minY + 1));
            if (placeOre(w, x, y, z, mat, small, enclosed)) n++;
        }
        return n;
    }
}
