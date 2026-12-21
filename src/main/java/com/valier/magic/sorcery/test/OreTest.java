package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.world.OreFeatures;
import com.valier.magic.sorcery.world.SorceryFeatures;
import com.valier.magic.worldgen.Claims;

import cpw.mods.fml.common.Loader;

/**
 * {@code vmagic selftest sorcery.ores}: where Rock Crystal and Aquamarine may go. Fills a chunk with solid stone
 * (y 1..12) with an air-pocket corner, runs the crystal placement 300 times with every chunk chosen, and checks each
 * placed ore touches no air and stays in the chunk's middle. Builds sand by water and dry sand for Aquamarine. Checks
 * that surface ores keep out of visited and claimed chunks in old land, and which dimensions get ores.
 */
final class OreTest {

    private OreTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 10, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x0 = cx << 4, z0 = cz << 4;
        fill(w, x0, 1, z0, x0 + 15, 12, z0 + 15, Blocks.stone);
        for (int x = x0 + 1; x < x0 + 8; x += 3)
            for (int y = 2; y <= 10; y += 3) for (int z = z0 + 1; z < z0 + 8; z += 3) w.setBlockToAir(x, y, z);

        int ix = x0 + 11, iz = z0 + 11;
        check(OreFeatures.canHoldCrystal(w, ix, 5, iz), "solid stone can hold Rock Crystal");
        w.setBlockToAir(ix + 1, 5, iz);
        check(!OreFeatures.canHoldCrystal(w, ix, 5, iz), "stone next to air can't (no ore in cave walls)");
        w.setBlock(ix + 1, 5, iz, Blocks.cobblestone);
        check(!OreFeatures.canHoldCrystal(w, ix, 5, iz), "stone next to cobblestone can't (builds)");
        w.setBlock(ix + 1, 5, iz, Blocks.stone);
        w.setBlockToAir(ix, 20, iz); // the test world may have stone there
        check(!OreFeatures.canHoldCrystal(w, ix, 20, iz), "air can't");
        Block deep = Block.getBlockFromName("etfuturum:deepslate");
        if (deep != null && deep != Blocks.air) {
            // GTNH 2.9 worlds have Et Futurum's deepslate at y 2..8 (93% of it in a sample of Valier's own land)
            fill(w, ix - 1, 2, iz - 1, ix + 1, 4, iz + 1, deep);
            check(
                OreFeatures.canHoldCrystal(w, ix, 3, iz),
                "deepslate can hold Rock Crystal (it fills y 2..8 in GTNH worlds)");
            Block bricks = Block.getBlockFromName("etfuturum:deepslate_bricks");
            if (bricks != null && bricks != Blocks.air) {
                w.setBlock(ix, 4, iz, bricks, 0, 2);
                check(!OreFeatures.canHoldCrystal(w, ix, 3, iz), "deepslate beside deepslate bricks can't (a build)");
            }
            fill(w, ix - 1, 2, iz - 1, ix + 1, 4, iz + 1, Blocks.stone);
        } else log("SKIP deepslate check: Et Futurum isn't loaded");

        int chance = SorceryConfig.crystalChance, minY = SorceryConfig.crystalMinY, maxY = SorceryConfig.crystalMaxY;
        int placed = 0;
        try {
            SorceryConfig.crystalChance = 1;
            SorceryConfig.crystalMinY = 2;
            SorceryConfig.crystalMaxY = 10;
            for (int seed = 0; seed < 300; seed++) placed += OreFeatures.rockCrystal(w, new Random(seed), cx, cz);
        } finally {
            SorceryConfig.crystalChance = chance;
            SorceryConfig.crystalMinY = minY;
            SorceryConfig.crystalMaxY = maxY;
        }
        int counted = 0;
        boolean noAir = true, middle = true;
        for (int x = x0 - 2; x < x0 + 18; x++) {
            for (int y = 1; y <= 12; y++) {
                for (int z = z0 - 2; z < z0 + 18; z++) {
                    if (w.getBlock(x, y, z) != SorceryBlocks.rockCrystalOre) continue;
                    counted++;
                    middle &= x >= x0 + 1 && x <= x0 + 14 && z >= z0 + 1 && z <= z0 + 14;
                    noAir &= !nextToAir(w, x, y, z);
                }
            }
        }
        log("crystal runs placed " + placed + " ores, " + counted + " found in the chunk");
        check(placed > 50 && counted > 50, "300 crystal runs placed Rock Crystal (" + placed + ")");
        check(noAir, "no placed crystal touches air");
        check(middle, "every crystal stayed in the chunk's middle (it reads no other chunk)");

        // Aquamarine.
        int ay = 60, ax = x0 + 4, az = z0 + 4;
        fill(w, ax - 2, ay - 2, az - 2, ax + 6, ay + 3, az + 6, Blocks.air);
        fill(w, ax, ay - 1, az, ax + 4, ay - 1, az + 4, Blocks.stone);
        fill(w, ax, ay, az, ax + 4, ay, az + 4, Blocks.sand);
        w.setBlock(ax, ay + 1, az, Blocks.water, 0, 2);
        check(OreFeatures.canHoldAquamarine(w, ax, ay, az), "sand under water can hold Aquamarine");
        w.setBlock(ax + 2, ay, az, Blocks.water, 0, 2); // water in the sand row, right beside (ax + 1)
        check(OreFeatures.canHoldAquamarine(w, ax + 1, ay, az), "sand beside water can");
        check(!OreFeatures.canHoldAquamarine(w, ax + 3, ay, az + 3), "dry sand can't");
        w.setBlock(ax + 4, ay - 1, az + 4, Blocks.air, 0, 2);
        w.setBlock(ax + 4, ay + 1, az + 4, Blocks.water, 0, 2);
        check(!OreFeatures.canHoldAquamarine(w, ax + 4, ay, az + 4), "sand over air can't (it would fall)");
        fill(w, ax - 2, ay - 2, az - 2, ax + 6, ay + 3, az + 6, Blocks.air);

        // Surface ores in old land avoid visited and claimed chunks.
        Chunk c = w.getChunkFromChunkCoords(cx, cz);
        long inhabited = c.inhabitedTime;
        c.inhabitedTime = 0;
        boolean open = SorceryFeatures.retroAllowed(w, cx, cz);
        c.inhabitedTime = SorceryConfig.maxInhabitedTicks + 1;
        boolean visited = SorceryFeatures.retroAllowed(w, cx, cz);
        c.inhabitedTime = 0;
        com.valier.magic.worldgen.Feature.Result r = SorceryFeatures.aquamarine
            .generate(w, cx, cz, new Random(1), true);
        c.inhabitedTime = SorceryConfig.maxInhabitedTicks + 1;
        com.valier.magic.worldgen.Feature.Result rv = SorceryFeatures.aquamarine
            .generate(w, cx, cz, new Random(1), true);
        com.valier.magic.worldgen.Feature.Result rc = SorceryFeatures.crystal.generate(w, cx, cz, new Random(1), true);
        c.inhabitedTime = inhabited;
        check(
            rc == com.valier.magic.worldgen.Feature.Result.REJECTED,
            "Rock Crystal keeps out of old chunks players have spent time in too (a stone build looks natural)");
        check(open, "surface ores may go in an old chunk nobody has spent time in");
        check(
            !visited && rv == com.valier.magic.worldgen.Feature.Result.REJECTED,
            "but not in one players have spent time in (feature says REJECTED)");
        check(r != com.valier.magic.worldgen.Feature.Result.REJECTED, "an unvisited old chunk isn't rejected");
        if (Loader.isModLoaded("serverutilities")) {
            Boolean claimedBlocks = Claimer.claimAndCheck(w, cx + 1, cz);
            if (claimedBlocks == null)
                log("SKIP claim check: no ServerUtilities team to claim with (and none could be made)");
            else check(claimedBlocks, "and not in a claimed chunk (claimed one, checked, released)");
        }

        check(OreFeatures.dimAllowed(w), "the Overworld gets ores");
        check(
            SorceryFeatures.crystal.allowedIn(w) && SorceryFeatures.aquamarine.allowedIn(w),
            "both ore features run in the Overworld");
        check(
            SorceryConfig.genDims.contains(-1) && SorceryConfig.genDims.contains(1),
            "the Nether and the End are in the ore dimensions");
        fill(w, x0, 1, z0, x0 + 15, 12, z0 + 15, Blocks.stone);
    }

    static boolean nextToAir(WorldServer w, int x, int y, int z) {
        return w.isAirBlock(x + 1, y, z) || w.isAirBlock(x - 1, y, z)
            || w.isAirBlock(x, y + 1, z)
            || w.isAirBlock(x, y - 1, z)
            || w.isAirBlock(x, y, z + 1)
            || w.isAirBlock(x, y, z - 1);
    }

    static void fill(WorldServer w, int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) w.setBlock(x, y, z, b, 0, 2);
    }

    /** Claims a chunk for a ServerUtilities team, checks surface ores keep out, releases it. Null if no team. */
    static final class Claimer {

        static Boolean claimAndCheck(WorldServer w, int cx, int cz) {
            serverutils.lib.data.Universe u = serverutils.lib.data.Universe.get();
            if (u == null || !serverutils.data.ClaimedChunks.isActive()) return null;
            serverutils.lib.data.ForgeTeam team = null;
            for (serverutils.lib.data.ForgeTeam t : u.getTeams()) {
                if (t.isValid()) {
                    team = t;
                    break;
                }
            }
            if (team == null) {
                net.minecraft.server.MinecraftServer s = net.minecraft.server.MinecraftServer.getServer();
                s.getCommandManager()
                    .executeCommand(s, "team create_server_team vstest");
                team = u.getTeam("vstest");
                if (team == null || !team.isValid()) return null;
            }
            serverutils.lib.math.ChunkDimPos pos = new serverutils.lib.math.ChunkDimPos(cx, cz, w.provider.dimensionId);
            boolean wasClaimed = serverutils.data.ClaimedChunks.instance.getChunkTeam(pos) != null;
            if (!wasClaimed) {
                serverutils.data.ClaimedChunks.instance.addChunk(
                    new serverutils.data.ClaimedChunk(pos, serverutils.data.ServerUtilitiesTeamData.get(team)));
                serverutils.data.ClaimedChunks.instance.processQueue();
            }
            boolean seen = Claims.anyClaimed(w, cx, cz, cx, cz);
            Chunk c = w.getChunkFromChunkCoords(cx, cz);
            long inhabited = c.inhabitedTime;
            c.inhabitedTime = 0;
            boolean blocked = !SorceryFeatures.retroAllowed(w, cx, cz);
            c.inhabitedTime = inhabited;
            if (!wasClaimed) {
                serverutils.data.ClaimedChunks.instance.removeChunk(pos);
                serverutils.data.ClaimedChunks.instance.processQueue();
            }
            boolean released = !Claims.anyClaimed(w, cx, cz, cx, cz);
            log(
                "claim check: team " + team
                    .getId() + ", claimed seen " + seen + ", blocked " + blocked + ", released " + released);
            return seen && blocked && released;
        }
    }
}
