package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.machine.TileStarlightCollector;
import com.valier.magic.sorcery.machine.TileStarlightNode;
import com.valier.magic.sorcery.machine.TileStarlightRelay;

/**
 * {@code vmagic selftest sorcery.network}: the starlight network (IV). A collector under the open night sky gathers
 * and feeds a table under a roof within its reach; a relay in its reach passes starlight to a roofed table beyond it;
 * collectors don't feed collectors and relays don't feed relays; nothing out of reach gets any. 64 working collectors
 * cost little.
 */
final class NetworkTest {

    private NetworkTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 106, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 2, cz - 1, cx + 3, cz + 1);
        int x = (cx << 4) + 8, y = 180, z = (cz << 4) + 8;
        long time = w.getWorldTime(), base = (time / 24000L) * 24000L;
        List<int[]> placed = new ArrayList<>();
        try {
            for (int dx = -2; dx <= 40; dx++)
                for (int dz = -2; dz <= 2; dz++) for (int yy = y; yy < 256; yy++) w.setBlockToAir(x + dx, yy, z + dz);
            SkyTest.clearWeather(w);
            w.setWorldTime(base + 18000);
            TileStarlightCollector col = (TileStarlightCollector) put(
                w,
                x,
                y + 3,
                z,
                SorceryBlocks.starlightNode,
                0,
                placed);
            TileLuminousTable near = (TileLuminousTable) roofed(w, x + 4, y, z, SorceryBlocks.luminousTable, 0, placed);
            TileStarlightRelay relay = (TileStarlightRelay) roofed(
                w,
                x + 8,
                y,
                z,
                SorceryBlocks.starlightNode,
                1,
                placed);
            TileLuminousTable far = (TileLuminousTable) roofed(w, x + 14, y, z, SorceryBlocks.luminousTable, 0, placed);
            TileStarlightCollector other = (TileStarlightCollector) roofed(
                w,
                x - 2,
                y,
                z,
                SorceryBlocks.starlightNode,
                0,
                placed);
            TileStarlightRelay relay2 = (TileStarlightRelay) roofed(
                w,
                x + 15,
                y + 2,
                z,
                SorceryBlocks.starlightNode,
                1,
                placed);
            TileLuminousTable away = (TileLuminousTable) roofed(
                w,
                x + 30,
                y,
                z,
                SorceryBlocks.luminousTable,
                0,
                placed);
            near.gather(4);
            check(near.lastGather == 0, "the near table is under a roof: it gathers nothing itself");
            long now = w.getTotalWorldTime();
            for (int i = 0; i < 5; i++) {
                col.work(now + i * 200L); // a rescan each time
                relay.work(now + i * 200L);
                relay2.work(now + i * 200L);
            }
            check(col.lastGather > 0, "the collector gathers under the open night sky");
            check(
                near.starlight > 0,
                String.format("it feeds the roofed table in its reach (%.0f starlight)", near.starlight));
            check(relay.store.getStarlight() > 0 || far.starlight > 0, "and the relay in its reach");
            check(
                far.starlight > 0,
                String.format(
                    "the relay passes it on to a roofed table beyond the collector's reach (%.0f)",
                    far.starlight));
            check(
                other.store.getStarlight() == 0,
                "a second collector (roofed, in reach) gets none: collectors don't feed collectors");
            check(
                relay2.store.getStarlight() == 0,
                "a second relay in the first relay's reach gets none: relays don't feed relays");
            check(away.starlight == 0, "a table out of every reach gets none");

            // The Celestial Array (UHV): eight collectors' worth, twice the reach.
            TileStarlightNode array = (TileStarlightNode) put(
                w,
                x + 20,
                y + 3,
                z,
                SorceryBlocks.starlightNode,
                2,
                placed);
            TileLuminousTable distant = (TileLuminousTable) roofed(
                w,
                x + 34,
                y,
                z,
                SorceryBlocks.luminousTable,
                0,
                placed);
            for (int i = 0; i < 3; i++) array.work(now + i * 200L);
            check(
                array instanceof com.valier.magic.sorcery.machine.TileCelestialArray && array.range() == 16
                    && com.valier.magic.sorcery.machine.TileCelestialArray.RATE == 8 * TileStarlightCollector.RATE
                    && ((TileStarlightCollector) array).lastGather > 0,
                "the Celestial Array gathers eight collectors' worth and reaches 16 blocks");
            check(distant.starlight > 0, "it feeds a roofed table 14 blocks away");

            // Perf: 64 collectors, each with a table in reach.
            List<TileStarlightNode> many = new ArrayList<>();
            for (int i = 0; i < 64; i++) {
                int px = x + (i % 16) * 2, pz = z + (i < 16 ? -1 : i < 32 ? 1 : i < 48 ? -2 : 2);
                many.add((TileStarlightNode) put(w, px, y + 8, pz, SorceryBlocks.starlightNode, 0, placed));
            }
            long t0 = System.nanoTime();
            for (int round = 0; round < 20; round++) for (TileStarlightNode n : many) n.work(now + round * 20L);
            double perCall = (System.nanoTime() - t0) / 1e6 / (20.0 * many.size());
            double perTick = perCall * many.size() / 20;
            log(
                String.format(
                    "64 collectors: %.4f ms a call (a rescan every 10th), about %.4f ms a tick",
                    perCall,
                    perTick));
            check(perTick < 0.5, String.format("64 working collectors cost %.3f ms a tick (under 0.5)", perTick));
        } finally {
            for (int i = placed.size() - 1; i >= 0; i--)
                w.setBlockToAir(placed.get(i)[0], placed.get(i)[1], placed.get(i)[2]);
            w.setWorldTime(time);
        }
    }

    static net.minecraft.tileentity.TileEntity put(WorldServer w, int x, int y, int z, net.minecraft.block.Block b,
        int meta, List<int[]> placed) {
        w.setBlock(x, y, z, b, meta, 3);
        placed.add(new int[] { x, y, z });
        return w.getTileEntity(x, y, z);
    }

    /** The block with a stone roof two blocks above it. */
    static net.minecraft.tileentity.TileEntity roofed(WorldServer w, int x, int y, int z, net.minecraft.block.Block b,
        int meta, List<int[]> placed) {
        w.setBlock(x, y + 2, z, Blocks.stone);
        placed.add(new int[] { x, y + 2, z });
        return put(w, x, y, z, b, meta, placed);
    }
}
