package com.valier.magic.confluence.athanor;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * One Athanor recipe. Item inputs are {@link Ingredient}s (an ItemStack or an ore name, with a count). Costs are per
 * run
 * of one parallel. Build it with the chained setters, then add it to {@link AthanorRecipes}.
 */
public final class AthanorRecipe {

    /** An item input: an ItemStack or an ore dictionary name, and how many. */
    public static final class Ingredient {

        public final Object item;
        public final int count;

        public Ingredient(Object item, int count) {
            this.item = item;
            this.count = count;
        }
    }

    public final String id;
    public final AthanorMode mode;
    public int minCoil = 1, ticks = 200, quintessence;
    public double ember, starlight;
    public final List<Ingredient> inputs = new ArrayList<>();
    public final List<FluidStack> fluidInputs = new ArrayList<>();
    public final List<ItemStack> outputs = new ArrayList<>();
    public final List<FluidStack> fluidOutputs = new ArrayList<>();
    public IAthanorCondition condition;

    public AthanorRecipe(String id, AthanorMode mode) {
        this.id = id;
        this.mode = mode;
    }

    public AthanorRecipe coil(int minCoil) {
        this.minCoil = minCoil;
        return this;
    }

    public AthanorRecipe ticks(int ticks) {
        this.ticks = ticks;
        return this;
    }

    public AthanorRecipe costs(double ember, double starlight, int quintessenceMb) {
        this.ember = ember;
        this.starlight = starlight;
        this.quintessence = quintessenceMb;
        return this;
    }

    public AthanorRecipe in(Object item, int count) {
        inputs.add(new Ingredient(item, count));
        return this;
    }

    public AthanorRecipe in(FluidStack f) {
        fluidInputs.add(f);
        return this;
    }

    public AthanorRecipe out(ItemStack s) {
        outputs.add(s);
        return this;
    }

    public AthanorRecipe out(FluidStack f) {
        fluidOutputs.add(f);
        return this;
    }

    public AthanorRecipe when(IAthanorCondition c) {
        condition = c;
        return this;
    }
}
