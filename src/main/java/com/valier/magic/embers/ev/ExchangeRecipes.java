package com.valier.magic.embers.ev;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * The Exchange Tablet's transmutations: a centre item on the tablet and aspect ash on the pedestals around it make a
 * rare Embers part (never a GregTech material). The aspects present choose the recipe (ash of an aspect it doesn't use
 * stops it); it takes exactly its ash, and more of the same stays on the pedestals.
 */
public final class ExchangeRecipes {

    private ExchangeRecipes() {}

    public static final class Recipe {

        public final ItemStack center, output;
        /** Ash of each aspect (iron, copper, lead, silver, Dawnstone). */
        public final int[] aspects;
        public final double ember;

        Recipe(ItemStack center, int[] aspects, ItemStack output, double ember) {
            this.center = center;
            this.aspects = aspects;
            this.output = output;
            this.ember = ember;
        }

        public boolean centerMatches(ItemStack s) {
            if (s == null || s.getItem() != center.getItem()) return false;
            return center.getItemDamage() == OreDictionary.WILDCARD_VALUE
                || center.getItemDamage() == s.getItemDamage();
        }

        /**
         * Does this ash (per aspect) fit the recipe: enough of each aspect it needs, and none of the aspects it doesn't
         * (the aspects on the pedestals choose the transmutation)?
         */
        public boolean covered(int[] have) {
            for (int a = 0; a < aspects.length; a++)
                if (have[a] < aspects[a] || aspects[a] == 0 && have[a] > 0) return false;
            return true;
        }

        public int totalAsh() {
            int n = 0;
            for (int a : aspects) n += a;
            return n;
        }
    }

    private static final List<Recipe> ALL = new ArrayList<>();

    /** {@code aspects}: iron, copper, lead, silver, Dawnstone. */
    public static Recipe add(ItemStack center, ItemStack output, double ember, int... aspects) {
        if (aspects.length != ItemAspectAsh.ASPECTS.length)
            throw new IllegalArgumentException("an exchange recipe names all five aspects");
        Recipe r = new Recipe(center.copy(), aspects.clone(), output.copy(), ember);
        ALL.add(r);
        return r;
    }

    public static List<Recipe> all() {
        return Collections.unmodifiableList(ALL);
    }

    /**
     * The recipe for this centre item that this ash covers, or null; with several, the one needing the most ash (so
     * the bigger work isn't shadowed by a smaller one with the same centre).
     */
    public static Recipe find(ItemStack center, int[] have) {
        Recipe best = null;
        for (Recipe r : ALL)
            if (r.centerMatches(center) && r.covered(have) && (best == null || r.totalAsh() > best.totalAsh()))
                best = r;
        return best;
    }

    /** The first recipe for this centre item, whatever the ash (WAILA's hint), or null. */
    public static Recipe forCenter(ItemStack center) {
        for (Recipe r : ALL) if (r.centerMatches(center)) return r;
        return null;
    }
}
