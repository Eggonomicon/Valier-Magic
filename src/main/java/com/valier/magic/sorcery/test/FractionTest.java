package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.sorcery.fluid.SorceryFluids;
import com.valier.magic.sorcery.fluid.StarFractions;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.machine.TileLightwell;

import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * {@code sorcery.fractions} (1.2): the three fractions of liquid starlight are fluids; GT's Distillation Tower (two
 * recipes, the second from EV with the Midnight Fraction) and Distillery (one fraction each) make them; every recipe
 * gives back less than it takes; Stardust is a Lightwell catalyst at a tenth of a crystal.
 */
final class FractionTest {

    private FractionTest() {}

    static void run() {
        check(
            FluidRegistry.getFluid("dawnfraction") == StarFractions.dawn
                && FluidRegistry.getFluid("duskfraction") == StarFractions.dusk
                && FluidRegistry.getFluid("midnightfraction") == StarFractions.midnight,
            "the Dawn, Dusk and Midnight Fractions are fluids");
        int tower = count(RecipeMaps.distillationTowerRecipes), distillery = count(RecipeMaps.distilleryRecipes);
        check(tower == 2, "two Distillation Tower recipes for liquid starlight (" + tower + ")");
        check(distillery == 3, "three Distillery recipes, one fraction each (" + distillery + ")");
        boolean midnightEv = false;
        for (GTRecipe r : RecipeMaps.distillationTowerRecipes.getAllRecipes()) {
            if (!fromStarlight(r)) continue;
            for (FluidStack f : r.mFluidOutputs)
                if (f != null && f.getFluid() == StarFractions.midnight && r.mEUt >= 1920) midnightEv = true;
        }
        check(midnightEv, "the Midnight Fraction only from an EV tower recipe");
        check(
            TileLightwell.chargeOf(ItemComponent.make(ItemComponent.STARDUST, 1)) == 80,
            "Stardust is a Lightwell catalyst (80 mB)");
    }

    static boolean fromStarlight(GTRecipe r) {
        return r.mFluidInputs != null && r.mFluidInputs.length > 0
            && r.mFluidInputs[0] != null
            && r.mFluidInputs[0].getFluid() == SorceryFluids.liquidStarlight;
    }

    /** The recipes that take liquid starlight; each must give back less fluid than it takes. */
    static int count(RecipeMap<?> map) {
        int n = 0;
        for (GTRecipe r : map.getAllRecipes()) {
            if (!fromStarlight(r)) continue;
            n++;
            int out = 0;
            for (FluidStack f : r.mFluidOutputs) if (f != null) out += f.amount;
            check(
                out < r.mFluidInputs[0].amount,
                "a starlight recipe loses some (" + out + " of " + r.mFluidInputs[0].amount + " mB back)");
        }
        return n;
    }
}
