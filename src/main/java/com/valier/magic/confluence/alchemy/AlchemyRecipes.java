package com.valier.magic.confluence.alchemy;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorMode;
import com.valier.magic.confluence.athanor.AthanorRecipe;
import com.valier.magic.confluence.athanor.AthanorRecipes;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.embers.recipe.EmbersRecipes;

import gregtech.api.enums.ItemList;

/**
 * The elixirs' recipes (1.2):
 * <ul>
 * <li>Athanor Conjunction: a star salt, an ember salt, a salt dust and 25 mB of Quintessence into 1,000 mB of their
 * essence (the coil at least the star aspect's age);</li>
 * <li>Athanor Conjunction: 250 mB of an essence and an Emberglass into 4 Essence Oils;</li>
 * <li>crafting: the Ampoule, the Conjoining Vessel (LV) and the Vapour Censer (HV).</li>
 * </ul>
 */
public final class AlchemyRecipes {

    private AlchemyRecipes() {}

    /** init. */
    public static void crafting() {
        EmbersCrops.crafting();
        ItemStack glass = new ItemStack(AthanorContent.emberglass);
        EmbersRecipes.shaped(new ItemStack(AlchemyContent.ampoule), " R ", "G G", " G ", 'R', "ringSteel", 'G', glass);
        EmbersRecipes.shaped(
            new ItemStack(AlchemyContent.vessel),
            "PGP",
            "CHC",
            "PDP",
            'P',
            "plateSteel",
            'G',
            glass,
            'C',
            "circuitBasic",
            'H',
            new ItemStack(Items.cauldron),
            'D',
            "plateDawnstone");
        EmbersRecipes.shaped(
            new ItemStack(AlchemyContent.censer),
            "PGP",
            "CHC",
            "PDP",
            'P',
            "plateStainlessSteel",
            'G',
            glass,
            'C',
            "circuitAdvanced",
            'H',
            ItemList.Hull_HV.get(1),
            'D',
            "plateDawnstone");
    }

    /** postInit (after the salts exist). */
    public static void athanor() {
        EmbersCrops.machines();
        for (Essences.Essence e : Essences.all()) {
            AthanorRecipes.add(
                new AthanorRecipe("confluence.essence." + e.star.id + "." + e.ember.id, AthanorMode.CONJUNCTION)
                    .coil(Math.max(1, e.star.age))
                    .ticks(200)
                    .costs(800 * e.star.age, 50 * e.star.age, 25)
                    .in(AthanorRecipesEmbers.salt(e.star, 1), 1)
                    .in(AthanorRecipesEmbers.salt(e.ember, 1), 1)
                    .in("dustSalt", 1)
                    .out(new FluidStack(e, 1000)));
            ItemStack oils = Oils.ItemOil.of(e.star, Essences.level(e));
            oils.stackSize = 4;
            AthanorRecipes.add(
                new AthanorRecipe("confluence.oil." + e.star.id + "." + e.ember.id, AthanorMode.CONJUNCTION)
                    .coil(Math.max(1, e.star.age))
                    .ticks(60)
                    .costs(200, 0, 0)
                    .in(new FluidStack(e, 250))
                    .in(new ItemStack(AthanorContent.emberglass), 1)
                    .out(oils));
        }
        EmberDistillation.machines(); // after the essences' own recipes, so those match first
    }
}
