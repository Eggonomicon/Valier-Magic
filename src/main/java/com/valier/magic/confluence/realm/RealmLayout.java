package com.valier.magic.confluence.realm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The Confluence Realm's fixed layout (1.5): the same small map in every world, so the gate, the wardens and the
 * quests always know where things are.
 * <ul>
 * <li>The <b>Heart isle</b> at the middle (sealed until three Warden Keys open it).</li>
 * <li>The <b>Gate isle</b> 160 blocks south, where players arrive, with the Return Gate.</li>
 * <li>Three <b>outer isles</b> 224 blocks out (the wardens' arenas): the Cinder isle (west-southwest), the Forge isle
 * (east-southeast) and the Dim isle (north, Sorcery's warden).</li>
 * <li>Two dozen small stepping isles between them, from a fixed seed.</li>
 * <li>Far below, a stone floor 288 blocks round with rivers of liquid ember in it; past that, nothing.</li>
 * </ul>
 */
public final class RealmLayout {

    private RealmLayout() {}

    /** The riverbed's top (rivers run in its top two blocks), and how far out the floor goes. */
    public static final int FLOOR = 20, FLOOR_RADIUS = 288;

    /** An isle: a flattened dome on top, tapering underneath like a hanging stone. */
    public static final class Isle {

        public final String name;
        public final int x, z, top, radius, depth;

        Isle(String name, int x, int z, int top, int radius, int depth) {
            this.name = name;
            this.x = x;
            this.z = z;
            this.top = top;
            this.radius = radius;
            this.depth = depth;
        }

        /** Its surface height at (x, z), or -1 off the isle. */
        public int surface(int bx, int bz) {
            double d = Math.hypot(bx - x, bz - z);
            if (d > radius) return -1;
            double f = d / radius;
            return top - (int) Math.round(f * f * 3 + wobble(bx, bz));
        }

        /** Its underside at (x, z) (only meaningful on the isle). */
        public int bottom(int bx, int bz) {
            double d = Math.hypot(bx - x, bz - z), f = Math.min(1, d / radius);
            return top - 1 - (int) Math.round(depth * Math.sqrt(Math.max(0, 1 - f * f)));
        }

        public boolean near(int x0, int z0, int x1, int z1) {
            return x + radius >= x0 && x - radius <= x1 && z + radius >= z0 && z - radius <= z1;
        }
    }

    static double wobble(int x, int z) {
        return 0.8 * Math.sin(x * 0.21 + z * 0.13) + 0.6 * Math.cos(z * 0.17 - x * 0.07);
    }

    public static final Isle HEART = new Isle("heart", 0, 0, 112, 48, 30);
    public static final Isle GATE = new Isle("gate", 0, 160, 100, 14, 10);
    public static final Isle CINDER = isle("cinder", 210, 224, 104, 40, 24);
    public static final Isle FORGE = isle("forge", 330, 224, 104, 40, 24);
    public static final Isle DIM = isle("dim", 90, 224, 108, 40, 24);
    /** Every isle, the big ones first. */
    public static final List<Isle> ISLES;

    static Isle isle(String name, double degrees, int dist, int top, int radius, int depth) {
        double a = Math.toRadians(degrees);
        return new Isle(
            name,
            (int) Math.round(Math.cos(a) * dist),
            (int) Math.round(-Math.sin(a) * dist),
            top,
            radius,
            depth);
    }

    static {
        List<Isle> l = new ArrayList<>();
        Collections.addAll(l, HEART, GATE, CINDER, FORGE, DIM);
        Random r = new Random(0x5EA1_0F_C0F1L);
        int tries = 0;
        while (l.size() < 5 + 24 && tries++ < 2000) {
            double a = r.nextDouble() * Math.PI * 2, d = 70 + r.nextDouble() * 200;
            int x = (int) (Math.cos(a) * d), z = (int) (Math.sin(a) * d), rad = 4 + r.nextInt(6);
            boolean clear = true;
            for (Isle o : l) if (Math.hypot(o.x - x, o.z - z) < o.radius + rad + 10) clear = false;
            if (clear) l.add(new Isle("step", x, z, 96 + r.nextInt(20), rad, 3 + rad));
        }
        ISLES = Collections.unmodifiableList(l);
    }

    /** Where players arrive: on the Gate isle, beside the Return Gate. */
    public static int[] arrival() {
        return new int[] { GATE.x + 2, GATE.top + 1, GATE.z };
    }

    /** The Return Gate's place on the Gate isle. */
    public static int[] returnGate() {
        return new int[] { GATE.x, GATE.top + 1, GATE.z };
    }

    /** True where a river of liquid ember runs in the floor. */
    public static boolean river(int x, int z) {
        double v = Math.sin(x / 37.0 + 2 * Math.sin(z / 53.0)) + 0.7 * Math.sin(z / 29.0 - Math.sin(x / 41.0));
        return Math.abs(v) < 0.12;
    }
}
