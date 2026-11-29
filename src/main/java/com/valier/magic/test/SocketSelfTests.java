package com.valier.magic.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.ValierMagic;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketEvents;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketRecipes;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * {@code core.sockets}: the socket framework without any school. Test-only socketables (an emerald and a diamond,
 * registered only on self-test servers; damage value = tier) count the hooks they get, and a test set needs both.
 * Checks hosts and their limits, heat and tempering, socket tiers (a tier-1 socketable needs a raised socket; Steam
 * gear
 * stops at 2 sockets until a socket is raised), socketing and unsocketing in the grid (Steam tier only; a GregTech
 * hammer takes it out, grade and the item's own NBT kept), the power formula, grades from use, sets, the event path
 * and the cost of the cached lookups.
 */
public final class SocketSelfTests {

    private SocketSelfTests() {}

    /** Counts calls; registered in preInit with the other test steps. */
    static final class Probe implements SocketEffect {

        int harvests, ticks;
        boolean lastWorn;
        double heat = 1;

        @Override
        public void tick(net.minecraft.entity.player.EntityPlayer player, ItemStack host, boolean worn, double power) {
            ticks++;
            lastWorn = worn;
        }

        @Override
        public void harvest(net.minecraft.entity.player.EntityPlayer player, ItemStack host,
            BlockEvent.HarvestDropsEvent event, double power) {
            harvests++;
        }

        @Override
        public double heatMultiplier(ItemStack host, double power) {
            return heat;
        }
    }

    static final Probe PROBE = new Probe(), PROBE2 = new Probe(), SET_BONUS = new Probe(), PROBE3 = new Probe(),
        PROBE4 = new Probe(), SET_BONUS2 = new Probe();
    static SocketType probeType, probe2Type, probe3Type, probe4Type;
    static SocketSet testSet, testSet2;

    public static void register() {
        probeType = SocketTypes.register(new SocketType("core.test_gem", SocketKind.RUNE, Items.emerald, PROBE));
        probe2Type = SocketTypes.register(new SocketType("core.test_gem2", SocketKind.GEM, Items.diamond, PROBE2));
        testSet = SocketSets.register(new SocketSet("core.test_set", SET_BONUS, "core.test_gem", "core.test_gem2"));
        // gems for the multi-constellation checks, and a set of two of them
        probe3Type = SocketTypes.register(new SocketType("core.test_gem3", SocketKind.GEM, Items.ghast_tear, PROBE3));
        probe4Type = SocketTypes.register(new SocketType("core.test_gem4", SocketKind.GEM, Items.magma_cream, PROBE4));
        testSet2 = SocketSets.register(new SocketSet("core.test_set2", SET_BONUS2, "core.test_gem2", "core.test_gem3"));
        SelfTests.register("core.sockets", Sockets::new);
    }

    static final class Sockets extends SelfTestStep {

        /** A host (iron pickaxe, level 1, one Steam socket) with {@code gem} in it. */
        static ItemStack hostWith(ItemStack gem) {
            ItemStack host = new ItemStack(Items.iron_pickaxe);
            SocketHosts.enableHeat(host);
            SocketHosts.addHeat(host, SocketHosts.heatToTemper(0));
            SocketHosts.temper(host);
            SocketHosts.insert(host, gem);
            return host;
        }

        static boolean close(Double a, double b) {
            return a != null && Math.abs(a - b) < 1e-9;
        }

        /** Multi-constellation gems (user decision 2): 70% each with two constellations, 60% each with three. */
        void multiGems() {
            ItemStack plainGem = new ItemStack(Items.diamond);
            ItemStack two = SocketTypes.withExtras(plainGem, "core.test_gem3");
            check(
                two != null && SocketTypes.typesOf(two)
                    .size() == 2
                    && SocketTypes.typesOf(plainGem)
                        .size() == 1,
                "constellation forging: a gem also carrying a second constellation (the first gem unchanged)");
            check(
                SocketTypes.withExtras(plainGem, "core.test_gem2") == null
                    && SocketTypes.withExtras(plainGem, "core.test_gem") == null
                    && SocketTypes.withExtras(new ItemStack(Items.emerald), "core.test_gem3") == null,
                "no constellation twice, and gems only (a rune neither carries one nor is carried)");
            ItemStack three = two == null ? null : SocketTypes.withExtras(two, "core.test_gem4");
            check(
                three != null && SocketTypes.typesOf(three)
                    .size() == 3,
                "a third constellation (the Nova Crucible's gems)");
            check(
                SocketTypes.share(1) == 1.0 && Math.abs(SocketTypes.share(2) - 0.7) < 1e-4
                    && Math.abs(SocketTypes.share(3) - 0.6) < 1e-4,
                "shares: all of it alone, 70% each with two, 60% each with three");
            Double plain = SocketHosts.powerByType(hostWith(plainGem))
                .get(probe2Type);
            Map<SocketType, Double> p2 = two == null ? java.util.Collections.emptyMap()
                : SocketHosts.powerByType(hostWith(two));
            Map<SocketType, Double> p3 = three == null ? java.util.Collections.emptyMap()
                : SocketHosts.powerByType(hostWith(three));
            check(
                plain != null && close(p2.get(probe2Type), 0.7 * plain) && close(p2.get(probe3Type), 0.7 * plain),
                "in a host a two-constellation gem works as both at 70% each (" + p2.values() + " of " + plain + ")");
            check(
                plain != null && close(p3.get(probe2Type), 0.6 * plain)
                    && close(p3.get(probe3Type), 0.6 * plain)
                    && close(p3.get(probe4Type), 0.6 * plain),
                "a three-constellation gem as all three at 60% each (" + p3.values() + ")");
            ItemStack host = two == null ? null : hostWith(two);
            boolean wakes = false;
            if (host != null) for (SocketHosts.Active a : SocketHosts.effects(host)) wakes |= a.set == testSet2;
            check(wakes, "one two-constellation gem wakes the set of its two constellations");
            ItemStack back = host == null ? null : SocketHosts.removeLast(host);
            check(
                back != null && SocketTypes.typesOf(back)
                    .size() == 2,
                "taken out again, it still carries both");
        }

        @Override
        public void begin() {
            multiGems();
            // hosts
            ItemStack pick = new ItemStack(Items.iron_pickaxe);
            check(SocketHosts.isHostItem(pick), "an iron pickaxe can be a host");
            check(!SocketHosts.isHostItem(new ItemStack(Items.emerald)), "an emerald can't");
            int ht = SocketHosts.hostTier(pick);
            check(ht >= 2, "iron pickaxe host tier from its harvest level (" + ht + ")");
            check(SocketHosts.maxSlotsEver(pick) == Math.min(1 + ht, 6), "it can reach 1 + host tier sockets");
            check(SocketHosts.maxSlots(pick) == 2, "but only 2 while its sockets are Steam tier");
            check(
                SocketHosts.maxSlotsEver(new ItemStack(Items.wooden_sword)) == 1,
                "a wooden sword at most 1 (" + SocketHosts.maxSlotsEver(new ItemStack(Items.wooden_sword)) + ")");
            check(
                SocketHosts.hostTier(new ItemStack(Items.diamond_chestplate)) == 3,
                "diamond armour host tier 3 (" + SocketHosts.hostTier(new ItemStack(Items.diamond_chestplate)) + ")");
            ItemStack gem = new ItemStack(Items.emerald);
            check(SocketTypes.of(gem) == probeType, "the test socketable is known");
            check(
                SocketRecipes.craft(new SocketRecipes.Socket(), pick, gem) == null,
                "no socket before the host takes heat");

            // heat and tempering
            check(SocketHosts.enableHeat(pick) && SocketHosts.hasHeat(pick), "host takes heat");
            check(!SocketHosts.enableHeat(pick), "only once");
            check(SocketHosts.level(pick) == 0 && SocketHosts.slots(pick) == 0, "level 0 has no socket");
            int need = SocketHosts.heatToTemper(0);
            SocketHosts.addHeat(pick, need - 1);
            check(
                !SocketHosts.canTemper(pick),
                "not ready one heat short (" + SocketHosts.heat(pick) + "/" + need + ")");
            SocketHosts.addHeat(pick, 50);
            check(SocketHosts.heat(pick) == need, "heat stops at what tempering needs");
            check(
                SocketHosts.temper(pick) && SocketHosts.level(pick) == 1 && SocketHosts.heat(pick) == 0,
                "tempered to level 1");
            check(
                SocketHosts.slots(pick) == 1 && SocketHosts.socketTier(pick, 0) == 0,
                "level 1 opens a Steam-tier socket");
            check(SocketHosts.heatToTemper(1) > need, "the next level needs more heat");

            // socketing in the grid: Steam tier only
            ItemStack lvGem = new ItemStack(Items.emerald, 1, 1);
            check(!SocketHosts.canInsert(pick, lvGem), "an LV socketable doesn't fit a Steam socket");
            check(SocketRecipes.craft(new SocketRecipes.Socket(), pick, lvGem) == null, "nor goes in through the grid");
            gem.setTagCompound(new NBTTagCompound());
            gem.getTagCompound()
                .setString("Mark", "kept");
            ItemStack socketed = SocketRecipes.craft(new SocketRecipes.Socket(), pick, gem);
            check(
                socketed != null && SocketHosts.gems(socketed)
                    .size() == 1,
                "host + Steam socketable in a crafting grid socket it");
            check(
                SocketHosts.gems(pick)
                    .isEmpty(),
                "the grid's own host stack is unchanged");
            if (socketed == null) {
                done();
                return;
            }
            check(
                SocketRecipes.craft(new SocketRecipes.Socket(), socketed, gem.copy()) == null,
                "no second one without a free socket");
            double expect = SocketPower.power(0, 1, ht);
            Map<SocketType, Double> pw = SocketHosts.powerByType(socketed);
            check(
                Math.abs(pw.getOrDefault(probeType, 0.0) - expect) < 1e-9,
                "power = 1.6^0 x grade I x host (1 + 0.1 x " + ht + ") = " + expect);
            check(
                Math.abs(SocketPower.tierBase(1) - 1.6) < 1e-9
                    && Math.abs(SocketPower.tierBase(8) - Math.pow(1.6, 8)) < 1e-9,
                "tier bands 1.6x a tier");
            check(
                SocketPower.tierName(0)
                    .equals("Steam")
                    && SocketPower.tierName(1)
                        .equals("LV")
                    && SocketPower.tierName(5)
                        .equals("IV"),
                "tier names");

            // grades from use, heat factors
            check(pw == SocketHosts.powerByType(socketed), "the parsed sockets are cached");
            SocketHosts.addHeat(socketed, SocketPower.xpForGrade(2));
            check(
                SocketHosts.gems(socketed)
                    .get(0).grade == 2,
                "use raises the socketed item to grade II");
            check(
                Math.abs(
                    SocketHosts.powerByType(socketed)
                        .get(probeType) - SocketPower.power(0, 2, ht))
                    < 1e-9,
                "and its power with it (cache redone)");
            PROBE.heat = 2;
            int h0 = SocketHosts.heat(socketed);
            SocketHosts.addHeat(socketed, 5);
            check(
                SocketHosts.heat(socketed) == h0 + 10,
                "a socketed effect's heat factor (x2) applies (" + h0 + " -> " + SocketHosts.heat(socketed) + ")");
            PROBE.heat = 1;

            // unsocketing with a GregTech hammer
            ItemStack hammer = TestArea.gtHammer();
            check(SocketRecipes.isHammer(hammer), "a GregTech hammer counts as the unsocketing tool");
            ItemStack bare = SocketRecipes.craft(new SocketRecipes.Unsocket(), socketed, hammer);
            check(
                bare != null && SocketHosts.gems(bare)
                    .isEmpty() && SocketHosts.level(bare) == 1,
                "host + hammer = host without it, level kept");
            ItemStack back = SocketHosts.removeLast(socketed.copy());
            check(
                back != null && back.getItem() == Items.emerald
                    && "kept".equals(
                        back.getTagCompound()
                            .getString("Mark")),
                "the socketable comes back with its own NBT");
            ItemStack again = bare == null || back == null ? null
                : SocketRecipes.craft(new SocketRecipes.Socket(), bare, back);
            check(
                again != null && SocketHosts.gems(again)
                    .get(0).grade == 2,
                "and keeps its grade when socketed again");
            if (again == null) {
                done();
                return;
            }

            // socket tiers: level 2 is the Steam cap until a socket is raised
            SocketHosts.addHeat(again, SocketHosts.heatToTemper(1));
            check(SocketHosts.temper(again) && SocketHosts.slots(again) == 2, "tempered to level 2: two sockets");
            SocketHosts.addHeat(again, SocketHosts.heatToTemper(2));
            check(
                !SocketHosts.canTemper(again) && SocketHosts.heat(again) == 0,
                "no heat and no level 3 while every socket is Steam tier");
            check(SocketHosts.raiseSocket(again, 1) >= 0, "a station raises a socket to LV");
            check(
                SocketHosts.highestSocketTier(again) == 1 && SocketHosts.maxSlots(again) == Math.min(3, 1 + ht),
                "and the host may now grow to 3");
            // Table only (the user's decision): even with a free LV socket the grid refuses an LV socketable
            check(
                SocketHosts.canInsert(again, lvGem)
                    && SocketRecipes.craft(new SocketRecipes.Socket(), again, lvGem) == null,
                "Table only: the grid refuses an LV socketable even with a free LV socket");
            check(
                SocketHosts.canInsert(again, lvGem) && SocketHosts.insert(again, lvGem),
                "the LV socketable goes into the LV socket");
            // best fit: with an LV and a Steam socket free, a Steam socketable takes the Steam one
            ItemStack fit = new ItemStack(Items.iron_pickaxe);
            SocketHosts.enableHeat(fit);
            for (int lv = 0; lv < 2; lv++) {
                SocketHosts.addHeat(fit, SocketHosts.heatToTemper(lv));
                SocketHosts.temper(fit);
            }
            int raised = SocketHosts.raiseSocket(fit, 1);
            boolean steamIn = SocketHosts.insert(fit, new ItemStack(Items.emerald, 1, 0));
            check(
                raised >= 0 && steamIn
                    && SocketHosts.socketTier(
                        fit,
                        SocketHosts.gems(fit)
                            .get(0).slot)
                        == 0
                    && SocketHosts.canInsert(fit, lvGem),
                "best fit: a Steam socketable takes the free Steam socket, leaving the LV one for an LV socketable");
            check(
                SocketRecipes.craft(new SocketRecipes.Unsocket(), again, TestArea.gtHammer()) == null,
                "Table only: nor does a GregTech hammer take it out in the grid");
            check(
                SocketHosts.gems(again)
                    .get(1).slot == 1,
                "in socket 1");

            // sets
            ItemStack two = new ItemStack(Items.iron_pickaxe);
            SocketHosts.enableHeat(two);
            SocketHosts.addHeat(two, SocketHosts.heatToTemper(0));
            SocketHosts.temper(two);
            SocketHosts.addHeat(two, SocketHosts.heatToTemper(1));
            SocketHosts.temper(two);
            SocketHosts.insert(two, new ItemStack(Items.emerald));
            check(setActive(two) == null, "no set with one member");
            SocketHosts.insert(two, new ItemStack(Items.diamond));
            SocketHosts.Active set = setActive(two);
            double mean = (SocketHosts.powerByType(two)
                .get(probeType)
                + SocketHosts.powerByType(two)
                    .get(probe2Type))
                / 2;
            check(
                set != null && Math.abs(set.power - mean) < 1e-9,
                "both members: the set runs with their average power");

            // the event path: breaking a block with the host in hand
            WorldServer w = TestArea.overworld();
            FakePlayer p = FakePlayerFactory.get(
                w,
                new GameProfile(java.util.UUID.fromString("00000000-0000-4000-8000-0000000050c7"), "[VMagicSockets]"));
            p.inventory.currentItem = 0;
            SocketHosts.raiseSocket(two, 1); // past the Steam cap of 2, so it can take heat again
            p.inventory.mainInventory[0] = two;
            int heat0 = SocketHosts.heat(two), calls0 = PROBE.harvests, setCalls = SET_BONUS.harvests;
            ArrayList<ItemStack> drops = new ArrayList<>();
            drops.add(new ItemStack(Blocks.cobblestone));
            MinecraftForge.EVENT_BUS
                .post(new BlockEvent.HarvestDropsEvent(0, 5, 0, w, Blocks.stone, 0, 0, 1f, drops, p, false));
            check(
                PROBE.harvests == calls0 + 1 && SET_BONUS.harvests == setCalls + 1,
                "a block broken calls the harvest hook of each type and the set");
            check(SocketHosts.heat(two) == heat0 + 1, "and adds one heat");
            // the once-a-second tick hook: held host, then the same host worn as a helmet would be
            int ticks0 = PROBE.ticks, setTicks0 = SET_BONUS.ticks;
            SocketEvents.tickHosts(p);
            check(
                PROBE.ticks == ticks0 + 1 && SET_BONUS.ticks == setTicks0 + 1 && !PROBE.lastWorn,
                "the tick hook runs for each type and the set of the held host");
            p.inventory.mainInventory[0] = null;
            p.inventory.armorInventory[3] = two;
            SocketEvents.tickHosts(p);
            check(PROBE.ticks == ticks0 + 2 && PROBE.lastWorn, "and for worn hosts, marked worn");
            p.inventory.armorInventory[3] = null;
            SocketEvents.tickHosts(p);
            check(PROBE.ticks == ticks0 + 2, "and not for an empty hand and no armour");

            // cost
            long t0 = System.nanoTime();
            int n = 0;
            for (int i = 0; i < 100000; i++) n += SocketHosts.effects(two)
                .size();
            double us = (System.nanoTime() - t0) / 1000.0 / 100000;
            check(n == 300000 && us < 2, String.format("cached socket lookup %.3f us", us));
            check(
                SocketHosts.effects(new ItemStack(Items.stick))
                    .isEmpty()
                    && SocketHosts.effects(null)
                        .isEmpty(),
                "nothing for equipment without sockets");
            log(
                "schools: " + ValierMagic.modules()
                    .size()
                    + ", socket types "
                    + SocketTypes.counts()
                    + ", sets "
                    + SocketSets.all()
                        .size());
            done();
        }

        static SocketHosts.Active setActive(ItemStack host) {
            List<SocketHosts.Active> act = SocketHosts.effects(host);
            for (SocketHosts.Active a : act) if (a.set == testSet) return a;
            return null;
        }
    }
}
