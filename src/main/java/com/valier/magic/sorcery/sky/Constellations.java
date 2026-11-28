package com.valier.magic.sorcery.sky;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.valier.magic.sorcery.sky.Constellation.Kind;

/**
 * The constellations and which of them are in tonight's sky. The names follow Astral Sorcery's; the star patterns,
 * colours, places in the sky and the visibility rules here are Valier's own.
 * <ul>
 * <li>Major constellations are in the sky every night.</li>
 * <li>Each weak constellation shows on about half the nights, chosen from the sky seed and the day, with at least two
 * of them every night.</li>
 * <li>Minor constellations only show on their two moon phases.</li>
 * </ul>
 * Everything is a pure function of (sky seed, day, moon phase), so server and clients agree without sending the list.
 */
public final class Constellations {

    private Constellations() {}

    public static final List<Constellation> ALL;

    static {
        List<Constellation> l = new ArrayList<>();
        // Major. Aevitas, life: a sprouting stem with two leaves and roots.
        l.add(
            new Constellation(
                l.size(),
                "aevitas",
                Kind.MAJOR,
                0x3FD46A,
                0,
                20,
                18,
                new int[] { 15, 3, 15, 11, 9, 7, 21, 8, 15, 20, 8, 27, 22, 27 },
                new int[] { 0, 1, 1, 2, 1, 3, 1, 4, 4, 5, 4, 6 }));
        // Armara, defence: a shield outline with a centre stud.
        l.add(
            new Constellation(
                l.size(),
                "armara",
                Kind.MAJOR,
                0x8FA6C9,
                0,
                92,
                -12,
                new int[] { 5, 5, 25, 5, 26, 15, 15, 28, 4, 15, 15, 14 },
                new int[] { 0, 1, 1, 2, 2, 3, 3, 4, 4, 0, 0, 5, 1, 5 }));
        // Discidia, battle: two crossed blades.
        l.add(
            new Constellation(
                l.size(),
                "discidia",
                Kind.MAJOR,
                0xE0453A,
                0,
                164,
                24,
                new int[] { 3, 3, 15, 15, 27, 27, 27, 3, 3, 27, 20, 9 },
                new int[] { 0, 1, 1, 2, 3, 1, 1, 4, 5, 1 }));
        // Evorsio, breaking: a pick head on a long handle.
        l.add(
            new Constellation(
                l.size(),
                "evorsio",
                Kind.MAJOR,
                0xC9772E,
                0,
                236,
                -20,
                new int[] { 3, 9, 10, 4, 18, 4, 27, 9, 14, 6, 14, 18, 14, 28 },
                new int[] { 0, 1, 1, 4, 4, 2, 2, 3, 4, 5, 5, 6 }));
        // Vicio, speed: a swept arrow in flight.
        l.add(
            new Constellation(
                l.size(),
                "vicio",
                Kind.MAJOR,
                0x4FD8E8,
                0,
                308,
                10,
                new int[] { 2, 26, 12, 17, 20, 10, 28, 3, 18, 3, 28, 13, 6, 15, 9, 27 },
                new int[] { 0, 1, 1, 2, 2, 3, 3, 4, 3, 5, 1, 6, 1, 7 }));
        // Weak. Lucerna, light: a lantern.
        l.add(
            new Constellation(
                l.size(),
                "lucerna",
                Kind.WEAK,
                0xF3E06B,
                0,
                50,
                40,
                new int[] { 15, 2, 9, 8, 21, 8, 8, 22, 22, 22, 15, 27, 15, 15 },
                new int[] { 0, 1, 0, 2, 1, 3, 2, 4, 3, 5, 4, 5, 1, 6, 2, 6 }));
        // Mineralis, ores: a cut gem.
        l.add(
            new Constellation(
                l.size(),
                "mineralis",
                Kind.WEAK,
                0xB65FE0,
                0,
                128,
                42,
                new int[] { 9, 5, 21, 5, 27, 12, 15, 28, 3, 12, 15, 12 },
                new int[] { 0, 1, 1, 2, 2, 3, 3, 4, 4, 0, 4, 5, 5, 2, 5, 3 }));
        // Horologium, time: an hourglass.
        l.add(
            new Constellation(
                l.size(),
                "horologium",
                Kind.WEAK,
                0xE8B83A,
                0,
                200,
                -38,
                new int[] { 6, 3, 24, 3, 15, 15, 6, 27, 24, 27 },
                new int[] { 0, 1, 1, 2, 2, 0, 2, 3, 3, 4, 4, 2 }));
        // Octans, water: a rolling wave.
        l.add(
            new Constellation(
                l.size(),
                "octans",
                Kind.WEAK,
                0x2F6FE0,
                0,
                270,
                36,
                new int[] { 2, 20, 8, 12, 14, 18, 19, 9, 25, 13, 28, 22 },
                new int[] { 0, 1, 1, 2, 2, 3, 3, 4, 4, 5 }));
        // Bootes, herds: a horned head.
        l.add(
            new Constellation(
                l.size(),
                "bootes",
                Kind.WEAK,
                0xA9805A,
                0,
                340,
                -40,
                new int[] { 3, 4, 10, 10, 20, 10, 27, 4, 10, 20, 20, 20, 15, 27 },
                new int[] { 0, 1, 1, 2, 2, 3, 1, 4, 2, 5, 4, 6, 5, 6 }));
        // Fornax, fire: a flame with a side tongue.
        l.add(
            new Constellation(
                l.size(),
                "fornax",
                Kind.WEAK,
                0xF07A2A,
                0,
                20,
                -44,
                new int[] { 15, 2, 20, 12, 22, 22, 15, 28, 8, 22, 10, 13, 25, 7 },
                new int[] { 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 0, 1, 6 }));
        // Pelotrum, growth: a branching tree.
        l.add(
            new Constellation(
                l.size(),
                "pelotrum",
                Kind.WEAK,
                0x9BDB3A,
                0,
                160,
                -50,
                new int[] { 15, 28, 15, 16, 7, 9, 23, 9, 15, 5, 4, 3, 26, 3 },
                new int[] { 0, 1, 1, 2, 1, 3, 1, 4, 2, 5, 3, 6 }));
        // Minor (two moon phases each, bits for phases 0..7). Gelu, frost: a six-armed flake.
        l.add(
            new Constellation(
                l.size(),
                "gelu",
                Kind.MINOR,
                0xBFEFFF,
                0b00000011,
                110,
                60,
                new int[] { 15, 15, 15, 3, 15, 27, 5, 9, 25, 21, 5, 21, 25, 9 },
                new int[] { 0, 1, 0, 2, 0, 3, 0, 4, 0, 5, 0, 6 }));
        // Ulteria, the far road: a long dotted path.
        l.add(
            new Constellation(
                l.size(),
                "ulteria",
                Kind.MINOR,
                0xD8D8F0,
                0b00001100,
                250,
                58,
                new int[] { 2, 27, 8, 21, 13, 19, 18, 13, 23, 10, 28, 3 },
                new int[] { 0, 1, 1, 2, 2, 3, 3, 4, 4, 5 }));
        // Alcara, the hidden: a closed eye.
        l.add(
            new Constellation(
                l.size(),
                "alcara",
                Kind.MINOR,
                0x8A3FD8,
                0b00110000,
                20,
                62,
                new int[] { 3, 15, 15, 9, 27, 15, 15, 21, 15, 15 },
                new int[] { 0, 1, 1, 2, 2, 3, 3, 0, 0, 4, 4, 2 }));
        // Vorux, the hunt: a claw of three hooks.
        l.add(
            new Constellation(
                l.size(),
                "vorux",
                Kind.MINOR,
                0xC0303A,
                0b11000000,
                300,
                -62,
                new int[] { 15, 27, 15, 16, 6, 6, 15, 3, 24, 6 },
                new int[] { 0, 1, 1, 2, 1, 3, 1, 4 }));
        ALL = Collections.unmodifiableList(l);
    }

    public static Constellation byName(String name) {
        for (Constellation c : ALL) if (c.name.equals(name)) return c;
        return null;
    }

    /** Whether {@code c} is in the sky on night {@code day} (world time / 24000) at moon phase {@code moonPhase}. */
    public static boolean visible(Constellation c, long skySeed, long day, int moonPhase) {
        switch (c.kind) {
            case MAJOR:
                return true;
            case MINOR:
                return (c.moonPhases >> (moonPhase & 7) & 1) != 0;
            default:
                return (weakMask(skySeed, day) >> c.index & 1L) != 0;
        }
    }

    /** Bit i set: weak constellation with index i shows on that night. At least two of them always do. */
    static long weakMask(long skySeed, long day) {
        long mask = 0;
        int count = 0;
        List<Constellation> weak = new ArrayList<>();
        for (Constellation c : ALL) if (c.kind == Kind.WEAK) weak.add(c);
        for (Constellation c : weak) {
            if (mix(skySeed, day, c.index) % 100 < 55) {
                mask |= 1L << c.index;
                count++;
            }
        }
        // Fewer than two: add more, starting at a place picked by the night, so it isn't always the first ones.
        int start = (int) (mix(skySeed, day, 99) % weak.size());
        for (int k = 0; count < 2 && k < weak.size(); k++) {
            Constellation c = weak.get((start + k) % weak.size());
            if ((mask >> c.index & 1L) == 0) {
                mask |= 1L << c.index;
                count++;
            }
        }
        return mask;
    }

    /** Everything visible on that night, in index order. */
    public static List<Constellation> visible(long skySeed, long day, int moonPhase) {
        List<Constellation> out = new ArrayList<>();
        for (Constellation c : ALL) if (visible(c, skySeed, day, moonPhase)) out.add(c);
        return out;
    }

    /** A well-mixed non-negative number from the three inputs (SplitMix64 steps). */
    static long mix(long seed, long day, int salt) {
        long z = seed ^ (day * 0x9E3779B97F4A7C15L) ^ ((long) salt * 0xC2B2AE3D27D4EB4FL);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return z & Long.MAX_VALUE;
    }
}
