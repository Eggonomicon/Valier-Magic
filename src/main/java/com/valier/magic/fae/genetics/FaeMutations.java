package com.valier.magic.fae.genetics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.api.FaeApi;

/**
 * Crossing two species may give a third, under magic conditions (the design: a biome theme, a moon phase, a
 * constellation overhead, a grove nearby; a ley line's lean and the realms come with Geomancy and the realms). As data:
 * each row is two parent species, the result, the chance (for each parent's copy, at the moment the Sovereign leaves
 * its young) and the condition, checked at the Bower then. Every magical common fae can also be bred from the four
 * found in ordinary biomes, so a player far from a themed biome still reaches it.
 */
public final class FaeMutations {

    private FaeMutations() {}

    /** Where and when young are made: the Bower's world, place, its biome's haunts, and a factor on every chance. */
    public static final class Place {

        public final World world;
        public final int x, y, z, hauntMask;
        public final double factor;

        public Place(World world, int x, int y, int z, int hauntMask, double factor) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.hauntMask = hauntMask;
            this.factor = factor;
        }
    }

    /** A condition a mutation needs, met or not at a {@link Place}. */
    public static final class Condition {

        public static final int ANYWHERE = 0, HAUNT = 1, HOURS = 2, MOON = 3, CONSTELLATION = 4, GROVE = 5,
            BACKLASH = 6, HEART = 7;
        public final int type, value;
        public final String name;

        Condition(int type, int value, String name) {
            this.type = type;
            this.value = value;
            this.name = name;
        }

        public boolean met(Place p) {
            World w = p.world;
            switch (type) {
                case ANYWHERE:
                    return true;
                case HAUNT:
                    return Haunt.thrives(value, p.hauntMask);
                case HOURS:
                    return w != null && Hours.within(value, w.getWorldTime());
                case MOON:
                    return w != null && w.provider.getMoonPhase(w.getWorldTime()) == value;
                case CONSTELLATION:
                    return w != null && Hours.within(Trait.NIGHT, w.getWorldTime()) && constellation(w, name);
                case GROVE:
                    return w != null && near(w, p.x, p.y, p.z, value, net.minecraft.init.Blocks.enchanting_table);
                case HEART:
                    return w != null && near(w, p.x, p.y, p.z, value, net.minecraft.init.Blocks.beacon);
                case BACKLASH:
                    return w != null && FaeApi.backlashStage(w, p.x >> 4, p.z >> 4) >= value;
                default:
                    return false;
            }
        }

        /** For the Codex and the Lens: "in a Wildwood haunt", "under a full moon", ... */
        public String describe() {
            switch (type) {
                case HAUNT:
                    return StatCollector
                        .translateToLocalFormatted("valiermagic.fairy.cond.haunt", Trait.HAUNT.alleleName(value));
                case HOURS:
                    return StatCollector.translateToLocal("valiermagic.fairy.cond.hours." + Trait.HOURS_KEYS[value]);
                case MOON:
                    return StatCollector.translateToLocal("valiermagic.fairy.cond.moon." + value);
                case CONSTELLATION:
                    return StatCollector.translateToLocalFormatted(
                        "valiermagic.fairy.cond.constellation",
                        StatCollector.translateToLocal("valiermagic.fairy.constellation." + name));
                case GROVE:
                    return StatCollector.translateToLocalFormatted("valiermagic.fairy.cond.grove", value);
                case HEART:
                    return StatCollector.translateToLocalFormatted("valiermagic.fairy.cond.heart", value);
                case BACKLASH:
                    return StatCollector.translateToLocal("valiermagic.fairy.cond.backlash." + value);
                default:
                    return StatCollector.translateToLocal("valiermagic.fairy.cond.anywhere");
            }
        }
    }

    /**
     * Whether {@code target} stands within {@code r} blocks (and 4 up or down) of the point, in loaded chunks only:
     * the 1.8 stand-in for a Grove (an Enchanting Table) and a Grove Heart (a Beacon). Looked at only when a brood
     * is left.
     */
    static boolean near(World w, int px, int py, int pz, int r, net.minecraft.block.Block target) {
        // By name too, not only the object: GTNH mods swap vanilla's Enchanting Table and Beacon for their own (the
        // self-test found the table in place while an object or id test missed it).
        String name = target.getUnlocalizedName();
        for (int x = px - r; x <= px + r; x++) for (int z = pz - r; z <= pz + r; z++) {
            if (!w.blockExists(x, py, z)) continue;
            for (int y = Math.max(0, py - 4); y <= Math.min(255, py + 4); y++) {
                net.minecraft.block.Block b = w.getBlock(x, y, z);
                if (b == target
                    || b != null && b != net.minecraft.init.Blocks.air && name.equals(b.getUnlocalizedName()))
                    return true;
            }
        }
        return false;
    }

    /** Sorcery's sky: whether the named constellation is up tonight (false if Sorcery isn't loaded). */
    static boolean constellation(World w, String name) {
        try {
            com.valier.magic.sorcery.sky.Constellation c = com.valier.magic.sorcery.sky.Constellations.byName(name);
            if (c == null) return false;
            long day = w.getWorldTime() / 24000L;
            return com.valier.magic.sorcery.sky.Constellations.visible(
                c,
                com.valier.magic.sorcery.sky.SkyDims.skySeed(w),
                day,
                w.provider.getMoonPhase(w.getWorldTime()));
        } catch (Throwable t) {
            return false;
        }
    }

    public static Condition anywhere() {
        return new Condition(Condition.ANYWHERE, 0, "");
    }

    public static Condition haunt(Haunt h) {
        return new Condition(Condition.HAUNT, h.ordinal(), h.key);
    }

    public static Condition hours(int hours) {
        return new Condition(Condition.HOURS, hours, Trait.HOURS_KEYS[hours]);
    }

    /** Moon phase as vanilla counts it: 0 full, 4 new. */
    public static Condition moon(int phase) {
        return new Condition(Condition.MOON, phase, "moon" + phase);
    }

    public static Condition constellation(String name) {
        return new Condition(Condition.CONSTELLATION, 0, name);
    }

    /** A Beacon within {@code radius} blocks (stands in for a Grove Heart). */
    public static Condition heart(int radius) {
        return new Condition(Condition.HEART, radius, "heart");
    }

    /** An Enchanting Table within {@code radius} blocks (stands in for a grove). */
    public static Condition grove(int radius) {
        return new Condition(Condition.GROVE, radius, "grove");
    }

    /** A chunk's backlash at least this stage (1 faint, 2 rising, 3 strong): wild fairies, a later phase. */
    public static Condition backlash(int stage) {
        return new Condition(Condition.BACKLASH, stage, "backlash");
    }

    public static final class Mutation {

        public final FaeSpecies a, b, result;
        public final double chance;
        public final Condition condition;

        Mutation(FaeSpecies a, FaeSpecies b, FaeSpecies result, double chance, Condition condition) {
            this.a = a;
            this.b = b;
            this.result = result;
            this.chance = chance;
            this.condition = condition;
        }

        public boolean parents(int x, int y) {
            return a.index == x && b.index == y || a.index == y && b.index == x;
        }
    }

    private static final List<Mutation> TABLE = new ArrayList<>();

    static void add(FaeSpecies a, FaeSpecies b, FaeSpecies result, double chance, Condition c) {
        TABLE.add(new Mutation(a, b, result, chance, c));
    }

    static {
        // magical commons from the four found in ordinary biomes
        add(FaeSpecies.SYLVAN, FaeSpecies.MEADOW, FaeSpecies.PETAL, 0.12, haunt(Haunt.MEADOW));
        add(FaeSpecies.SYLVAN, FaeSpecies.MEADOW, FaeSpecies.KINDLE, 0.10, haunt(Haunt.EMBER));
        add(FaeSpecies.SYLVAN, FaeSpecies.RIME, FaeSpecies.GLOAMING, 0.10, hours(Trait.TWILIGHT));
        add(FaeSpecies.MEADOW, FaeSpecies.RIME, FaeSpecies.GLINT, 0.10, hours(Trait.NIGHT));
        add(FaeSpecies.MEADOW, FaeSpecies.BRINE, FaeSpecies.MIRE, 0.10, haunt(Haunt.FEN));
        add(FaeSpecies.SYLVAN, FaeSpecies.BRINE, FaeSpecies.NOCTURNE, 0.10, hours(Trait.NIGHT));
        add(FaeSpecies.MEADOW, FaeSpecies.RIME, FaeSpecies.CAIRN, 0.10, haunt(Haunt.HIGHLAND));
        add(FaeSpecies.SYLVAN, FaeSpecies.GLINT, FaeSpecies.ARGENT, 0.09, hours(Trait.TWILIGHT));
        add(FaeSpecies.CAIRN, FaeSpecies.GLINT, FaeSpecies.PRISM, 0.09, moon(0));
        // the art fae
        add(FaeSpecies.SYLVAN, FaeSpecies.PETAL, FaeSpecies.VERDANT, 0.10, grove(12));
        add(FaeSpecies.KINDLE, FaeSpecies.CAIRN, FaeSpecies.EMBER, 0.10, haunt(Haunt.EMBER));
        add(FaeSpecies.GLINT, FaeSpecies.GLOAMING, FaeSpecies.STAR, 0.09, constellation("lucerna"));
        add(FaeSpecies.PETAL, FaeSpecies.NOCTURNE, FaeSpecies.VITAL, 0.09, moon(0));
        add(FaeSpecies.MIRE, FaeSpecies.CAIRN, FaeSpecies.LEY, 0.09, haunt(Haunt.ARCANE));
        add(FaeSpecies.GLOAMING, FaeSpecies.NOCTURNE, FaeSpecies.HEDGE, 0.09, moon(4));
        // high fae
        add(FaeSpecies.VERDANT, FaeSpecies.VITAL, FaeSpecies.ELDER, 0.06, heart(12));
        add(FaeSpecies.LEY, FaeSpecies.CAIRN, FaeSpecies.RUNE, 0.07, haunt(Haunt.HIGHLAND));
        add(FaeSpecies.STAR, FaeSpecies.HEDGE, FaeSpecies.ECLIPSE, 0.06, moon(4));
    }

    public static List<Mutation> all() {
        return Collections.unmodifiableList(TABLE);
    }

    /** The table as it stands (Formulary's undo keeps it). */
    static List<Mutation> state() {
        return new ArrayList<>(TABLE);
    }

    /** Puts a {@link #state()} back, rows and order. */
    static void restore(List<Mutation> rows) {
        TABLE.clear();
        TABLE.addAll(rows);
    }

    /** Mutations whose parents are species x and y (either order). */
    public static List<Mutation> of(int x, int y) {
        List<Mutation> out = new ArrayList<>(2);
        for (Mutation m : TABLE) if (m.parents(x, y)) out.add(m);
        return out;
    }

    /**
     * Rolls the mutations open to {@code from}'s copy when crossed with {@code other} (any of their species copies
     * paired), first success wins; null for none.
     */
    public static Mutation roll(FaeGenome from, FaeGenome other, Random r, Place place) {
        if (place == null) return null; // no place, no conditions: no mutation (plain crossing)
        int si = Trait.SPECIES.ordinal();
        int[] mine = { from.a[si], from.b[si] }, theirs = { other.a[si], other.b[si] };
        List<Mutation> seen = new ArrayList<>(2);
        for (int x : mine) for (int y : theirs) for (Mutation m : TABLE) {
            if (!m.parents(x, y) || seen.contains(m)) continue;
            seen.add(m);
            double chance = m.chance * FaeConfig.mutationFactor * place.factor;
            if (r.nextDouble() >= chance) continue;
            if (!m.condition.met(place)) continue;
            return m;
        }
        return null;
    }

    /** The mutations a species is bred from, and those it is a parent of (the Codex and the Lens). */
    public static List<Mutation> into(FaeSpecies s) {
        List<Mutation> out = new ArrayList<>();
        for (Mutation m : TABLE) if (m.result == s) out.add(m);
        return out;
    }
}
