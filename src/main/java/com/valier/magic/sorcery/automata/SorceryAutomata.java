package com.valier.magic.sorcery.automata;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemComponent;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Sorcery's part of the Automata (1.4): the Starlit Mote the Lamplighter leaves, the automaton anima the Attunement
 * Altar attunes, the star-led spirit jobs and automaton kinds (on Embers' {@code confluence.automata} registries), the
 * starlight that feeds Spirit Lanterns, and the companion boons.
 */
public final class SorceryAutomata {

    private SorceryAutomata() {}

    public static BlockStarlitMote starlitMote;
    public static ItemAutomatonAnima automatonAnima;

    /** preInit: blocks and items. */
    public static void preInit() {
        starlitMote = new BlockStarlitMote();
        GameRegistry.registerBlock(starlitMote, null, "starlit_mote"); // no item: only Lamplighters place it
        automatonAnima = new ItemAutomatonAnima();
        GameRegistry.registerItem(automatonAnima, "automaton_anima");
    }

    /**
     * Starlight a Spirit Lantern gathers by itself over {@code ticks} under the open night sky: a quarter of what a
     * Luminous Crafting Table gathers there (Collectors and Relays of the Starlight Network feed it far more, as any
     * starlight handler in their reach). 0 by day, under a roof, or where the sky gives none.
     */
    public static double skyTrickle(net.minecraft.world.World w, int x, int y, int z, int ticks) {
        if (w == null || w.isRemote || !w.canBlockSeeTheSky(x, y + 1, z)) return 0;
        double r = com.valier.magic.sorcery.sky.Gathering
            .rate(w, com.valier.magic.sorcery.sky.SkyEvents.seed(w), x, y, z, ticks);
        return Math.max(0, r) * ticks * 0.25;
    }

    /** init: recipes. */
    public static void init() {
        if (SorceryItems.starlitCrystal == null) throw new IllegalStateException("Sorcery items first");
        AutomataBridge.register(); // the star-led jobs and kinds on Embers' Automata registries
        // EV, when mobile automata open: an EV Starlit Crystal set in Sunsteel with a lens and an EV circuit
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(automatonAnima),
                "PLP",
                "RCR",
                "PcP",
                'P',
                "plateSunsteel",
                'L',
                ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                'R',
                "crystalRock",
                'C',
                new ItemStack(SorceryItems.starlitCrystal, 1, 4),
                'c',
                "circuitData"));
    }
}
