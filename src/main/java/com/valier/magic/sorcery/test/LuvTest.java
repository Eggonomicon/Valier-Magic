package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.fluid.SorceryFluids;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.machine.TileCrystalPool;
import com.valier.magic.sorcery.machine.TileObservatory;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Discovery;

/**
 * {@code vmagic selftest sorcery.luv}: Valier Sorcery's LuV step. The Crystal Growth Pool takes only liquid starlight,
 * grows a crystal a step a minute (twice as fast under the open night sky), on past the ground's size limit, and rests
 * once it is fully grown, when pipes may take it. The Observatory, used under the open night sky, teaches every
 * constellation in tonight's sky at once (not by day), and turns paper into Star Charts of tonight's constellations.
 */
final class LuvTest {

    private LuvTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 110, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 190, z = (cz << 4) + 8;
        long time = w.getWorldTime(), base = (time / 24000L) * 24000L;
        List<int[]> placed = new ArrayList<>();
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000001a5"), "vsorcery_astronomer"));
        p.getEntityData()
            .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
        try {
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++) for (int yy = y; yy < 256; yy++) w.setBlockToAir(x + dx, yy, z + dz);
            SkyTest.clearWeather(w);
            w.setWorldTime(base + 18000);

            // The pool, under a roof first.
            w.setBlock(x, y + 2, z, Blocks.stone);
            placed.add(new int[] { x, y + 2, z });
            w.setBlock(x, y, z, SorceryBlocks.luvMachine, 0, 3);
            placed.add(new int[] { x, y, z });
            TileCrystalPool pool = (TileCrystalPool) w.getTileEntity(x, y, z);
            check(
                pool.fill(ForgeDirection.UP, new FluidStack(FluidRegistry.WATER, 1000), true) == 0,
                "the pool takes no water");
            check(
                pool.fill(ForgeDirection.UP, SorceryFluids.stack(16000), true) == 16000,
                "it takes 16,000 mB of liquid starlight");
            ItemStack crystal = ItemRockCrystal
                .withProps(new ItemStack(SorceryItems.rockCrystal), new ItemRockCrystal.Props(396, 50, 10));
            check(
                pool.canInsertItem(0, crystal, 1) && !pool.canInsertItem(0, new ItemStack(Items.diamond), 1),
                "pipes may lay in a crystal, not a diamond");
            pool.setInventorySlotContents(0, crystal);
            check(!pool.canInsertItem(0, crystal, 1), "and nothing more while one grows");
            int calls = 0;
            while (pool.grown == 0 && calls < 200) {
                pool.work(w.getTotalWorldTime());
                calls++;
            }
            ItemRockCrystal.Props g = ItemRockCrystal.get(pool.crystal());
            check(
                calls == TileCrystalPool.CYCLE / TileCrystalPool.STEP,
                "under a roof a step takes a minute (" + calls + " seconds)");
            check(
                g.size == 404 && g.purity == 51
                    && g.cut == 11
                    && pool.tank.getFluidAmount() == 16000 - TileCrystalPool.MB_PER_CYCLE,
                "it drank 250 mB and grew the crystal past the ground's limit: 396 -> " + g.size
                    + ", purity 51, cut 11");
            check(!pool.canExtractItem(0, pool.crystal(), 0), "pipes leave a growing crystal");
            w.setBlockToAir(x, y + 2, z); // the open night sky
            calls = 0;
            int before = pool.grown;
            while (pool.grown == before && calls < 200) {
                pool.work(w.getTotalWorldTime());
                calls++;
            }
            check(
                calls == TileCrystalPool.CYCLE / TileCrystalPool.STEP / 2,
                "under the open night sky it grows twice as fast (" + calls + " seconds)");
            pool.setInventorySlotContents(
                0,
                ItemRockCrystal
                    .withProps(new ItemStack(SorceryItems.rockCrystal), new ItemRockCrystal.Props(800, 100, 100)));
            check(
                pool.work(w.getTotalWorldTime()) == MagicScheduler.SLEEP && pool.canExtractItem(0, pool.crystal(), 0),
                "a fully grown crystal rests, and pipes may take it from below");
            pool.setInventorySlotContents(0, null);

            // The Observatory.
            w.setBlock(x + 2, y, z, SorceryBlocks.luvMachine, 1, 3);
            placed.add(new int[] { x + 2, y, z });
            TileObservatory obs = (TileObservatory) w.getTileEntity(x + 2, y, z);
            obs.starlight.setStarlight(8000);
            Codex.force(p, "sorcery.looking_glass");
            List<Constellation> tonight = Discovery.tonight(w);
            int fresh = obs.look(p);
            boolean all = true;
            for (Constellation c : tonight) all &= Codex.knows(p, Discovery.id(c));
            check(
                fresh == tonight.size() && all,
                "looking through it at night teaches all " + tonight.size() + " of tonight's constellations at once");
            check(obs.look(p) == 0, "a second look finds nothing new");
            w.setWorldTime(base + 6000);
            check(obs.look(p) == -1, "by day it shows nothing");
            w.setWorldTime(base + 18000);
            obs.setInventorySlotContents(TileObservatory.PAPER, new ItemStack(Items.paper, 3));
            calls = 0;
            while (obs.getStackInSlot(TileObservatory.OUT) == null && calls < 200) {
                obs.starlight.setStarlight(8000);
                obs.work(w.getTotalWorldTime());
                calls++;
            }
            ItemStack chart = obs.getStackInSlot(TileObservatory.OUT);
            check(
                chart != null && chart.getItem() == SorceryItems.constellationPaper
                    && tonight.contains(com.valier.magic.sorcery.sky.Constellations.ALL.get(chart.getItemDamage()))
                    && obs.getStackInSlot(TileObservatory.PAPER).stackSize == 2,
                "fed paper, it draws a Star Chart of one of tonight's constellations in half a minute of night ("
                    + calls
                    + " seconds)");
            check(
                obs.canExtractItem(TileObservatory.OUT, chart, 0)
                    && obs.canInsertItem(TileObservatory.PAPER, new ItemStack(Items.paper), 1),
                "pipes bring paper from above, take charts from below");
            for (int i = 0; i < 2; i++) obs.setInventorySlotContents(i, null);
        } finally {
            for (int i = placed.size() - 1; i >= 0; i--)
                w.setBlockToAir(placed.get(i)[0], placed.get(i)[1], placed.get(i)[2]);
            w.setWorldTime(time);
            p.getEntityData()
                .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
        }
    }
}
