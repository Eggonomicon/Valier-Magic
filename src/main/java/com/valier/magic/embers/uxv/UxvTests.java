package com.valier.magic.embers.uxv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.bridge.TileEmberPrism;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.embers.tile.TileReceiver;
import com.valier.magic.embers.uhv.TileEmberSingularity;
import com.valier.magic.embers.uhv.UhvConfig;
import com.valier.magic.embers.uhv.UhvContent;
import com.valier.magic.energy.ember.IEmberItem;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.test.SelfTests;

import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * The UXV age's self-tests (chunks x 960..976, z 900..916).
 * <ul>
 * <li>{@code embers.uxv.forge} (chunk 962, 904): the Eternal Forge builds its edges, holds the Eternal Store (256
 * billion ember, 256 Singularities), keeps it through NBT and in its item, caps what goes in and out each second, makes
 * exactly {@code forgeOutput} a tick while it sleeps (worked out from the clock) up to its capacity, takes ember from a
 * receptor on an edge and a relay-sized packet, gives it to an emitter, pushes into a Singularity under it (counted
 * once) and a Crystal Cell beside it at no more than {@code forgePush} a tick, fills a Mantle Jar a Valier item pipe
 * brings it and lets pipes take only full ones; perf lines for the store, edge and neighbour scan; WAILA; idle forges
 * sleep.</li>
 * <li>{@code embers.uxv.hearth} (chunk 965, 904): the Stellar Hearth builds its edges; with both energies for exactly
 * two amps it sends two amps of UXV, one a tick, into a GregTech UXV hull on its top, never more EU than the Ember
 * Dynamo and the Starlight Generator would make from what it burnt, then stops and sleeps; ember only or starlight only
 * sends nothing; its edges take ember and an Ember Prism's starlight; WAILA; a perf line for its scan; breaking an
 * edge breaks it.</li>
 * <li>{@code embers.uxv.armour}, {@code embers.uxv.gear}, {@code embers.uxv.forged}: see {@link UxvGearTests}.</li>
 * </ul>
 */
final class UxvTests {

    private UxvTests() {}

    static void register() {
        SelfTests.register("embers.uxv.forge", Forge::new);
        SelfTests.register("embers.uxv.hearth", Hearth::new);
        SelfTests.register("embers.uxv.armour", UxvGearTests.Armour::new);
        SelfTests.register("embers.uxv.gear", UxvGearTests.Gear::new);
        SelfTests.register("embers.uxv.forged", UxvGearTests.Forged::new);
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

    static boolean asleep(net.minecraft.world.World w, TileBase te) {
        return te != null && !MagicScheduler.INSTANCE.isScheduled(w, te);
    }

    /** Assembler recipes with this output (item and damage; any damage for -1). */
    static List<GTRecipe> recipes(Item item, int damage) {
        List<GTRecipe> l = new ArrayList<>();
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (r.mOutputs == null) continue;
            for (ItemStack o : r.mOutputs)
                if (o != null && o.getItem() == item && (damage < 0 || o.getItemDamage() == damage)) {
                    l.add(r);
                    break;
                }
        }
        return l;
    }

    // ------------------------------------------------------------------------------------------------ forge
    static final class Forge extends UxvStep {

        TileEternalForge a, fresh, capped, pusher;
        TileEmberSingularity under;
        TileEntity cell;
        TileReceiver receptor;
        TileEmitter emitter;
        IInventory chest;
        double receptorStart, freshStart;
        long freshTick, startTick;
        int ax, az;

        Forge() {
            super(962, 904);
        }

        @Override
        public int timeoutTicks() {
            return 400;
        }

        @Override
        void setUp() throws Exception {
            startTick = w.getTotalWorldTime();
            // ---- forge A: edges, the Eternal Store, the per-second cap, NBT and its item
            ax = x0 - 5;
            az = z0 - 5;
            multiblock(ax, 5, az, UxvContent.forge);
            a = tile(ax, 5, az, TileEternalForge.class);
            boolean edges = a != null;
            for (int[] e : com.valier.magic.embers.block.BlockEmberBore.EDGES) {
                TileUxvEdge te = tile(ax + e[0], 5, az + e[1], TileUxvEdge.class);
                edges &= te != null && te.centre() == a;
            }
            check(edges, "the Eternal Forge builds its eight edges, each reaching the centre");
            check(
                near(a.getEmberCapacity(), UxvConfig.storeCapacity)
                    && a.getEmberCapacity() >= 256 * UhvConfig.singularityCapacity - 1,
                "the Eternal Store holds " + f(a.getEmberCapacity())
                    + " ember, "
                    + Math.round(a.getEmberCapacity() / UhvConfig.singularityCapacity)
                    + " Ember Singularities' worth");
            a.setEmber(2e11);
            double in = a.addEmber(1e12, false), out = a.removeEmber(1e12, false), again = a.addEmber(1e12, false);
            check(
                near(a.getEmber(), 2e11) && near(in, UxvConfig.storeRate)
                    && near(out, UxvConfig.storeRate)
                    && again == 0,
                "it stores 200,000,000,000 and takes and gives " + f(UxvConfig.storeRate)
                    + " a second each way, no more ("
                    + f(in)
                    + " in, "
                    + f(out)
                    + " out, then "
                    + f(again)
                    + ")");
            NBTTagCompound tag = new NBTTagCompound();
            a.writeToNBT(tag);
            TileEternalForge copy = new TileEternalForge();
            copy.readFromNBT(tag);
            NBTTagCompound kept = a.keep();
            check(
                near(copy.getEmber(), 2e11) && kept != null && near(kept.getDouble("Ember"), 2e11),
                "and keeps it through saving and in its item when broken");

            // perf: store calls (each works out what it made first), the same through an edge, the neighbour scan
            TileUxvEdge north = tile(ax, 5, az - 1, TileUxvEdge.class);
            long t0 = System.nanoTime();
            for (int i = 0; i < 100000; i++) {
                a.addEmber(1, true);
                a.removeEmber(1, true);
            }
            double us = (System.nanoTime() - t0) / 1000.0 / 200000.0;
            t0 = System.nanoTime();
            for (int i = 0; i < 100000; i++) north.addEmber(1, true);
            double ue = (System.nanoTime() - t0) / 1000.0 / 100000.0;
            t0 = System.nanoTime();
            for (int i = 0; i < 2000; i++) {
                a.neighborChanged();
                a.stores();
            }
            double un = (System.nanoTime() - t0) / 1000.0 / 2000.0;
            check(
                us < 2 && ue < 5 && un < 100,
                "PERF an Eternal Store ember call costs " + String.format("%.3f", us)
                    + " us, through an edge "
                    + String.format("%.3f", ue)
                    + " us, its neighbour scan "
                    + String.format("%.2f", un)
                    + " us");

            // a receptor on the north edge, an emitter on the south edge
            put(ax, 6, az - 1, Content.receiver, 1);
            receptor = tile(ax, 6, az - 1, TileReceiver.class);
            receptor.addEmber(1000, false);
            receptorStart = receptor.getEmber();
            put(ax, 6, az + 1, Content.emitter, 1);
            emitter = tile(ax, 6, az + 1, TileEmitter.class);

            // ---- a fresh forge alone: it makes ember while it sleeps
            multiblock(x0 + 5, 5, z0 - 5, UxvContent.forge);
            fresh = tile(x0 + 5, 5, z0 - 5, TileEternalForge.class);
            freshStart = fresh.getEmber();
            freshTick = w.getTotalWorldTime();

            // ---- a forge five ticks short of full: it stops at its capacity
            multiblock(x0 + 5, 5, z0 + 1, UxvContent.forge);
            capped = tile(x0 + 5, 5, z0 + 1, TileEternalForge.class);
            capped.setEmber(UxvConfig.storeCapacity - 5 * UxvConfig.forgeOutput);

            // ---- a forge on a Singularity with a Crystal Cell beside it, a Valier pipe bringing a Mantle Jar
            int px = x0 - 4, pz = z0 + 4;
            multiblock(px, 5, pz, UhvContent.singularity);
            under = tile(px, 5, pz, TileEmberSingularity.class);
            multiblock(px, 6, pz, UxvContent.forge);
            pusher = tile(px, 6, pz, TileEternalForge.class);
            put(px + 2, 6, pz, EvContent.crystalCell, 0);
            cell = w.getTileEntity(px + 2, 6, pz);
            pusher.setEmber(1e10);
            check(
                pusher.stores()
                    .size() == 2,
                "it sees the Singularity under it once and the Crystal Cell beside it: " + pusher.stores()
                    .size() + " stores");
            ItemStack jar = new ItemStack(Content.emberJar);
            check(
                pusher.isItemValidForSlot(0, jar) && !pusher.canExtractItem(0, jar, 1)
                    && !pusher.isItemValidForSlot(0, new ItemStack(Blocks.stone)),
                "an empty Mantle Jar goes into its slots, and no pipe may take it out empty");
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, px, 7, pz, false, 0, OWNER);
                placed.add(new int[] { px, 7, pz });
                put(px, 8, pz, Blocks.chest, 0);
                chest = (IInventory) w.getTileEntity(px, 8, pz);
                chest.setInventorySlotContents(0, jar);
                check(
                    ValierTweaks.face(pipe, ForgeDirection.UP, "EXTRACT", null, 0)
                        && ValierTweaks.face(pipe, ForgeDirection.DOWN, "INSERT", null, 0),
                    "a Valier item pipe joins a chest (Pull) and the forge (Push)");
            } else {
                log("NOTE Valier Tweaks isn't loaded: the pipe into the forge is not tested");
                pusher.setInventorySlotContents(0, jar);
            }
        }

        @Override
        void step(int t) throws Exception {
            if (t == 30) {
                // a relay-sized packet (UXV: 40 x 4^11) on an edge, in a new second (A took its fill in setUp's)
                double burst = 40 * Math.pow(4, 11);
                double got = tile(ax - 1, 5, az, TileUxvEdge.class).receivePacket(burst);
                check(near(got, burst), "a UXV relay burst of " + f(got) + " ember lands on an edge");
            }
            if (t == 40) {
                long dt = w.getTotalWorldTime() - freshTick;
                double made = fresh.getEmber() - freshStart;
                check(
                    near(made, dt * UxvConfig.forgeOutput) && made > 0,
                    "with no fuel, the forge made exactly " + f(
                        UxvConfig.forgeOutput) + " ember a tick: " + f(made) + " in " + dt + " ticks");
                check(
                    near(capped.getEmber(), UxvConfig.storeCapacity) && near(capped.made, 5 * UxvConfig.forgeOutput),
                    "and stops at its capacity (" + f(capped.made) + " made by the one five ticks short)");
                long ticks = w.getTotalWorldTime() - startTick + 1;
                double inCell = ((IEmberStorage) cell).getEmber();
                check(
                    inCell > 0 && under.getEmber() > 0 && pusher.pushed <= UxvConfig.forgePush * ticks + 1e-6,
                    "it pushed " + f(pusher.pushed)
                        + " ember into the Singularity and the cell (at most "
                        + f(UxvConfig.forgePush)
                        + " a tick; the cell holds "
                        + f(inCell)
                        + ")");
            }
            if (t == 120) {
                ItemStack jar = pusher.getStackInSlot(0);
                double inJar = jar != null && jar.getItem() instanceof IEmberItem e ? e.getEmber(jar) : -1;
                check(
                    jar != null && near(inJar, EmbersConfig.jarCapacity) && pusher.canExtractItem(0, jar, 1),
                    (chest != null ? "the pipe brought the Mantle Jar and " : "") + "the forge filled it ("
                        + f(inJar)
                        + " ember); pipes may take it out now");
                if (chest != null) check(chest.getStackInSlot(0) == null, "the chest is empty");
                check(receptor.getEmber() < receptorStart, "a receptor on an edge pushed ember into the store");
                check(emitter.getEmber() > 0, "an emitter on an edge pulled " + f(emitter.getEmber()) + " ember out");
                TileBase[] all = { a, tile(ax + 1, 5, az + 1, TileUxvEdge.class), fresh, pusher };
                boolean lines = true;
                for (TileBase te : all) lines &= te != null && !waila(te).isEmpty();
                check(lines, "WAILA has lines for the forge, its edge, a fresh forge and the pushing one");
                check(
                    asleep(w, fresh) && asleep(w, capped) && asleep(w, under),
                    "idle forges sleep (a fresh one, a full one; the Singularity that only took ember too), yet the fresh one made "
                        + f(fresh.made)
                        + " ember");
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ hearth
    static final class Hearth extends UxvStep {

        TileStellarHearth a, b, c, d, e;
        TileEntity hull;
        TileEmberPrism prism;

        Hearth() {
            super(965, 904);
        }

        @Override
        public int timeoutTicks() {
            return 300;
        }

        TileStellarHearth hearth(int x, int z) {
            multiblock(x, 5, z, UxvContent.hearth);
            return tile(x, 5, z, TileStellarHearth.class);
        }

        @Override
        void setUp() throws Exception {
            double ea = TileStellarHearth.emberPerAmp(), sa = TileStellarHearth.starlightPerAmp();
            check(
                ea * EmbersConfig.euPerEmber + sa * SorceryConfig.euPerStarlight >= TileStellarHearth.VOLTS - 1e-6,
                "an amp of UXV costs more than the Dynamo and the Generator would make it from (" + Math
                    .round(ea) + " ember + " + Math.round(sa) + " starlight for " + TileStellarHearth.VOLTS + " EU)");
            check(
                UxvConfig.hearthEmberCapacity >= ea + UxvConfig.hearthUpkeepEmber
                    && UxvConfig.hearthStarlightCapacity >= sa + UxvConfig.hearthUpkeepStarlight,
                "its stores hold at least one amp's ember and starlight");

            // the working hearth, a GregTech UXV hull on its top (output facing up, so it takes from below)
            c = hearth(x0, z0);
            int edges = 0;
            for (int[] ed : com.valier.magic.embers.block.BlockEmberBore.EDGES) {
                TileUxvEdge port = tile(x0 + ed[0], 5, z0 + ed[1], TileUxvEdge.class);
                if (port != null && port.centre() == c) edges++;
            }
            check(c != null && edges == 8, "placing the Stellar Hearth builds its 8 edges, each finding the centre");
            FakePlayer p = player("EmbersUxv");
            ItemStack hullItem = ItemList.Hull_UXV.get(1);
            hullItem.tryPlaceItemIntoWorld(p, w, x0, 5, z0, 1, 0.5f, 1f, 0.5f);
            hull = w.getTileEntity(x0, 6, z0);
            placed.add(new int[] { x0, 6, z0 });
            if (hull instanceof IGregTechTileEntity g) g.setFrontFacing(ForgeDirection.UP);
            check(hull instanceof IGregTechTileEntity, "a GregTech UXV hull stands on the hearth");
            // exactly two amps' worth of both, upkeep included: ember through an edge, starlight pushed in
            TileUxvEdge south = tile(x0, 5, z0 + 1, TileUxvEdge.class);
            double put = south.addEmber(2 * (ea + UxvConfig.hearthUpkeepEmber) + 1, false);
            c.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(2 * (sa + UxvConfig.hearthUpkeepStarlight) + 1, false);
            check(near(put, 2 * (ea + UxvConfig.hearthUpkeepEmber) + 1), "an edge takes the ember for the centre");

            // ember only; starlight only; nothing (idle)
            a = hearth(x0 - 5, z0 - 4);
            a.addEmber(10 * ea, false);
            b = hearth(x0 + 5, z0 - 4);
            b.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(10 * sa, false);
            e = hearth(x0 + 5, z0 + 4);

            // an Ember Prism's starlight beside an edge
            d = hearth(x0 - 5, z0 + 4);
            put(x0 - 7, 5, z0 + 4, Content.emberPrism, 0);
            prism = tile(x0 - 7, 5, z0 + 4, TileEmberPrism.class);
            prism.addEmber(EmbersConfig.prismEmberCapacity, false);

            // perf: its neighbour scan (30 positions)
            long t0 = System.nanoTime();
            for (int i = 0; i < 1000; i++) d.scan();
            double us = (System.nanoTime() - t0) / 1000.0 / 1000.0;
            check(us < 200, "PERF the Stellar Hearth's neighbour scan costs " + String.format("%.2f", us) + " us");
        }

        @Override
        void step(int t) throws Exception {
            if (t != 80) return;
            check(
                c.ampsOut == 2 && c.euOut == 2 * TileStellarHearth.VOLTS && c.maxAmpsTick <= UxvConfig.hearthAmps,
                "with both energies for two amps it sent exactly 2 A of UXV (" + c.euOut
                    + " EU), at most "
                    + UxvConfig.hearthAmps
                    + " a tick");
            long stored = hull instanceof IBasicEnergyContainer h ? h.getStoredEU() : -1;
            check(stored > 0, "into the UXV hull above it (" + stored + " EU stored)");
            double routes = TileStellarHearth.routesEu(c.emberSpent, c.starlightSpent);
            check(
                routes >= c.euOut,
                "never cheaper: the Dynamo and the Generator would make " + Math.round(routes)
                    + " EU from what it burnt, it made "
                    + c.euOut);
            check(
                c.affordableAmps() == 0 && c.state != 0 && asleep(w, c),
                "then it stopped, with less than an amp left, and sleeps: no meltdown");
            check(
                a.euOut == 0 && a.state == 2 && asleep(w, a),
                "with ember only it sends nothing, says it lacks starlight, and sleeps");
            check(
                b.euOut == 0 && b.state == 1 && asleep(w, b),
                "with starlight only it sends nothing, says it lacks ember, and sleeps");
            check(asleep(w, e), "an idle hearth sleeps");
            check(
                d.starlightPorts() >= 1 && d.getStarlight() > 0,
                "an Ember Prism beside an edge is found (" + d.starlightPorts()
                    + " store) and its starlight reaches the centre ("
                    + f(d.getStarlight())
                    + ")");
            TileUxvEdge edge = tile(x0 + 1, 5, z0, TileUxvEdge.class);
            check(
                !waila(c).isEmpty() && edge != null && !waila(edge).isEmpty() && !waila(e).isEmpty(),
                "WAILA has lines for the hearth and its edges");
            // breaking an edge breaks the whole
            w.func_147480_a(x0 - 5, 5, z0 + 3, false);
            check(
                w.getBlock(x0 - 5, 5, z0 + 4) != UxvContent.hearth
                    && w.getBlock(x0 - 4, 5, z0 + 4) != UxvContent.hearthEdge,
                "breaking an edge breaks the hearth and its other edges");
            done();
        }
    }
}
