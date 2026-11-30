package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.rite.AreaEffects;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.fluid.SorceryFluids;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.machine.TileCrystalPool;

/**
 * {@code sorcery.kindling} (1.1.1): Confluence Kindling speeds Sorcery's starlight machines. Inside a Kindling area a
 * Luminous Crafting Table makes Starlit Parchment in 1/1.25 of the recipe's time, using the same starlight and inputs;
 * outside it the time is the recipe's again. A Crystal Growth Pool's step under a roof is 1.25 times as long.
 */
final class KindlingTest {

    private KindlingTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 34, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        long time = w.getWorldTime();
        List<int[]> placed = new ArrayList<>();
        try {
            for (int yy = y; yy < 256; yy++) w.setBlockToAir(x, yy, z);
            w.setWorldTime(time - Math.floorMod(time, 24000L) + 6000); // noon: the table gathers nothing meanwhile
            w.setBlock(x, y, z, SorceryBlocks.luminousTable);
            placed.add(new int[] { x, y, z });
            TileLuminousTable t = (TileLuminousTable) w.getTileEntity(x, y, z);
            AltarRecipe r = AltarRecipes.byId("parchment");
            check(t != null && r != null, "a Luminous Crafting Table and the parchment recipe");
            if (t == null || r == null) return;

            t.refreshKindling();
            int plain = craftTicks(t, r);
            check(
                plain == r.ticks,
                "outside a Kindling area it takes the recipe's " + r.ticks + " ticks (" + plain + ")");

            AreaEffects.add(w, AreaEffects.Kind.KINDLING, x, y, z, 8, "team:sorcery-kindling-test");
            t.refreshKindling();
            check(
                t.kindling() == ConfluenceConfig.kindlingFactor,
                "inside a Kindling area it crafts " + t.kindling() + " times as fast");
            int fast = craftTicks(t, r);
            int want = (int) Math.ceil(r.ticks / ConfluenceConfig.kindlingFactor);
            check(
                fast == want,
                "it makes the parchment in " + fast + " ticks (1/1.25 of " + r.ticks + ": " + want + ")");

            // The Crystal Growth Pool, in the same area, under a roof.
            int px = x + 3;
            for (int yy = y; yy < 256; yy++) w.setBlockToAir(px, yy, z);
            w.setBlock(px, y + 2, z, net.minecraft.init.Blocks.stone);
            placed.add(new int[] { px, y + 2, z });
            w.setBlock(px, y, z, SorceryBlocks.luvMachine, 0, 3);
            placed.add(new int[] { px, y, z });
            TileCrystalPool pool = (TileCrystalPool) w.getTileEntity(px, y, z);
            pool.fill(ForgeDirection.UP, SorceryFluids.stack(16000), true);
            pool.setInventorySlotContents(
                0,
                ItemRockCrystal
                    .withProps(new ItemStack(SorceryItems.rockCrystal), new ItemRockCrystal.Props(100, 50, 10)));
            int calls = 0;
            while (pool.grown == 0 && calls < 200) {
                pool.work(w.getTotalWorldTime());
                calls++;
            }
            int poolWant = (int) Math
                .ceil(TileCrystalPool.CYCLE / (TileCrystalPool.STEP * ConfluenceConfig.kindlingFactor));
            check(
                calls == poolWant && pool.tank.getFluidAmount() == 16000 - TileCrystalPool.MB_PER_CYCLE,
                "a Crystal Growth Pool in the area grows a step in " + calls
                    + " seconds (not 60), drinking the same "
                    + TileCrystalPool.MB_PER_CYCLE
                    + " mB");

            AreaEffects.remove(w, AreaEffects.Kind.KINDLING, x, y, z);
            t.refreshKindling();
            int again = craftTicks(t, r);
            check(again == r.ticks, "the area gone, the table takes " + again + " ticks again");
        } finally {
            AreaEffects.remove(w, AreaEffects.Kind.KINDLING, x, y, z);
            if (w.getTileEntity(x + 3, y, z) instanceof TileCrystalPool pool) pool.setInventorySlotContents(0, null);
            for (int i = placed.size() - 1; i >= 0; i--) {
                int[] p = placed.get(i);
                w.setBlockToAir(p[0], p[1], p[2]);
            }
            w.setWorldTime(time);
        }
    }

    /** Lays out one parchment craft with exactly its starlight and counts the ticks until it is made. */
    static int craftTicks(TileLuminousTable t, AltarRecipe r) {
        t.setInventorySlotContents(TileLuminousTable.OUTPUT, null);
        AltarTest.putParchment(t, 1);
        t.starlight = r.starlight;
        int n = 0;
        while (t.getStackInSlot(TileLuminousTable.OUTPUT) == null && n < r.ticks * 2) {
            t.updateEntity();
            n++;
        }
        check(
            t.getStackInSlot(TileLuminousTable.OUTPUT) != null && Math.abs(t.starlight) < 1e-6
                && t.getStackInSlot(4) == null,
            "...one craft used its inputs and its " + r.starlight + " starlight");
        return n;
    }
}
