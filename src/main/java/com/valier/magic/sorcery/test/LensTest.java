package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;
import com.valier.magic.sorcery.machine.TileEmberLens;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/**
 * {@code vmagic selftest sorcery.lens}: a lens lets the sky through; a Dawnstone-framed lens gives x1.25; an
 * Ember-charged lens gives x1.25 empty, x2 with ember at night (burning it) and a quarter of a night's light by day;
 * the
 * table recipe for the Dawnstone lens uses Dawnstone plates around a glass lens.
 */
final class LensTest {

    private LensTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 58, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int yy = y; yy < 256; yy++) w.setBlockToAir(x, yy, z);
        long seed = SkyEvents.seed(w), time = w.getWorldTime();
        try {
            SkyTest.clearWeather(w);
            w.setWorldTime(18000);
            double bare = Gathering.rate(w, seed, x, y, z, 4);
            w.setBlock(x, y + 1, z, SorceryBlocks.lens, 0, 3);
            check(w.canBlockSeeTheSky(x, y + 1, z), "a lens lets the sky through");
            double dawn = Gathering.rate(w, seed, x, y, z, 4);
            check(
                bare > 0 && Math.abs(dawn - bare * Gathering.DAWN_LENS) < 1e-9,
                String.format("a Dawnstone-framed lens gives x1.25 (%.3f -> %.3f)", bare, dawn));

            w.setBlock(x, y + 1, z, SorceryBlocks.lens, 1, 3);
            TileEmberLens lens = (TileEmberLens) w.getTileEntity(x, y + 1, z);
            check(lens != null, "an Ember-charged lens has an ember store");
            if (lens == null) return;
            double empty = Gathering.rate(w, seed, x, y, z, 4);
            check(Math.abs(empty - bare * Gathering.DAWN_LENS) < 1e-9, "without ember it works like a Dawnstone lens");
            check(
                lens.wantsPacket() && lens.receivePacket(100) == 100 && lens.removeEmber(10, false) == 0,
                "it takes ember packets (as Valier Embers' emitters send them) and gives none out");
            double charged = Gathering.rate(w, seed, x, y, z, 4);
            check(
                Math.abs(charged - bare * Gathering.EMBER_LENS) < 1e-9
                    && Math.abs(lens.getEmber() - (100 - 4 * Gathering.EMBER_PER_TICK)) < 1e-9,
                String.format(
                    "with ember it doubles the night's light (%.3f) and burns %.1f ember for 4 ticks",
                    charged,
                    4 * Gathering.EMBER_PER_TICK));
            w.setWorldTime(6000);
            double day = Gathering.rate(w, seed, x, y, z, 4);
            check(day > 0 && day < bare, String.format("by day it still catches some light (%.3f)", day));
            lens.ember.setEmber(0);
            check(Gathering.rate(w, seed, x, y, z, 4) == 0, "by day without ember: nothing");
        } finally {
            w.setWorldTime(time);
            w.setBlockToAir(x, y + 1, z);
        }
        AltarRecipe r = AltarRecipes.byId("dawnstone_lens");
        check(
            r != null && r.output()
                .getItem() == net.minecraft.item.Item.getItemFromBlock(SorceryBlocks.lens)
                && "plateDawnstone".equals(r.cell(1))
                && r.cell(4) != null,
            "the table makes the Dawnstone lens from Dawnstone plates round a glass lens");
    }
}
