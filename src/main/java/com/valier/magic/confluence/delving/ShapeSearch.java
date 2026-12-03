package com.valier.magic.confluence.delving;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.IFluidBlock;
import net.minecraftforge.oredict.OreDictionary;

import gregtech.api.interfaces.IOreMaterial;
import gregtech.common.ores.OreInfo;
import gregtech.common.ores.OreManager;

/**
 * Which blocks a Delving Wand use takes: the same code on both sides, so the outline the client draws is what the
 * server breaks. Every search is bounded by the use's cap: a shape's geometry is at most cap cells long, and a vein
 * looks at no more than the 26 neighbours of each block it takes. Nothing here loads a chunk ({@code blockExists}).
 */
public final class ShapeSearch {

    private ShapeSearch() {}

    /** The tool classes the wand works as. */
    public static final Set<String> CLASSES = new HashSet<>(Arrays.asList("pickaxe", "shovel", "axe"));

    /** Self-tests: searches run and blocks looked at. */
    public static long searches, looked;

    /**
     * The blocks a use takes, the clicked block first (only it, if the shape is Single or the block can't be taken).
     *
     * @param side   the face hit (0 bottom ... 5 east)
     * @param facing the player's horizontal facing: 0 south, 1 west, 2 north, 3 east
     * @param feetY  the block the player's feet are in
     */
    public static List<int[]> find(World w, int x, int y, int z, int side, int facing, int feetY, DelvingShape shape,
        int cap, int level) {
        searches++;
        Collector c = new Collector(w, cap, level);
        if (!breakable(w, x, y, z, level)) return c.out;
        c.add(x, y, z);
        if (shape == null || shape == DelvingShape.SINGLE || cap <= 1) return c.out;
        int[] in = into(side), f = horizontal(facing);
        switch (shape) {
            case VEIN -> vein(c, matcher(w, x, y, z), x, y, z);
            case LINE -> {
                for (int k = 1; k < cap && !c.full(); k++) c.add(x + in[0] * k, y + in[1] * k, z + in[2] * k);
            }
            case SMALL_TUNNEL, MINING_TUNNEL -> {
                int[][] cells = smallCells(in, f, y, feetY);
                int depth = (cap + 1) / 2;
                boolean ores = shape == DelvingShape.MINING_TUNNEL;
                for (int d = 0; d < depth && !c.full(); d++) for (int[] cell : cells) {
                    int cx = x + in[0] * d + cell[0], cy = y + in[1] * d + cell[1], cz = z + in[2] * d + cell[2];
                    c.add(cx, cy, cz);
                    if (ores) walls(c, cx, cy, cz);
                    if (c.full()) break;
                }
            }
            case LARGE_TUNNEL -> {
                int[][] cells = largeCells(in);
                int depth = (cap + 8) / 9;
                for (int d = 0; d < depth && !c.full(); d++) for (int[] cell : cells) {
                    c.add(x + in[0] * d + cell[0], y + in[1] * d + cell[1], z + in[2] * d + cell[2]);
                    if (c.full()) break;
                }
            }
            case STAIRS_UP, STAIRS_DOWN -> {
                int s = shape == DelvingShape.STAIRS_UP ? 1 : -1, columns = (cap + 2) / 3;
                for (int k = 0; k < columns && !c.full(); k++)
                    for (int h = 0; h < 3 && !c.full(); h++) c.add(x + f[0] * k, y + s * k + h, z + f[2] * k);
            }
            case FLAT_LAYER -> {
                int r = (layerSide(cap) - 1) / 2;
                for (int d = 1; d <= r && !c.full(); d++)
                    for (int dx = -d; dx <= d && !c.full(); dx++) for (int dz = -d; dz <= d && !c.full(); dz++)
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == d) c.add(x + dx, y, z + dz);
            }
            default -> {}
        }
        return c.out;
    }

    /** The flat layer's side: the largest odd number whose square fits the cap, at most 15. */
    public static int layerSide(int cap) {
        int s = (int) Math.floor(Math.sqrt(Math.max(1, cap)));
        if ((s & 1) == 0) s--;
        return Math.max(1, Math.min(15, s));
    }

    /** Into the face hit: the way the shape runs. */
    public static int[] into(int side) {
        return switch (side) {
            case 0 -> new int[] { 0, 1, 0 };
            case 1 -> new int[] { 0, -1, 0 };
            case 2 -> new int[] { 0, 0, 1 };
            case 3 -> new int[] { 0, 0, -1 };
            case 4 -> new int[] { 1, 0, 0 };
            default -> new int[] { -1, 0, 0 };
        };
    }

    /** The player's horizontal facing as a step: 0 south, 1 west, 2 north, 3 east. */
    public static int[] horizontal(int facing) {
        return switch (facing & 3) {
            case 0 -> new int[] { 0, 0, 1 };
            case 1 -> new int[] { -1, 0, 0 };
            case 2 -> new int[] { 0, 0, -1 };
            default -> new int[] { 1, 0, 0 };
        };
    }

    /**
     * The 1x2 tunnel's cells. Going sideways: the clicked block and the one below it if it is above the player's feet,
     * else the one above it. Going up or down: the clicked block and the next one the way the player faces.
     */
    static int[][] smallCells(int[] in, int[] f, int y, int feetY) {
        if (in[1] != 0) return new int[][] { { 0, 0, 0 }, { f[0], 0, f[2] } };
        return new int[][] { { 0, 0, 0 }, { 0, y > feetY ? -1 : 1, 0 } };
    }

    /** The 3x3 tunnel's cells round the clicked block, square to the way it runs; the centre first. */
    static int[][] largeCells(int[] in) {
        List<int[]> l = new ArrayList<>();
        l.add(new int[] { 0, 0, 0 });
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            if (a == 0 && b == 0) continue;
            if (in[1] != 0) l.add(new int[] { a, 0, b });
            else if (in[0] != 0) l.add(new int[] { 0, a, b });
            else l.add(new int[] { b, a, 0 });
        }
        return l.toArray(new int[0][]);
    }

    /** Mining tunnel: any ore touching the tunnel cell is followed as a vein. */
    static void walls(Collector c, int x, int y, int z) {
        for (int[] d : SIX) {
            int nx = x + d[0], ny = y + d[1], nz = z + d[2];
            if (c.full()) return;
            if (c.seen.contains(key(nx, ny, nz)) || !c.w.blockExists(nx, ny, nz)) continue;
            Block b = c.w.getBlock(nx, ny, nz);
            if (!isAnyOre(b, c.w.getBlockMetadata(nx, ny, nz))) continue;
            Matcher m = matcher(c.w, nx, ny, nz);
            if (c.add(nx, ny, nz)) vein(c, m, nx, ny, nz);
        }
    }

    static final int[][] SIX = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } };

    /** Breadth first through the 26 neighbours from (x, y, z), which is already taken. */
    static void vein(Collector c, Matcher m, int x, int y, int z) {
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] { x, y, z });
        while (!queue.isEmpty() && !c.full()) {
            int[] p = queue.poll();
            for (int dx = -1; dx <= 1 && !c.full(); dx++)
                for (int dy = -1; dy <= 1 && !c.full(); dy++) for (int dz = -1; dz <= 1 && !c.full(); dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    int nx = p[0] + dx, ny = p[1] + dy, nz = p[2] + dz;
                    if (c.seen.contains(key(nx, ny, nz)) || ny < 0 || ny > 255 || !c.w.blockExists(nx, ny, nz))
                        continue;
                    looked++;
                    if (!m.matches(c.w, nx, ny, nz)) continue;
                    if (c.add(nx, ny, nz)) queue.add(new int[] { nx, ny, nz });
                }
        }
    }

    // ---- what may be taken

    /**
     * True if a use may take this block: loaded, solid (no air or fluid), breakable, no tile entity (GregTech ores
     * excepted), and harvestable at the wand's level by a pickaxe, shovel or axe.
     */
    public static boolean breakable(World w, int x, int y, int z, int level) {
        if (y < 0 || y > 255 || !w.blockExists(x, y, z)) return false;
        Block b = w.getBlock(x, y, z);
        if (b.isAir(w, x, y, z)) return false;
        Material m = b.getMaterial();
        if (m.isLiquid() || b instanceof BlockLiquid || b instanceof IFluidBlock) return false;
        if (b.getBlockHardness(w, x, y, z) < 0) return false;
        int meta = w.getBlockMetadata(x, y, z);
        if (b.hasTileEntity(meta) && !isGtOre(b, meta)) return false;
        return harvestable(b, meta, level);
    }

    /** Could a pickaxe, shovel or axe of this harvest level take it, with drops? */
    public static boolean harvestable(Block b, int meta, int level) {
        String tool = b.getHarvestTool(meta);
        Material m = b.getMaterial();
        if (tool == null) return m.isToolNotRequired() || m == Material.rock
            || m == Material.iron
            || m == Material.anvil
            || m == Material.snow
            || m == Material.craftedSnow;
        if (!CLASSES.contains(tool)) return m.isToolNotRequired();
        return b.getHarvestLevel(meta) <= level;
    }

    static boolean isGtOre(Block b, int meta) {
        try {
            return OreManager.isOre(b, meta)
                .orElse(false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** A GregTech ore, or any block with an "ore..." ore dictionary name. */
    public static boolean isAnyOre(Block b, int meta) {
        if (isGtOre(b, meta)) return true;
        return oreIds(b, meta).length > 0;
    }

    static int[] oreIds(Block b, int meta) {
        net.minecraft.item.Item it = net.minecraft.item.Item.getItemFromBlock(b);
        if (it == null) return new int[0];
        int[] ids;
        try {
            ids = OreDictionary.getOreIDs(new ItemStack(it, 1, meta));
        } catch (Throwable t) {
            return new int[0];
        }
        int n = 0;
        int[] out = new int[ids.length];
        for (int id : ids) if (OreDictionary.getOreName(id)
            .startsWith("ore")) out[n++] = id;
        return Arrays.copyOf(out, n);
    }

    // ---- veins

    /** What "the same kind" means for a vein started at (x, y, z). */
    static Matcher matcher(World w, int x, int y, int z) {
        Matcher m = new Matcher();
        m.block = w.getBlock(x, y, z);
        m.meta = w.getBlockMetadata(x, y, z);
        try (OreInfo<IOreMaterial> info = OreManager.getOreInfo(w, x, y, z)) {
            if (info != null && info.material != null) {
                m.ore = info.material;
                m.small = info.isSmall;
                return m;
            }
        } catch (Throwable ignored) {
            // not GregTech's
        }
        m.oreIds = oreIds(m.block, m.meta);
        if (m.oreIds.length > 0) return m;
        m.mask = m.block.isWood(w, x, y, z) || m.block.isLeaves(w, x, y, z) ? 3 : 15;
        return m;
    }

    static final class Matcher {

        Block block;
        int meta, mask = 15;
        IOreMaterial ore;
        boolean small;
        int[] oreIds = new int[0];

        boolean matches(World w, int x, int y, int z) {
            Block b = w.getBlock(x, y, z);
            int mt = w.getBlockMetadata(x, y, z);
            if (ore != null) {
                if (!isGtOre(b, mt)) return false;
                try (OreInfo<IOreMaterial> info = OreManager.getOreInfo(w, x, y, z)) {
                    return info != null && info.material == ore && info.isSmall == small;
                } catch (Throwable t) {
                    return false;
                }
            }
            if (oreIds.length > 0) {
                if (b == block && mt == meta) return true;
                for (int a : oreIds(b, mt)) for (int o : oreIds) if (a == o) return true;
                return false;
            }
            return b == block && (mt & mask) == (meta & mask);
        }
    }

    // ---- the result

    static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) y & 0xFFF) << 26 | ((long) z & 0x3FFFFFF);
    }

    static final class Collector {

        final World w;
        final int cap, level;
        final List<int[]> out = new ArrayList<>();
        final Set<Long> seen = new HashSet<>();

        Collector(World w, int cap, int level) {
            this.w = w;
            this.cap = Math.max(1, cap);
            this.level = level;
        }

        boolean full() {
            return out.size() >= cap;
        }

        /** Takes the block if it may be taken (each place is looked at once); true if taken. */
        boolean add(int x, int y, int z) {
            if (full() || !seen.add(key(x, y, z))) return false;
            if (!breakable(w, x, y, z, level)) return false;
            out.add(new int[] { x, y, z });
            return true;
        }
    }
}
