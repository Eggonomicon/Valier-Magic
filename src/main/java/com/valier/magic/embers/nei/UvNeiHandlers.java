package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.uv.TileStarfireReactor;
import com.valier.magic.embers.uv.UvConfig;
import com.valier.magic.embers.uv.UvContent;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;

/**
 * The UV pages in NEI: what the Starfire Reactor burns for an amp of UV power, and the Ember Charger Mk II filling
 * ember items. Registered by the UV age. (The UV assembler recipes show on GregTech's own assembler page.)
 */
public final class UvNeiHandlers {

    private UvNeiHandlers() {}

    public static void register() {
        add(new StarfireReactor(), new ItemStack(UvContent.starfireReactor));
        add(new ChargerMk2(), new ItemStack(UvContent.emberChargerMk2));
    }

    private static void add(EmbersNeiHandler h, ItemStack machine) {
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(machine, h);
    }

    /** Ember (an Ember Crystal stands for it) and starlight (the Ember Prism) to an amp of UV power. */
    public static final class StarfireReactor extends EmbersNeiHandler {

        public StarfireReactor() {}

        @Override
        String id() {
            return "valiermagic.starfire_reactor";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.starfire_reactor.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            List<PositionedStack> in = new ArrayList<>();
            in.add(new PositionedStack(new ItemStack(Content.crystalEmber), 33, 24));
            in.add(new PositionedStack(new ItemStack(Content.emberPrism), 51, 24));
            l.add(
                new Cached(
                    in,
                    new PositionedStack(new ItemStack(UvContent.starfireReactor), 111, 24),
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.uv.nei.reactor",
                        Math.round(TileStarfireReactor.emberPerAmp()),
                        Math.round(TileStarfireReactor.starlightPerAmp()),
                        UvConfig.reactorAmps)));
            return l;
        }
    }

    /** A Mantle Jar or Grand Cartridge filled at the Ember Charger Mk II. */
    public static final class ChargerMk2 extends EmbersNeiHandler {

        public ChargerMk2() {}

        @Override
        String id() {
            return "valiermagic.ember_charger_mk2";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.ember_charger_mk2.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            for (ItemStack s : new ItemStack[] { new ItemStack(UvContent.grandCartridge),
                new ItemStack(Content.emberJar) }) {
                List<PositionedStack> in = new ArrayList<>();
                in.add(new PositionedStack(s.copy(), 51, 24));
                l.add(
                    new Cached(
                        in,
                        new PositionedStack(s.copy(), 111, 24),
                        StatCollector.translateToLocalFormatted(
                            "valiermagic.embers.uv.nei.charger",
                            Math.round(UvConfig.chargerRate))));
            }
            return l;
        }
    }
}
