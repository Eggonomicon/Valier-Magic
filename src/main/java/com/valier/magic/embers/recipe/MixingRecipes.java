package com.valier.magic.embers.recipe;

import java.util.ArrayList;
import java.util.List;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * Mixer Centrifuge recipes, per tick: Dawnstone 4 copper + 4 gold -> 8 (as Embers; Dawnstone exists nowhere else in the
 * Steam Age) and bronze 6 copper + 2 tin -> 6 (GTNH's hand-mixing ratio 4 -> 3; the lossless 4 -> 4 stays with GT's
 * mixer). Electrum is left out: in GTNH it is LV-mixer only.
 */
public final class MixingRecipes {

    private MixingRecipes() {}

    public static final class Recipe {

        public final FluidStack[] inputs;
        public final FluidStack output;

        Recipe(FluidStack output, FluidStack... inputs) {
            this.output = output;
            this.inputs = inputs;
        }
    }

    static final List<Recipe> RECIPES = new ArrayList<>();

    public static void init() {
        RECIPES.clear();
        Fluid cu = MeltingRecipes.fluidOf("Copper"), au = MeltingRecipes.fluidOf("Gold"),
            sn = MeltingRecipes.fluidOf("Tin"), bz = MeltingRecipes.fluidOf("Bronze"),
            dawn = MeltingRecipes.fluidOf("Dawnstone");
        if (cu != null && au != null && dawn != null)
            RECIPES.add(new Recipe(new FluidStack(dawn, 8), new FluidStack(cu, 4), new FluidStack(au, 4)));
        if (cu != null && sn != null && bz != null)
            RECIPES.add(new Recipe(new FluidStack(bz, 6), new FluidStack(cu, 6), new FluidStack(sn, 2)));
    }

    public static List<Recipe> all() {
        return RECIPES;
    }

    /** The first recipe whose every input is in the tanks in full. */
    public static Recipe find(FluidTank[] tanks) {
        outer: for (Recipe r : RECIPES) {
            for (FluidStack need : r.inputs) {
                int have = 0;
                for (FluidTank t : tanks) if (t.getFluid() != null && t.getFluid()
                    .isFluidEqual(need)) have += t.getFluidAmount();
                if (have < need.amount) continue outer;
            }
            return r;
        }
        return null;
    }
}
