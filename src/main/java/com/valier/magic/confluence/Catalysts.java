package com.valier.magic.confluence;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.item.ItemStack;

/**
 * Catalysts (1.5): items that make a run cheaper when they sit with it, never needed for it (Sorcery's Starfall Cinder:
 * 0.75 from IV). Registered once at init.
 * <ul>
 * <li><b>Athanor:</b> a catalyst in an input bus, with coils of its age or later, lowers the run's ember and starlight
 * by its factor; one is used up when the run starts.</li>
 * <li><b>Circles:</b> a catalyst on a plinth of a circle of its age or later lowers a Working's ember, starlight and
 * Quintessence by its factor; one is used up when the Working starts. Rites never see catalysts among their foci, and
 * Vigils pay full price.</li>
 * </ul>
 */
public final class Catalysts {

    private Catalysts() {}

    public static final class Catalyst {

        public final Predicate<ItemStack> is;
        public final double factor;
        public final int minAge;

        Catalyst(Predicate<ItemStack> is, double factor, int minAge) {
            this.is = is;
            this.factor = factor;
            this.minAge = minAge;
        }
    }

    static final List<Catalyst> ALL = new CopyOnWriteArrayList<>();

    /** A catalyst from IV. */
    public static void register(Predicate<ItemStack> is, double factor) {
        register(is, factor, 5);
    }

    public static void register(Predicate<ItemStack> is, double factor, int minAge) {
        ALL.add(new Catalyst(is, Math.max(0.1, Math.min(1, factor)), minAge));
    }

    /** The catalyst this stack is (at any age), or null. */
    public static Catalyst of(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        for (Catalyst c : ALL) if (c.is.test(s)) return c;
        return null;
    }

    public static boolean is(ItemStack s) {
        return of(s) != null;
    }

    /** The lowest factor these stacks give at this age (1 if none). */
    public static double best(Iterable<ItemStack> stacks, int age) {
        double f = 1;
        for (ItemStack s : stacks) {
            Catalyst c = of(s);
            if (c != null && age >= c.minAge) f = Math.min(f, c.factor);
        }
        return f;
    }
}
