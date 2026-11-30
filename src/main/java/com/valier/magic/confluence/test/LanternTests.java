package com.valier.magic.confluence.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.confluence.automata.Automata;
import com.valier.magic.confluence.automata.AutomataContent;
import com.valier.magic.confluence.automata.CompanionRite;
import com.valier.magic.confluence.automata.Companions;
import com.valier.magic.confluence.automata.TileSpiritLantern;
import com.valier.magic.perf.Cost;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

/**
 * The Spirit Lantern's self-tests (1.4): {@code confluence.lantern} (binding by salts and Anima, a pair with no spirit
 * losing its Anima, reach by age, the Courier filling a chest that holds the item) and {@code confluence.lantern.perf}
 * (256 bound lanterns under 0.2 ms a tick); {@code confluence.companion} (the Companion Binding, striking monsters
 * only, gathering from HV, upkeep, folding, Sorcery's boon hook).
 */
public final class LanternTests {

    private LanternTests() {}

    public static void register() {
        SelfTests.register("confluence.lantern", Main::new);
        SelfTests.register("confluence.lantern.perf", Perf::new);
        SelfTests.register("confluence.companion", Companion::new);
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
        long moved0;

        @Override
        public void begin() {
            w = TestArea.overworld();
            x0 = (1620 << 4) + 8;
            z0 = (1300 << 4) + 8;
            TestArea.keepLoaded(w, 1618, 1298, 1622, 1302);
            TestArea.clear(w, x0 - 16, y - 1, z0 - 16, x0 + 16, y + 1, z0 + 16);
            // every lantern a Courier over a chest of cobblestone, so each has 255 chests that hold cobblestone in
            // reach
            for (int i = 0; i < 256; i++) {
                int lx = x0 - 16 + i % 16 * 2, lz = z0 - 16 + i / 16 * 2;
                w.setBlock(lx, y - 1, lz, Blocks.chest, 0, 3);
                ((TileEntityChest) w.getTileEntity(lx, y - 1, lz))
                    .setInventorySlotContents(0, new ItemStack(Blocks.cobblestone, 32));
                TileSpiritLantern t = lantern(w, lx, y, lz, i % 8);
                t.insertSalt(AthanorRecipesEmbers.salt(Aspect.VICIO, 1));
                t.insertSalt(AthanorRecipesEmbers.salt(Aspect.COPPER, 1));
                t.bind();
                t.addEmber(1000, false);
                all.add(t);
            }
            int bound = 0;
            for (TileSpiritLantern t : all) if (t.job() != null) bound++;
            check(bound == 256, "256 lanterns bound (" + bound + ")");
            moved0 = AutomataContent.Courier.moved;
        }

        @Override
        public void tick(int t) {
            TestArea.keepLoaded(w, 1618, 1298, 1622, 1302);
            if (t == 260) {
                double[] c = Cost.stats("Spirit Lanterns");
                log(String.format("perf: 256 lanterns: %.4f ms a tick, worst %.3f ms", c[0], c[2]));
                check(
                    AutomataContent.Courier.moved > moved0,
                    "... and they work (" + (AutomataContent.Courier.moved - moved0) + " items moved)");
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

    static final class Companion extends SelfTestStep {

        WorldServer w;
        int x0, z0, y = 5;

        @Override
        public void begin() {
            w = TestArea.overworld();
            x0 = (1640 << 4) + 8;
            z0 = (1300 << 4) + 8;
            TestArea.keepLoaded(w, 1639, 1299, 1641, 1301);
            TestArea.clear(w, x0 - 8, y - 2, z0 - 8, x0 + 8, y + 4, z0 + 8);
            TestArea.fill(w, x0 - 8, y - 3, z0 - 8, x0 + 8, y - 3, z0 + 8, Blocks.stone, 0);
            w.getBlockLightValue(x0, y, z0); // settle deferred lighting before anything is timed
            check(
                Companions.bell != null
                    && com.valier.magic.confluence.ConfluenceRites.get("confluence.companion") != null
                    && net.minecraft.entity.EntityList.classToStringMapping
                        .containsKey(Companions.EntityCompanion.class),
                "the bell, the binding and the companion entity are registered");
            CompanionRite rite = new CompanionRite();
            ItemStack bell = new ItemStack(Companions.bell);
            ItemStack anima = new ItemStack(com.valier.magic.confluence.athanor.AthanorContent.anima);
            ItemStack aev = AthanorRecipesEmbers.salt(Aspect.AEVITAS, 1),
                iron = AthanorRecipesEmbers.salt(Aspect.IRON, 1);
            check(
                rite.matches(bell, java.util.Arrays.asList(anima, aev, iron)),
                "bell, Anima, a star and an ember salt match");
            check(
                rite.matches(
                    bell,
                    java.util.Arrays.asList(
                        new ItemStack(com.valier.magic.confluence.ConfluenceContent.wardFocus),
                        anima,
                        iron,
                        aev)),
                "... a ward focus beside them is ignored");
            check(!rite.matches(bell, java.util.Arrays.asList(aev, iron)), "no Anima, no binding");
            check(
                !rite.matches(bell, java.util.Arrays.asList(anima, aev, AthanorRecipesEmbers.salt(Aspect.DISCIDIA, 1))),
                "two star salts don't bind");
            check(
                !rite.matches(new ItemStack(Blocks.stone), java.util.Arrays.asList(anima, aev, iron)),
                "only a bell binds");
            FakePlayer me = FakePlayerFactory.get(w, new GameProfile(OWNER, "[Companion]"));
            me.setPosition(x0 + 0.5, y, z0 + 0.5);
            Companions.bind(bell, me.getUniqueID(), Aspect.AEVITAS, Aspect.IRON, 3);
            Companions.bind(bell, me.getUniqueID(), Aspect.AEVITAS, Aspect.IRON, 2);
            check(Companions.bound(bell) && Companions.level(bell) == 3, "binding keeps the higher level");

            // strikes monsters only
            Companions.EntityCompanion c = Companions.call(me, bell);
            check(c != null && "iron".equals(c.form()), "the bell calls an Iron Hound");
            net.minecraft.entity.monster.EntityZombie zombie = new net.minecraft.entity.monster.EntityZombie(w);
            zombie.setPosition(x0 + 3.5, y, z0 + 0.5);
            w.spawnEntityInWorld(zombie);
            net.minecraft.entity.passive.EntityPig pig = new net.minecraft.entity.passive.EntityPig(w);
            pig.setPosition(x0 - 1.5, y, z0 + 0.5);
            w.spawnEntityInWorld(pig);
            float zh = zombie.getHealth(), ph = pig.getHealth();
            long s0 = Companions.strikes;
            c.ticksExisted = 1240; // a strike second, not an upkeep one
            c.work(me);
            check(
                Companions.strikes == s0 + 1 && zombie.getHealth() < zh,
                "it strikes the zombie (" + zombie.getHealth() + ")");
            check(pig.getHealth() == ph, "... and never the pig, though the pig is nearer");

            // gathers from HV (level 3), not below
            net.minecraft.entity.item.EntityItem drop = new net.minecraft.entity.item.EntityItem(
                w,
                x0 + 1.5,
                y,
                z0 + 1.5,
                new ItemStack(Blocks.cobblestone, 5));
            drop.delayBeforeCanPickup = 0;
            w.spawnEntityInWorld(drop);
            long g0 = Companions.gathered;
            c.ticksExisted = 1260;
            c.work(me);
            check(drop.isDead && Companions.gathered == g0 + 5, "at HV it gathers the drop into its owner's pack");
            me.inventory.clearInventory(null, -1);

            // Sorcery's boon hook, every 5 s
            Companions.TriConsumer old = Companions.boon;
            final int[] boons = { 0 };
            final String[] star = { null };
            Companions.boon = (o, st, lv) -> {
                boons[0]++;
                star[0] = st;
            };
            c.ticksExisted = 1300;
            c.work(me);
            Companions.boon = old;
            check(
                boons[0] == 1 && "aevitas".equals(star[0]),
                "the boon hook gets the owner, the star aspect and the level");

            // upkeep: no Mantle Jars, not creative: it folds
            c.ticksExisted = 1200;
            c.work(me);
            check(c.isDead, "with dry Mantle Jars it folds into its bell");
            zombie.setDead();
            pig.setDead();

            // an owner who isn't here: it folds on its next tick
            Companions.EntityCompanion lost = Companions.call(me, bell);
            lost.onUpdate();
            check(lost.isDead, "it folds when its owner is not in its world");
            done();
        }

        @Override
        public void tick(int t) {}

        @Override
        public void cleanup() {
            if (w != null) {
                for (Object o : new ArrayList<Object>(w.loadedEntityList))
                    if (o instanceof Companions.EntityCompanion e) e.setDead();
                TestArea.clear(w, x0 - 8, y - 2, z0 - 8, x0 + 8, y + 4, z0 + 8);
            }
        }

        @Override
        public int timeoutTicks() {
            return 100;
        }
    }
}
