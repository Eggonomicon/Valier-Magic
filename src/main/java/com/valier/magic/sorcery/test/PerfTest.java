package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.item.WandScanner;

/**
 * {@code vmagic selftest sorcery.perf}: 1,024 Luminous Crafting Tables gathering starlight at night cost well under
 * 1 ms a tick together (their own work, timed over 400 ticks), and one Resonating Wand scan (what a holding player
 * costs once a second) stays under 1 ms.
 */
final class PerfTest {

    private PerfTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 40, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 4, cz + 4);
        int x0 = cx << 4, z0 = cz << 4, y = 200;
        List<TileLuminousTable> tables = new ArrayList<>();
        long time = w.getWorldTime();
        try {
            for (int i = 0; i < 32; i++) {
                for (int k = 0; k < 32; k++) {
                    w.setBlock(x0 + i * 2, y, z0 + k * 2, SorceryBlocks.luminousTable, 0, 2);
                    TileEntity te = w.getTileEntity(x0 + i * 2, y, z0 + k * 2);
                    if (te instanceof TileLuminousTable) tables.add((TileLuminousTable) te);
                }
            }
            check(tables.size() == 1024, "1,024 tables placed (" + tables.size() + ")");
            SkyTest.clearWeather(w);
            w.setWorldTime(18000);
            for (int t = 0; t < 40; t++) tick(w, tables); // warm up
            int ticks = 400;
            long start = System.nanoTime();
            for (int t = 0; t < ticks; t++) tick(w, tables);
            double ms = (System.nanoTime() - start) / 1e6 / ticks;
            log(String.format("1,024 tables: %.4f ms a tick", ms));
            check(ms < 0.5, String.format("1,024 tables at night cost %.3f ms a tick (limit 0.5)", ms));
            boolean filled = true;
            for (TileLuminousTable t : tables) filled &= t.starlight > 0;
            check(filled, "and every one of them gathered starlight");

            // 256 generators gathering at night, nobody to take power: run as the scheduler would (each when it asked).
            List<com.valier.magic.sorcery.machine.TileStarlightGenerator> gens = new ArrayList<>();
            int gx0 = x0, gz0 = z0 + 70;
            SelfTest.load(w, (gx0 >> 4) - 1, (gz0 >> 4) - 1, (gx0 >> 4) + 3, (gz0 >> 4) + 3);
            for (int i = 0; i < 16; i++) for (int k = 0; k < 16; k++) {
                w.setBlock(gx0 + i * 2, y, gz0 + k * 2, SorceryBlocks.starlightGenerator, 0, 2);
                TileEntity te = w.getTileEntity(gx0 + i * 2, y, gz0 + k * 2);
                if (te instanceof com.valier.magic.sorcery.machine.TileStarlightGenerator)
                    gens.add((com.valier.magic.sorcery.machine.TileStarlightGenerator) te);
            }
            long[] next = new long[gens.size()];
            long g0 = System.nanoTime();
            for (int tt = 0; tt < 400; tt++) {
                long now = w.getTotalWorldTime() + tt;
                for (int i = 0; i < gens.size(); i++) if (next[i] <= now) {
                    int r = gens.get(i)
                        .work(now);
                    next[i] = r < 0 ? Long.MAX_VALUE : now + r;
                }
            }
            double gms = (System.nanoTime() - g0) / 1e6 / 400;
            log(String.format("256 generators: %.4f ms a tick", gms));
            check(
                gens.size() == 256 && gms < 0.5,
                String.format("256 Starlight Generators at night cost %.3f ms a tick (limit 0.5)", gms));
            for (int i = 0; i < 16; i++) for (int k = 0; k < 16; k++)
                w.setBlock(gx0 + i * 2, y, gz0 + k * 2, net.minecraft.init.Blocks.air, 0, 2);

            // 256 Lightwells with an aquamarine each, at night, run as the scheduler would.
            List<com.valier.magic.sorcery.machine.TileLightwell> wells = new ArrayList<>();
            int wz0 = z0 + 110;
            SelfTest.load(w, (x0 >> 4) - 1, (wz0 >> 4) - 1, (x0 >> 4) + 3, (wz0 >> 4) + 3);
            for (int i = 0; i < 16; i++) for (int k = 0; k < 16; k++) {
                w.setBlock(x0 + i * 2, y, wz0 + k * 2, SorceryBlocks.lightwell, 0, 2);
                TileEntity te = w.getTileEntity(x0 + i * 2, y, wz0 + k * 2);
                if (te instanceof com.valier.magic.sorcery.machine.TileLightwell) {
                    com.valier.magic.sorcery.machine.TileLightwell lw = (com.valier.magic.sorcery.machine.TileLightwell) te;
                    lw.setInventorySlotContents(
                        0,
                        com.valier.magic.sorcery.item.ItemComponent
                            .make(com.valier.magic.sorcery.item.ItemComponent.AQUAMARINE, 16));
                    wells.add(lw);
                }
            }
            long[] wnext = new long[wells.size()];
            long w0 = System.nanoTime();
            for (int tt = 0; tt < 400; tt++) {
                long now = w.getTotalWorldTime() + tt;
                for (int i = 0; i < wells.size(); i++) if (wnext[i] <= now) {
                    int r = wells.get(i)
                        .work(now);
                    wnext[i] = r < 0 ? Long.MAX_VALUE : now + r;
                }
            }
            double wms = (System.nanoTime() - w0) / 1e6 / 400;
            long wmade = 0;
            for (com.valier.magic.sorcery.machine.TileLightwell lw : wells) wmade += lw.made;
            log(String.format("256 Lightwells: %.4f ms a tick, %d mB made", wms, wmade));
            check(
                wells.size() == 256 && wms < 0.5 && wmade > 0,
                String.format("256 Lightwells at night cost %.3f ms a tick (limit 0.5)", wms));
            for (int i = 0; i < 16; i++) for (int k = 0; k < 16; k++)
                w.setBlock(x0 + i * 2, y, wz0 + k * 2, net.minecraft.init.Blocks.air, 0, 2);

            long s2 = System.nanoTime();
            for (int i = 0; i < 20; i++) WandScanner.scan(w, x0 + 30, z0 + 30, 24, 40);
            double wand = (System.nanoTime() - s2) / 1e6 / 20;
            log(String.format("wand scan: %.4f ms", wand));
            check(
                wand < 1.0,
                String.format(
                    "one Resonating Wand scan costs %.3f ms (limit 1; once a second per holding player)",
                    wand));
        } finally {
            w.setWorldTime(time);
            for (int i = 0; i < 32; i++)
                for (int k = 0; k < 32; k++) w.setBlock(x0 + i * 2, y, z0 + k * 2, net.minecraft.init.Blocks.air, 0, 2);
        }
    }

    /** One world tick's worth of the tables' own work. */
    private static void tick(WorldServer w, List<TileLuminousTable> tables) {
        w.setWorldTime(w.getWorldTime() + 1);
        w.getWorldInfo()
            .incrementTotalWorldTime(w.getTotalWorldTime() + 1);
        for (TileLuminousTable t : tables) t.updateEntity();
    }
}
