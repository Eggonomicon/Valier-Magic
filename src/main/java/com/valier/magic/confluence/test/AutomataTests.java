package com.valier.magic.confluence.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.confluence.automata.Automata;
import com.valier.magic.confluence.automata.AutomatonBlocks;
import com.valier.magic.confluence.automata.AutomatonParts;
import com.valier.magic.confluence.automata.EmberKinds;
import com.valier.magic.confluence.automata.EntityAutomaton;
import com.valier.magic.confluence.automata.Roster;
import com.valier.magic.confluence.automata.TileAutomatonDock;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.tile.TileEmberKindler;
import com.valier.magic.perf.Cost;
import com.valier.magic.sorcery.automata.ItemAutomatonAnima;
import com.valier.magic.sorcery.automata.SorceryAutomata;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

/**
 * The mobile automata's self-tests (1.4): {@code confluence.automata} (kindling at the Ember Kindler, the bench,
 * setting down on a marker, the cap, the digger and the ferry at work, an escort folding back to an owner who isn't
 * there, harm rules, breaking, folding, the navigator's workplace bound) and {@code confluence.automata.perf} (20
 * players with 4 automata each, under 0.3 ms a tick).
 */
public final class AutomataTests {

    private AutomataTests() {}

    public static void register() {
        SelfTests.register("confluence.automata", Main::new);
        SelfTests.register("confluence.automata.perf", Perf::new);
    }

    static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-0000000a75%02d", n));
    }

    static FakePlayer player(WorldServer w, int n) {
        return FakePlayerFactory.get(w, new GameProfile(id(n), "[Automata" + n + "]"));
    }

    /** A kindled automaton anima of this kind and form. */
    static ItemStack anima(String kind, String form) {
        ItemStack a = ItemAutomatonAnima.withKind(new ItemStack(SorceryAutomata.automatonAnima), kind);
        ItemAutomatonAnima.setKindled(a);
        a.getTagCompound()
            .setString(AutomatonParts.EMBER, form);
        return a;
    }

    static TileAutomatonDock dock(WorldServer w, int x, int y, int z) {
        w.setBlock(x, y, z, AutomatonBlocks.dock, 0, 3);
        TileAutomatonDock d = (TileAutomatonDock) w.getTileEntity(x, y, z);
        d.addEmber(100_000, false);
        d.starlight.setStarlight(50_000);
        return d;
    }

    static final class Main extends SelfTestStep {

        WorldServer w;
        int x0, z0, y = 10;
        FakePlayer me, mate;
        TileAutomatonDock digDock, ferryDock;
        TileEntityChest chest;
        long dug0, ferried0;
        final List<EntityAutomaton> made = new ArrayList<>();
        EntityAutomaton digr, ferry;

        EntityAutomaton newest() {
            EntityAutomaton best = null;
            for (Object o : w.loadedEntityList)
                if (o instanceof EntityAutomaton a && !a.isDead && !made.contains(a)) best = a;
            if (best != null) made.add(best);
            return best;
        }

        @Override
        public void begin() {
            w = TestArea.overworld();
            x0 = (1660 << 4) + 8;
            z0 = (1300 << 4) + 8;
            TestArea.keepLoaded(w, 1656, 1296, 1666, 1304);
            TestArea.clear(w, x0 - 12, 2, z0 - 12, x0 + 44, 24, z0 + 12);
            TestArea.fill(w, x0 - 12, 1, z0 - 12, x0 + 44, 1, z0 + 12, Blocks.stone, 0);
            w.getBlockLightValue(x0, y, z0);
            me = player(w, 1);
            mate = player(w, 2);
            Roster.get();
            check(
                AutomatonParts.body != null && AutomatonParts.automaton != null
                    && AutomatonBlocks.bench != null
                    && AutomatonBlocks.marker != null
                    && AutomatonBlocks.dock != null
                    && EntityList.classToStringMapping.containsKey(EntityAutomaton.class),
                "bodies, the automaton, the bench, markers, the Dock and the entity are registered");
            check(
                Automata.kind(Aspect.VICIO) != null && Automata.kind(Aspect.EVORSIO) != null
                    && !Automata.kind(Aspect.EVORSIO)
                        .escort(),
                "the Vicio ferry and the Evorsio digger are workers");
            check(
                com.valier.magic.confluence.compat.ThaumcraftAspects.has(AutomatonParts.automaton, 0)
                    && com.valier.magic.confluence.compat.ThaumcraftAspects
                        .has(net.minecraft.item.Item.getItemFromBlock(AutomatonBlocks.dock), 0),
                "Thaumcraft aspects on automata and the Dock");

            // kindling at the Ember Kindler
            w.setBlock(x0 - 6, y, z0 - 6, Content.emberKindler, 0, 3);
            TileEmberKindler k = (TileEmberKindler) w.getTileEntity(x0 - 6, y, z0 - 6);
            k.addEmber(10_000, false);
            ItemStack blank = ItemAutomatonAnima.withKind(new ItemStack(SorceryAutomata.automatonAnima), "evorsio");
            me.inventory.clearInventory(null, -1);
            check(
                "valiermagic.automaton.why.anima".equals(Roster.kindle(me, blank, k)),
                "kindling needs an Anima in the pack");
            me.inventory.setInventorySlotContents(me.inventory.currentItem, blank);
            me.inventory.addItemStackToInventory(new ItemStack(AthanorContent.anima));
            me.inventory.addItemStackToInventory(AthanorRecipesEmbers.salt(Aspect.IRON, 1));
            String why = Roster.kindle(me, blank, k);
            ItemStack kindled = me.inventory.getStackInSlot(me.inventory.currentItem);
            check(
                why == null && ItemAutomatonAnima.isKindled(kindled)
                    && "iron".equals(
                        kindled.getTagCompound()
                            .getString(AutomatonParts.EMBER))
                    && k.getEmber() < 10_000,
                "the Kindler wakes the anima with Anima, an iron salt shaping it (" + why + ")");

            // the bench
            w.setBlock(x0 - 6, y, z0 - 4, AutomatonBlocks.bench, 0, 3);
            AutomatonBlocks.TileBench bench = (AutomatonBlocks.TileBench) w.getTileEntity(x0 - 6, y, z0 - 4);
            check(
                bench.insert(new ItemStack(AutomatonParts.body, 1, 0)) == null && bench.insert(kindled) == null,
                "a body and the kindled anima go on the bench");
            check(bench.assemble() == null, "... with no ember it waits");
            bench.addEmber(20_000, false);
            ItemStack digger = bench.assemble();
            check(
                digger != null && "evorsio".equals(AutomatonParts.kind(digger))
                    && "iron".equals(AutomatonParts.ember(digger))
                    && AutomatonParts.bodyIndex(digger) == 0,
                "the bench makes a Sunsteel Evorsio digger, iron-shaped");
            me.inventory.clearInventory(null, -1);

            // the digger on a marker, with a Dock and stone to dig
            int mx = x0, mz = z0;
            w.setBlock(mx, y, mz, AutomatonBlocks.marker, 0, 3);
            digDock = dock(w, mx + 1, y, mz);
            w.setBlock(mx - 1, y - 1, mz, Blocks.stone, 0, 3);
            w.setBlock(mx, y - 1, mz + 1, Blocks.stone, 0, 3);
            w.setBlock(mx, y - 1, mz - 1, Blocks.stone, 0, 3);
            check(
                "valiermagic.automaton.why.marker".equals(Roster.deploy(digger, me, w, mx + 3, 1, mz)),
                "a worker needs a Workplace Marker");
            check(Roster.deploy(digger, me, w, mx, y, mz) == null, "the digger goes down on the marker");
            EntityAutomaton d = digr = newest();
            check(
                d != null && d.workplace() != null && d.workplace()[3] - d.workplace()[0] == 16,
                "... bound to a 17-block workplace");
            check(
                d != null && d.getMaxHealth() == 60f,
                "an iron-shaped Sunsteel body is sturdier (" + (d == null ? 0 : d.getMaxHealth()) + ")");
            ItemStack second = AutomatonParts.fold(0, "evorsio", "copper");
            check(
                "valiermagic.automaton.why.cap".equals(Roster.deploy(second, me, w, mx, y, mz)),
                "one automaton at EV: a second is refused");
            dug0 = EmberKinds.dug;

            // the ferry: a mate's, from its Dock to a chest that holds cobblestone
            int fx = x0 + 24;
            w.setBlock(fx, y, mz, AutomatonBlocks.marker, 0, 3);
            ferryDock = dock(w, fx + 1, y, mz);
            ferryDock.setInventorySlotContents(0, new ItemStack(Blocks.cobblestone, 40));
            w.setBlock(fx - 2, y, mz, Blocks.chest, 0, 3);
            chest = (TileEntityChest) w.getTileEntity(fx - 2, y, mz);
            chest.setInventorySlotContents(0, new ItemStack(Blocks.cobblestone, 1));
            check(
                Roster.deploy(AutomatonParts.fold(0, "vicio", "copper"), mate, w, fx, y, mz) == null,
                "the mate's Vicio ferry goes down on its marker");
            EntityAutomaton f = ferry = newest();
            ferried0 = EmberKinds.ferried;
            // the navigator never leaves the workplace
            check(f != null && f.ownNavigator(), "the automaton's own navigator is in place");
            check(
                f != null && !f.getNavigator()
                    .tryMoveToXYZ(fx + 40, y, mz, 1.0),
                "a worker never paths out of its workplace");
            long[] p0 = EntityAutomaton.pathStats();
            long t0 = System.nanoTime();
            boolean went = d != null && d.getNavigator()
                .tryMoveToXYZ(x0 + 0.5, y + 6, z0 + 0.5, 1.0);
            double ms = (System.nanoTime() - t0) / 1e6;
            long[] p1 = EntityAutomaton.pathStats();
            check(
                d != null && !went && p1[0] <= p0[0] + 1 && ms < 5,
                String.format("a place it can't reach costs one bounded search (%.2f ms)", ms));
        }

        @Override
        public void tick(int t) {
            TestArea.keepLoaded(w, 1656, 1296, 1666, 1304);
            if (t == 160) {
                check(EmberKinds.dug > dug0, "the digger digs (" + (EmberKinds.dug - dug0) + " blocks)");
                int cobble = 0;
                for (int i = 0; i < digDock.getSizeInventory(); i++) {
                    ItemStack s = digDock.getStackInSlot(i);
                    if (s != null && s.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.cobblestone))
                        cobble += s.stackSize;
                }
                check(cobble > 0, "... into its Dock (" + cobble + " cobblestone)");
                int in = chest.getStackInSlot(0) == null ? 0 : chest.getStackInSlot(0).stackSize;
                check(
                    EmberKinds.ferried > ferried0 && in > 1,
                    "the ferry carries cobblestone to the chest that holds it (" + in + ")");

                // WAILA's lines
                EntityAutomaton d = digr != null ? digr : ferry;
                List<String> tip = new ArrayList<>();
                com.valier.magic.confluence.compat.AutomataWaila
                    .lines(com.valier.magic.confluence.compat.AutomataWaila.data(d), tip);
                check(
                    tip.size() >= 4 && tip.get(1)
                        .contains("17"),
                    "WAILA: kind, workplace, stores and owner " + tip);

                // fold: back to a stack, owner and buffers kept, out of the roster
                int n0 = Roster.get()
                    .count(me.getUniqueID());
                ItemStack back = d.fold();
                check(
                    back != null && me.getUniqueID()
                        .equals(AutomatonParts.owner(back))
                        && Roster.get()
                            .count(me.getUniqueID()) == n0 - 1,
                    "folding gives the automaton back, owned, and frees its place");

                // harm: players never; monsters may
                EntityAutomaton f = ferry;
                check(
                    f != null && !f.attackEntityFrom(DamageSource.causePlayerDamage(me), 10),
                    "players never hurt automata");
                EntityZombie z = new EntityZombie(w);
                z.setPosition(x0 + 24, y + 1, z0 + 3);
                check(f != null && f.attackEntityFrom(DamageSource.causeMobDamage(z), 1), "monsters can");

                // breaking: it drops folded
                int items0 = TestArea.countItems(w, x0 + 14, 2, z0 - 10, x0 + 34, 20, z0 + 10);
                if (f != null) {
                    f.onDeath(DamageSource.generic);
                    f.setDead();
                }
                int items1 = TestArea.countItems(w, x0 + 14, 2, z0 - 10, x0 + 34, 20, z0 + 10);
                check(items1 > items0, "a broken automaton drops folded (" + items0 + " -> " + items1 + ")");

                // an escort whose owner isn't in its world folds back to them (kept until they log in)
                long r0 = Roster.returned;
                FakePlayer away = player(w, 3);
                away.setPosition(x0 - 6, y + 1, z0 + 6);
                String why = Roster.deploy(AutomatonParts.fold(4, "discidia", "silver"), away, w, x0 - 6, y, z0 + 6);
                EntityAutomaton e = newest();
                if (e != null) e.onUpdate();
                check(
                    why == null && e != null && e.isDead && Roster.returned == r0 + 1,
                    "an escort folds back when its owner isn't in its world (" + why + ")");
                if (e != null) check(
                    e.body().eternal && !e.attackEntityFrom(DamageSource.causeMobDamage(new EntityZombie(w)), 5),
                    "an Eventide body never breaks");
                done();
            }
        }

        @Override
        public void cleanup() {
            if (w == null) return;
            for (Object o : new ArrayList<Object>(w.loadedEntityList))
                if (o instanceof EntityAutomaton a && !a.isDead) a.fold();
            Roster.get()
                .clearForTests(id(1), id(2), id(3));
            TestArea.killEntities(w, x0 - 12, 1, z0 - 12, x0 + 44, 24, z0 + 12);
            TestArea.clear(w, x0 - 12, 2, z0 - 12, x0 + 44, 24, z0 + 12);
        }

        @Override
        public int timeoutTicks() {
            return 400;
        }
    }

    /** 20 players with 4 automata each (2 ferries, 2 diggers; Eventide bodies, so four each), under 0.3 ms a tick. */
    static final class Perf extends SelfTestStep {

        WorldServer w;
        int x0, z0, y = 10;
        long ferried0, steps0, lastTotal;

        @Override
        public void begin() {
            w = TestArea.overworld();
            x0 = (1700 << 4);
            z0 = (1300 << 4);
            TestArea.keepLoaded(w, 1697, 1297, 1708, 1307);
            TestArea.clear(w, x0, 2, z0, x0 + 80, 20, z0 + 64);
            TestArea.fill(w, x0, 1, z0, x0 + 80, 1, z0 + 64, Blocks.stone, 0);
            w.getBlockLightValue(x0, y, z0);
            int out = 0;
            for (int i = 0; i < 20; i++) {
                FakePlayer p = player(w, 10 + i);
                int mx = x0 + 8 + i % 5 * 16, mz = z0 + 8 + i / 5 * 16;
                w.setBlock(mx, y, mz, AutomatonBlocks.marker, 0, 3);
                TileAutomatonDock d = dock(w, mx + 1, y, mz);
                d.setInventorySlotContents(0, new ItemStack(Blocks.cobblestone, 64));
                d.setInventorySlotContents(1, new ItemStack(Blocks.cobblestone, 64));
                w.setBlock(mx - 2, y, mz, Blocks.chest, 0, 3);
                ((TileEntityChest) w.getTileEntity(mx - 2, y, mz))
                    .setInventorySlotContents(0, new ItemStack(Blocks.cobblestone, 1));
                // a few stones under each marker for the diggers
                for (int s = -2; s <= 2; s++) w.setBlock(mx + s, y - 1, mz + 2, Blocks.stone, 0, 3);
                for (int k = 0; k < 4; k++)
                    if (Roster.deploy(AutomatonParts.fold(4, k < 2 ? "vicio" : "evorsio", "copper"), p, w, mx, y, mz)
                        == null) out++;
            }
            check(out == 80, "20 players set down 4 automata each (" + out + ")");
            ferried0 = EmberKinds.ferried;
            steps0 = EntityAutomaton.steps;
        }

        @Override
        public void tick(int t) {
            TestArea.keepLoaded(w, 1697, 1297, 1708, 1307);
            if (t == 2 || t == 40) {
                double[] c = Cost.stats("Automata");
                log(String.format("perf: after %d ticks, worst %.3f ms", t, c[2]));
            }
            long upd = EntityAutomaton.totalNanos - lastTotal;
            lastTotal = EntityAutomaton.totalNanos;
            if (upd > 5_000_000L) log(String.format("perf: tick %d, automata updates %.1f ms", t, upd / 1e6));
            com.valier.magic.perf.MagicScheduler ms = com.valier.magic.perf.MagicScheduler.INSTANCE;
            if (ms.lastWorstCallNanos > 1_000_000L) log(
                String.format(
                    "perf: tick %d, slowest machine call %s %.1f ms",
                    t,
                    ms.lastWorstCall,
                    ms.lastWorstCallNanos / 1e6));
            if (t == 260) {
                double[] c = Cost.stats("Automata");
                log(String.format("perf: 80 automata: %.4f ms a tick, worst %.3f ms", c[0], c[2]));
                check(
                    EntityAutomaton.steps > steps0 && EmberKinds.ferried > ferried0,
                    "... and they work (" + (EmberKinds.ferried - ferried0) + " items ferried)");
                check(c[0] < 0.3, String.format("80 automata cost under 0.3 ms a tick (%.4f)", c[0]));
                done();
            }
        }

        @Override
        public void cleanup() {
            if (w == null) return;
            for (Object o : new ArrayList<Object>(w.loadedEntityList))
                if (o instanceof EntityAutomaton a && !a.isDead) a.fold();
            UUID[] ids = new UUID[20];
            for (int i = 0; i < 20; i++) ids[i] = id(10 + i);
            Roster.get()
                .clearForTests(ids);
            TestArea.killEntities(w, x0, 1, z0, x0 + 80, 24, z0 + 64);
            TestArea.clear(w, x0, 2, z0, x0 + 80, 20, z0 + 64);
        }

        @Override
        public int timeoutTicks() {
            return 400;
        }
    }
}
