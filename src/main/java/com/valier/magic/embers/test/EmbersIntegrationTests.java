package com.valier.magic.embers.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.tile.TileActivatorTop;
import com.valier.magic.embers.tile.TileBin;
import com.valier.magic.embers.tile.TileBore;
import com.valier.magic.embers.tile.TileCopperCell;
import com.valier.magic.embers.tile.TileEmberDynamo;
import com.valier.magic.embers.tile.TileEmberKindler;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.embers.tile.TileMelterTop;
import com.valier.magic.embers.tile.TileReceiver;
import com.valier.magic.embers.tile.TileStampBase;
import com.valier.magic.perf.Cost;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.test.SelfTests;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.util.GTOreDictUnificator;

/**
 * GregTech power, Valier Tweaks (pipes, barrels, Grid) and performance steps: {@code embers.energy},
 * {@code embers.vtpipes}, {@code embers.vtbarrels}, {@code embers.vtgrid} (skipped without Valier Tweaks) and
 * {@code embers.perf}.
 */
public final class EmbersIntegrationTests {

    private EmbersIntegrationTests() {}

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-00000000e3b5");

    public static void register() {
        SelfTests.register("embers.energy", Energy::new);
        SelfTests.register("embers.vtpipes", Pipes::new);
        SelfTests.register("embers.vtbarrels", Barrels::new);
        SelfTests.register("embers.vtgrid", Grid::new);
        SelfTests.register("embers.perf", Perf::new);
    }

    static int count(IInventory inv, net.minecraft.item.Item item) {
        int n = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() == item) n += s.stackSize;
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------------ embers.energy
    static final class Energy extends EmbersStep {

        TileEmberDynamo dyn, dyn2;
        TileEmberKindler kin;
        TileEntity hull;

        Energy() {
            super(724, 600);
        }

        @Override
        void setUp() {
            put(x0, 5, z0, Content.emberDynamo, 0);
            put(x0 + 1, 5, z0, Content.emberKindler, 0);
            dyn = tile(x0, 5, z0, TileEmberDynamo.class);
            kin = tile(x0 + 1, 5, z0, TileEmberKindler.class);
            dyn.addEmber(800, false);
            // a real GregTech LV machine hull, its output facing east, the dynamo west of it
            put(x0 + 3, 4, z0 + 4, Blocks.stone, 0);
            FakePlayer p = player("EmbersEnergy");
            ItemList.Hull_LV.get(1)
                .tryPlaceItemIntoWorld(p, w, x0 + 3, 4, z0 + 4, 1, 0.5f, 1f, 0.5f);
            hull = w.getTileEntity(x0 + 3, 5, z0 + 4);
            placed.add(new int[] { x0 + 3, 5, z0 + 4 });
            if (hull instanceof IGregTechTileEntity g) g.setFrontFacing(ForgeDirection.EAST);
            put(x0 + 2, 5, z0 + 4, Content.emberDynamo, 0);
            dyn2 = tile(x0 + 2, 5, z0 + 4, TileEmberDynamo.class);
            dyn2.addEmber(800, false);
        }

        @Override
        void step(int t) {
            if (t < 40) return;
            double spent = 800 - dyn.getEmber();
            check(
                spent > 0 && kin.getEmber() > 0,
                String.format(
                    "ember -> EU -> ember: the dynamo spent %.1f, the kindler made %.1f",
                    spent,
                    kin.getEmber()));
            check(dyn.euOut == kin.euIn && dyn.euOut > 0, "every EU the dynamo sent arrived (" + dyn.euOut + " EU)");
            check(
                Math.abs(kin.getEmber() - spent * EmbersConfig.euPerEmber / EmbersConfig.euPerEmberIn) < 0.01,
                "a round trip loses half: no free energy");
            check(
                dyn.euOut <= 40L * EmbersConfig.dynamoVolts * EmbersConfig.dynamoAmps,
                "at most " + EmbersConfig.dynamoAmps + " A of " + EmbersConfig.dynamoVolts + " V a tick");
            long stored = hull instanceof IBasicEnergyContainer c ? c.getStoredEU() : -1;
            check(
                hull instanceof IGregTechTileEntity && stored > 0 && dyn2.euOut > 0,
                "a GregTech LV hull takes the dynamo's power (" + stored + " EU stored, " + dyn2.euOut + " sent)");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.vtpipes
    static final class Pipes extends EmbersStep {

        TileBore b1, b2;
        IInventory c1, c2, c3;
        TileActivatorTop actTop, actTop2, actTop3;
        IInventory hopper;
        TileStampBase base;
        boolean skip;

        Pipes() {
            super(726, 600);
        }

        @Override
        public int timeoutTicks() {
            return 600;
        }

        @Override
        void setUp() throws Exception {
            if (!ValierTweaks.loaded()) {
                log("Valier Tweaks is not loaded: skipped");
                skip = true;
                done();
                return;
            }
            // a) Pull from a bore into a chest
            put(x0 - 4, 5, z0 - 4, Content.emberBore, 0);
            BlockEmberBore.placeEdges(w, x0 - 4, 5, z0 - 4);
            b1 = tile(x0 - 4, 5, z0 - 4, TileBore.class);
            b1.insert(new ItemStack(Content.crystalEmber, 5), new int[] { 0, 1 }, false, false);
            TileEntity p1 = ValierTweaks.pipe(w, x0 - 4, 6, z0 - 4, false, 0, OWNER);
            placed.add(new int[] { x0 - 4, 6, z0 - 4 });
            put(x0 - 4, 7, z0 - 4, Blocks.chest, 0);
            c1 = (IInventory) w.getTileEntity(x0 - 4, 7, z0 - 4);
            check(
                ValierTweaks.face(p1, ForgeDirection.DOWN, "EXTRACT", null, 0)
                    && ValierTweaks.face(p1, ForgeDirection.UP, "INSERT", null, 0),
                "a Valier item pipe joins the Ember Bore (Pull) and a chest (Push)");
            // b) Request shards from a bore (Provide)
            put(x0 + 4, 5, z0 - 4, Content.emberBore, 0);
            BlockEmberBore.placeEdges(w, x0 + 4, 5, z0 - 4);
            b2 = tile(x0 + 4, 5, z0 - 4, TileBore.class);
            b2.insert(new ItemStack(Content.shardEmber, 20), new int[] { 0 }, false, false);
            TileEntity p2 = ValierTweaks.pipe(w, x0 + 4, 6, z0 - 4, false, 0, OWNER);
            placed.add(new int[] { x0 + 4, 6, z0 - 4 });
            put(x0 + 4, 7, z0 - 4, Blocks.chest, 0);
            c2 = (IInventory) w.getTileEntity(x0 + 4, 7, z0 - 4);
            check(
                ValierTweaks.face(p2, ForgeDirection.DOWN, "PROVIDE", null, 0)
                    && ValierTweaks.face(p2, ForgeDirection.UP, "REQUEST", new ItemStack(Content.shardEmber), 4),
                "a Request face asks a bore (Provide) for 4 shards");
            // c) Push crystals from a chest into the activator
            put(x0 - 4, 4, z0 + 4, Content.activator, 0);
            put(x0 - 4, 5, z0 + 4, Content.activator, 1);
            actTop = tile(x0 - 4, 5, z0 + 4, TileActivatorTop.class);
            TileEntity p3 = ValierTweaks.pipe(w, x0 - 3, 4, z0 + 4, false, 0, OWNER);
            placed.add(new int[] { x0 - 3, 4, z0 + 4 });
            put(x0 - 2, 4, z0 + 4, Blocks.chest, 0);
            c3 = (IInventory) w.getTileEntity(x0 - 2, 4, z0 + 4);
            c3.setInventorySlotContents(0, new ItemStack(Content.crystalEmber, 2));
            check(
                ValierTweaks.face(p3, ForgeDirection.EAST, "EXTRACT", null, 0)
                    && ValierTweaks.face(p3, ForgeDirection.WEST, "INSERT", null, 0),
                "a pipe pushes crystals from a chest into the Ember Activator");
            // c2) 1.7.2: a pipe beside the activator's TOP joins it too (the top's inventory is the bottom's): live
            // players put pipes there and nothing joined
            put(x0 - 4, 4, z0 + 8, Content.activator, 0);
            put(x0 - 4, 5, z0 + 8, Content.activator, 1);
            actTop2 = tile(x0 - 4, 5, z0 + 8, TileActivatorTop.class);
            TileEntity p5 = ValierTweaks.pipe(w, x0 - 3, 5, z0 + 8, false, 0, OWNER);
            placed.add(new int[] { x0 - 3, 5, z0 + 8 });
            put(x0 - 2, 5, z0 + 8, Blocks.chest, 0);
            IInventory c5 = (IInventory) w.getTileEntity(x0 - 2, 5, z0 + 8);
            c5.setInventorySlotContents(0, new ItemStack(Content.crystalEmber, 2));
            check(
                ValierTweaks.face(p5, ForgeDirection.EAST, "EXTRACT", null, 0)
                    && ValierTweaks.face(p5, ForgeDirection.WEST, "INSERT", null, 0),
                "a pipe beside the Ember Activator's top joins it (Push into the top)");
            // c3) and a hopper above the activator feeds it
            put(x0 - 4, 4, z0 + 12, Content.activator, 0);
            put(x0 - 4, 5, z0 + 12, Content.activator, 1);
            actTop3 = tile(x0 - 4, 5, z0 + 12, TileActivatorTop.class);
            put(x0 - 4, 6, z0 + 12, Blocks.hopper, 0); // pointing down, into the top
            hopper = (IInventory) w.getTileEntity(x0 - 4, 6, z0 + 12);
            hopper.setInventorySlotContents(0, new ItemStack(Content.crystalEmber, 1));
            // d) Molten metal from the melter into a stamp base through a Valier fluid pipe
            put(x0 + 4, 4, z0 + 4, Content.melter, 0);
            put(x0 + 4, 5, z0 + 4, Content.melter, 1);
            tile(x0 + 4, 5, z0 + 4, TileMelterTop.class).tank
                .fill(new FluidStack(EmbersSelfTests.molten("Copper"), 432), true);
            TileEntity p4 = ValierTweaks.pipe(w, x0 + 5, 5, z0 + 4, true, 0, OWNER);
            placed.add(new int[] { x0 + 5, 5, z0 + 4 });
            put(x0 + 6, 5, z0 + 4, Content.stampBase, 0);
            base = tile(x0 + 6, 5, z0 + 4, TileStampBase.class);
            check(
                ValierTweaks.face(p4, ForgeDirection.WEST, "EXTRACT", null, 0)
                    && ValierTweaks.face(p4, ForgeDirection.EAST, "INSERT", null, 0),
                "a Valier fluid pipe joins the Melter (Pull) and a Stamp Base (Push)");
        }

        @Override
        void step(int t) {
            if (skip || t < 160) return;
            check(
                count(c1, Content.crystalEmber) == 5,
                "Pull: all 5 crystals went from the bore to the chest (" + count(c1, Content.crystalEmber) + ")");
            check(
                count(c2, Content.shardEmber) == 4,
                "Request: exactly 4 shards came from the bore (" + count(c2, Content.shardEmber) + ")");
            check(
                actTop.getEmber() >= 2400,
                "Push: the activator got the chest's crystals and burnt them (" + actTop.getEmber() + " ember)");
            check(
                actTop2.getEmber() >= 2400,
                "Push into the top: the crystals reached the activator and burnt (" + actTop2.getEmber() + " ember)");
            check(
                count(hopper, Content.crystalEmber) == 0 && actTop3.getEmber() >= 2400,
                "a hopper above the activator fed it (" + actTop3.getEmber() + " ember)");
            check(
                base.tank.getFluid() != null && base.tank.getFluid()
                    .getFluid() == EmbersSelfTests.molten("Copper") && base.tank.getFluidAmount() > 0,
                "molten copper flowed through a Valier fluid pipe (" + base.tank.getFluidAmount() + " mB)");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.vtbarrels
    static final class Barrels extends EmbersStep {

        TileBin bin1, bin2;
        TileEntity ctrl, barrel1, barrel2, barrel3, barrel4;
        TileBore bore;
        TileActivatorTop act;
        boolean skip;

        Barrels() {
            super(728, 600);
        }

        @Override
        void setUp() throws Exception {
            if (!ValierTweaks.loaded()) {
                log("Valier Tweaks is not loaded: skipped");
                skip = true;
                done();
                return;
            }
            ItemStack ingot = GTOreDictUnificator.get(OrePrefixes.ingot, Materials.Copper, 32);
            put(x0, 5, z0, Content.bin, 0);
            bin1 = tile(x0, 5, z0, TileBin.class);
            bin1.setInventorySlotContents(0, ingot.copy());
            TileEntity p1 = ValierTweaks.pipe(w, x0 + 1, 5, z0, false, 0, OWNER);
            placed.add(new int[] { x0 + 1, 5, z0 });
            ctrl = ValierTweaks.barrelController(w, x0 + 2, 5, z0);
            placed.add(new int[] { x0 + 2, 5, z0 });
            barrel1 = ValierTweaks.barrel(w, x0 + 3, 5, z0, 0, OWNER);
            placed.add(new int[] { x0 + 3, 5, z0 });
            // the controller routes an item only to barrels that already hold it: seed one ingot
            check(
                ValierTweaks.seed(barrel1, GTOreDictUnificator.get(OrePrefixes.ingot, Materials.Copper, 1)) == 1,
                "the controller's barrel is seeded with one copper ingot");
            check(
                ValierTweaks.face(p1, ForgeDirection.WEST, "EXTRACT", null, 0)
                    && ValierTweaks.face(p1, ForgeDirection.EAST, "INSERT", null, 0),
                "a pipe pulls from a Bin and pushes into a Barrel Controller");
            put(x0, 5, z0 + 3, Content.bin, 0);
            bin2 = tile(x0, 5, z0 + 3, TileBin.class);
            bin2.setInventorySlotContents(0, new ItemStack(Content.shardEmber, 40));
            TileEntity p2 = ValierTweaks.pipe(w, x0 + 1, 5, z0 + 3, false, 0, OWNER);
            placed.add(new int[] { x0 + 1, 5, z0 + 3 });
            barrel2 = ValierTweaks.barrel(w, x0 + 2, 5, z0 + 3, 0, OWNER);
            placed.add(new int[] { x0 + 2, 5, z0 + 3 });
            check(
                ValierTweaks.face(p2, ForgeDirection.WEST, "EXTRACT", null, 0)
                    && ValierTweaks.face(p2, ForgeDirection.EAST, "INSERT", null, 0),
                "a pipe pulls from a Bin and pushes into a Valier Barrel");
            // the Barrel Controller takes from a machine: the Ember Bore's crystals, pulled up into the controller
            put(x0 - 4, 5, z0 - 5, Content.emberBore, 0);
            BlockEmberBore.placeEdges(w, x0 - 4, 5, z0 - 5);
            bore = tile(x0 - 4, 5, z0 - 5, TileBore.class);
            bore.insert(new ItemStack(Content.crystalEmber, 5), new int[] { 0, 1 }, false, false);
            TileEntity p3 = ValierTweaks.pipe(w, x0 - 4, 6, z0 - 5, false, 0, OWNER);
            placed.add(new int[] { x0 - 4, 6, z0 - 5 });
            ValierTweaks.barrelController(w, x0 - 4, 7, z0 - 5);
            placed.add(new int[] { x0 - 4, 7, z0 - 5 });
            barrel3 = ValierTweaks.barrel(w, x0 - 4, 8, z0 - 5, 0, OWNER);
            placed.add(new int[] { x0 - 4, 8, z0 - 5 });
            check(
                ValierTweaks.seed(barrel3, new ItemStack(Content.crystalEmber, 1)) == 1
                    && ValierTweaks.face(p3, ForgeDirection.DOWN, "EXTRACT", null, 0)
                    && ValierTweaks.face(p3, ForgeDirection.UP, "INSERT", null, 0),
                "a pipe pulls from an Ember Bore and pushes into a Barrel Controller (its barrel holds a crystal)");
            // the Barrel Controller feeds a machine: an Ember Activator asks it for crystals (Request, from Provide)
            barrel4 = ValierTweaks.barrel(w, x0 + 4, 5, z0 - 5, 0, OWNER);
            placed.add(new int[] { x0 + 4, 5, z0 - 5 });
            ValierTweaks.barrelController(w, x0 + 4, 5, z0 - 4);
            placed.add(new int[] { x0 + 4, 5, z0 - 4 });
            TileEntity p4 = ValierTweaks.pipe(w, x0 + 4, 5, z0 - 3, false, 0, OWNER);
            placed.add(new int[] { x0 + 4, 5, z0 - 3 });
            put(x0 + 4, 5, z0 - 2, Content.activator, 0);
            put(x0 + 4, 6, z0 - 2, Content.activator, 1);
            act = tile(x0 + 4, 6, z0 - 2, TileActivatorTop.class);
            check(
                ValierTweaks.seed(barrel4, new ItemStack(Content.crystalEmber, 3)) == 3
                    && ValierTweaks.face(p4, ForgeDirection.NORTH, "PROVIDE", null, 0)
                    && ValierTweaks.face(p4, ForgeDirection.SOUTH, "REQUEST", new ItemStack(Content.crystalEmber), 1),
                "an Ember Activator's pipe face requests crystals from a Barrel Controller (its barrel holds 3)");
        }

        @Override
        void step(int t) throws Exception {
            if (skip || t < 160) return;
            net.minecraft.item.Item cu = GTOreDictUnificator.get(OrePrefixes.ingot, Materials.Copper, 1)
                .getItem();
            long inCtrl = ValierTweaks.count(ctrl, cu), inBarrel1 = ValierTweaks.count(barrel1, cu);
            check(bin1.getStackInSlot(0) == null, "the pipe emptied the first Bin (" + bin1.getStackInSlot(0) + ")");
            check(
                inBarrel1 == 33,
                "32 copper ingots went through the Barrel Controller into its barrel (barrel " + inBarrel1
                    + ", controller view "
                    + inCtrl
                    + ")");
            long inBarrel = ValierTweaks.count(barrel2, Content.shardEmber);
            check(
                inBarrel == 40 && bin2.getStackInSlot(0) == null,
                "40 Ember Shards went from a Bin into a barrel (" + inBarrel + ")");
            long fromBore = ValierTweaks.count(barrel3, Content.crystalEmber);
            check(
                fromBore == 6 && bore.getStackInSlot(0) == null && bore.getStackInSlot(1) == null,
                "the Barrel Controller took the Ember Bore's 5 crystals into its barrel (" + fromBore + ")");
            long left = ValierTweaks.count(barrel4, Content.crystalEmber);
            check(
                left < 3 && act.getEmber() >= 2400,
                "the Barrel Controller fed the Ember Activator crystals, which it burnt (" + act.getEmber()
                    + " ember, "
                    + left
                    + " of 3 left in the barrel)");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.vtgrid
    static final class Grid extends EmbersStep {

        TileEmberDynamo dyn;
        TileEmberKindler kin;
        boolean skip;

        Grid() {
            super(730, 600);
        }

        @Override
        void setUp() throws Exception {
            if (!ValierTweaks.loaded()) {
                log("Valier Tweaks is not loaded: skipped");
                skip = true;
                done();
                return;
            }
            put(x0 - 3, 5, z0, Content.emberDynamo, 0);
            dyn = tile(x0 - 3, 5, z0, TileEmberDynamo.class);
            dyn.addEmber(2000, false);
            ValierTweaks.grid(w, x0 - 2, 5, z0, "grid_plug", 0, OWNER, "vm-embers");
            placed.add(new int[] { x0 - 2, 5, z0 });
            ValierTweaks.grid(w, x0 + 2, 5, z0, "grid_point", 0, OWNER, "vm-embers");
            placed.add(new int[] { x0 + 2, 5, z0 });
            put(x0 + 3, 5, z0, Content.emberKindler, 0);
            kin = tile(x0 + 3, 5, z0, TileEmberKindler.class);
        }

        @Override
        void step(int t) {
            if (skip || t < 80) return;
            check(
                dyn.euOut > 0 && dyn.getEmber() < 2000,
                "a Valier Grid Plug takes EU from the Ember Dynamo (" + dyn.euOut + " EU)");
            check(
                kin.euIn > 0 && kin.getEmber() > 0,
                "a Valier Grid Point powers the Ember Kindler (" + kin.euIn
                    + " EU, "
                    + String.format("%.1f", kin.getEmber())
                    + " ember)");
            check(kin.euIn <= dyn.euOut, "the grid makes no energy (" + dyn.euOut + " out, " + kin.euIn + " in)");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.perf
    /**
     * 64 emitter-to-receptor links firing every second, plus 160 idle machines (empty melters, bins, mixers, unfuelled
     * bores, full emitters without redstone): Valier Magic's machine loop must stay well under 1 ms a tick, and idle
     * machines must cost next to nothing.
     */
    static final class Perf extends EmbersStep {

        final List<TileReceiver> receivers = new ArrayList<>();
        long callsAt, ticksAt;
        double sumMs, maxMs;
        int samples;
        double idleCallsPerTick = -1;
        /** The worst tick's make-up: its slowest single call (ms) and machine, its calls, GC pause in it (ms). */
        double worstCallMs, worstGcMs;
        String worstCall = "";
        long worstAt; // wall clock, to line the worst tick up with a GC or safepoint log
        int worstCalls;
        /** A first window's spike over 5 ms, kept while a second window measures whether it comes back. */
        double spikeMs = -1;
        String spikeWhy = "";
        int window0 = 360;

        Perf() {
            super(733, 600);
        }

        static final double WORST_TICK_MS = 5;

        String why() {
            return String.format(
                "at %tT.%<tL: slowest call %.3f ms (%s), %d calls, GC pauses %.0f ms in that tick",
                worstAt,
                worstCallMs,
                worstCall,
                worstCalls,
                worstGcMs);
        }

        @Override
        public int timeoutTicks() {
            return 900;
        }

        @Override
        void setUp() {
            TestAreaWide.keep(w, cx - 2, cz - 2, cx + 3, cz + 3); // bursts need every chunk 32 blocks around them
                                                                  // loaded
            int bx = x0 - 8, bz = z0 - 8;
            // idle first: 32 melters, 32 bins, 32 mixers, 32 full emitters on full cells without redstone
            for (int i = 0; i < 32; i++) {
                int x = bx + (i % 16), z = bz + (i / 16);
                put(x, 4, z, Content.melter, 0);
                put(x, 5, z, Content.melter, 1);
                put(x, 4, z + 2, Content.bin, 0);
                put(x, 4, z + 4, Content.mixer, 0);
                put(x, 5, z + 4, Content.mixer, 1);
                put(x, 4, z + 6, Content.copperCell, 0);
                put(x, 5, z + 6, Content.emitter, 1);
                tile(x, 4, z + 6, TileCopperCell.class).addEmber(24000, false);
            }
        }

        int phase;

        @Override
        void step(int t) {
            TestAreaWide.keep(w, cx - 2, cz - 2, cx + 3, cz + 3); // bursts need every chunk 32 blocks around them
                                                                  // loaded
            if (phase == 0) {
                if (t == 100) { // emitters filled up and went to sleep; bins poll once a second
                    callsAt = MagicScheduler.INSTANCE.calls;
                    ticksAt = t;
                } else if (t == 300) {
                    idleCallsPerTick = (MagicScheduler.INSTANCE.calls - callsAt) / 200.0;
                    log(String.format("idle: 160 machines, %.2f machine calls a tick", idleCallsPerTick));
                    check(
                        idleCallsPerTick <= 5,
                        String.format(
                            "idle machines cost next to nothing: %.2f calls a tick for 160 machines (bins and melter tops look for dropped items once a second)",
                            idleCallsPerTick));
                    buildLinks();
                    phase = 1;
                }
                return;
            }
            MagicScheduler sch = MagicScheduler.INSTANCE;
            sch.detail = true;
            if (t <= window0) return;
            double ms = sch.lastTickNanos / 1e6;
            sumMs += ms;
            if (ms > maxMs) {
                maxMs = ms;
                worstCallMs = sch.lastWorstCallNanos / 1e6;
                worstCall = sch.lastWorstCall;
                worstCalls = sch.lastTickCalls;
                worstGcMs = sch.lastTickGcMs;
                worstAt = System.currentTimeMillis();
            }
            samples++;
            if (t < window0 + 200) return;
            if (spikeMs < 0 && maxMs >= WORST_TICK_MS && t < 700) {
                // a spike: measure 200 more ticks; our own work comes back, a pause from outside seldom does
                spikeMs = maxMs;
                spikeWhy = why();
                log(String.format("worst tick %.3f ms (%s); measuring 200 more ticks", maxMs, spikeWhy));
                window0 = t;
                sumMs = maxMs = 0;
                samples = 0;
                return;
            }
            int caught = 0;
            for (TileReceiver r : receivers) caught += r.caught;
            double avg = sumMs / samples;
            double[] cost = Cost.stats("Embers machines");
            log(
                String.format(
                    "64 links + 160 idle: %.4f ms a tick on average, %.3f ms worst over %d ticks (%s); /vmagic cost says %.4f ms (10 s); %d bursts caught",
                    avg,
                    maxMs,
                    samples,
                    why(),
                    cost[0],
                    caught));
            check(caught >= 64 * 5, "all 64 links fire (" + caught + " bursts caught)");
            check(avg < 0.5, String.format("the machine loop averages %.4f ms a tick (well under 1 ms)", avg));
            check(
                worstCallMs < WORST_TICK_MS,
                String.format("no single machine call is slow: %.3f ms at most (%s)", worstCallMs, worstCall));
            if (spikeMs >= 0) check(
                maxMs < WORST_TICK_MS,
                String.format(
                    "worst tick %.3f ms; an earlier %.3f ms spike (%s) did not come back",
                    maxMs,
                    spikeMs,
                    spikeWhy));
            else check(maxMs < WORST_TICK_MS, String.format("worst tick %.3f ms", maxMs));
            sch.detail = false;
            done();
        }

        void buildLinks() {
            int bx = x0 - 8, bz = z0 + 2;
            for (int i = 0; i < 64; i++) {
                int x = bx + (i % 16), z = bz + (i / 16) * 1;
                put(x + 16, 4, z, Content.copperCell, 0); // in the next chunk east, so links don't cross the idle rows
                put(x + 16, 5, z, Content.emitter, 1);
                put(x + 16, 6, z, Blocks.redstone_block, 0);
                tile(x + 16, 4, z, TileCopperCell.class).addEmber(24000, false);
                put(x + 16, 4, z + 6, Content.copperCell, 0);
                put(x + 16, 5, z + 6, Content.receiver, 1);
                tile(x + 16, 5, z, TileEmitter.class).setTarget(x + 16, 5, z + 6);
                receivers.add(tile(x + 16, 5, z + 6, TileReceiver.class));
            }
        }

        @Override
        public void cleanup() {
            MagicScheduler.INSTANCE.detail = false;
            super.cleanup();
            com.valier.magic.test.TestArea.fill(w, x0 + 8, 4, z0 - 8, x0 + 24, 8, z0 + 15, Blocks.air, 0);
        }
    }

    /** Wider keep-loaded for the perf step (entities need 32 blocks around them loaded). */
    static final class TestAreaWide {

        static void keep(net.minecraft.world.WorldServer w, int cx0, int cz0, int cx1, int cz1) {
            com.valier.magic.test.TestArea.keepLoaded(w, cx0, cz0, cx1, cz1);
        }
    }
}
