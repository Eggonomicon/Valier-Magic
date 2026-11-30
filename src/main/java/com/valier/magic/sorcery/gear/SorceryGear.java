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
    }

    /** init: the sets, abilities and Forms (Embers' registries), and the recipes. */
    public static void init() {
        StarSets.register();
        StarAbilities.register();
        StarForms.register();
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
        if (SorceryItems.rockCrystal == null) throw new IllegalStateException("Sorcery items first");
    }
}
