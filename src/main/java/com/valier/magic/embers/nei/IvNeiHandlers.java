package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.iv.IvConfig;
import com.valier.magic.embers.iv.IvContent;
import com.valier.magic.embers.iv.TileEmberTurbine;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;

/**
 * The IV pages in NEI: what the Ember Turbine makes of ember, and what a Geyser Tap draws from an Archaic Geyser.
 * Registered by the IV age.
 */
public final class IvNeiHandlers {

    private IvNeiHandlers() {}

    public static void register() {
        add(new Turbine(), new ItemStack(IvContent.emberTurbine));
        add(new GeyserTap(), new ItemStack(IvContent.geyserTap));
    }

    private static void add(EmbersNeiHandler h, ItemStack machine) {
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(machine, h);
    }

    /** Ember (an Ember Crystal's worth, or any burst) into IV power. */
    public static final class Turbine extends EmbersNeiHandler {

        public Turbine() {}

        @Override
        String id() {
            return "valiermagic.ember_turbine";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.ember_turbine.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            List<PositionedStack> in = new ArrayList<>();
            in.add(new PositionedStack(new ItemStack(Content.crystalEmber), 33, 24));
            in.add(new PositionedStack(new ItemStack(IvContent.geyserTap), 51, 24));
            l.add(
                new Cached(
                    in,
                    new PositionedStack(new ItemStack(IvContent.emberTurbine), 111, 24),
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.iv.nei.turbine",
                        Math.round(TileEmberTurbine.emberPerAmp()),
                        IvConfig.IV_VOLTS,
                        IvConfig.turbineAmps)));
            return l;
        }
    }

    /** An Archaic Geyser under a Geyser Tap: ember a second. */
    public static final class GeyserTap extends EmbersNeiHandler {

        public GeyserTap() {}

        @Override
        String id() {
            return "valiermagic.geyser_tap";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.geyser_tap.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            List<PositionedStack> in = new ArrayList<>();
            in.add(new PositionedStack(new ItemStack(IvContent.archaicGeyser), 51, 24));
            l.add(
                new Cached(
                    in,
                    new PositionedStack(new ItemStack(IvContent.geyserTap), 111, 24),
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.iv.nei.tap",
                        Math.round(IvConfig.geyserEmber),
                        Math.round(IvConfig.geyserEmber * IvConfig.geyserMaxStrength))));
            return l;
        }
    }
}
