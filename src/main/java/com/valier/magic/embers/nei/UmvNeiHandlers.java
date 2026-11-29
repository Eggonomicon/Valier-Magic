package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.umv.UmvConfig;
import com.valier.magic.embers.umv.UmvContent;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;

/**
 * The UMV page in NEI: what the Rift Bore digs and what it costs, paid in EU (the bore itself shown as the input) or
 * with a Spacetime Catalyst. Registered by the UMV age.
 */
public final class UmvNeiHandlers {

    private UmvNeiHandlers() {}

    public static void register() {
        RiftBore h = new RiftBore();
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(new ItemStack(UmvContent.riftBore), h);
    }

    /** The bore (EU) or a catalyst to its Void Ember Cells, with the ember and the cost of a dig under the arrow. */
    public static final class RiftBore extends EmbersNeiHandler {

        public RiftBore() {}

        @Override
        String id() {
            return "valiermagic.rift_bore";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.rift_bore.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            PositionedStack cell = new PositionedStack(new ItemStack(UmvContent.voidCell), 111, 24);
            List<PositionedStack> eu = new ArrayList<>();
            eu.add(new PositionedStack(new ItemStack(UmvContent.riftBore), 51, 24));
            l.add(
                new Cached(
                    eu,
                    cell,
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.umv.nei.eu",
                        TileBase.fmt(UmvConfig.euPerDig()),
                        TileBase.fmt(UmvConfig.riftEmberPerDig),
                        UmvConfig.riftCellEvery)));
            List<PositionedStack> cat = new ArrayList<>();
            cat.add(new PositionedStack(new ItemStack(UmvContent.catalyst), 51, 24));
            l.add(
                new Cached(
                    cat,
                    cell,
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.umv.nei.catalyst",
                        UmvConfig.catalystDigs,
                        TileBase.fmt(UmvConfig.riftEmberPerDig))));
            return l;
        }
    }
}
