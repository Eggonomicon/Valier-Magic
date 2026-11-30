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
