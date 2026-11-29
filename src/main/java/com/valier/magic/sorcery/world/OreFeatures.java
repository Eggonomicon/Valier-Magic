package com.valier.magic.sorcery.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.ValierSorcery;

/**
 * Where Valier Sorcery's ores go. Run by the Valier Magic core ({@link SorceryFeatures}) for new chunks and, through
 * its
 * retro-gen, for chunks generated before the mod was installed. Everything stays inside the chunk's own 14 x 14 middle
 * (local 1..14), so every block it reads, neighbours included, is in that chunk: no other chunk is ever needed.
 * <ul>
 * <li><b>Rock Crystal</b>: in one chunk of {@link SorceryConfig#crystalChance}, a host stone between the crystal
 * heights
 * becomes ore, sometimes with a second next to it. Only where all six neighbours are natural (stone kinds, ores,
 * bedrock, dirt, gravel), so ore never shows in a cave wall, a mined-out room or a stone build.</li>
 * <li><b>Aquamarine</b>: sand at the aquamarine heights with water or ice within two blocks above or right beside it,
 * resting on something (sand that would fall is left alone).</li>
 * </ul>
 */
public final class OreFeatures {

    private OreFeatures() {}

    private static final List<Block> HOSTS = new ArrayList<>();
    private static final List<Integer> HOST_METAS = new ArrayList<>(); // -1 = any

    /** Looks up the configured host stones (after every mod has registered its blocks). */
    public static void resolveHosts() {
        HOSTS.clear();
        HOST_METAS.clear();
        for (String s : SorceryConfig.crystalHosts) {
            String name = s.trim();
            int meta = -1;
            int colon = name.lastIndexOf(':');
            if (colon > 0 && name.indexOf(':') != colon
                && name.substring(colon + 1)
                    .matches("\\d+")) {
                meta = Integer.parseInt(name.substring(colon + 1));
                name = name.substring(0, colon);
            }
            Block b = Block.getBlockFromName(name);
            if (b == null || b == Blocks.air) {
                ValierSorcery.LOG.info("Rock Crystal host {} isn't here; skipped", s);
                continue;
            }
            HOSTS.add(b);
            HOST_METAS.add(meta);
        }
    }

    static boolean isHost(Block b, int meta) {
        if (HOSTS.isEmpty()) resolveHosts();
        for (int i = 0; i < HOSTS.size(); i++) {
            if (HOSTS.get(i) == b && (HOST_METAS.get(i) < 0 || HOST_METAS.get(i) == meta)) return true;
        }
        return false;
    }

    /** Name parts of building blocks made from rock. */
    private static final String[] BUILT = { "cobble", "brick", "polished", "tile", "smooth", "chiseled", "cut_", "slab",
        "stair", "wall", "pillar", "lamp", "casing", "machine" };

    /** Natural ground around a crystal: host stones, other natural rock and ores, bedrock, dirt, gravel. */
    static boolean natural(Block b, int meta) {
        if (isHost(b, meta) || b == Blocks.bedrock
            || b == SorceryBlocks.rockCrystalOre
            || b == Blocks.dirt
            || b == Blocks.gravel) return true;
        if (b.getMaterial() != Material.rock) return false;
        // Rock that people build with is not natural: vanilla's by block, other mods' (deepslate bricks, polished
        // tuff, ...) by name.
        String name = String.valueOf(Block.blockRegistry.getNameForObject(b))
            .toLowerCase(java.util.Locale.ROOT);
        for (String built : BUILT) if (name.contains(built)) return false;
        return b != Blocks.cobblestone && b != Blocks.stonebrick
            && b != Blocks.brick_block
            && b != Blocks.stone_slab
            && b != Blocks.double_stone_slab
            && b != Blocks.stone_brick_stairs
            && b != Blocks.stone_stairs
            && b != SorceryBlocks.marble
            && b != SorceryBlocks.sootyMarble
            && b != SorceryBlocks.luminousTable;
    }

    public static boolean canHoldCrystal(World w, int x, int y, int z) {
        if (y < 1 || y > 254 || !isHost(w.getBlock(x, y, z), w.getBlockMetadata(x, y, z))) return false;
        int[][] around = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } };
        for (int[] d : around) {
            int ax = x + d[0], ay = y + d[1], az = z + d[2];
            if (!natural(w.getBlock(ax, ay, az), w.getBlockMetadata(ax, ay, az))) return false;
        }
        return true;
    }

    /** A block position in the chunk's middle (local 1..14). */
    static int inner(int chunk, Random rand) {
        return (chunk << 4) + 1 + rand.nextInt(14);
    }

    /** Places this chunk's Rock Crystal ore; returns how many blocks were placed. */
    public static int rockCrystal(World w, Random rand, int chunkX, int chunkZ) {
        if (SorceryConfig.crystalChance <= 0 || rand.nextInt(SorceryConfig.crystalChance) != 0) return 0;
        int lo = Math.min(SorceryConfig.crystalMinY, SorceryConfig.crystalMaxY);
        int hi = Math.max(SorceryConfig.crystalMinY, SorceryConfig.crystalMaxY);
        int x = inner(chunkX, rand), z = inner(chunkZ, rand);
        int y = lo + rand.nextInt(hi - lo + 1);
        int placed = 0;
        if (canHoldCrystal(w, x, y, z)) {
            w.setBlock(x, y, z, SorceryBlocks.rockCrystalOre, 0, 2);
            placed++;
            if (rand.nextInt(4) == 0) {
                int x2 = x + rand.nextInt(3) - 1, y2 = y + rand.nextInt(3) - 1, z2 = z + rand.nextInt(3) - 1;
                if (inChunkMiddle(chunkX, chunkZ, x2, z2) && canHoldCrystal(w, x2, y2, z2)) {
                    w.setBlock(x2, y2, z2, SorceryBlocks.rockCrystalOre, 0, 2);
                    placed++;
                }
            }
        }
        return placed;
    }

    /** Places this chunk's Aquamarine; returns how many blocks were placed. */
    public static int aquamarine(World w, Random rand, int chunkX, int chunkZ) {
        int lo = Math.min(SorceryConfig.aquamarineMinY, SorceryConfig.aquamarineMaxY);
        int hi = Math.max(SorceryConfig.aquamarineMinY, SorceryConfig.aquamarineMaxY);
        int placed = 0;
        for (int i = 0; i < SorceryConfig.aquamarineTries; i++) {
            int x = inner(chunkX, rand), z = inner(chunkZ, rand);
            int y = lo + rand.nextInt(hi - lo + 1);
            if (canHoldAquamarine(w, x, y, z)) {
                w.setBlock(x, y, z, SorceryBlocks.aquamarineOre, 0, 2);
                placed++;
            }
        }
        return placed;
    }

    public static boolean canHoldAquamarine(World w, int x, int y, int z) {
        if (w.getBlock(x, y, z) != Blocks.sand || w.getBlockMetadata(x, y, z) != 0) return false;
        if (w.getBlock(x, y - 1, z)
            .getMaterial() == Material.air) return false;
        for (int dy = 1; dy <= 2; dy++) if (wet(w.getBlock(x, y + dy, z))) return true;
        return wet(w.getBlock(x + 1, y, z)) || wet(w.getBlock(x - 1, y, z))
            || wet(w.getBlock(x, y, z + 1))
            || wet(w.getBlock(x, y, z - 1));
    }

    private static boolean wet(Block b) {
        return b.getMaterial() == Material.water || b == Blocks.ice || b == Blocks.packed_ice;
    }

    static boolean inChunkMiddle(int chunkX, int chunkZ, int x, int z) {
        int lx = x - (chunkX << 4), lz = z - (chunkZ << 4);
        return lx >= 1 && lx <= 14 && lz >= 1 && lz <= 14;
    }

    /** Whether ores belong in this world (config dimensions; never Personal Space). */
    public static boolean dimAllowed(World w) {
        return SorceryConfig.worldGen && SorceryConfig.genDims.contains(w.provider.dimensionId)
            && !com.valier.magic.sorcery.sky.SkyDims.isPersonalSpace(w.provider);
    }
}
