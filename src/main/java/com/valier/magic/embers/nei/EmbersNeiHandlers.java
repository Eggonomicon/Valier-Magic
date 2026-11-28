package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.recipe.MeltingRecipes;
import com.valier.magic.embers.recipe.MixingRecipes;
import com.valier.magic.embers.recipe.StampingRecipes;

import codechicken.nei.PositionedStack;

/** The Melter, Stamper and Mixer Centrifuge in NEI. */
public final class EmbersNeiHandlers {

    private EmbersNeiHandlers() {}

    static String ember(String key, Object... args) {
        return StatCollector.translateToLocalFormatted(key, args);
    }

    /** Ores, ingots, dusts, plates, nuggets and blocks to GregTech molten metal. */
    public static final class Melter extends EmbersNeiHandler {

        public Melter() {}

        private List<Cached> cache;

        @Override
        String id() {
            return "valiermagic.melter";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.melter.name";
        }

        @Override
        List<Cached> all() {
            if (cache != null) return cache;
            List<Cached> l = new ArrayList<>();
            String note = ember(
                "valiermagic.embers.nei.ember",
                (int) Math.round(EmbersConfig.melterEmberPerTick * EmbersConfig.melterTime));
            for (Object[] r : MeltingRecipes.listing()) {
                List<ItemStack> items = new ArrayList<>();
                for (ItemStack s : OreDictionary.getOres((String) r[0])) {
                    ItemStack c = s.copy();
                    c.stackSize = 1;
                    items.add(c);
                }
                if (items.isEmpty()) continue;
                l.add(
                    new Cached(
                        java.util.Collections.singletonList(new PositionedStack(items, 51, 24)),
                        new PositionedStack(fluid((FluidStack) r[1]), 111, 24),
                        note));
            }
            return cache = l;
        }
    }

    /** Molten metal and a stamp to GregTech ingots and plates; an Ember Crystal on the flat stamp to shards. */
    public static final class Stamper extends EmbersNeiHandler {

        public Stamper() {}

        private List<Cached> cache;

        @Override
        String id() {
            return "valiermagic.stamper";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.stamper.name";
        }

        @Override
        List<Cached> all() {
            if (cache != null) return cache;
            List<Cached> l = new ArrayList<>();
            String note = ember("valiermagic.embers.nei.ember", (int) Math.round(EmbersConfig.stamperEmber));
            for (Object[] r : StampingRecipes.listing()) {
                List<PositionedStack> in = new ArrayList<>();
                in.add(new PositionedStack(r[0], 51, 6));
                if (r[1] != null) in.add(new PositionedStack(fluid((FluidStack) r[1]), 51, 42));
                if (r[2] != null) in.add(new PositionedStack(r[2], 51, 42));
                l.add(new Cached(in, new PositionedStack(r[3], 111, 24), note));
            }
            return cache = l;
        }
    }

    /** Two to four molten metals to an alloy. */
    public static final class Mixer extends EmbersNeiHandler {

        public Mixer() {}

        private List<Cached> cache;

        @Override
        String id() {
            return "valiermagic.mixer";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.mixer.name";
        }

        @Override
        List<Cached> all() {
            if (cache != null) return cache;
            List<Cached> l = new ArrayList<>();
            String note = ember("valiermagic.embers.nei.ember_tick", EmbersConfig.mixerEmberPerTick);
            int[][] pos = { { 33, 15 }, { 51, 15 }, { 33, 33 }, { 51, 33 } };
            for (MixingRecipes.Recipe r : MixingRecipes.all()) {
                List<PositionedStack> in = new ArrayList<>();
                FluidStack[] ins = Arrays.copyOf(r.inputs, Math.min(4, r.inputs.length));
                for (int i = 0; i < ins.length; i++) in.add(new PositionedStack(fluid(ins[i]), pos[i][0], pos[i][1]));
                l.add(new Cached(in, new PositionedStack(fluid(r.output), 111, 24), note));
            }
            return cache = l;
        }
    }
}
