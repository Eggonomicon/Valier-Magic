package com.valier.magic.embers.uiv;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.confluence.TileCelestialSocketingAltar;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.ev.TileCrystalCell;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.uhv.TileUhvEdge;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketBoosts;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * The UIV age's self-tests (chunks 920 to 932, 900 to 912 of the overworld).
 * <ul>
 * <li>{@code embers.uiv.lattice} (chunk 921, 901, and 931, 911 or the Nether): the lattice pool on its own (loss, cap,
 * draw, refund, NBT, four threads at once, a perf line); then a putting node gives ember to its owner's pool and a
 * taking node far away (in the Nether when it is loaded, without generating a chunk; else 160 blocks off) wakes from
 * its sleep on the empty pool, draws it and pushes it into a Crystal Cell; neither moves more than its rate a second,
 * the pool keeps what went in less the loss, survives saving; node NBT; WAILA lines; idle nodes sleep; perf lines.</li>
 * <li>{@code embers.uiv.chrono} (chunk 924, 904): the Chrono Forge builds its edges, refuses a level-5 host and one
 * with no socket left to open, takes ember through an edge and Time Crystals through a Valier item pipe, tempers a
 * host 6 to 7 and 7 to 8 for exactly its costs (1.6^(level - 2)), and refuses a level-8 host; WAILA lines; it sleeps
 * when idle; a perf line.</li>
 * <li>{@code embers.uiv.gear} (chunk 927, 907): socket tier XII (frame listed, UIV assembler recipe, a socket raised to
 * 11 at the Celestial Socketing Altar), every augment has a UIV recipe, the UIV augments' recipes; the transcendent
 * runes (registered, stencils, the Rune Scribe's transcendent metal plate), Stillfall slows and roots (capped, not
 * twice in its cooldown) and turns aside projectiles (capped), Kindling raises the host's other effects while lit
 * (capped, however many), burns ember to stay lit and goes out; the Lattice Link fills jars from the pool; the Chrono
 * Charm cuts a target's guard for ember (capped); the Transcendent Ember Jar.</li>
 * <li>{@code embers.uiv.forged} (chunk 930, 901): the timeless trait is registered and Transcendent Sunsteel carries
 * it; a tool with it spends that much less wear (capped); its heads in a UIV assembler (when the Werkstoff is in the
 * pack).</li>
 * </ul>
 */
final class UivTests {

    private UivTests() {}

    static void register() {
        SelfTests.register("embers.uiv.lattice", Lattice::new);
        SelfTests.register("embers.uiv.chrono", Chrono::new);
        SelfTests.register("embers.uiv.gear", Gear::new);
        SelfTests.register("embers.uiv.forged", Forged::new);
    }

    static List<String> waila(TileBase te) {
        List<String> l = new ArrayList<>();
        EmbersWaila.lines(te, EmbersWaila.data(te), l, true);
        return l;
    }

    static String f(double v) {
        return TileBase.fmt(v);
    }

    static boolean near(double a, double b) {
        return Math.abs(a - b) <= 1e-6 * Math.max(1, Math.abs(b));
    }

    /** UIV assembler recipes with this output (item and damage). */
    static List<GTRecipe> recipes(Item item, int damage) {
        List<GTRecipe> l = new ArrayList<>();
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (r.mOutputs == null) continue;
            for (ItemStack o : r.mOutputs) if (o != null && o.getItem() == item && o.getItemDamage() == damage) {
                l.add(r);
                break;
            }
        }
        return l;
    }

    // ------------------------------------------------------------------------------------------------ lattice
    static final class Lattice extends UivStep {

        static final UUID OTHER = UUID.fromString("00000000-0000-4000-8000-0000000e5e4c");
        LatticeData d;
        UUID key;
        TileLatticeNode a, b, idle, unowned;
        TileCrystalCell cell;
        WorldServer bw;
        int bx, by, bz, fx, fz;
        boolean nether, rateOk = true, bRateOk = true;
        long startWindow;

        Lattice() {
            super(921, 901);
        }

        @Override
        public int timeoutTicks() {
            return 200;
        }

        @Override
        void setUp() throws Exception {
            // ---- the pool on its own: loss, cap, draw, refund, NBT
            LatticeData p = new LatticeData("test");
            UUID k = UUID.randomUUID();
            double in = p.deposit(k, 1000), keep = 1 - UivConfig.loss;
            check(
                near(in, 1000) && near(p.ember(k), 1000 * keep) && near(p.lost(), 1000 * UivConfig.loss),
                "the pool keeps " + f(p.ember(k)) + " of 1000 put in (" + Math.round(UivConfig.loss * 100) + "% lost)");
            double big = p.deposit(k, LatticeData.capacity() * 2);
            check(
                near(p.ember(k), LatticeData.capacity()) && big < LatticeData.capacity() * 2
                    && p.deposit(k, 1) == 0
                    && near(p.room(k), 0),
                "it holds " + f(LatticeData.capacity()) + " at most and takes nothing more when full");
            double out = p.draw(k, LatticeData.capacity() * 3);
            check(
                near(out, LatticeData.capacity()) && p.ember(k) == 0 && p.draw(k, 5) == 0,
                "a draw takes no more than the pool holds");
            p.deposit(k, 5000);
            p.refund(OTHER, 777);
            NBTTagCompound tag = new NBTTagCompound();
            p.writeToNBT(tag);
            LatticeData copy = new LatticeData("copy");
            copy.readFromNBT(tag);
            check(
                near(copy.ember(k), 5000 * keep) && near(copy.ember(OTHER), 777)
                    && copy.pools() == 2
                    && near(copy.lost(), p.lost()),
                "two owners' pools and the loss survive saving and loading");
            // four threads at once
            LatticeData mt = new LatticeData("threads");
            UUID tk = UUID.randomUUID();
            final int n = 20000;
            Thread[] th = new Thread[4];
            for (int i = 0; i < th.length; i++) {
                th[i] = new Thread(() -> {
                    for (int j = 0; j < n; j++) {
                        mt.deposit(tk, 1.0);
                        mt.draw(tk, 0.5);
                    }
                }, "ValierLatticeTest-" + i);
                th[i].start();
            }
            for (Thread t : th) t.join(10000);
            double want = th.length * n * (keep - 0.5);
            check(
                Math.abs(mt.ember(tk) - want) < 1e-3 && Math.abs(mt.lost() - th.length * n * UivConfig.loss) < 1e-3,
                "four threads putting in and taking out at once leave exactly " + f(mt.ember(tk))
                    + " ("
                    + f(want)
                    + ")");
            long t0 = System.nanoTime();
            for (int i = 0; i < 100000; i++) {
                mt.deposit(tk, 2);
                mt.draw(tk, 1);
            }
            double us = (System.nanoTime() - t0) / 1000.0 / 200000.0;
            check(us < 2, "PERF a lattice pool call costs " + String.format("%.3f", us) + " us");

            // ---- the server's pool, the test owner's emptied
            d = LatticeData.get();
            check(d != null && d == LatticeData.get(), "the server's lattice is kept in the overworld's saved data");
            key = LatticeData.poolKey(OWNER);
            d.set(key, 0);
            WorldServer nw = DimensionManager.getWorld(-1);
            check(
                nw == null || d == LatticeData.get(),
                "every dimension uses the overworld's pools" + (nw == null ? " (the Nether isn't loaded)" : ""));

            // node A puts in, here
            int ax = x0 - 4, az = z0;
            put(ax, 5, az, UivContent.latticeNode, 0);
            a = tile(ax, 5, az, TileLatticeNode.class);
            a.owner = OWNER;
            // node B takes out, in the Nether (a chunk already loaded, above its roof) or 160 blocks away
            Chunk nc = null;
            if (nw != null) for (Object o : nw.theChunkProviderServer.loadedChunks) if (o instanceof Chunk c) {
                int x = (c.xPosition << 4) + 8, z = (c.zPosition << 4) + 8;
                if (nw.isAirBlock(x, 200, z) && nw.isAirBlock(x, 201, z)) {
                    nc = c;
                    break;
                }
            }
            if (nc != null) {
                nether = true;
                bw = nw;
                bx = (nc.xPosition << 4) + 8;
                bz = (nc.zPosition << 4) + 8;
                by = 200;
            } else {
                bw = w;
                bx = (931 << 4) + 8;
                bz = (911 << 4) + 8;
                by = 5;
                TestArea.keepLoaded(w, 930, 910, 932, 912);
                TestArea.clear(w, bx - 2, 4, bz - 2, bx + 2, 10, bz + 2);
            }
            fx = bx >> 4;
            fz = bz >> 4;
            bw.setBlock(bx, by, bz, EvContent.crystalCell, 0, 3);
            bw.setBlock(bx, by + 1, bz, UivContent.latticeNode, 0, 3);
            cell = (TileCrystalCell) bw.getTileEntity(bx, by, bz);
            b = (TileLatticeNode) bw.getTileEntity(bx, by + 1, bz);
            b.owner = OWNER;
            b.setDrawing(true);
            check(
                a != null && b != null && cell != null && b.drawing() && !a.drawing(),
                "a putting node here and a taking node on a Crystal Cell "
                    + (nether ? "in the Nether (" + bx + ", " + by + ", " + bz + ")"
                        : Math.round(Math.hypot(bx - ax, bz - az)) + " blocks away"));
            check(
                a.acceptsEmberFrom(1) && !a.givesEmberTo(1)
                    && !b.acceptsEmberFrom(1)
                    && b.givesEmberTo(1)
                    && b.addEmber(100, false) == 0
                    && a.removeEmber(100, false) == 0,
                "a putting node only takes ember, a taking node only gives it");

            // idle nodes: one owned and empty, one with no owner
            put(x0 + 4, 5, z0 - 4, UivContent.latticeNode, 0);
            idle = tile(x0 + 4, 5, z0 - 4, TileLatticeNode.class);
            idle.owner = OTHER;
            put(x0 + 4, 5, z0 + 4, UivContent.latticeNode, 0);
            unowned = tile(x0 + 4, 5, z0 + 4, TileLatticeNode.class);
            startWindow = w.getTotalWorldTime() / 20;
        }

        @Override
        void step(int t) throws Exception {
            if (nether) TestArea.keepLoaded(bw, fx, fz, fx, fz);
            else TestArea.keepLoaded(w, fx - 1, fz - 1, fx + 1, fz + 1);
            long windows = w.getTotalWorldTime() / 20 - startWindow + 1;
            if (a.deposited > UivConfig.nodeRate * windows + 1e-6) rateOk = false;
            if (b.drawn > UivConfig.nodeRate * windows + 1e-6) bRateOk = false;
            if (t == 4) {
                check(
                    d.waiting(key, b, true) && !MagicScheduler.INSTANCE.isScheduled(bw, b) && b.drawn == 0,
                    "on an empty pool the taking node sleeps, waiting for a deposit");
                check(
                    !MagicScheduler.INSTANCE.isScheduled(w, idle) && !MagicScheduler.INSTANCE.isScheduled(w, unowned)
                        && !MagicScheduler.INSTANCE.isScheduled(w, a),
                    "idle nodes sleep: an empty one and one with no owner");
                a.addEmber(UivConfig.nodeBuffer, false); // a receptor's push, as large as it takes
            }
            if (t == 8) {
                check(
                    a.deposited > 0 && b.drawn > 0 && !d.waiting(key, b, true),
                    "the deposit woke the taking node " + (nether ? "in the Nether" : "far away")
                        + ": it drew "
                        + f(b.drawn));
                check(
                    near(d.ember(key) + b.drawn, a.deposited * (1 - UivConfig.loss)),
                    "the pool holds what went in (" + f(a.deposited) + ") less the loss, less what came out");
                a.addEmber(UivConfig.nodeBuffer, false);
            }
            if (t == 90) {
                check(
                    rateOk && bRateOk && near(a.deposited, 2 * UivConfig.nodeBuffer),
                    "neither node moved more than " + f(UivConfig.nodeRate)
                        + " a second; the putting node sent all "
                        + f(a.deposited));
                check(
                    near(d.ember(key) + b.drawn, a.deposited * (1 - UivConfig.loss)),
                    "pool " + f(d.ember(key)) + " + drawn " + f(b.drawn) + " = put in less the loss");
                check(
                    b.pushed > 0 && near(cell.getEmber(), b.pushed),
                    "the taking node pushed " + f(b.pushed) + " ember into the Crystal Cell under it");
                NBTTagCompound tag = new NBTTagCompound();
                d.writeToNBT(tag);
                LatticeData copy = new LatticeData("copy");
                copy.readFromNBT(tag);
                check(near(copy.ember(key), d.ember(key)), "the server's pool survives saving and loading");
                NBTTagCompound nt = new NBTTagCompound();
                b.writeToNBT(nt);
                TileLatticeNode nb = new TileLatticeNode();
                nb.readFromNBT(nt);
                check(nb.drawing() && OWNER.equals(nb.owner), "a node keeps its owner and direction when saved");
                boolean lines = !waila(a).isEmpty() && !waila(b).isEmpty() && !waila(unowned).isEmpty();
                check(lines, "WAILA has lines for both nodes and an unowned one: " + waila(b));
                check(
                    !MagicScheduler.INSTANCE.isScheduled(w, a) && !MagicScheduler.INSTANCE.isScheduled(w, idle)
                        && !MagicScheduler.INSTANCE.isScheduled(w, unowned),
                    "the putting node sleeps once its ember is sent; the idle ones never woke");
                // perf: a taking node's work on an empty pool (the scan and the wait)
                long t0 = System.nanoTime();
                for (int i = 0; i < 5000; i++) idle.work(MagicScheduler.INSTANCE.now());
                double us = (System.nanoTime() - t0) / 1000.0 / 5000.0;
                idle.setDrawing(true);
                t0 = System.nanoTime();
                for (int i = 0; i < 5000; i++) idle.work(MagicScheduler.INSTANCE.now());
                double ud = (System.nanoTime() - t0) / 1000.0 / 5000.0;
                MagicScheduler.INSTANCE.remove(w, idle);
                check(
                    us < 20 && ud < 50,
                    "PERF a node's work costs " + String.format("%.2f", us)
                        + " us putting, "
                        + String.format("%.2f", ud)
                        + " us taking (six neighbours)");
                done();
            }
        }

        @Override
        public void cleanup() {
            if (d != null && key != null) {
                d.set(key, 0);
                d.set(OTHER, 0);
            }
            if (bw != null) {
                if (bw.getTileEntity(bx, by, bz) instanceof IInventory inv) inv.setInventorySlotContents(0, null);
                bw.setBlock(bx, by + 1, bz, Blocks.air, 0, 3);
                bw.setBlock(bx, by, bz, Blocks.air, 0, 3);
            }
            super.cleanup();
        }
    }

    // ------------------------------------------------------------------------------------------------ chrono
    static final class Chrono extends UivStep {

        TileChronoForge forge, fresh;
        IInventory chest;
        ItemStack host;
        int stage, doneAt;
        double startE, startS;

        Chrono() {
            super(924, 904);
        }

        @Override
        public int timeoutTicks() {
            return 400 + 3 * UivConfig.chronoTime;
        }

        /** A strong host: a forged pickaxe of the best material with tool stats, else a GT hammer. */
        static ItemStack strongHost() {
            String m = UivForged.hostMaterial();
            if (m != null) {
                ItemStack t = ForgedTools.make(ToolParts.HEAD_PICKAXE, m, m, m);
                if (t != null) return t;
            }
            try {
                return TestArea.gtTool("HARDHAMMER", Materials.CosmicNeutronium);
            } catch (IllegalStateException e) {
                return null;
            }
        }

        @Override
        void setUp() throws Exception {
            int fx = x0, fz = z0;
            forge(fx, 5, fz);
            forge = tile(fx, 5, fz, TileChronoForge.class);
            boolean edges = true;
            for (int[] e : com.valier.magic.embers.block.BlockEmberBore.EDGES) {
                TileUhvEdge te = tile(fx + e[0], 5, fz + e[1], TileUhvEdge.class);
                edges &= te != null && te.centre() == forge;
            }
            check(forge != null && edges, "the Chrono Forge builds its eight edges, each reaching the centre");
            check(
                TileChronoForge.handles(6) && TileChronoForge.handles(7)
                    && !TileChronoForge.handles(5)
                    && !TileChronoForge.handles(8)
                    && near(TileChronoForge.emberCost(7) / TileChronoForge.emberCost(6), 1.6)
                    && near(TileChronoForge.emberCost(6), UivConfig.chronoEmber * Math.pow(1.6, 4)),
                "it takes levels 6 -> 7 and 7 -> 8 only; a temper from level L costs " + f(UivConfig.chronoEmber)
                    + " x 1.6^(L - 2) ember ("
                    + f(TileChronoForge.emberCost(6))
                    + ", "
                    + f(TileChronoForge.emberCost(7))
                    + ")");

            host = strongHost();
            if (host == null) {
                log("NOTE no strong host here: the tempers are not run");
                done();
                return;
            }
            int ht = SocketHosts.hostTier(host);
            host(host, 6, 6);
            check(
                ht >= 7 && SocketHosts.level(host) == 6 && SocketHosts.maxSlots(host) >= 8,
                "a host of tier " + ht
                    + " at level "
                    + SocketHosts.level(host)
                    + ", sockets raised to tier 6, room for "
                    + SocketHosts.maxSlots(host)
                    + " sockets");
            // refused: a level-5 host, and a level-6 host with no socket left to open
            ItemStack five = host(strongHost(), 5, 6);
            SocketHosts.addHeat(five, SocketHosts.heatToTemper(5));
            forge.setInventorySlotContents(TileChronoForge.HOST, five);
            String s5 = forge.state();
            ItemStack capped = host(strongHost(), 6, 4);
            SocketHosts.addHeat(capped, SocketHosts.heatToTemper(SocketHosts.level(capped)));
            forge.setInventorySlotContents(TileChronoForge.HOST, capped);
            String sc = forge.state();
            forge.setInventorySlotContents(TileChronoForge.HOST, null);
            check(
                "level".equals(s5) && ("cap".equals(sc) || SocketHosts.level(capped) < 6),
                "it refuses a level-5 host (" + s5 + ") and one with no socket left to open (" + sc + ")");

            SocketHosts.addHeat(host, SocketHosts.heatToTemper(6));
            forge.setInventorySlotContents(TileChronoForge.HOST, host.copy());
            check("crystals".equals(forge.state()), "without a Time Crystal it waits (" + forge.state() + ")");
            // a Time Crystal through a Valier item pipe from a chest above the centre
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, fx, 6, fz, false, 0, OWNER);
                placed.add(new int[] { fx, 6, fz });
                put(fx, 7, fz, Blocks.chest, 0);
                chest = (IInventory) w.getTileEntity(fx, 7, fz);
                chest.setInventorySlotContents(0, new ItemStack(UivContent.timeCrystal, 1));
                check(
                    ValierTweaks.face(pipe, ForgeDirection.UP, "EXTRACT", null, 0)
                        && ValierTweaks.face(pipe, ForgeDirection.DOWN, "INSERT", null, 0),
                    "a Valier item pipe joins a chest (Pull) and the forge (Push)");
            } else {
                log("NOTE Valier Tweaks isn't loaded: the pipe into the forge is not tested");
                forge.setInventorySlotContents(TileChronoForge.CATALYST, new ItemStack(UivContent.timeCrystal, 1));
            }
            // ember through an edge, starlight pushed in
            TileUhvEdge edge = tile(fx + 1, 5, fz, TileUhvEdge.class);
            double viaEdge = edge.addEmber(TileChronoForge.emberCost(6), false);
            forge.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(TileChronoForge.starlightCost(6), false);
            check(
                near(viaEdge, TileChronoForge.emberCost(6)) && near(forge.getEmber(), TileChronoForge.emberCost(6)),
                "ember put into an edge reaches the forge (" + f(viaEdge) + ")");
            startE = forge.burntEmber;
            startS = forge.burntStarlight;

            // perf: what WAILA and the work loop ask
            long t0 = System.nanoTime();
            for (int i = 0; i < 20000; i++) {
                forge.state();
                forge.job();
            }
            double us = (System.nanoTime() - t0) / 1000.0 / 20000.0;
            check(us < 20, "PERF the forge's state and job cost " + String.format("%.2f", us) + " us");

            put(x0 - 5, 5, z0 + 5, UivContent.chronoForge, 0);
            BlockChronoForge.placeEdges(w, x0 - 5, 5, z0 + 5);
            for (int[] e : com.valier.magic.embers.block.BlockEmberBore.EDGES)
                placed.add(new int[] { x0 - 5 + e[0], 5, z0 + 5 + e[1] });
            fresh = tile(x0 - 5, 5, z0 + 5, TileChronoForge.class);
        }

        @Override
        void step(int t) throws Exception {
            if (stage == 0 && forge.tempered == 1) {
                stage = 1;
                ItemStack out = forge.getStackInSlot(TileChronoForge.OUT);
                check(
                    out != null && SocketHosts.level(out) == 7 && forge.getStackInSlot(TileChronoForge.HOST) == null,
                    "the forge tempered the host to level " + (out == null ? -1 : SocketHosts.level(out)));
                check(
                    near(forge.burntEmber - startE, TileChronoForge.emberCost(6))
                        && near(forge.burntStarlight - startS, TileChronoForge.starlightCost(6)),
                    "for exactly " + f(forge.burntEmber - startE)
                        + " ember and "
                        + f(forge.burntStarlight - startS)
                        + " starlight");
                if (chest != null) check(
                    chest.getStackInSlot(0) == null && forge.getStackInSlot(TileChronoForge.CATALYST) == null,
                    "the Valier pipe brought the Time Crystal, and the temper used it");
                // 7 -> 8: two crystals, the dearer costs
                forge.setInventorySlotContents(TileChronoForge.OUT, null);
                SocketHosts.addHeat(out, SocketHosts.heatToTemper(7));
                forge.setInventorySlotContents(TileChronoForge.HOST, out);
                forge.setInventorySlotContents(TileChronoForge.CATALYST, new ItemStack(UivContent.timeCrystal, 2));
                forge.addEmber(TileChronoForge.emberCost(7), false);
                forge.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .addStarlight(TileChronoForge.starlightCost(7), false);
                startE = forge.burntEmber;
                startS = forge.burntStarlight;
            }
            if (stage == 1 && forge.tempered == 2) {
                stage = 2;
                ItemStack out = forge.getStackInSlot(TileChronoForge.OUT);
                check(
                    out != null && SocketHosts.level(out) == 8
                        && near(forge.burntEmber - startE, TileChronoForge.emberCost(7))
                        && near(forge.burntStarlight - startS, TileChronoForge.starlightCost(7))
                        && forge.getStackInSlot(TileChronoForge.CATALYST) == null,
                    "then to level " + (out == null ? -1 : SocketHosts.level(out))
                        + " for "
                        + f(forge.burntEmber - startE)
                        + " ember, "
                        + f(forge.burntStarlight - startS)
                        + " starlight and two Time Crystals");
                // a level-8 host is refused: the cap is 8 sockets
                forge.setInventorySlotContents(TileChronoForge.OUT, null);
                SocketHosts.addHeat(out, SocketHosts.heatToTemper(8));
                forge.setInventorySlotContents(TileChronoForge.HOST, out);
                forge.setInventorySlotContents(TileChronoForge.CATALYST, new ItemStack(UivContent.timeCrystal, 4));
                forge.addEmber(TileChronoForge.emberCost(7), false);
                check(
                    "level".equals(forge.state()) && !SocketHosts.canTemper(out) && forge.job() == null,
                    "a level-8 host is refused (" + forge.state() + "): never past the 8-socket cap");
                doneAt = t + 30; // past its working light (15 ticks), whose end is one more call
                return;
            }
            if (stage == 2 && t >= doneAt) {
                ItemStack in = forge.getStackInSlot(TileChronoForge.HOST);
                check(
                    forge.tempered == 2 && forge.getStackInSlot(TileChronoForge.OUT) == null
                        && in != null
                        && SocketHosts.level(in) == 8,
                    "and stays at level 8");
                TileUhvEdge edge = tile(x0 - 1, 5, z0 - 1, TileUhvEdge.class);
                check(
                    !waila(forge).isEmpty() && edge != null && !waila(edge).isEmpty() && !waila(fresh).isEmpty(),
                    "WAILA has lines for the forge, its edge and an empty forge: " + waila(forge));
                check(
                    !MagicScheduler.INSTANCE.isScheduled(w, forge) && !MagicScheduler.INSTANCE.isScheduled(w, fresh),
                    "idle forges sleep (one refusing its host, one empty)");
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ gear
    static final class Gear extends UivStep {

        FakePlayer p;
        TileCelestialSocketingAltar altar;
        TileRuneScribe scribe;
        boolean scribeTest;
        UUID pkey;
        LatticeData d;

        Gear() {
            super(927, 907);
        }

        @Override
        public int timeoutTicks() {
            return 200;
        }

        EntityZombie zombie(double x, double y, double z) {
            EntityZombie e = new EntityZombie(w);
            e.setPosition(x, y, z);
            w.spawnEntityInWorld(e);
            return e;
        }

        /** The power of a type in the host's effects now (boosted or not), or -1. */
        static double powerOf(ItemStack host, SocketType t) {
            for (SocketHosts.Active a : SocketHosts.effects(host)) if (a.type == t) return a.power;
            return -1;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersUiv");
            p.inventory.clearInventory(null, -1);
            p.setPositionAndRotation(x0 + 0.5, 5, z0 + 0.5, 0, 0);
            int t11 = UivContent.TIER;
            double power = SocketPower.power(t11, 1, 4); // a UIV socketable in a tier-4 host

            // ---- socket tier XII: the frame, its recipe, raising a socket at the Celestial Socketing Altar
            List<GTRecipe> frame = recipes(Content.socketFrame, t11);
            check(
                ItemSocketFrame.CRAFTED.contains(t11) && !frame.isEmpty() && frame.get(0).mEUt >= UivRecipes.UIV,
                "the tier-11 Socket Frame is listed and made in a UIV assembler (" + frame.size() + " recipe)");
            put(x0 - 6, 5, z0 - 6, ConfluenceTier.celestialAltar, 0);
            altar = tile(x0 - 6, 5, z0 - 6, TileCelestialSocketingAltar.class);
            altar.setInventorySlotContents(TileSocketingTable.HOST, host(new ItemStack(Items.diamond_pickaxe), 2, 0));
            altar.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, t11));
            altar.addEmber(TileSocketingTable.emberCost(t11) * 2, false);
            altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(TileSocketingTable.starlightCost(t11) * 2, false);
            altar.wake();

            // ---- every augment raised to UIV, and the UIV augments made at UIV
            int augs = 0, withRecipe = 0;
            for (SocketType ty : SocketTypes.all()) {
                if (!(ty.item instanceof ItemAugment ia) || ia.firstTier >= t11) continue;
                augs++;
                if (!recipes(ty.item, t11).isEmpty()) withRecipe++;
                else log("  no UIV assembler recipe for " + ty.id);
            }
            check(
                augs >= 10 && withRecipe == augs && ItemAugment.CRAFTED_TIERS >= t11 + 1,
                "every augment (" + augs + ") has a UIV assembler recipe, 10 to 11");
            check(
                !recipes(UivContent.latticeLink, t11).isEmpty() && !recipes(UivContent.chronoCharm, t11).isEmpty()
                    && !recipes(Item.getItemFromBlock(UivContent.chronoForge), 0).isEmpty()
                    && !recipes(Item.getItemFromBlock(UivContent.latticeNode), 0).isEmpty()
                    && !recipes(UivContent.timeCrystal, 0).isEmpty()
                    && !recipes(UivContent.transcendentJar, 0).isEmpty(),
                "the UIV augments, the Chrono Forge, Lattice Node, Time Crystal and Transcendent Jar have UIV recipes ("
                    + UivRecipes.added
                    + " in all)");

            // ---- transcendent runes
            SocketType still = UivContent.stillfallType, kind = UivContent.kindlingType;
            check(
                SocketTypes.get("embers.rune_stillfall") == still && still.kind == SocketKind.RUNE
                    && SocketTypes.get("embers.rune_kindling") == kind
                    && kind.kind == SocketKind.RUNE
                    && ItemRune.maxTier >= t11
                    && Integer.valueOf(t11)
                        .equals(TileRuneScribe.PLATES.get("plateTranscendentMetal")),
                "the Runes of Stillfall and Kindling are registered; transcendent metal makes tier-11 runes");
            ItemStack r11 = ItemRuneStencil
                .runeOf(new ItemStack(Content.runeStencil, 1, UivContent.stencilStillfall), t11);
            check(
                r11 != null && r11.getItem() == UivContent.runeStillfall && r11.getItemDamage() == t11,
                "the Stillfall stencil cuts a UIV rune");
            ItemStack plates = GTOreDictUnificator.get(OrePrefixes.plate, Materials.TranscendentMetal, 2);
            scribeTest = plates != null && TileRuneScribe.tierOf(plates) == t11;
            put(x0 + 6, 5, z0 - 6, Content.runeScribe, 0);
            scribe = tile(x0 + 6, 5, z0 - 6, TileRuneScribe.class);
            if (scribeTest) {
                scribe.addEmber(TileRuneScribe.emberCost(t11), false);
                scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .addStarlight(TileRuneScribe.starlightCost(t11), false);
                scribe.setInventorySlotContents(TileRuneScribe.PLATE, plates);
                scribe.setInventorySlotContents(
                    TileRuneScribe.STENCIL,
                    new ItemStack(Content.runeStencil, 1, UivContent.stencilKindling));
                scribe.wake();
            } else log("NOTE no GT transcendent metal plate here: the Rune Scribe's tier-11 cut is not run");

            // Stillfall: slowed (capped), rooted once in its cooldown, not players; projectiles turned aside (capped)
            ItemStack sword = host(new ItemStack(Items.diamond_sword), 1, t11);
            EntityZombie z1 = zombie(x0 + 0.5, 5, z0 + 3.5), z2 = zombie(x0 + 2.5, 5, z0 + 3.5);
            int rooted = UivContent.STILLFALL.rooted;
            float d1 = UivContent.STILLFALL.attack(p, sword, z1, 10f, power);
            PotionEffect e1 = z1.getActivePotionEffect(Potion.moveSlowdown);
            float d2 = UivContent.STILLFALL.attack(p, sword, z2, 10f, power);
            PotionEffect e2 = z2.getActivePotionEffect(Potion.moveSlowdown);
            int lv = UivEffects.Stillfall.level(power);
            check(
                d1 == 10f && d2 == 10f
                    && e1 != null
                    && e1.getAmplifier() == 5
                    && e2 != null
                    && e2.getAmplifier() == lv
                    && lv <= UivConfig.stillfallMaxLevel
                    && e2.getDuration() <= UivConfig.stillfallTicks
                    && UivContent.STILLFALL.rooted - rooted == 1,
                "Stillfall roots the first target (Slowness VI) and slows the next (Slowness " + (lv + 1)
                    + ", at most "
                    + (UivConfig.stillfallMaxLevel + 1)
                    + "), one root in its cooldown");
            EntityArrow arrow = new EntityArrow(w);
            float shot = UivContent.STILLFALL.defend(p, sword, DamageSource.causeArrowDamage(arrow, z1), 10f, power);
            float melee = UivContent.STILLFALL.defend(p, sword, DamageSource.causeMobDamage(z1), 10f, power);
            check(
                Math.abs(shot - 10 * (1 - UivEffects.Stillfall.deflect(power))) < 1e-3 && shot < 10f
                    && UivEffects.Stillfall.deflect(power) <= UivConfig.stillfallProjectileCap + 1e-9
                    && melee == 10f,
                "worn, it turns aside " + Math.round(UivEffects.Stillfall.deflect(power) * 100)
                    + "% of an arrow (at most "
                    + Math.round(UivConfig.stillfallProjectileCap * 100)
                    + "%), not of a blow");
            z1.setDead();
            z2.setDead();

            // Kindling: the others' power raised while lit (capped, however many), ember burnt, then it goes out
            SocketType haste = SocketTypes.get("embers.rune_haste");
            ItemStack pick = host(new ItemStack(Items.diamond_pickaxe), 3, t11);
            boolean in = SocketHosts.insert(pick, haste.stack(t11, 1, 0))
                && SocketHosts.insert(pick, kind.stack(t11, 1, 0));
            double base = powerOf(pick, haste), kp = powerOf(pick, kind);
            p.inventory.mainInventory[5] = ((ItemTranscendentJar) UivContent.transcendentJar).filled(10_000);
            UivContent.KINDLING.tick(p, pick, false, kp);
            double lit = powerOf(pick, haste), bonus = UivEffects.Kindling.bonus(kp);
            double jar = ((ItemTranscendentJar) UivContent.transcendentJar).getEmber(p.inventory.mainInventory[5]);
            check(
                in && base > 0
                    && UivEffects.Kindling.heat(pick) == UivConfig.kindlingSeconds
                    && Math.abs(lit - base * (1 + bonus)) < 1e-6
                    && bonus <= UivConfig.kindlingCap + 1e-9
                    && near(powerOf(pick, kind), kp)
                    && near(jar, 10_000 - UivConfig.kindlingEmber),
                "Kindling, lit for " + f(UivConfig.kindlingEmber)
                    + " ember, raises the Rune of Haste's power "
                    + f(base)
                    + " -> "
                    + f(lit)
                    + " (+"
                    + Math.round(bonus * 100)
                    + "%, at most +"
                    + Math.round(UivConfig.kindlingCap * 100)
                    + "%), not its own");
            p.inventory.mainInventory[5] = null;
            for (int i = 0; i < UivConfig.kindlingSeconds; i++) UivContent.KINDLING.tick(p, pick, false, kp);
            check(
                UivEffects.Kindling.heat(pick) == 0 && near(powerOf(pick, haste), base),
                "out of ember it goes out after " + UivConfig.kindlingSeconds + " seconds, and the boost with it");
            ItemStack two = host(new ItemStack(Items.diamond_pickaxe), 3, t11);
            SocketHosts.insert(two, haste.stack(t11, 1, 0));
            SocketHosts.insert(two, kind.stack(t11, 5, 99999));
            SocketHosts.insert(two, kind.stack(t11, 5, 99999));
            double base2 = -1;
            for (SocketHosts.Active a : SocketHosts.effects(two)) if (a.type == haste) base2 = a.power;
            p.inventory.mainInventory[5] = ((ItemTranscendentJar) UivContent.transcendentJar).filled(10_000);
            UivContent.KINDLING.tick(p, two, false, powerOf(two, kind));
            check(
                base2 > 0 && Math.abs(powerOf(two, haste) - base2 * SocketBoosts.maxFactor) < 1e-6,
                "two strong Runes of Kindling raise it x" + String.format("%.2f", powerOf(two, haste) / base2)
                    + ", no more (the cap)");

            // Lattice Link: the pool into the player's jars
            d = LatticeData.get();
            pkey = LatticeData.poolKey(p.getUniqueID());
            d.set(pkey, 50_000);
            p.inventory.mainInventory[5] = ((ItemTranscendentJar) UivContent.transcendentJar).filled(0);
            double moved = UivContent.LINK.pull(p, power);
            double rate = UivEffects.LatticeLink.rate(power);
            check(
                near(moved, Math.min(rate, 50_000)) && near(d.ember(pkey), 50_000 - moved)
                    && near(
                        ((ItemTranscendentJar) UivContent.transcendentJar).getEmber(p.inventory.mainInventory[5]),
                        moved)
                    && rate <= UivConfig.linkRate + 1e-9,
                "the Lattice Link moves " + f(moved)
                    + " ember a second from the lattice into a jar (at most "
                    + f(UivConfig.linkRate)
                    + ")");

            // Chrono Charm: the target's guard cut, for ember
            EntityZombie z3 = zombie(x0 - 2.5, 5, z0 + 3.5);
            z3.hurtResistantTime = z3.maxHurtResistantTime;
            double before = ((ItemTranscendentJar) UivContent.transcendentJar).getEmber(p.inventory.mainInventory[5]);
            UivContent.CHARM.attack(p, sword, z3, 10f, power);
            int cut = UivEffects.ChronoCharm.cut(power), guard = z3.hurtResistantTime;
            double after = ((ItemTranscendentJar) UivContent.transcendentJar).getEmber(p.inventory.mainInventory[5]);
            p.inventory.mainInventory[5] = null;
            z3.hurtResistantTime = z3.maxHurtResistantTime;
            UivContent.CHARM.attack(p, sword, z3, 10f, power);
            check(
                cut > 0 && cut <= UivConfig.charmMaxCut
                    && guard == z3.maxHurtResistantTime - cut
                    && near(before - after, UivConfig.charmEmber)
                    && z3.hurtResistantTime == z3.maxHurtResistantTime,
                "the Chrono Charm cuts a target's guard by " + cut
                    + " ticks (at most "
                    + UivConfig.charmMaxCut
                    + ") for "
                    + f(UivConfig.charmEmber)
                    + " ember, and does nothing without it");
            z3.setDead();

            // the Transcendent Ember Jar
            ItemTranscendentJar tj = (ItemTranscendentJar) UivContent.transcendentJar;
            ItemStack j = tj.filled(0);
            double put = tj.addEmber(j, UivConfig.jarCapacity * 2, false), took = tj.removeEmber(j, 1000, false);
            check(
                near(put, UivConfig.jarCapacity) && near(took, 1000)
                    && near(tj.getEmber(j), UivConfig.jarCapacity - 1000),
                "the Transcendent Ember Jar holds " + f(UivConfig.jarCapacity) + " ember");
        }

        @Override
        void step(int t) {
            if (t != 60) return;
            ItemStack out = altar.getStackInSlot(TileSocketingTable.OUT);
            check(
                altar.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == UivContent.TIER,
                "the Celestial Socketing Altar raised a socket to tier 11 (socket tier XII) with the frame");
            if (scribeTest) {
                ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
                check(
                    rune != null && rune.getItem() == UivContent.runeKindling
                        && rune.getItemDamage() == UivContent.TIER,
                    "the Rune Scribe cut a UIV Rune of Kindling from transcendent metal");
            }
            check(!waila(altar).isEmpty() && !waila(scribe).isEmpty(), "WAILA has lines for the altar and the scribe");
            p.inventory.clearInventory(null, -1);
            done();
        }

        @Override
        public void cleanup() {
            if (d != null && pkey != null) d.set(pkey, 0);
            if (p != null) p.inventory.clearInventory(null, -1);
            super.cleanup();
        }
    }

    // ------------------------------------------------------------------------------------------------ forged
    static final class Forged extends UivStep {

        Forged() {
            super(930, 901);
        }

        @Override
        public int timeoutTicks() {
            return 60;
        }

        @Override
        void setUp() throws Exception {
            boolean listed = false;
            for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(UivForged.TRANSCENDENT))
                listed |= UivForged.TRAIT_TIMELESS.equals(mt.id) && mt.level == UivConfig.timelessLevel;
            check(
                ToolTraits.effect(UivForged.TRAIT_TIMELESS) == UivForged.TIMELESS && listed,
                "the timeless trait is registered, and Transcendent Sunsteel parts carry it (level "
                    + UivConfig.timelessLevel
                    + ")");
            // a tool with the trait: of Transcendent Sunsteel, else a plain one with it etched on its head
            ItemStack tool;
            String m;
            if (ForgedMaterials.known(UivForged.TRANSCENDENT)) {
                m = UivForged.TRANSCENDENT;
                tool = ForgedTools.make(ToolParts.HEAD_PICKAXE, m, m, m);
            } else {
                m = ForgedMaterials.known("Titanium") ? "Titanium" : "Steel";
                log(
                    "NOTE Transcendent Sunsteel (Sorcery's Werkstoff) isn't in this pack: timeless is etched on a " + m
                        + " head");
                ItemStack head = ToolTraits
                    .with(ToolParts.make(ToolParts.HEAD_PICKAXE, m), UivForged.TRAIT_TIMELESS, UivConfig.timelessLevel);
                tool = ForgedTools
                    .assemble(head, ToolParts.make(ToolParts.BINDING, m), ToolParts.make(ToolParts.HANDLE, m));
            }
            ToolStats st = tool == null ? null : ForgedTools.stats(tool);
            Double tp = st == null ? null : st.traits.get(UivForged.TRAIT_TIMELESS);
            check(
                tp != null,
                "a " + ForgedMaterials.displayName(m)
                    + " pickaxe with the timeless trait: "
                    + (st == null ? "-" : st.traits));
            if (tp == null) {
                done();
                return;
            }
            double share = UivEffects.Timeless.share(tp);
            int uses = Math.min(200, ForgedTools.maxUses(tool) / 4);
            for (int i = 0; i < uses; i++) ForgedTools.use(tool, 1, null);
            int spent = ForgedTools.damage(tool);
            // 1.7: other wear savers (a Hardened metal trait) multiply what timeless leaves
            double all = ForgedTools.wearSaved(tool), other = 1 - (1 - all) / (1 - share);
            int expect = uses - (int) Math.floor(uses * all + 1e-9);
            check(
                share > 0 && share <= UivConfig.timelessCap + 1e-9
                    && Math.abs(spent - expect) <= 1
                    && near(1 - (1 - share) * (1 - other), all),
                "it spends " + spent
                    + " of "
                    + uses
                    + " uses (saves "
                    + Math.round(share * 100)
                    + "%, at most "
                    + Math.round(UivConfig.timelessCap * 100)
                    + "%)");
            ItemStack plain = ForgedTools.make(ToolParts.HEAD_PICKAXE, "Steel", "Steel", "Steel");
            if (plain != null) {
                for (int i = 0; i < 20; i++) ForgedTools.use(plain, 1, null);
                check(ForgedTools.damage(plain) == 20, "a tool without it wears as before (20 of 20)");
            }
            List<String> tip = new ArrayList<>();
            UivForged.TIMELESS.tooltip(tool, tp, tip);
            check(!tip.isEmpty(), "the trait's tooltip: " + (tip.isEmpty() ? "-" : tip.get(0)));
            if (ForgedMaterials.known(UivForged.TRANSCENDENT)
                && !net.minecraftforge.oredict.OreDictionary.getOres("plateTranscendentSunsteel")
                    .isEmpty()) {
                int heads = 0;
                for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) for (GTRecipe r : recipes(ToolParts.item, k))
                    if (r.mOutputs[0].hasTagCompound() && UivForged.TRANSCENDENT.equals(
                        r.mOutputs[0].getTagCompound()
                            .getString(ToolParts.MATERIAL)))
                        heads++;
                check(heads == 4, "Transcendent Sunsteel heads in a UIV assembler (" + heads + " of 4)");
            } else log("NOTE no Transcendent Sunsteel plates here: its heads are not tested");
            done();
        }
    }
}
