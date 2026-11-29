package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.luv.ItemEmberCartridge;
import com.valier.magic.embers.luv.LuvConfig;
import com.valier.magic.embers.luv.LuvContent;
import com.valier.magic.embers.luv.TileDawnReactor;
import com.valier.magic.embers.recipe.EmberValues;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;

/**
 * The LuV pages in NEI: what the Dawn Reactor makes of each fuel and the coolant it takes, the Ember Charger filling a
 * cartridge, and the hammer and excavator assembled at the Dawnstone Anvil. Registered by the LuV age. (The assembly
 * line and assembler recipes are GregTech's own pages.)
 */
public final class LuvNeiHandlers {

    private LuvNeiHandlers() {}

    public static void register() {
        add(new DawnReactor(), new ItemStack(LuvContent.dawnReactor));
        add(new Charger(), new ItemStack(LuvContent.emberCharger));
        add(new AoeAssembly(), new ItemStack(Content.dawnstoneAnvil));
    }

    private static void add(EmbersNeiHandler h, ItemStack machine) {
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(machine, h);
    }

    /** Fuel and starlight coolant to ember (shown with the reactor as its result; found by the fuel or the reactor). */
    public static final class DawnReactor extends EmbersNeiHandler {

        public DawnReactor() {}

        @Override
        String id() {
            return "valiermagic.dawn_reactor";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.dawn_reactor.name";
        }

        @Override
        public void loadCraftingRecipes(ItemStack result) {
            // it makes ember, not items: its pages open from the fuel, the reactor (catalyst) or the overlay id
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            List<ItemStack> fuels = new ArrayList<>();
            fuels.add(new ItemStack(Content.shardEmber));
            fuels.add(new ItemStack(Content.crystalEmber));
            if (EvContent.wildfireCore != null) fuels.add(new ItemStack(EvContent.wildfireCore));
            for (ItemStack f : fuels) {
                double v = EmberValues.get(f);
                if (v <= 0) continue;
                l.add(
                    new Cached(
                        Collections.singletonList(new PositionedStack(f, 51, 24)),
                        new PositionedStack(new ItemStack(LuvContent.dawnReactor), 111, 24),
                        StatCollector.translateToLocalFormatted(
                            "valiermagic.embers.luv.nei.reactor",
                            Math.round(TileDawnReactor.yieldOf(v)),
                            Math.round(TileDawnReactor.coolantFor(v)))));
            }
            return l;
        }
    }

    /** An empty Ember Cartridge filled at the Ember Charger. */
    public static final class Charger extends EmbersNeiHandler {

        public Charger() {}

        @Override
        String id() {
            return "valiermagic.ember_charger";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.ember_charger.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            ItemStack empty = new ItemStack(LuvContent.emberCartridge), full = empty.copy();
            ItemEmberCartridge c = (ItemEmberCartridge) LuvContent.emberCartridge;
            c.addEmber(full, c.getEmberCapacity(full), false);
            ItemStack jar = new ItemStack(Content.emberJar);
            l.add(
                new Cached(
                    Arrays.asList(new PositionedStack(empty, 51, 15), new PositionedStack(jar, 51, 33)),
                    new PositionedStack(full, 111, 24),
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.luv.nei.charger",
                        Math.round(LuvConfig.chargerRate))));
            return l;
        }
    }

    /** A hammer or excavator head, a binding and a handle struck together at the Dawnstone Anvil. */
    public static final class AoeAssembly extends EmbersNeiHandler {

        public AoeAssembly() {}

        @Override
        String id() {
            return "valiermagic.forged_aoe";
        }

        @Override
        String nameKey() {
            return "valiermagic.embers.luv.nei.aoe";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            for (String m : ToolParts.EXTRA_HEAD_SAMPLES)
                for (int k : new int[] { ToolParts.HEAD_HAMMER, ToolParts.HEAD_EXCAVATOR }) {
                    ItemStack tool = ForgedTools.make(k, m, m, m);
                    if (tool == null) continue;
                    l.add(
                        new Cached(
                            Arrays.asList(
                                new PositionedStack(ToolParts.make(k, m), 33, 24),
                                new PositionedStack(ToolParts.make(ToolParts.BINDING, m), 51, 6),
                                new PositionedStack(ToolParts.make(ToolParts.HANDLE, m), 51, 42)),
                            new PositionedStack(tool, 111, 24),
                            StatCollector.translateToLocal("valiermagic.embers.luv.nei.strike")));
                }
            return l;
        }
    }
}
