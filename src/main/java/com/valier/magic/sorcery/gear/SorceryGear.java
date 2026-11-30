package com.valier.magic.sorcery.gear;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemComponent;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Sorcery's part of the combined gear (1.3): the sixteen armour sets ({@link StarSets}), the sixteen weapon abilities
 * ({@link StarAbilities}), the twelve gauntlet Forms ({@link StarForms}) and the star baubles ({@link ItemStarVessel}),
 * on Embers' gear API ({@code confluence.gear}).
 */
public final class SorceryGear {

    private SorceryGear() {}

    public static ItemStarVessel starVessel;

    /** preInit: items. */
    public static void preInit() {
        starVessel = new ItemStarVessel();
        GameRegistry.registerItem(starVessel, "star_vessel");
        StarBaubles.register(); // the Cloak, the Astrolabe Circlet, the Eventide Locket
    }

    /** init: the sets, abilities and Forms (Embers' registries), and the recipes. */
    public static void init() {
        StarSets.register();
        StarAbilities.register();
        StarForms.register();
        // two of a grade make the next (Embers' GradeRecipe): larger vessels, faster cloaks, wider circlets, quicker
        // lockets
        com.valier.magic.confluence.gear.EmberBaubles.GRADED
            .addAll(java.util.Arrays.asList(starVessel, StarBaubles.cloak, StarBaubles.circlet, StarBaubles.locket));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(starVessel),
                "PRP",
                "GBG",
                "PCP",
                'P',
                "plateSteel",
                'R',
                "crystalRock",
                'G',
                "blockGlass",
                'B',
                ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                'C',
                "circuitBasic"));
        bauble(StarBaubles.cloak, "plateSunsteel", "circuitData", new ItemStack(net.minecraft.init.Blocks.wool));
        bauble(
            StarBaubles.circlet,
            "plateAstralite",
            "circuitElite",
            ItemComponent.make(ItemComponent.STARMETAL_LENS, 1));
        bauble(StarBaubles.locket, "plateEventide", "circuitSuperconductor", "gemConstellation");
        if (SorceryItems.rockCrystal == null) throw new IllegalStateException("Sorcery items first");
    }

    /** A star bauble: four plates of its age's alloy, its age's circuit and its heart (GT parts in every recipe). */
    static void bauble(ItemStarBauble b, String plate, String circuit, Object heart) {
        GameRegistry.addRecipe(
            new ShapedOreRecipe(new ItemStack(b), "P P", "PHP", " C ", 'P', plate, 'H', heart, 'C', circuit));
    }
}
