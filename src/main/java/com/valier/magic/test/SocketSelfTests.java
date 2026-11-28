package com.valier.magic.test;

import java.util.ArrayList;
import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.ValierMagic;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketRecipes;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * {@code core.sockets}: the socket framework without any school. A test-only socketable (an emerald, registered only
 * on self-test servers) counts the hooks it gets. Checks hosts and their limits, heat and tempering, socketing and
 * unsocketing in the crafting grid (a GregTech hammer takes it out, grade kept), the power formula, grades from use,
 * the event path (a block broken adds heat and calls the harvest hook), and the cost of the cached lookups.
 */
public final class SocketSelfTests {

    private SocketSelfTests() {}

    /** Counts calls; registered in preInit with the other test steps. */
    static final class Probe implements SocketEffect {

        int harvests;
        double lastPower;

        @Override
        public void harvest(net.minecraft.entity.player.EntityPlayer player, ItemStack host,
            BlockEvent.HarvestDropsEvent event, double power) {
            harvests++;
            lastPower = power;
        }
    }

    static final Probe PROBE = new Probe();
    static SocketType probeType;

    public static void register() {
        probeType = SocketTypes.register(new SocketType("core.test_gem", SocketKind.RUNE, Items.emerald, PROBE));
        SelfTests.register("core.sockets", Sockets::new);
    }

    static final class Sockets extends SelfTestStep {

        @Override
        public void begin() {
            // hosts
            ItemStack pick = new ItemStack(Items.iron_pickaxe);
            check(SocketHosts.isHostItem(pick), "an iron pickaxe can be a host");
            check(!SocketHosts.isHostItem(new ItemStack(Items.emerald)), "an emerald can't");
            int ht = SocketHosts.hostTier(pick);
            check(ht >= 2, "iron pickaxe host tier from its harvest level (" + ht + ")");
            check(SocketHosts.maxSlots(pick) == Math.min(1 + ht, 6), "it holds at most 1 + host tier sockets");
            check(
                SocketHosts.maxSlots(new ItemStack(Items.wooden_sword)) == 1,
                "a wooden sword at most 1 (" + SocketHosts.maxSlots(new ItemStack(Items.wooden_sword)) + ")");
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
            check(SocketHosts.slots(pick) == 1, "level 1 opens a socket");
            check(SocketHosts.heatToTemper(1) > need, "the next level needs more heat");

            // socketing in the grid
            ItemStack socketed = SocketRecipes.craft(new SocketRecipes.Socket(), pick, gem);
            check(
                socketed != null && SocketHosts.gems(socketed)
                    .size() == 1,
                "host + socketable in a crafting grid socket it");
            check(
                SocketHosts.gems(pick)
                    .isEmpty(),
                "the grid's own host stack is unchanged");
            check(
                socketed != null && SocketRecipes.craft(new SocketRecipes.Socket(), socketed, gem) == null,
                "no second one without a free socket");
            if (socketed == null) {
                done();
                return;
            }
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

            // grades from use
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

            // unsocketing with a GregTech hammer
            ItemStack hammer = TestArea.gtHammer();
            check(SocketRecipes.isHammer(hammer), "a GregTech hammer counts as the unsocketing tool");
            ItemStack bare = SocketRecipes.craft(new SocketRecipes.Unsocket(), socketed, hammer);
            check(
                bare != null && SocketHosts.gems(bare)
                    .isEmpty() && SocketHosts.level(bare) == 1,
                "host + hammer = host without it, level kept");
            ItemStack back = SocketHosts.removeLast(socketed.copy());
            check(back != null && back.getItem() == Items.emerald, "the socketable comes back");
            ItemStack again = bare == null || back == null ? null
                : SocketRecipes.craft(new SocketRecipes.Socket(), bare, back);
            check(
                again != null && SocketHosts.gems(again)
                    .get(0).grade == 2,
                "and keeps its grade when socketed again");

            // the event path: breaking a block with the host in hand
            WorldServer w = TestArea.overworld();
            FakePlayer p = FakePlayerFactory.get(
                w,
                new GameProfile(java.util.UUID.fromString("00000000-0000-4000-8000-0000000050c7"), "[VMagicSockets]"));
            ItemStack held = again == null ? socketed : again;
            p.inventory.currentItem = 0;
            p.inventory.mainInventory[0] = held;
            int heat0 = SocketHosts.heat(held), calls0 = PROBE.harvests;
            ArrayList<ItemStack> drops = new ArrayList<>();
            drops.add(new ItemStack(Blocks.cobblestone));
            MinecraftForge.EVENT_BUS
                .post(new BlockEvent.HarvestDropsEvent(0, 5, 0, w, Blocks.stone, 0, 0, 1f, drops, p, false));
            check(PROBE.harvests == calls0 + 1, "a block broken calls the harvest hook");
            check(SocketHosts.heat(held) == heat0 + 1, "and adds one heat");
            p.inventory.mainInventory[0] = null;

            // cost
            long t0 = System.nanoTime();
            int n = 0;
            for (int i = 0; i < 100000; i++) n += SocketHosts.powerByType(held)
                .size();
            double us = (System.nanoTime() - t0) / 1000.0 / 100000;
            check(n == 100000 && us < 2, String.format("cached socket lookup %.3f us", us));
            check(
                SocketHosts.powerByType(new ItemStack(Items.stick))
                    .isEmpty()
                    && SocketHosts.powerByType(null)
                        .isEmpty(),
                "nothing for equipment without sockets");
            log(
                "schools: " + ValierMagic.modules()
                    .size() + ", socket types " + SocketTypes.counts());
            done();
        }
    }
}
