package com.valier.magic.fae.mirror;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.genetics.Catalyst;

import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.EnumBeeChromosome;
import forestry.api.apiculture.IAlleleBeeSpecies;
import forestry.api.apiculture.IBeeGenome;
import forestry.api.apiculture.IBeeMutation;
import forestry.api.core.EnumHumidity;
import forestry.api.core.EnumTemperature;
import forestry.api.genetics.AlleleManager;
import forestry.api.genetics.EnumTolerance;
import forestry.api.genetics.IAllele;
import forestry.api.genetics.IAlleleArea;
import forestry.api.genetics.IAlleleBoolean;
import forestry.api.genetics.IAlleleFloat;
import forestry.api.genetics.IAlleleInteger;
import forestry.api.genetics.IAlleleTolerance;
import forestry.api.genetics.IChromosomeType;
import forestry.api.genetics.IMutation;
import forestry.api.genetics.IMutationCondition;

/**
 * Bee fairies bred with no dice (1.9), the same rules as the native fae ({@code genetics.FaeBreeding}): the Bower's
 * target picks the species (each mutation the pair has, then keep); every young fairy has the same genome, both copies
 * alike. Ranked traits (speed, lifespan, fertility, flowering, territory, the tolerances and the yes/no traits) take
 * the better parent, one step better when both are the same; the rest (flowers, effect) the Heir's, or after a
 * mutation the new species' own.
 * <p>
 * A mutation happens when the bee mod's own conditions hold (a plain Bower). In a powered Bower one block under it
 * stands in for them: the mutation's own block when it asks for one, else the block for its first climate, biome or
 * daytime condition (the table below). Conditions with no block (a dimension, a date, a research, a running machine)
 * are still checked as the bee mod wrote them.
 */
public final class MirrorBreed {

    private MirrorBreed() {}

    public static final String KEEP = "keep";

    public static final class Target {

        public final IBeeMutation mutation;
        public final IAlleleBeeSpecies species;

        Target(IBeeMutation m, IAlleleBeeSpecies s) {
            this.mutation = m;
            this.species = s;
        }

        public String key() {
            return mutation == null ? KEEP : species.getUID();
        }
    }

    /** The choices for a pair: each mutation's result (once each), then keep. */
    public static List<Target> targets(IAlleleBeeSpecies a, IAlleleBeeSpecies b) {
        List<Target> out = new ArrayList<>(3);
        if (a == null) return out;
        if (b != null && b != a) {
            for (IMutation m : BeeManager.beeRoot.getCombinations(a, b, false)) {
                if (!(m instanceof IBeeMutation bm)) continue;
                IAllele r = m.getTemplate()[EnumBeeChromosome.SPECIES.ordinal()];
                if (!(r instanceof IAlleleBeeSpecies rs)) continue;
                boolean dup = false;
                for (Target t : out) dup |= t.species == rs;
                if (!dup) out.add(new Target(bm, rs));
            }
        }
        out.add(new Target(null, a));
        return out;
    }

    public static Target pick(List<Target> ts, String key) {
        if (ts.isEmpty()) return null;
        if (key != null && !key.isEmpty()) for (Target t : ts) if (t.key()
            .equals(key)) return t;
        return ts.get(0);
    }

    public static int index(List<Target> ts, String key) {
        Target p = pick(ts, key);
        return p == null ? 0 : Math.max(0, ts.indexOf(p));
    }

    /** Whether the target's mutation happens at the Bower now. */
    public static boolean met(Target t, BowerHousing housing, IBeeGenome g0, IBeeGenome g1, boolean powered) {
        if (t == null || t.mutation == null) return true;
        IAllele a0 = g0.getPrimary(), a1 = (g1 == null ? g0 : g1).getPrimary();
        if (g1 == null) g1 = g0;
        if (!powered) {
            try {
                return t.mutation.getChance(housing, (IAlleleBeeSpecies) a0, (IAlleleBeeSpecies) a1, g0, g1) > 0;
            } catch (RuntimeException e) {
                return false;
            }
        }
        List<IMutationCondition> cs = conditions(t.mutation);
        if (cs == null) {
            // Not Forestry's own mutation class: its conditions can't be read, so they are checked as they are.
            try {
                return t.mutation.getChance(housing, (IAlleleBeeSpecies) a0, (IAlleleBeeSpecies) a1, g0, g1) > 0;
            } catch (RuntimeException e) {
                return false;
            }
        }
        World w = housing.getWorld();
        net.minecraft.util.ChunkCoordinates c = housing.getCoordinates();
        Catalyst cat = catalyst(cs);
        if (cat != null && !cat.under(w, c.posX, c.posY, c.posZ)) return false;
        for (IMutationCondition mc : cs) {
            if (mappable(mc)) continue;
            try {
                if (mc.getChance(w, c.posX, c.posY, c.posZ, a0, a1, g0, g1, housing) <= 0) return false;
            } catch (RuntimeException e) {
                return false;
            }
        }
        return true;
    }

    /** The block a powered Bower needs under it for this mutation (null: none). */
    public static Catalyst catalyst(IBeeMutation m) {
        List<IMutationCondition> cs = conditions(m);
        return cs == null ? null : catalyst(cs);
    }

    static Catalyst catalyst(List<IMutationCondition> cs) {
        for (IMutationCondition c : cs) {
            String n = c.getClass()
                .getSimpleName();
            if (n.equals("MutationConditionRequiresResource")) {
                Object o = field(c, "blockRequired");
                if (o instanceof ItemStack s && s.getItem() != null) {
                    Block b = Block.getBlockFromItem(s.getItem());
                    if (b != null && b != Blocks.air) return Catalyst.of(b, s.getItemDamage());
                }
            } else if (n.equals("MutationConditionRequiresResourceOreDict")) {
                Object o = field(c, "oreDictId");
                if (o instanceof Integer id) return Catalyst.ore(OreDictionary.getOreName(id));
            }
        }
        for (IMutationCondition c : cs) {
            Catalyst k = climate(c);
            if (k != null) return k;
        }
        return null;
    }

    /** Whether a powered Bower's block stands in for this condition (else it is checked as written). */
    static boolean mappable(IMutationCondition c) {
        String n = c.getClass()
            .getSimpleName();
        return n.startsWith("MutationConditionRequiresResource") || climate(c) != null;
    }

    static Catalyst climate(IMutationCondition c) {
        String n = c.getClass()
            .getSimpleName();
        switch (n) {
            case "MutationConditionTemperature": {
                Object o = field(c, "minTemperature");
                return o instanceof EnumTemperature t ? temperature(t) : null;
            }
            case "MutationConditionHumidity": {
                Object o = field(c, "minHumidity");
                return o instanceof EnumHumidity h ? humidity(h) : null;
            }
            case "MutationConditionBiome": {
                Object o = field(c, "validBiomeTypes");
                if (o instanceof Collection<?>l && !l.isEmpty()
                    && l.iterator()
                        .next() instanceof BiomeDictionary.Type t)
                    return biomeType(t);
                return null;
            }
            case "BiomeIDMutationCondition": { // GregTech's
                Object o = field(c, "biomeID");
                if (o instanceof Integer id && id >= 0 && id < BiomeGenBase.getBiomeGenArray().length) {
                    BiomeGenBase b = BiomeGenBase.getBiome(id);
                    BiomeDictionary.Type[] ts = b == null ? null : BiomeDictionary.getTypesForBiome(b);
                    if (ts != null && ts.length > 0) return biomeType(ts[0]);
                    return Catalyst.of(Blocks.grass);
                }
                return null;
            }
            case "MutationConditionDaytime": {
                Object o = field(c, "daytime");
                return o instanceof Boolean d ? Catalyst.of(d ? Blocks.glowstone : Blocks.obsidian) : null;
            }
            default:
                return null;
        }
    }

    static Catalyst temperature(EnumTemperature t) {
        switch (t) {
            case ICY:
                return Catalyst.of(Blocks.packed_ice);
            case COLD:
                return Catalyst.of(Blocks.snow);
            case WARM:
                return Catalyst.of(Blocks.sandstone);
            case HOT:
                return Catalyst.of(Blocks.sand);
            case HELLISH:
                return Catalyst.of(Blocks.netherrack);
            case NORMAL:
                return Catalyst.of(Blocks.grass);
            default:
                return null;
        }
    }

    static Catalyst humidity(EnumHumidity h) {
        switch (h) {
            case ARID:
                return Catalyst.of(Blocks.hardened_clay);
            case DAMP:
                return Catalyst.of(Blocks.clay);
            case NORMAL:
                return Catalyst.of(Blocks.dirt);
            default:
                return null;
        }
    }

    static Catalyst biomeType(BiomeDictionary.Type t) {
        switch (t) {
            case HOT:
            case DESERT:
            case SANDY:
            case MESA:
            case DRY:
                return Catalyst.of(Blocks.sandstone);
            case COLD:
            case SNOWY:
            case FROZEN:
                return Catalyst.of(Blocks.snow);
            case NETHER:
                return Catalyst.of(Blocks.netherrack);
            case END:
                return Catalyst.of(Blocks.end_stone);
            case OCEAN:
            case RIVER:
            case BEACH:
            case WATER:
            case WET:
            case SWAMP:
                return Catalyst.of(Blocks.clay);
            case FOREST:
            case CONIFEROUS:
            case JUNGLE:
            case LUSH:
            case DENSE:
                return Catalyst.ore("logWood");
            case MOUNTAIN:
            case HILLS:
                return Catalyst.of(Blocks.stone);
            case MUSHROOM:
                return Catalyst.of(Blocks.mycelium);
            case MAGICAL:
            case SPOOKY:
                return Catalyst.of(Blocks.bookshelf);
            case WASTELAND:
            case DEAD:
                return Catalyst.of(Blocks.gravel);
            default:
                return Catalyst.of(Blocks.grass);
        }
    }

    // ---- reading Forestry's mutation conditions (they are private; read once per class)
    private static Field conditionsField;
    private static boolean conditionsLooked;
    private static final Map<String, Field> FIELDS = new HashMap<>();

    @SuppressWarnings("unchecked")
    static List<IMutationCondition> conditions(IMutation m) {
        if (!conditionsLooked) {
            conditionsLooked = true;
            try {
                Class<?> c = Class.forName("forestry.core.genetics.mutations.Mutation");
                conditionsField = c.getDeclaredField("mutationConditions");
                conditionsField.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException e) {
                conditionsField = null;
            }
        }
        if (conditionsField == null || !conditionsField.getDeclaringClass()
            .isInstance(m)) return null;
        try {
            Object o = conditionsField.get(m);
            return o instanceof List ? (List<IMutationCondition>) o : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    static Object field(Object o, String name) {
        String k = o.getClass()
            .getName() + "#"
            + name;
        Field f = FIELDS.get(k);
        if (f == null && !FIELDS.containsKey(k)) {
            for (Class<?> c = o.getClass(); c != null && f == null; c = c.getSuperclass()) {
                try {
                    f = c.getDeclaredField(name);
                    f.setAccessible(true);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    f = null;
                }
            }
            FIELDS.put(k, f);
        }
        if (f == null) return null;
        try {
            return f.get(o);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    // ---- the young's genome
    /**
     * The young's genome: {@code species} (null: the Heir's), ranked traits from the better parent (one step up when
     * equal), the rest from the Heir or, after a mutation, the new species' template.
     */
    public static IBeeGenome young(IBeeGenome queen, IBeeGenome mate, IAlleleBeeSpecies species) {
        if (mate == null) mate = queen;
        IAlleleBeeSpecies own = queen.getPrimary();
        boolean mutated = species != null && species != own;
        if (species == null) species = own;
        IAllele[] tpl = mutated ? BeeManager.beeRoot.getTemplate(species.getUID()) : null;
        IChromosomeType[] kar = BeeManager.beeRoot.getKaryotype();
        // A genome's chromosome may be missing (Forestry's unused humidity slot): its alleles read as null.
        forestry.api.genetics.IChromosome[] qc = queen.getChromosomes(), mc = mate.getChromosomes();
        IAllele[] g = new IAllele[kar.length];
        for (int i = 0; i < kar.length; i++) {
            IChromosomeType type = kar[i];
            if (type == EnumBeeChromosome.SPECIES) {
                g[i] = species;
                continue;
            }
            IAllele q = i < qc.length && qc[i] != null ? qc[i].getActiveAllele() : null,
                m = i < mc.length && mc[i] != null ? mc[i].getActiveAllele() : null;
            IAllele r = ranked(type, q, m);
            if (r != null) g[i] = r;
            else g[i] = mutated && tpl != null && i < tpl.length && tpl[i] != null ? tpl[i] : q;
        }
        return BeeManager.beeRoot.templateAsGenome(g, g.clone());
    }

    /** The better of two alleles of a ranked trait, a step up when equal; null when the trait isn't ranked. */
    static IAllele ranked(IChromosomeType type, IAllele q, IAllele m) {
        if (q == null || m == null) return q == null ? m : q;
        double vq = value(q), vm = value(m);
        if (Double.isNaN(vq) || Double.isNaN(vm)) return null;
        IAllele best = vm > vq ? m : q;
        if (vq != vm || FaeConfig.equalStep <= 0) return best;
        for (int s = 0; s < FaeConfig.equalStep; s++) {
            IAllele up = stepUp(type, best);
            if (up == null) break;
            best = up;
        }
        return best;
    }

    /** A ranked allele's worth (higher is better); NaN for traits that aren't ranked. */
    static double value(IAllele a) {
        if (a instanceof IAlleleTolerance t) return width(t.getValue());
        if (a instanceof IAlleleBoolean b) return b.getValue() ? 1 : 0;
        if (a instanceof IAlleleInteger i) return i.getValue();
        if (a instanceof IAlleleFloat f) return f.getValue();
        if (a instanceof IAlleleArea ar) {
            int[] v = ar.getValue();
            double n = 1;
            for (int x : v) n *= Math.max(1, x);
            return n;
        }
        return Double.NaN;
    }

    /** The kind of ranked allele (so a step up stays the same kind). */
    static int kind(IAllele a) {
        if (a instanceof IAlleleTolerance) return 1;
        if (a instanceof IAlleleBoolean) return 2;
        if (a instanceof IAlleleInteger) return 3;
        if (a instanceof IAlleleFloat) return 4;
        if (a instanceof IAlleleArea) return 5;
        return 0;
    }

    static int width(EnumTolerance t) {
        String n = t.name();
        if (n.equals("NONE")) return 0;
        int lvl = n.charAt(n.length() - 1) - '0';
        return n.startsWith("BOTH") ? 2 * lvl : lvl;
    }

    /** The next better registered allele for the trait: for tolerances the same direction one level up. */
    static IAllele stepUp(IChromosomeType type, IAllele a) {
        Collection<IAllele> all;
        try {
            all = AlleleManager.alleleRegistry.getRegisteredAlleles(type);
        } catch (RuntimeException | AbstractMethodError e) {
            return null;
        }
        if (all == null || all.isEmpty()) return null;
        if (a instanceof IAlleleTolerance t) {
            String n = t.getValue()
                .name();
            String want;
            if (n.equals("NONE")) want = "BOTH_1";
            else {
                int lvl = n.charAt(n.length() - 1) - '0';
                if (lvl >= 5) return null;
                want = n.substring(0, n.length() - 1) + (lvl + 1);
            }
            for (IAllele x : all) if (x instanceof IAlleleTolerance xt && xt.getValue()
                .name()
                .equals(want)) return x;
            return null;
        }
        double v = value(a);
        IAllele next = null;
        double nv = Double.POSITIVE_INFINITY;
        for (IAllele x : all) {
            if (x == null || kind(x) != kind(a)) continue;
            double xv = value(x);
            if (xv > v && xv < nv) {
                nv = xv;
                next = x;
            }
        }
        return next;
    }
}
