package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.uiv.TileChronoForge;
import com.valier.magic.embers.uiv.UivConfig;
import com.valier.magic.embers.uiv.UivContent;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;

/**
 * The UIV pages in NEI: the Chrono Forge's tempers (level 6 to 7 and 7 to 8: the Time Crystals each takes, and its
 * ember, starlight and time), and the Lattice Node's numbers (rate, loss, pool). Registered by the UIV age.
 */
public final class UivNeiHandlers {

    private UivNeiHandlers() {}

    public static void register() {
        ChronoForge h = new ChronoForge();
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(new ItemStack(UivContent.chronoForge), h);
        Lattice l = new Lattice();
        API.registerRecipeHandler(l);
        API.registerUsageHandler(l);
        API.addRecipeCatalyst(new ItemStack(UivContent.latticeNode), l);
    }

    /** Time Crystals to a tempered level (shown as the forge), with the costs under the arrow. */
    public static final class ChronoForge extends EmbersNeiHandler {

        public ChronoForge() {}

        @Override
        String id() {
            return "valiermagic.chrono_forge";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.chrono_forge.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            for (int lv = TileChronoForge.FIRST_LEVEL; lv <= TileChronoForge.LAST_LEVEL; lv++) {
                List<PositionedStack> in = new ArrayList<>();
                in.add(
                    new PositionedStack(new ItemStack(UivContent.timeCrystal, TileChronoForge.crystals(lv)), 51, 24));
                l.add(
                    new Cached(
                        in,
                        new PositionedStack(new ItemStack(UivContent.chronoForge), 111, 24),
                        StatCollector.translateToLocalFormatted(
                            "valiermagic.embers.uiv.nei.chrono",
                            lv,
                            lv + 1,
                            Math.round(TileChronoForge.emberCost(lv)),
                            Math.round(TileChronoForge.starlightCost(lv)),
                            UivConfig.chronoTime / 20)));
            }
            return l;
        }
    }

    /** The Lattice Node with its rate, loss and pool size. */
    public static final class Lattice extends EmbersNeiHandler {

        public Lattice() {}

        @Override
        String id() {
            return "valiermagic.lattice_node";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.lattice_node.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            List<PositionedStack> in = new ArrayList<>();
            in.add(new PositionedStack(new ItemStack(UivContent.latticeTuner), 51, 24));
            l.add(
                new Cached(
                    in,
                    new PositionedStack(new ItemStack(UivContent.latticeNode), 111, 24),
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.uiv.nei.lattice",
                        Math.round(UivConfig.nodeRate),
                        Math.round(UivConfig.loss * 100),
                        Math.round(UivConfig.poolCapacity / 1e9))));
            return l;
        }
    }
}
