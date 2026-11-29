package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.uev.UevConfig;
import com.valier.magic.embers.uev.UevContent;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;

/**
 * The UEV page in NEI: what the Heart of the Forge burns (the Heartfire Catalyst), for how long and how much ember, and
 * the cradle it needs. Registered by the UEV age.
 */
public final class UevNeiHandlers {

    private UevNeiHandlers() {}

    public static void register() {
        Heart h = new Heart();
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(new ItemStack(UevContent.heart), h);
    }

    /** The catalyst (and the frames under it) to ember, shown as the Heart itself, with its numbers under the arrow. */
    public static final class Heart extends EmbersNeiHandler {

        public Heart() {}

        @Override
        String id() {
            return "valiermagic.heart_of_the_forge";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.heart_of_the_forge.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            List<PositionedStack> in = new ArrayList<>();
            in.add(new PositionedStack(new ItemStack(UevContent.catalyst), 51, 24));
            in.add(new PositionedStack(new ItemStack(UevContent.frame, Math.min(9, UevConfig.heartFrames)), 25, 24));
            l.add(
                new Cached(
                    in,
                    new PositionedStack(new ItemStack(UevContent.heart), 111, 24),
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.uev.nei.heart",
                        Math.round(UevConfig.heartRate),
                        UevConfig.catalystTicks / 20,
                        Math.round(UevConfig.heartRate * UevConfig.catalystTicks))));
            return l;
        }
    }
}
