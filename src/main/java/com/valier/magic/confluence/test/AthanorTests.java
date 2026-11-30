package com.valier.magic.confluence.test;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorHatches;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.confluence.athanor.AthanorShape;
import com.valier.magic.confluence.athanor.TileAthanor;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.perf.Cost;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import gregtech.api.util.GTUtility;

/**
 * The Athanor's self-tests (1.2), in the flat test world from chunk 1500, 1300:
 * <ul>
 * <li>{@code confluence.athanor}: the 3x3x3 structure (a broken coil and mixed coils refused, a hatch in a casing's
 * place accepted), Fusion (144 mB a parallel, 16 ember and 1 starlight a mB at LV, the next run by itself, nothing
 * without a circuit), Calcination (four iron dust into an iron salt) and Conjunction (glass, a Dawnstone salt and
 * Quintessence into Emberglass), the Grand Athanor (LuV coils, four times the parallels).</li>
 * <li>{@code confluence.athanor.perf}: 16 Athanors running Fusion cost under 0.1 ms a tick.</li>
 * </ul>
 */
public final class AthanorTests {

    private AthanorTests() {}

    public static void register() {
        SelfTests.register("confluence.athanor", Main::new);
        SelfTests.register("confluence.athanor.perf", Perf::new);
        SelfTests.register("confluence.athanor.structure", Holo::new);
        SelfTests.register("confluence.athanor.cables", Cables::new);
    }

    /**
     * GT6-style cables: placing a Kindling Hatch or an Ember Kindler beside a GT cable connects the cable (as Valier
     * Tweaks' Grid blocks do), and a wire cutter's connect works on them.
     */
    static final class Cables extends AStep {

        Cables() {
            super(1540, 1340, 8);
        }

        @Override
        void setUp() {
            net.minecraftforge.common.util.FakePlayer p = net.minecraftforge.common.util.FakePlayerFactory.get(
                w,
                new com.mojang.authlib.GameProfile(
                    java.util.UUID.fromString("00000000-0000-4000-8000-0000000ab1e5"),
                    "[CableTest]"));
            ItemStack cableItem = gregtech.api.util.GTOreDictUnificator
                .get(gregtech.api.enums.OrePrefixes.cableGt01, gregtech.api.enums.Materials.Tin, 1);
            if (cableItem == null) {
                log("no GT tin cable item: skipped");
                done();
                return;
            }
            Object[][] cases = { { new ItemStack(AthanorContent.hatch, 1, 5), "a Kindling Hatch" },
                { new ItemStack(com.valier.magic.embers.Content.emberKindler), "an Ember Kindler" } };
            for (int i = 0; i < cases.length; i++) {
                int x = x0 - 4 + i * 4, z = z0;
                cableItem.copy()
                    .tryPlaceItemIntoWorld(p, w, x, y - 1, z, 1, 0.5f, 1f, 0.5f);
                TileEntity te = w.getTileEntity(x, y, z);
                gregtech.api.metatileentity.implementations.MTECable cable = te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity g
                    && g.getMetaTileEntity() instanceof gregtech.api.metatileentity.implementations.MTECable c ? c
                        : null;
                check(cable != null, "a GT tin cable is placed (" + i + ")");
                if (cable == null) continue;
                net.minecraftforge.common.util.ForgeDirection east = net.minecraftforge.common.util.ForgeDirection.EAST;
                if (cable.isConnectedAtSide(east)) cable.disconnect(east);
                ((ItemStack) cases[i][0]).copy()
                    .tryPlaceItemIntoWorld(p, w, x + 1, y - 1, z, 1, 0.5f, 1f, 0.5f);
                check(
                    w.getTileEntity(x + 1, y, z) instanceof gregtech.api.interfaces.tileentity.IEnergyConnected,
                    cases[i][1] + " is placed beside it");
                check(cable.isConnectedAtSide(east), "placing " + cases[i][1] + " connects the cable");
                cable.disconnect(east);
                check(
                    !cable.isConnectedAtSide(east) && cable.connect(east) > 0 && cable.isConnectedAtSide(east),
                    "a wire cutter's connect works on " + cases[i][1]);
            }
            done();
        }
    }

    /** The hologram projector's build (StructureLib): both sizes come out the way the controller checks them. */
    static final class Holo extends AStep {

        Holo() {
            super(1540, 1320, 12);
        }

        @Override
        void setUp() {
            if (!cpw.mods.fml.common.Loader.isModLoaded("structurelib")) {
                log("StructureLib is not loaded: skipped");
                done();
                return;
            }
            check(
                com.valier.magic.confluence.compat.AthanorStructure.registered,
                "the Athanor is registered with StructureLib");
            int[][] at = { { x0 - 6, z0 }, { x0 + 2, z0 } };
            int[] sizes = { 1, 14 }, facings = { 2, 5 };
            for (int i = 0; i < 2; i++) {
                w.setBlock(at[i][0], y, at[i][1], AthanorContent.controller, facings[i], 3);
                TileAthanor t = (TileAthanor) w.getTileEntity(at[i][0], y, at[i][1]);
                com.valier.magic.confluence.compat.AthanorStructure
                    .build(t, new ItemStack(Blocks.stone, sizes[i]), false);
                t.checkStructure();
                if (i == 0) check(
                    t.formed() && !t.grand() && t.coilTier() == 1,
                    "a hologram build of size 1: an Athanor with LV coils (formed " + t.formed()
                        + ", coil "
                        + t.coilTier()
                        + ")");
                else check(
                    t.formed() && t.grand() && t.coilTier() == 6,
                    "size 14 facing east: a Grand Athanor with LuV coils (formed " + t.formed()
                        + ", coil "
                        + t.coilTier()
                        + ")");
            }
            done();
        }
    }

    /** One built Athanor and its hatches. */
    static final class Built {

        TileAthanor t;
        AthanorHatches.Bus in, out;
        AthanorHatches.Tank fin, fout;
        AthanorHatches.EmberHatch ember;
        AthanorContent.TestLens lens;
    }

    abstract static class AStep extends SelfTestStep {

        WorldServer w;
        final int cx, cz, half;
        int x0, z0, y = 4;
        final List<int[]> boxes = new ArrayList<>();

        AStep(int cx, int cz, int half) {
            this.cx = cx;
            this.cz = cz;
            this.half = half;
        }

        @Override
        public final void begin() throws Exception {
            w = TestArea.overworld();
            keep();
            x0 = (cx << 4) + 8;
            z0 = (cz << 4) + 8;
            TestArea.clear(w, x0 - half, y, z0 - half, x0 + half, y + 8, z0 + half);
            TestArea.fill(w, x0 - half, y - 1, z0 - half, x0 + half, y - 1, z0 + half, Blocks.stone, 0);
            setUp();
        }

        void keep() {
            int r = (half >> 4) + 2;
            TestArea.keepLoaded(w, cx - r, cz - r, cx + r, cz + r);
        }

        abstract void setUp() throws Exception;

        @Override
        public void tick(int t) throws Exception {
            keep();
            step(t);
        }

        void step(int t) throws Exception {}

        @Override
        public void cleanup() {
            if (w != null) TestArea.clear(w, x0 - half, y, z0 - half, x0 + half, y + 8, z0 + half);
        }

        /**
         * Builds an Athanor facing north at (x, y, z) with coils of age {@code tier}; the bottom layer's back row holds
         * an input bus, an output bus and an output tank, the top layer an ember hatch, an input tank and the test
         * lens.
         */
        Built athanor(int x, int z, int tier, boolean grand) {
            w.setBlock(x, y, z, AthanorContent.controller, 2, 3);
            int f = 2;
            List<int[]> casings = new ArrayList<>();
            for (AthanorShape.Cell c : AthanorShape.cells(grand)) {
                int[] o = AthanorShape.offset(c, f);
                int bx = x + o[0], by = y + o[1], bz = z + o[2];
                switch (c.part) {
                    case COIL:
                        w.setBlock(bx, by, bz, AthanorContent.coil, tier - 1, 3);
                        break;
                    case AIR:
                        w.setBlockToAir(bx, by, bz);
                        break;
                    default:
                        w.setBlock(bx, by, bz, AthanorContent.casing, 0, 3);
                        casings.add(new int[] { bx, by, bz, c.u });
                }
            }
            Built b = new Built();
            int bottom = 0, top = 0;
            for (int[] c : casings) {
                if (c[3] == 0 && bottom < 3) {
                    w.setBlock(c[0], c[1], c[2], AthanorContent.hatch, bottom == 0 ? 0 : bottom == 1 ? 1 : 3, 3);
                    TileEntity te = w.getTileEntity(c[0], c[1], c[2]);
                    if (bottom == 0) b.in = (AthanorHatches.Bus) te;
                    else if (bottom == 1) b.out = (AthanorHatches.Bus) te;
                    else b.fout = (AthanorHatches.Tank) te;
                    bottom++;
                } else if (c[3] > 0 && top < 3) {
                    if (top == 0) {
                        w.setBlock(c[0], c[1], c[2], AthanorContent.hatch, 4, 3);
                        b.ember = (AthanorHatches.EmberHatch) w.getTileEntity(c[0], c[1], c[2]);
                    } else if (top == 1) {
                        w.setBlock(c[0], c[1], c[2], AthanorContent.hatch, 2, 3);
                        b.fin = (AthanorHatches.Tank) w.getTileEntity(c[0], c[1], c[2]);
                    } else {
                        w.setBlock(c[0], c[1], c[2], AthanorContent.testLens, 0, 3);
                        b.lens = (AthanorContent.TestLens) w.getTileEntity(c[0], c[1], c[2]);
                    }
                    top++;
                }
            }
            b.t = (TileAthanor) w.getTileEntity(x, y, z);
            b.t.checkStructure();
            b.ember.addEmber(b.ember.getEmberCapacity(), false);
            b.lens.store.setStarlight(1e9);
            return b;
        }

        static ItemStack circuit(int n) {
            return GTUtility.getIntegratedCircuit(n);
        }

        static ItemStack ore(String name, int n) {
            List<ItemStack> l = OreDictionary.getOres(name);
            if (l.isEmpty()) return null;
            ItemStack s = l.get(0)
                .copy();
            s.stackSize = n;
            if (s.getItemDamage() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
            return s;
        }

        int count(AthanorHatches.Bus b, ItemStack want) {
            int n = 0;
            for (int i = 0; i < b.getSizeInventory(); i++) {
                ItemStack s = b.getStackInSlot(i);
                if (s != null && s.getItem() == want.getItem() && s.getItemDamage() == want.getItemDamage())
                    n += s.stackSize;
            }
            return n;
        }
    }

    static final class Main extends AStep {

        Built a, g;
        double e0;
        int phase;

        Main() {
            super(1500, 1300, 20);
        }

        @Override
        void setUp() {
            a = athanor(x0, z0, 1, false);
            check(
                a.t.formed() && a.t.coilTier() == 1 && a.t.parallels() == 1,
                "an Athanor with LV coils forms (coil " + a.t.coilTier() + ", parallels " + a.t.parallels() + ")");
            // a broken coil, then mixed coils
            int[] o = AthanorShape.offset(firstCoil(false), 2);
            Block was = w.getBlock(x0 + o[0], y + o[1], z0 + o[2]);
            w.setBlockToAir(x0 + o[0], y + o[1], z0 + o[2]);
            a.t.checkStructure();
            check(!a.t.formed(), "a missing coil unforms it");
            w.setBlock(x0 + o[0], y + o[1], z0 + o[2], AthanorContent.coil, 1, 3);
            a.t.checkStructure();
            check(!a.t.formed(), "a coil of another age unforms it");
            w.setBlock(x0 + o[0], y + o[1], z0 + o[2], was, 0, 3);
            a.t.checkStructure();
            check(a.t.formed(), "the right coil forms it again");
            // Fusion: no circuit, nothing; with circuit 1, 144 mB a run
            e0 = a.ember.getEmber();
            a.t.wake();
        }

        AthanorShape.Cell firstCoil(boolean grand) {
            for (AthanorShape.Cell c : AthanorShape.cells(grand)) if (c.part == AthanorShape.Part.COIL) return c;
            return null;
        }

        @Override
        void step(int t) {
            if (t == 10) {
                check(a.t.running() == null && a.fout.tank.getFluidAmount() == 0, "no circuit, no run");
                a.in.setInventorySlotContents(0, circuit(1));
            }
            if (t == 10 + 100 + 10) {
                check(
                    a.fout.tank.getFluidAmount() >= 144 && a.fout.tank.getFluid()
                        .getFluid() == Quintessence.fluid,
                    "Fusion makes 144 mB a run (" + a.fout.tank.getFluidAmount() + " mB)");
                double used = e0 - a.ember.getEmber();
                check(used >= 144 * 16 - 1e-6, "16 ember a mB at LV (" + used + " so far)");
                check("confluence.fusion".equals(a.t.running()), "the next run starts by itself");
                // Calcination
                a.in.setInventorySlotContents(0, circuit(2));
                a.in.setInventorySlotContents(1, ore("dustIron", 4));
            }
            if (t == 10 + 100 + 10 + 200) {
                check(
                    count(a.out, AthanorRecipesEmbers.salt(Aspect.IRON, 1)) >= 1,
                    "Calcination makes an iron salt from four iron dust");
                // Conjunction: Emberglass
                a.in.setInventorySlotContents(0, circuit(4));
                a.in.setInventorySlotContents(2, new ItemStack(Blocks.glass, 4));
                a.in.setInventorySlotContents(3, AthanorRecipesEmbers.salt(Aspect.DAWNSTONE, 1));
                a.fin.fill(net.minecraftforge.common.util.ForgeDirection.UP, Quintessence.stack(1000), true);
            }
            if (t == 10 + 100 + 10 + 200 + 200) {
                check(count(a.out, new ItemStack(AthanorContent.emberglass)) >= 4, "Conjunction makes Emberglass");
                check(
                    a.fin.tank.getFluidAmount() <= 950,
                    "... using Quintessence (" + a.fin.tank.getFluidAmount() + " mB left)");
                // the Grand Athanor
                g = athanor(x0 + 10, z0, 6, true);
                check(
                    g.t.formed() && g.t.grand() && g.t.parallels() == 16,
                    "a Grand Athanor with LuV coils runs 4x the parallels (" + g.t.parallels() + ")");
                check(Math.abs(g.t.fusionDiscount() - 0.75) < 1e-9, "LuV coils fuse at 75% of the ember and starlight");
                for (int ct = 4; ct <= 10; ct++) {
                    com.valier.magic.confluence.athanor.AthanorRecipe cr = com.valier.magic.confluence.athanor.AthanorRecipes
                        .get("confluence.coil." + ct);
                    boolean tied = cr != null && cr.inputs.size() == 5;
                    boolean light = cr != null && cr.inputs.size() == 4
                        && cr.quintessence == 2 * (int) Math.min(
                            Integer.MAX_VALUE / 4,
                            com.valier.magic.confluence.ConfluenceConfig.quintBase * (1L << (ct - 1))) / 8;
                    check(
                        tied || light,
                        "coil " + ct
                            + ": its deep tie, or twice the Quintessence ("
                            + (tied ? "deep" : light ? "light" : "neither")
                            + ")");
                }
                done();
            }
        }

        @Override
        public int timeoutTicks() {
            return 900;
        }
    }

    static final class Perf extends AStep {

        final List<Built> all = new ArrayList<>();

        Perf() {
            super(1520, 1300, 40);
        }

        @Override
        void setUp() {
            for (int i = 0; i < 16; i++) {
                Built b = athanor(x0 - 32 + (i % 4) * 8, z0 - 32 + (i / 4) * 8, 1, false);
                b.in.setInventorySlotContents(0, circuit(1));
                all.add(b);
            }
            int formed = 0;
            for (Built b : all) if (b.t.formed()) formed++;
            check(formed == 16, "16 Athanors formed (" + formed + ")");
        }

        @Override
        void step(int t) {
            if (t == 300) {
                double[] c = Cost.stats("Athanors");
                int running = 0;
                for (Built b : all) if (b.t.running() != null || b.t.finished > 0) running++;
                log(String.format("perf: 16 Athanors: %.4f ms a tick (10 s), worst %.3f ms", c[0], c[2]));
                check(running == 16, "all 16 ran Fusion (" + running + ")");
                check(c[0] < 0.1, String.format("16 working Athanors cost under 0.1 ms a tick (%.4f)", c[0]));
                done();
            }
        }

        @Override
        public int timeoutTicks() {
            return 400;
        }
    }
}
