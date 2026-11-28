package com.valier.magic.sorcery.altar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;

/** The Luminous Crafting Table's recipes (filled by {@link com.valier.magic.sorcery.recipe.SorceryRecipes}). */
public final class AltarRecipes {

    private AltarRecipes() {}

    private static final List<AltarRecipe> RECIPES = new ArrayList<>();

    public static AltarRecipe add(AltarRecipe r) {
        RECIPES.add(r);
        return r;
    }

    public static List<AltarRecipe> all() {
        return Collections.unmodifiableList(RECIPES);
    }

    public static AltarRecipe byId(String id) {
        for (AltarRecipe r : RECIPES) if (r.id.equals(id)) return r;
        return null;
    }

    public static AltarRecipe find(ItemStack[] grid) {
        for (AltarRecipe r : RECIPES) if (r.matches(grid)) return r;
        return null;
    }
}
