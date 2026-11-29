package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.uxv.TileStellarHearth;
import com.valier.magic.embers.uxv.UxvConfig;
import com.valier.magic.embers.uxv.UxvContent;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;

/**
 * The UXV pages in NEI: what the Stellar Hearth burns for an amp of UXV, and what the Eternal Forge makes with no fuel.
 * Registered by the UXV age.
 */
public final class UxvNeiHandlers {

    private UxvNeiHandlers() {}

    public static void register() {
        Hearth h = new Hearth();
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(new ItemStack(UxvContent.hearth), h);
        Forge f = new Forge();
        API.registerRecipeHandler(f);
        API.registerUsageHandler(f);
        API.addRecipeCatalyst(new ItemStack(UxvContent.forge), f);
    }

    /** Ember and starlight (an ember crystal and a Celestial Core stand for them) to an amp of UXV. */
    public static final class Hearth extends EmbersNeiHandler {

        public Hearth() {}

        @Override
        String id() {
            return "valiermagic.stellar_hearth";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.stellar_hearth.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            List<PositionedStack> in = new ArrayList<>();
            in.add(new PositionedStack(new ItemStack(Content.crystalEmber), 33, 24));
            in.add(new PositionedStack(new ItemStack(ConfluenceTier.celestialCore), 51, 24));
            l.add(
                new Cached(
                    in,
                    new PositionedStack(new ItemStack(UxvContent.hearth), 111, 24),
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.uxv.nei.hearth",
                        Math.round(TileStellarHearth.emberPerAmp()),
                        Math.round(TileStellarHearth.starlightPerAmp()),
                        UxvConfig.hearthAmps)));
            return l;
        }
    }

    /** The Eternal Spark (what it is built round) to the forge's ember, with no fuel. */
    public static final class Forge extends EmbersNeiHandler {

        public Forge() {}

        @Override
        String id() {
            return "valiermagic.eternal_forge";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.eternal_forge.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            List<PositionedStack> in = new ArrayList<>();
            in.add(new PositionedStack(new ItemStack(UxvContent.eternalSpark), 51, 24));
            l.add(
                new Cached(
                    in,
                    new PositionedStack(new ItemStack(UxvContent.forge), 111, 24),
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.uxv.nei.forge",
                        Math.round(UxvConfig.forgeOutput),
                        Math.round(UxvConfig.storeCapacity / 1e9))));
            return l;
        }
    }
}
