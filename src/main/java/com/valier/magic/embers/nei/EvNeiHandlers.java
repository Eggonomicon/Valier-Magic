package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.ev.EvConfig;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.ev.ExchangeRecipes;
import com.valier.magic.embers.ev.ItemCrystalCluster;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;

/** The EV pages in NEI: the Exchange Tablet's transmutations and the Ember Injector. Registered by the EV age. */
public final class EvNeiHandlers {

    private EvNeiHandlers() {}

    public static void register() {
        add(new ExchangeTablet(), new ItemStack(EvContent.exchangeTablet));
        add(new EmberInjector(), new ItemStack(EvContent.emberInjector));
    }

    private static void add(EmbersNeiHandler h, ItemStack machine) {
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(machine, h);
    }

    /** Centre item and Aspect Ash on the pedestals to a rare Embers part. */
    public static final class ExchangeTablet extends EmbersNeiHandler {

        public ExchangeTablet() {}

        @Override
        String id() {
            return "valiermagic.exchange_tablet";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.exchange_tablet.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            int[][] at = { { 3, 6 }, { 21, 6 }, { 3, 24 }, { 21, 24 }, { 3, 42 } };
            for (ExchangeRecipes.Recipe r : ExchangeRecipes.all()) {
                List<PositionedStack> in = new ArrayList<>();
                ItemStack c = r.center.copy();
                if (c.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE) c.setItemDamage(0);
                in.add(new PositionedStack(c, 51, 24));
                int slot = 0;
                for (int a = 0; a < r.aspects.length; a++) {
                    if (r.aspects[a] <= 0) continue;
                    in.add(
                        new PositionedStack(
                            new ItemStack(EvContent.aspectAsh, r.aspects[a], a),
                            at[slot][0],
                            at[slot][1]));
                    slot++;
                }
                l.add(
                    new Cached(
                        in,
                        new PositionedStack(r.output.copy(), 111, 24),
                        StatCollector
                            .translateToLocalFormatted("valiermagic.embers.nei.ember", (int) Math.round(r.ember))));
            }
            return l;
        }
    }

    /** An Ember Crystal Cluster and ember to Ember Crystals. */
    public static final class EmberInjector extends EmbersNeiHandler {

        public EmberInjector() {}

        @Override
        String id() {
            return "valiermagic.ember_injector";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.ember_injector.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            List<PositionedStack> in = new ArrayList<>();
            in.add(new PositionedStack(new ItemStack(EvContent.crystalCluster), 51, 24));
            l.add(
                new Cached(
                    in,
                    new PositionedStack(new ItemStack(Content.crystalEmber), 111, 24),
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.ev.nei.injector",
                        (int) Math.round(EvConfig.injectorEmber),
                        ItemCrystalCluster.usesLeft(new ItemStack(EvContent.crystalCluster)))));
            return l;
        }
    }
}
