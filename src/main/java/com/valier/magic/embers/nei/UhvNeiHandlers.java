package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.uhv.TileDawnReactorMk2;
import com.valier.magic.embers.uhv.UhvConfig;
import com.valier.magic.embers.uhv.UhvContent;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;

/**
 * The UHV page in NEI: what the Dawn Reactor Mk II burns, for how much ember and starlight. Registered by the UHV age.
 */
public final class UhvNeiHandlers {

    private UhvNeiHandlers() {}

    public static void register() {
        DawnReactor h = new DawnReactor();
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(new ItemStack(UhvContent.reactor), h);
    }

    /** A fuel to ember (shown as the reactor itself), with its ember, rate and coolant under the arrow. */
    public static final class DawnReactor extends EmbersNeiHandler {

        public DawnReactor() {}

        @Override
        String id() {
            return "valiermagic.dawn_reactor_mk2";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.dawn_reactor_mk2.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            for (ItemStack fuel : new ItemStack[] { new ItemStack(EvContent.wildfireCore),
                new ItemStack(EvContent.crystalCluster) }) {
                double e = TileDawnReactorMk2.fuelEmber(fuel);
                List<PositionedStack> in = new ArrayList<>();
                in.add(new PositionedStack(fuel, 51, 24));
                l.add(
                    new Cached(
                        in,
                        new PositionedStack(new ItemStack(UhvContent.reactor), 111, 24),
                        StatCollector.translateToLocalFormatted(
                            "valiermagic.embers.uhv.nei.reactor",
                            Math.round(e),
                            Math.round(TileDawnReactorMk2.fuelRate(fuel)),
                            Math.round(e / UhvConfig.emberPerStarlight))));
            }
            return l;
        }
    }
}
