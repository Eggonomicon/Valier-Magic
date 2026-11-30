package com.valier.magic.confluence.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.WorldServer;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.confluence.automata.Automata;
import com.valier.magic.confluence.automata.AutomataContent;
import com.valier.magic.confluence.automata.TileSpiritLantern;
import com.valier.magic.perf.Cost;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

/**
 * The Spirit Lantern's self-tests (1.4): {@code confluence.lantern} (binding by salts and Anima, a pair with no spirit
 * losing its Anima, reach by age, the Courier filling a chest that holds the item) and {@code confluence.lantern.perf}
 * (256 bound lanterns under 0.2 ms a tick).
 */
public final class LanternTests {

    private LanternTests() {}

    public static void register() {
        SelfTests.register("confluence.lantern", Main::new);
        SelfTests.register("confluence.lantern.perf", Perf::new);
    }

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000a7401");

    static TileSpiritLantern lantern(WorldServer w, int x, int y, int z, int meta) {
        w.setBlock(x, y, z, AutomataContent.lantern, meta, 3);
        TileSpiritLantern t = (TileSpiritLantern) w.getTileEntity(x, y, z);
        t.owner = OWNER;
        return t;
    }

    static final class Main extends SelfTestStep {

        WorldServer w;
        int x0, z0, y = 5;
        TileSpiritLantern l;
        TileEntityChest target;
        long moved0;

        @Override
        public void begin() {
            w = TestArea.overworld();
            x0 = (1600 << 4) + 8;
            z0 = (1300 << 4) + 8;
            TestArea.keepLoaded(w, 1599, 1299, 1601, 1301);
            TestArea.clear(w, x0 - 8, y - 2, z0 - 8, x0 + 8, y + 4, z0 + 8);
            TestArea.fill(w, x0 - 8, y - 3, z0 - 8, x0 + 8, y - 3, z0 + 8, Blocks.stone, 0);
            check(
                Automata.radius(2) == 5 && Automata.radius(9) == 65 && Automata.cap(4) == 1 && Automata.cap(8) == 4,
                "reach 5 at MV and 65 from UHV; one automaton at EV, four from UV");
            check(Automata.job(Aspect.VICIO, Aspect.COPPER) != null, "Vicio and Copper call the Courier");
            // a pair with no spirit loses its Anima
            TileSpiritLantern bad = lantern(w, x0 - 4, y, z0, 0);
            long f0 = TileSpiritLantern.failed;
            bad.insertSalt(AthanorRecipesEmbers.salt(Aspect.VORUX, 1));
            bad.insertSalt(AthanorRecipesEmbers.salt(Aspect.LEAD, 1));
            String why = bad.bind();
            check(
                why != null && TileSpiritLantern.failed == f0 + 1 && bad.job() == null,
                "a pair no spirit answers fails (" + why + ")");
            // the Courier: a chest under the lantern, a chest in reach that holds cobblestone
            w.setBlock(x0, y - 1, z0, Blocks.chest, 0, 3);
            ((TileEntityChest) w.getTileEntity(x0, y - 1, z0))
                .setInventorySlotContents(0, new ItemStack(Blocks.cobblestone, 64));
            w.setBlock(x0 + 3, y, z0 + 2, Blocks.chest, 0, 3);
            target = (TileEntityChest) w.getTileEntity(x0 + 3, y, z0 + 2);
            target.setInventorySlotContents(0, new ItemStack(Blocks.cobblestone, 1));
            l = lantern(w, x0, y, z0, 0);
            check(
                l.insertSalt(AthanorRecipesEmbers.salt(Aspect.VICIO, 2)) != null,
                "a salt goes into its slot (one of the two)");
            l.insertSalt(AthanorRecipesEmbers.salt(Aspect.COPPER, 1));
            check(
                l.bind() == null && l.job() != null
                    && "confluence.courier".equals(
                        l.job()
                            .id()),
                "Vicio, Copper and Anima bind a Courier");
            l.addEmber(10_000, false);
            moved0 = AutomataContent.Courier.moved;
            l.wake();
        }

        @Override
        public void tick(int t) {
            TestArea.keepLoaded(w, 1599, 1299, 1601, 1301);
            if (t == 120) {
                int in = target.getStackInSlot(0) == null ? 0 : target.getStackInSlot(0).stackSize;
                check(
                    in > 1 && AutomataContent.Courier.moved > moved0,
                    "the Courier fills the chest that holds cobblestone (" + in + ")");
                check(l.getEmber() < 10_000, "... for ember");
                done();
            }
        }

        @Override
        public void cleanup() {
            if (w != null) TestArea.clear(w, x0 - 8, y - 2, z0 - 8, x0 + 8, y + 4, z0 + 8);
        }

        @Override
        public int timeoutTicks() {
            return 300;
        }
    }

    static final class Perf extends SelfTestStep {

        WorldServer w;
        int x0, z0, y = 5;
        final List<TileSpiritLantern> all = new ArrayList<>();

        @Override
        public void begin() {
            w = TestArea.overworld();
            x0 = (1620 << 4) + 8;
            z0 = (1300 << 4) + 8;
            TestArea.keepLoaded(w, 1618, 1298, 1622, 1302);
            TestArea.clear(w, x0 - 16, y - 1, z0 - 16, x0 + 16, y + 1, z0 + 16);
            for (int i = 0; i < 256; i++) {
                TileSpiritLantern t = lantern(w, x0 - 16 + i % 16 * 2, y, z0 - 16 + i / 16 * 2, i % 8);
                t.insertSalt(AthanorRecipesEmbers.salt(Aspect.VICIO, 1));
                t.insertSalt(AthanorRecipesEmbers.salt(Aspect.COPPER, 1));
                t.bind();
                t.addEmber(1000, false);
                all.add(t);
            }
            int bound = 0;
            for (TileSpiritLantern t : all) if (t.job() != null) bound++;
            check(bound == 256, "256 lanterns bound (" + bound + ")");
        }

        @Override
        public void tick(int t) {
            TestArea.keepLoaded(w, 1618, 1298, 1622, 1302);
            if (t == 260) {
                double[] c = Cost.stats("Spirit Lanterns");
                log(String.format("perf: 256 lanterns: %.4f ms a tick, worst %.3f ms", c[0], c[2]));
                check(c[0] < 0.2, String.format("256 lanterns cost under 0.2 ms a tick (%.4f)", c[0]));
                done();
            }
        }

        @Override
        public void cleanup() {
            if (w != null) TestArea.clear(w, x0 - 16, y - 1, z0 - 16, x0 + 16, y + 1, z0 + 16);
        }

        @Override
        public int timeoutTicks() {
            return 400;
        }
    }
}
