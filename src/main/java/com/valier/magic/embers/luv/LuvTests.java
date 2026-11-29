package com.valier.magic.embers.luv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.bridge.TileEmberPrism;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.item.ItemEmberJar;
import com.valier.magic.embers.recipe.EmberValues;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileCopperCell;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.test.SelfTests;

/**
 * The LuV age's self-tests.
 * <ul>
 * <li>{@code embers.luv.machines} (chunk 762, 610): the Dawn Reactor waits for coolant, burns an Ember Crystal for
 * exactly its Activator worth plus the bonus once an Ember Prism beside an edge gives it starlight, burns no second
 * crystal until there is coolant for it, pushes ember into a Copper Cell touching it, feeds an emitter on an edge,
 * and makes no more than {@code reactorRate} a tick from a Wildfire Core; it keeps its state through NBT. The Ember
 * Charger fills a Cartridge and a Mantle Jar from a Copper Cell beside it, at its capped rate and for exactly the ember
 * the cell lost, and a Valier item pipe on it takes the full items out. WAILA lines (reactor, edge, charger); idle
 * machines sleep; perf lines for the reactor's neighbour scan and the charger.</li>
 * <li>{@code embers.luv.gear} ({@link LuvGearTests}, chunk 764, 610) and {@code embers.luv.forged}
 * ({@link LuvForgedTests}, chunk 766, 610).</li>
 * </ul>
 */
final class LuvTests {

    private LuvTests() {}

    static void register() {
        SelfTests.register("embers.luv.machines", Machines::new);
        SelfTests.register("embers.luv.gear", LuvGearTests.Gear::new);
        SelfTests.register("embers.luv.forged", LuvForgedTests.Forged::new);
    }

    static int count(IInventory inv, Item item) {
        int n = 0;
        if (inv != null) for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() == item) n += s.stackSize;
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------------ machines
    static final class Machines extends LuvStep {

        TileDawnReactor reactor, wild, idleReactor;
        TileEmberPrism prism;
        TileCopperCell cell, chargerCell;
        TileEmitter emitter;
        TileEmberCharger charger, idleCharger;
        IInventory chargerChest;
        ItemStack cartridge, jar;
        double crystalYield;
        final List<TileBase> fresh = new ArrayList<>();

        Machines() {
            super(762, 610);
        }

        @Override
        public int timeoutTicks() {
            return 400;
        }

        @Override
        void setUp() throws Exception {
            // reactor A: an Ember Prism east of its east edge, a Copper Cell on its north edge
            int rx = x0 - 4, rz = z0 - 4;
            reactor = reactor(rx, 5, rz);
            check(
                reactor != null && tile(rx + 1, 5, rz, TileDawnEdge.class) != null
                    && tile(rx + 1, 5, rz, TileDawnEdge.class).core() == reactor,
                "a Dawn Reactor builds its eight edges, and each knows its centre");
            put(rx + 2, 5, rz, Content.emberPrism, 0);
            prism = tile(rx + 2, 5, rz, TileEmberPrism.class);
            put(rx, 6, rz - 1, Content.copperCell, 0);
            cell = tile(rx, 6, rz - 1, TileCopperCell.class);
            crystalYield = TileDawnReactor.yieldOf(EmbersConfig.crystalEmber);
            check(
                Math.abs(crystalYield - EmbersConfig.crystalEmber * (1 + LuvConfig.reactorBonus)) < 1e-6 && Math.abs(
                    TileDawnReactor.coolantFor(EmbersConfig.crystalEmber)
                        - EmbersConfig.crystalEmber * LuvConfig.reactorCoolant)
                    < 1e-6,
                "an Ember Crystal is worth " + Math.round(crystalYield)
                    + " ember here for "
                    + Math.round(TileDawnReactor.coolantFor(EmbersConfig.crystalEmber))
                    + " starlight");
            // the bonus is never a loop: an Ember Prism would need far more ember to make that coolant
            double coolant = TileDawnReactor.coolantFor(EmbersConfig.crystalEmber),
                bonus = crystalYield - EmbersConfig.crystalEmber;
            check(
                bonus < coolant * EmbersConfig.emberPerStarlightOut,
                "the bonus (" + Math.round(bonus)
                    + ") is less than the ember an Ember Prism needs for its coolant ("
                    + Math.round(coolant * EmbersConfig.emberPerStarlightOut)
                    + ")");
            reactor.setInventorySlotContents(TileDawnReactor.FUEL, new ItemStack(Content.crystalEmber, 2));
            check(
                !reactor.isItemValidForSlot(TileDawnReactor.FUEL, new ItemStack(Blocks.dirt))
                    && reactor.isItemValidForSlot(TileDawnReactor.FUEL, new ItemStack(Content.shardEmber)),
                "it burns what the Activator burns, nothing else");
            check(reactor.addEmber(100, false) == 0, "it takes no ember in");

            // reactor B: a Wildfire Core, for the rate cap, and an emitter on its south edge (no store beside it)
            wild = reactor(x0 + 3, 5, z0 - 4);
            put(x0 + 3, 6, z0 - 3, Content.emitter, 1); // facing up, drawing from the edge below it
            emitter = tile(x0 + 3, 6, z0 - 3, TileEmitter.class);
            if (EvContent.wildfireCore != null) {
                wild.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .addStarlight(
                        TileDawnReactor.coolantFor(EmberValues.get(new ItemStack(EvContent.wildfireCore))),
                        false);
                wild.setInventorySlotContents(TileDawnReactor.FUEL, new ItemStack(EvContent.wildfireCore));
            }

            // the Ember Charger beside a full Copper Cell, a Cartridge and a Jar in it, a Valier pipe on top
            put(x0 - 5, 5, z0 + 3, LuvContent.emberCharger, 0);
            charger = tile(x0 - 5, 5, z0 + 3, TileEmberCharger.class);
            put(x0 - 6, 5, z0 + 3, Content.copperCell, 0);
            chargerCell = tile(x0 - 6, 5, z0 + 3, TileCopperCell.class);
            chargerCell.addEmber(EmbersConfig.cellCapacity, false);
            cartridge = new ItemStack(LuvContent.emberCartridge);
            jar = new ItemStack(Content.emberJar);
            check(
                Math.abs(
                    ((ItemEmberCartridge) LuvContent.emberCartridge).getEmberCapacity(cartridge)
                        - LuvConfig.cartridgeJars * EmbersConfig.jarCapacity)
                    < 1e-6,
                "an Ember Cartridge holds " + Math.round(LuvConfig.cartridgeJars) + " Mantle Jars' worth");
            charger.setInventorySlotContents(0, cartridge);
            charger.setInventorySlotContents(1, jar);
            check(
                !charger.isItemValidForSlot(2, new ItemStack(Content.crystalEmber)),
                "the charger takes only ember items");
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, x0 - 5, 6, z0 + 3, false, 0, OWNER);
                placed.add(new int[] { x0 - 5, 6, z0 + 3 });
                put(x0 - 5, 7, z0 + 3, Blocks.chest, 0);
                chargerChest = (IInventory) w.getTileEntity(x0 - 5, 7, z0 + 3);
                check(
                    ValierTweaks.face(pipe, ForgeDirection.DOWN, "EXTRACT", null, 0)
                        && ValierTweaks.face(pipe, ForgeDirection.UP, "INSERT", null, 0),
                    "a Valier item pipe joins the Ember Charger (Pull) and a chest");
            } else log("NOTE Valier Tweaks isn't loaded: the pipe on the Ember Charger is not tested");

            // fresh idle ones, to check they sleep
            idleReactor = reactor(x0 + 3, 5, z0 + 3);
            put(x0 - 1, 5, z0 + 6, LuvContent.emberCharger, 0);
            idleCharger = tile(x0 - 1, 5, z0 + 6, TileEmberCharger.class);
            fresh.add(idleReactor);
            fresh.add(idleCharger);
            fresh.add(tile(x0 + 4, 5, z0 + 3, TileDawnEdge.class));

            // perf: the reactor's scan of its 30 neighbours, the charger's look at its items
            long t0 = System.nanoTime();
            for (int i = 0; i < 1000; i++) reactor.stores();
            double a = us(t0, 1000);
            check(a < 100, "PERF the Dawn Reactor's neighbour scan costs " + String.format("%.2f", a) + " us");
            t0 = System.nanoTime();
            for (int i = 0; i < 10000; i++) charger.wanted();
            a = us(t0, 10000);
            check(a < 10, "PERF the Ember Charger's look at its items costs " + String.format("%.2f", a) + " us");
            int[] st = reactor.stores();
            check(
                st[0] == 1 && st[1] == 1,
                "the reactor sees one ember store (the cell) and one starlight store (the prism): " + st[0]
                    + ", "
                    + st[1]);
        }

        @Override
        void step(int t) throws Exception {
            if (t == 10) {
                check(
                    reactor.burnt == 0 && "coolant".equals(reactor.state()),
                    "without coolant the reactor waits (" + reactor.state() + ")");
                double cap = LuvConfig.chargerRate * (t + 5) / 20.0;
                check(
                    charger.charged > 0 && charger.charged <= cap + 1e-6,
                    "the Ember Charger fills at its cap: " + Math
                        .round(charger.charged) + " ember in " + t + " ticks (at most " + Math.round(cap) + ")");
                if (EvContent.wildfireCore != null) {
                    double most = LuvConfig.reactorRate * (t + 1);
                    check(
                        wild.burnt == 1 && wild.produced > 0 && wild.produced <= most + 1e-6,
                        "a Wildfire Core gives at most " + Math.round(LuvConfig.reactorRate)
                            + " ember a tick: "
                            + Math.round(wild.produced)
                            + " in "
                            + t
                            + " ticks");
                }
                // the prism makes starlight from ember and pushes it into the edge beside it: the reactor's coolant
                double perStar = EmbersConfig.emberPerStarlightOut;
                prism.addEmber(perStar * 100, false);
            }
            if (t == 60) {
                check(
                    reactor.burnt == 1 && Math.abs(reactor.produced - crystalYield) < 1e-6,
                    "with the prism's starlight it burnt one Ember Crystal for exactly " + Math.round(crystalYield)
                        + " ember ("
                        + Math.round(reactor.produced)
                        + ")");
                check(
                    reactor.getCoolant() < TileDawnReactor.coolantFor(EmbersConfig.crystalEmber)
                        && "coolant".equals(reactor.state()),
                    "and waits for coolant before the second (" + TileBase.fmt(reactor.getCoolant()) + " left)");
                check(
                    cell.getEmber() > 0 && Math.abs(reactor.getEmber() + cell.getEmber() - crystalYield) < 1e-6,
                    "it pushed " + TileBase.fmt(cell.getEmber())
                        + " into the Copper Cell touching it, nothing lost or made");
                if (EvContent.wildfireCore != null) check(
                    emitter.getEmber() > 0 && Math.abs(wild.getEmber() + emitter.getEmber() - wild.produced) < 1e-6,
                    "an emitter on the other reactor's edge drew " + TileBase.fmt(emitter.getEmber())
                        + " of its "
                        + TileBase.fmt(wild.produced));
                // NBT
                NBTTagCompound tag = new NBTTagCompound();
                reactor.writeToNBT(tag);
                TileDawnReactor copy = new TileDawnReactor();
                copy.readFromNBT(tag);
                check(
                    copy.burnt == 1 && Math.abs(copy.getCoolant() - reactor.getCoolant()) < 1e-6
                        && Math.abs(copy.getEmber() - reactor.getEmber()) < 1e-6
                        && copy.getStackInSlot(TileDawnReactor.FUEL) != null,
                    "the reactor keeps its ember, coolant and fuel through saving");
                // coolant pushed in by hand: the second crystal burns
                reactor.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .addStarlight(TileDawnReactor.coolantFor(EmbersConfig.crystalEmber), false);
                // WAILA, from the centre, an edge and the charger
                boolean lines = !waila(reactor).isEmpty()
                    && !waila(tile(x0 - 4, 5, z0 - 5, TileDawnEdge.class)).isEmpty()
                    && !waila(charger).isEmpty();
                check(lines, "WAILA has lines for the Dawn Reactor, its edges and the Ember Charger");
            }
            if (t == 120) {
                check(
                    reactor.burnt == 2 && Math.abs(reactor.produced - 2 * crystalYield) < 1e-6
                        && reactor.getStackInSlot(TileDawnReactor.FUEL) == null,
                    "with more coolant it burnt the second crystal: " + Math.round(reactor.produced) + " ember in all");
                if (EvContent.wildfireCore != null) {
                    double y = TileDawnReactor.yieldOf(EmberValues.get(new ItemStack(EvContent.wildfireCore)));
                    check(
                        Math.abs(wild.produced - y) < 1e-6,
                        "the Wildfire Core gave exactly " + Math.round(y) + " in the end");
                }
                double lost = EmbersConfig.cellCapacity - chargerCell.getEmber();
                double want = ((ItemEmberCartridge) LuvContent.emberCartridge).getEmberCapacity(cartridge)
                    + EmbersConfig.jarCapacity;
                ItemEmberCartridge c = (ItemEmberCartridge) LuvContent.emberCartridge;
                ItemEmberJar j = (ItemEmberJar) Content.emberJar;
                check(
                    Math.abs(c.getEmber(cartridge) - c.getEmberCapacity(cartridge)) < 1e-6
                        && Math.abs(j.getEmber(jar) - EmbersConfig.jarCapacity) < 1e-6,
                    "the Ember Charger filled the Cartridge and the Jar");
                check(
                    Math.abs(lost - want) < 1e-6 && Math.abs(charger.charged - want) < 1e-6,
                    "for exactly the " + Math.round(want) + " ember the Copper Cell lost (" + Math.round(lost) + ")");
            }
            if (t == 200) {
                if (chargerChest != null) check(
                    count(chargerChest, LuvContent.emberCartridge) == 1 && count(chargerChest, Content.emberJar) == 1,
                    "the Valier pipe took the full Cartridge and Jar out");
                long work = 0;
                for (TileBase te : fresh) work += te != null && MagicScheduler.INSTANCE.isScheduled(w, te) ? 1 : 0;
                check(work == 0 && fresh.size() == 3, "idle new machines sleep (a reactor, its edge, a charger)");
                done();
            }
        }
    }
}
