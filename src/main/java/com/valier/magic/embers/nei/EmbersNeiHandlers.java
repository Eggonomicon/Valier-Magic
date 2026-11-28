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
                if (r[1] != null) in.add(new PositionedStack(fluid((FluidStack) r[1]), 51, 34));
                if (r[2] != null) in.add(new PositionedStack(r[2], 51, 34));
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

    /** Rune Scribe: two GT plates + a stencil (kept) to a rune of the plate's tier, for ember and starlight. */
    public static final class RuneScribe extends EmbersNeiHandler {

        public RuneScribe() {}

        private List<Cached> cache;

        @Override
        String id() {
            return "valiermagic.rune_scribe";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.rune_scribe.name";
        }

        @Override
        List<Cached> all() {
            if (cache != null) return cache;
            List<Cached> l = new ArrayList<>();
            for (java.util.Map.Entry<String, Integer> e : com.valier.magic.embers.hybrid.TileRuneScribe.PLATES
                .entrySet()) {
                List<ItemStack> plates = new ArrayList<>();
                for (ItemStack s : OreDictionary.getOres(e.getKey())) {
                    ItemStack c = s.copy();
                    c.stackSize = com.valier.magic.embers.hybrid.TileRuneScribe.PLATES_PER_RUNE;
                    plates.add(c);
                }
                if (plates.isEmpty()) continue;
                int tier = e.getValue();
                String note = ember(
                    "valiermagic.embers.nei.both",
                    (int) Math.round(com.valier.magic.embers.hybrid.TileRuneScribe.emberCost(tier)),
                    (int) Math.round(com.valier.magic.embers.hybrid.TileRuneScribe.starlightCost(tier)));
                for (int r = 0; r < com.valier.magic.embers.hybrid.ItemRuneStencil.RUNES.length; r++) {
                    ItemStack stencil = new ItemStack(com.valier.magic.embers.Content.runeStencil, 1, r);
                    l.add(
                        new Cached(
                            java.util.Arrays
                                .asList(new PositionedStack(plates, 51, 6), new PositionedStack(stencil, 51, 34)),
                            new PositionedStack(
                                com.valier.magic.embers.hybrid.ItemRuneStencil.runeOf(stencil, tier),
                                111,
                                24),
                            note));
                }
            }
            return cache = l;
        }
    }

    /** Starfire Hearth: a Rock Crystal fired with ember into a Kindled Crystal (its stats kept). */
    public static final class Kindling extends EmbersNeiHandler {

        public Kindling() {}

        @Override
        String id() {
            return "valiermagic.kindling";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.starfire_hearth.name";
        }

        @Override
        List<Cached> all() {
            List<ItemStack> crystals = new ArrayList<>(OreDictionary.getOres("crystalRock"));
            if (crystals.isEmpty()) return new ArrayList<>();
            ItemStack in = crystals.get(0)
                .copy();
            if (in.getItemDamage() == OreDictionary.WILDCARD_VALUE) in.setItemDamage(0);
            List<Cached> l = new ArrayList<>();
            l.add(
                new Cached(
                    java.util.Collections.singletonList(new PositionedStack(in, 51, 24)),
                    new PositionedStack(new ItemStack(com.valier.magic.embers.Content.kindledCrystal), 111, 24),
                    ember("valiermagic.embers.nei.ember", (int) Math.round(EmbersConfig.kindleEmber))));
            return l;
        }
    }

    /** Socketing Table: examples of raising a socket with a frame and socketing an LV augment, with their costs. */
    public static final class Socketing extends EmbersNeiHandler {

        public Socketing() {}

        @Override
        String id() {
            return "valiermagic.socketing";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.socketing_table.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            ItemStack host = new ItemStack(net.minecraft.init.Items.iron_pickaxe);
            Object[][] parts = { { new ItemStack(com.valier.magic.embers.Content.socketFrame, 1, 1), 2.0 },
                { new ItemStack(com.valier.magic.embers.Content.superheater, 1, 1), 1.0 },
                { new ItemStack(com.valier.magic.embers.Content.kindledCrystal), 1.0 },
                { new ItemStack(com.valier.magic.embers.Content.socketFrame, 1, 2), 2.0 },
                { new ItemStack(com.valier.magic.embers.Content.socketFrame, 1, 3), 2.0 } };
            for (Object[] pt : parts) {
                ItemStack part = (ItemStack) pt[0];
                int tier = com.valier.magic.socket.SocketHosts.tierOf(part);
                if (part.getItem() instanceof com.valier.magic.embers.hybrid.ItemSocketFrame)
                    tier = part.getItemDamage();
                double f = (Double) pt[1];
                l.add(
                    new Cached(
                        java.util.Arrays.asList(new PositionedStack(host, 51, 6), new PositionedStack(part, 51, 34)),
                        new PositionedStack(host, 111, 24),
                        ember(
                            "valiermagic.embers.nei.both",
                            (int) Math.round(com.valier.magic.embers.hybrid.TileSocketingTable.emberCost(tier) * f),
                            (int) Math
                                .round(com.valier.magic.embers.hybrid.TileSocketingTable.starlightCost(tier) * f))));
            }
            return l;
        }
    }

    /** Starforge: a heat-full host tempered from level 2 to 3 and 3 to 4, with the costs. */
    public static final class Starforge extends EmbersNeiHandler {

        public Starforge() {}

        @Override
        String id() {
            return "valiermagic.starforge";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.starforge.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            for (int lv = com.valier.magic.embers.hybrid.TileStarforge.FIRST_LEVEL; lv
                <= com.valier.magic.embers.hybrid.TileStarforge.LAST_LEVEL; lv++) {
                ItemStack in = new ItemStack(net.minecraft.init.Items.diamond_pickaxe);
                ItemStack out = in.copy();
                in.setStackDisplayName(StatCollector.translateToLocalFormatted("valiermagic.embers.nei.level", lv));
                out.setStackDisplayName(
                    StatCollector.translateToLocalFormatted("valiermagic.embers.nei.level", lv + 1));
                l.add(
                    new Cached(
                        java.util.Collections.singletonList(new PositionedStack(in, 51, 24)),
                        new PositionedStack(out, 111, 24),
                        ember(
                            "valiermagic.embers.nei.both",
                            (int) Math.round(com.valier.magic.embers.hybrid.TileStarforge.emberCost(lv)),
                            (int) Math.round(com.valier.magic.embers.hybrid.TileStarforge.starlightCost(lv)))));
            }
            return l;
        }
    }

    /** Inferno Forge (HV): a host from level 4 to 5 and 5 to 6, for ember and Ember Crystals. */
    public static final class InfernoForge extends EmbersNeiHandler {

        public InfernoForge() {}

        @Override
        String id() {
            return "valiermagic.inferno_forge";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.inferno_forge.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            for (int lv = com.valier.magic.embers.hv.TileInfernoForge.FIRST_LEVEL; lv
                <= com.valier.magic.embers.hv.TileInfernoForge.LAST_LEVEL; lv++) {
                ItemStack in = new ItemStack(net.minecraft.init.Items.diamond_pickaxe);
                ItemStack out = in.copy();
                in.setStackDisplayName(StatCollector.translateToLocalFormatted("valiermagic.embers.nei.level", lv));
                out.setStackDisplayName(
                    StatCollector.translateToLocalFormatted("valiermagic.embers.nei.level", lv + 1));
                List<PositionedStack> ins = new ArrayList<>();
                ins.add(new PositionedStack(in, 42, 24));
                ins.add(
                    new PositionedStack(
                        new ItemStack(
                            com.valier.magic.embers.Content.crystalEmber,
                            com.valier.magic.embers.hv.TileInfernoForge.crystals(lv)),
                        60,
                        24));
                l.add(
                    new Cached(
                        ins,
                        new PositionedStack(out, 111, 24),
                        ember(
                            "valiermagic.embers.nei.ember",
                            (int) Math.round(com.valier.magic.embers.hv.TileInfernoForge.emberCost(lv)))));
            }
            return l;
        }
    }
}
