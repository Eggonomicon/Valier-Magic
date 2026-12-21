package com.valier.magic.fae.genetics;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.World;

import com.valier.magic.fae.FaeConfig;

/**
 * Fae breeding with no dice (1.9, CropsNH style). When a Sovereign leaves its young, every one of them (the Heir and
 * the Sprites) has the same genome, with both copies alike, so nothing is hidden:
 * <ul>
 * <li>Species: the Bower's target. A pair with mutations offers each result, plus "keep" (the Sovereign's own
 * species); the first result is the default. A mutation happens when its condition is met as the young are left (in a
 * powered Bower: when its {@link Catalyst} block is under the Bower); otherwise the young keep the Sovereign's
 * species.</li>
 * <li>Lifespan, glamour, brood, reach and weather: the better of the two parents; when both are the same, one step
 * better ({@link FaeConfig#equalStep}), up to the trait's best.</li>
 * <li>Haunt, hours, boon and fancy: the Sovereign's; after a mutation, the new species' own.</li>
 * </ul>
 */
public final class FaeBreeding {

    private FaeBreeding() {}

    /** Traits where a higher allele is better (the "better parent" rule). */
    static final Trait[] RANKED = { Trait.LIFESPAN, Trait.GLAMOUR, Trait.BROOD, Trait.REACH, Trait.WEATHER };

    /** Traits taken whole from the Sovereign (or the new species). */
    static final Trait[] KEPT = { Trait.HAUNT, Trait.HOURS, Trait.BOON, Trait.FANCY };

    /** The target value meaning "keep the Sovereign's species". */
    public static final String KEEP = "keep";

    /** One choice on the Bower's target button: a mutation, or keep ({@code mutation} null). */
    public static final class Target {

        public final FaeMutations.Mutation mutation;
        public final FaeSpecies species;

        Target(FaeMutations.Mutation m, FaeSpecies s) {
            this.mutation = m;
            this.species = s;
        }

        public String key() {
            return mutation == null ? KEEP : species.key;
        }
    }

    /** The choices for a pair: each mutation's result (first row of each result), then keep. */
    public static List<Target> targets(FaeSpecies sovereign, FaeSpecies mate) {
        List<Target> out = new ArrayList<>(3);
        if (sovereign == null) return out;
        if (mate != null && mate != sovereign) {
            for (FaeMutations.Mutation m : FaeMutations.of(sovereign.index, mate.index)) {
                boolean dup = false;
                for (Target t : out) dup |= t.species == m.result;
                if (!dup) out.add(new Target(m, m.result));
            }
        }
        out.add(new Target(null, sovereign));
        return out;
    }

    /** The choice {@code key} names, or the first when it names none of them. */
    public static Target pick(List<Target> ts, String key) {
        if (ts.isEmpty()) return null;
        if (key != null && !key.isEmpty()) for (Target t : ts) if (t.key()
            .equals(key)) return t;
        return ts.get(0);
    }

    /** The index of the choice {@code key} names (0 when none). */
    public static int index(List<Target> ts, String key) {
        Target p = pick(ts, key);
        return p == null ? 0 : Math.max(0, ts.indexOf(p));
    }

    /**
     * Whether the target's mutation happens at the Bower: its condition (a plain Bower) or its block under the Bower
     * (a powered one). Keep always "happens".
     */
    public static boolean met(Target t, FaeMutations.Place place, boolean powered) {
        if (t == null || t.mutation == null) return true;
        if (place == null) return false;
        if (powered) {
            Catalyst c = Catalyst.forCondition(t.mutation.condition);
            if (c != null) return c.under(place.world, place.x, place.y, place.z);
            // Conditions with no block (anywhere, backlash) are checked as they are.
        }
        return t.mutation.condition.met(place);
    }

    /** The young's genome: {@code species} with the traits as the class comment says. */
    public static FaeGenome young(FaeGenome sovereign, FaeGenome mate, FaeSpecies species) {
        if (mate == null) mate = sovereign;
        FaeSpecies own = sovereign.species();
        boolean mutated = species != null && species != own;
        if (species == null) species = own;
        int[] g = mutated ? species.defaults.clone() : new int[Trait.COUNT];
        g[Trait.SPECIES.ordinal()] = species.index;
        if (!mutated) for (Trait t : KEPT) g[t.ordinal()] = sovereign.shown(t);
        for (Trait t : RANKED) g[t.ordinal()] = ranked(t, sovereign.shown(t), mate.shown(t));
        return new FaeGenome(g, g.clone());
    }

    static int ranked(Trait t, int a, int b) {
        int v = Math.max(a, b);
        if (a == b) v += Math.max(0, FaeConfig.equalStep);
        return t.clamp(v);
    }

    /** For WAILA and the Lens: "Petal" or "Petal (needs: Block of Lapis under)". */
    public static String describe(Target t, boolean powered) {
        if (t == null) return "";
        String n = t.species.localName();
        if (t.mutation == null) return n;
        String need;
        Catalyst c = powered ? Catalyst.forCondition(t.mutation.condition) : null;
        if (c != null) need = net.minecraft.util.StatCollector
            .translateToLocalFormatted("valiermagic.fairy.target.under", c.displayName());
        else need = t.mutation.condition.describe();
        return n + " (" + need + ")";
    }

    /** A place for the checks, from a Bower's world and spot. */
    public static FaeMutations.Place place(World w, int x, int y, int z, int hauntMask) {
        return new FaeMutations.Place(w, x, y, z, hauntMask, 1.0);
    }
}
