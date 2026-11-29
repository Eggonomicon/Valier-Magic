package com.valier.magic.confluence;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * What a rite needs and makes, for its NEI page and Codex page. Immutable; the {@code with...} methods return a copy.
 * Ingredients are an {@link ItemStack} or an ore dictionary name ({@link String}).
 */
public final class RiteInfo {

    /** The item on the stone, or null for none. */
    public final Object centre;
    /** The plinths' items, any order. */
    public final List<Object> foci;
    /** Workings: the items it makes. */
    public final List<ItemStack> outputs;
    /** Workings: the fluid it makes (Quintessence), or null. */
    public final FluidStack fluidOutput;
    /** Lang key of the conditions line ("at night, under open sky"), or null. */
    public final String conditions;

    public RiteInfo(Object centre, List<Object> foci, List<ItemStack> outputs, FluidStack fluidOutput,
        String conditions) {
        this.centre = centre;
        this.foci = Collections.unmodifiableList(new ArrayList<>(foci));
        this.outputs = Collections.unmodifiableList(new ArrayList<>(outputs));
        this.fluidOutput = fluidOutput;
        this.conditions = conditions;
    }

    /** A rite with this centre (ItemStack, ore name or null) and these foci. */
    public static RiteInfo of(Object centre, Object... foci) {
        return new RiteInfo(centre, Arrays.asList(foci), Collections.emptyList(), null, null);
    }

    public RiteInfo withOutputs(ItemStack... out) {
        return new RiteInfo(centre, foci, Arrays.asList(out), fluidOutput, conditions);
    }

    public RiteInfo withFluid(FluidStack fluid) {
        return new RiteInfo(centre, foci, outputs, fluid, conditions);
    }

    public RiteInfo withConditions(String langKey) {
        return new RiteInfo(centre, foci, outputs, fluidOutput, langKey);
    }
}
