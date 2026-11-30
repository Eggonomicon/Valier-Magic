package com.valier.magic.confluence.alchemy;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorMode;
import com.valier.magic.confluence.athanor.AthanorRecipe;
import com.valier.magic.confluence.athanor.AthanorRecipes;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.embers.Content;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTUtility;

/**
 * GT distillation of the magic fluids, ember side (1.2; the user's idea, with Sorcery's star side). GT splits liquid
 * ember in bulk; the Athanor's Calcination still picks the aspect:
 * <ul>
 * <li><b>Liquid Ember</b>: a GT Fluid Extractor draws 144 mB from an Ember Shard, 864 mB from an Ember Crystal.</li>
 * <li><b>Distillation Tower</b> (HV): 1,000 mB into 500 mB Bright Fraction (iron, silver, Dawnstone) and 300 mB Ashen
 * Fraction (copper, lead) and a little Ember Grit. <b>Distillery</b> (HV): one fraction, less of it.</li>
 * <li><b>Calcination</b> (coils HV+): a metal dust and 250 mB of its fraction give four salts (the dust route gives one
 * for four dusts).</li>
 * <li><b>Elixir bases</b> (LCR) from Sorcery's star fractions: Elixir Base (Dawn or Dusk and Glycerol, HV) doubles the
 * Conjoining Vessel's essence and the Athanor's essence Conjunction; Oil Base (Midnight and Seed Oil, EV) doubles the
 * oils. Without Sorcery's fractions the LCR recipes are left out.</li>
 * </ul>
 */
public final class EmberDistillation {

    private EmberDistillation() {}

    public static Fluid liquidEmber, bright, ashen, elixirBase, oilBase;
    public static final int SHARD_MB = 144, CRYSTAL_MB = 864;
    /** The Athanor's recipe ids this adds (self-tests). */
    public static final List<String> RECIPES = new ArrayList<>();

    /** preInit. */
    public static void register() {
        liquidEmber = fluid("liquid_ember", 0xFF7A20, 8, 1400);
        bright = fluid("fraction_bright", 0xFFD890, 6, 1000);
        ashen = fluid("fraction_ashen", 0x9A6A4A, 2, 1200);
        elixirBase = fluid("elixir_base", 0xE8E0F0, 3, 1100);
        oilBase = fluid("oil_base", 0xC8A050, 1, 1600);
    }

    /** A plain fluid tinted by its colour (the essence icons, set on the client). */
    static Fluid fluid(String name, int colour, int light, int viscosity) {
        Fluid f = new Fluid(name) {

            @Override
            public int getColor() {
                return 0xFF000000 | colour;
            }
        }.setLuminosity(light)
            .setViscosity(viscosity)
            .setUnlocalizedName("valiermagic." + name);
        if (!FluidRegistry.registerFluid(f)) f = FluidRegistry.getFluid(name);
        return f;
    }

    public static List<Fluid> all() {
        List<Fluid> l = new ArrayList<>();
        for (Fluid f : new Fluid[] { liquidEmber, bright, ashen, elixirBase, oilBase }) if (f != null) l.add(f);
        return l;
    }

    /** The fraction that carries an ember aspect: Bright for iron, silver and Dawnstone; Ashen for copper and lead. */
    public static Fluid fractionOf(Aspect ember) {
        return ember == Aspect.COPPER || ember == Aspect.LEAD ? ashen : bright;
    }

    /** postInit: GT's recipes, then the Athanor's. */
    public static void machines() {
        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Content.shardEmber))
            .fluidOutputs(new FluidStack(liquidEmber, SHARD_MB))
            .duration(2 * 20)
            .eut(30)
            .addTo(RecipeMaps.fluidExtractionRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Content.crystalEmber))
            .fluidOutputs(new FluidStack(liquidEmber, CRYSTAL_MB))
            .duration(8 * 20)
            .eut(30)
            .addTo(RecipeMaps.fluidExtractionRecipes);
        GTValues.RA.stdBuilder()
            .fluidInputs(new FluidStack(liquidEmber, 1000))
            .fluidOutputs(new FluidStack(bright, 500), new FluidStack(ashen, 300))
            .itemOutputs(new ItemStack(Content.dustEmber))
            .duration(20 * 20)
            .eut(480)
            .addTo(RecipeMaps.distillationTowerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(GTUtility.getIntegratedCircuit(1))
            .fluidInputs(new FluidStack(liquidEmber, 1000))
            .fluidOutputs(new FluidStack(bright, 350))
            .duration(16 * 20)
            .eut(480)
            .addTo(RecipeMaps.distilleryRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(GTUtility.getIntegratedCircuit(2))
            .fluidInputs(new FluidStack(liquidEmber, 1000))
            .fluidOutputs(new FluidStack(ashen, 200))
            .duration(16 * 20)
            .eut(480)
            .addTo(RecipeMaps.distilleryRecipes);
        // elixir bases from Sorcery's fractions (left out in a build without them)
        for (String star : new String[] { "fraction_dawn", "fraction_dusk" }) {
            Fluid f = FluidRegistry.getFluid(star);
            if (f != null) GTValues.RA.stdBuilder()
                .itemInputs(GTUtility.getIntegratedCircuit(1))
                .fluidInputs(new FluidStack(f, 250), Materials.Glycerol.getFluid(250))
                .fluidOutputs(new FluidStack(elixirBase, 500))
                .duration(10 * 20)
                .eut(480)
                .addTo(RecipeMaps.multiblockChemicalReactorRecipes);
        }
        Fluid midnight = FluidRegistry.getFluid("fraction_midnight");
        if (midnight != null) GTValues.RA.stdBuilder()
            .itemInputs(GTUtility.getIntegratedCircuit(2))
            .fluidInputs(new FluidStack(midnight, 250), Materials.SeedOil.getFluid(250))
            .fluidOutputs(new FluidStack(oilBase, 500))
            .duration(10 * 20)
            .eut(1920)
            .addTo(RecipeMaps.multiblockChemicalReactorRecipes);
        athanor();
    }

    static void add(AthanorRecipe r) {
        AthanorRecipes.add(r);
        RECIPES.add(r.id);
    }

    static void athanor() {
        Aspect[] ember = { Aspect.IRON, Aspect.COPPER, Aspect.LEAD, Aspect.SILVER, Aspect.DAWNSTONE };
        String[] dusts = { "dustIron", "dustCopper", "dustLead", "dustSilver", "dustDawnstone" };
        for (int i = 0; i < ember.length; i++) add(
            new AthanorRecipe("confluence.calcine." + ember[i].id + ".fraction", AthanorMode.CALCINATION).coil(3)
                .ticks(80)
                .costs(800, 0, 0)
                .in(dusts[i], 1)
                .in(new FluidStack(fractionOf(ember[i]), 250))
                .out(AthanorRecipesEmbers.salt(ember[i], 4)));
        for (Essences.Essence e : Essences.all()) {
            add(
                new AthanorRecipe(
                    "confluence.essence." + e.star.id + "." + e.ember.id + ".base",
                    AthanorMode.CONJUNCTION).coil(Math.max(3, e.star.age))
                        .ticks(200)
                        .costs(800 * e.star.age, 50 * e.star.age, 0)
                        .in(AthanorRecipesEmbers.salt(e.star, 1), 1)
                        .in(AthanorRecipesEmbers.salt(e.ember, 1), 1)
                        .in(new FluidStack(elixirBase, 250))
                        .out(new FluidStack(e, 2000)));
            ItemStack oils = Oils.ItemOil.of(e.star, Essences.level(e));
            oils.stackSize = 8;
            add(
                new AthanorRecipe("confluence.oil." + e.star.id + "." + e.ember.id + ".base", AthanorMode.CONJUNCTION)
                    .coil(Math.max(4, e.star.age))
                    .ticks(60)
                    .costs(200, 0, 0)
                    .in(new FluidStack(e, 250))
                    .in(new FluidStack(oilBase, 250))
                    .in(new ItemStack(AthanorContent.emberglass), 1)
                    .out(oils));
        }
    }
}
