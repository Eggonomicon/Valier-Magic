package com.valier.magic.confluence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The layout of a Confluence Circle's rings, computed once. Ring {@code b} (1 to 5) is a one-block band of radius 2, 4,
 * 6, 8, 10 around the stone (5x5 to 21x21), level with it; a circle of ring {@code n} has every band 1..n, laid inside
 * out.
 * <p>
 * On each band: {@link #PLINTHS} focus plinths spread evenly by angle (the first due north); from band 2, eight alloy
 * joints spread evenly between them; the other cells are inlays in eight alternating arcs (ember, star, ember...), so a
 * band is half of each art. Bands 1 and 2 take first-grade inlays, bands 3 to 5 second-grade.
 */
public final class RingShape {

    private RingShape() {}

    public static final int MAX_RING = 5;
    public static final int[] RADIUS = { 0, 2, 4, 6, 8, 10 };
    public static final int[] PLINTHS = { 0, 4, 8, 12, 16, 20 };
    /** The highest GT age a circle of this ring runs (ring I MV, II EV, III LuV, IV UV, Grand UXV). */
    public static final int[] MAX_TIER = { 0, 2, 4, 6, 8, 13 };
    /** The GT age that opens each ring (I LV, II HV, III IV, IV ZPM, Grand UHV). */
    public static final int[] OPENS_AT = { 0, 1, 3, 5, 7, 9 };
    /** The inlay grade each band needs. */
    public static final int[] GRADE = { 0, 1, 1, 2, 2, 2 };
    /** The ring joint's metadata on each band (none on band 1). */
    public static final int[] JOINT_META = { -1, -1, 0, 1, 2, 3 };

    public enum Kind {
        EMBER,
        STAR,
        PLINTH,
        JOINT
    }

    /** One cell of a band, relative to the stone. */
    public static final class Cell {

        public final int dx, dz, band;
        public final Kind kind;
        /** For plinths: the plinth's number within its band (0 = north, clockwise). */
        public final int index;

        Cell(int dx, int dz, int band, Kind kind, int index) {
            this.dx = dx;
            this.dz = dz;
            this.band = band;
            this.kind = kind;
            this.index = index;
        }

        public int grade() {
            return GRADE[band];
        }

        public int jointMeta() {
            return JOINT_META[band];
        }
    }

    private static final List<List<Cell>> BANDS = new ArrayList<>();

    static {
        BANDS.add(Collections.emptyList());
        for (int b = 1; b <= MAX_RING; b++) BANDS.add(Collections.unmodifiableList(layout(b)));
    }

    /** The cells of band {@code b} (1 to 5), clockwise from north. */
    public static List<Cell> band(int b) {
        return BANDS.get(b);
    }

    /** The cells of every band up to ring {@code n}, inner band first. */
    public static List<Cell> upTo(int n) {
        List<Cell> l = new ArrayList<>();
        for (int b = 1; b <= Math.min(n, MAX_RING); b++) l.addAll(BANDS.get(b));
        return l;
    }

    /** The plinth cells up to ring {@code n}, in ring order (inner band first, clockwise from north). */
    public static List<Cell> plinths(int n) {
        List<Cell> l = new ArrayList<>();
        for (Cell c : upTo(n)) if (c.kind == Kind.PLINTH) l.add(c);
        return l;
    }

    /** The band (1 to 5) whose ring passes through (dx, dz), or 0. */
    public static int bandAt(int dx, int dz) {
        for (int b = 1; b <= MAX_RING; b++) if (onBand(dx, dz, b)) return b;
        return 0;
    }

    /** The cell at (dx, dz) relative to the stone, or null. */
    public static Cell cellAt(int dx, int dz) {
        int b = bandAt(dx, dz);
        if (b == 0) return null;
        for (Cell c : BANDS.get(b)) if (c.dx == dx && c.dz == dz) return c;
        return null;
    }

    static boolean onBand(int dx, int dz, int b) {
        double d = Math.sqrt(dx * dx + dz * dz);
        return Math.abs(d - RADIUS[b]) < 0.5;
    }

    /** Angle from north, clockwise, in degrees [0, 360). North is -z, east +x. */
    static double angle(int dx, int dz) {
        double a = Math.toDegrees(Math.atan2(dx, -dz));
        return a < 0 ? a + 360 : a;
    }

    static double angleDiff(double a, double b) {
        double d = Math.abs(a - b) % 360;
        return d > 180 ? 360 - d : d;
    }

    private static List<Cell> layout(int b) {
        int r = RADIUS[b];
        List<int[]> cells = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) if (onBand(dx, dz, b)) cells.add(new int[] { dx, dz });
        cells.sort((p, q) -> Double.compare(angle(p[0], p[1]), angle(q[0], q[1])));
        int n = cells.size();
        Kind[] kind = new Kind[n];
        int[] index = new int[n];
        // plinths: evenly by angle, the first due north
        for (int k = 0; k < PLINTHS[b]; k++) {
            double target = 360.0 * k / PLINTHS[b];
            int best = -1;
            for (int i = 0; i < n; i++) {
                if (kind[i] != null) continue;
                if (best < 0 || angleDiff(angle(cells.get(i)[0], cells.get(i)[1]), target)
                    < angleDiff(angle(cells.get(best)[0], cells.get(best)[1]), target)) best = i;
            }
            kind[best] = Kind.PLINTH;
            index[best] = k;
        }
        List<Integer> rest = new ArrayList<>();
        for (int i = 0; i < n; i++) if (kind[i] == null) rest.add(i);
        int m = rest.size();
        if (b >= 2) {
            // eight joints evenly through the rest; the arcs lie between them
            int[] joint = new int[8];
            for (int j = 0; j < 8; j++) {
                joint[j] = (int) Math.round(j * m / 8.0);
                kind[rest.get(joint[j])] = Kind.JOINT;
            }
            for (int j = 0; j < 8; j++) {
                int from = joint[j] + 1, to = j < 7 ? joint[j + 1] : m;
                for (int q = from; q < to; q++) kind[rest.get(q)] = j % 2 == 0 ? Kind.EMBER : Kind.STAR;
            }
        } else {
            for (int j = 0; j < 8; j++) {
                int from = (int) Math.round(j * m / 8.0), to = (int) Math.round((j + 1) * m / 8.0);
                for (int q = from; q < to; q++) kind[rest.get(q)] = j % 2 == 0 ? Kind.EMBER : Kind.STAR;
            }
        }
        List<Cell> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(new Cell(cells.get(i)[0], cells.get(i)[1], b, kind[i], index[i]));
        return out;
    }

    /**
     * The ring as rows of characters, north row first, west to east: {@code ' '} anything, {@code 'O'} the stone,
     * {@code 'E'}/{@code 'S'} first-grade ember/star inlay, {@code 'F'}/{@code 'T'} second-grade, {@code 'P'} plinth,
     * {@code 'a'} to {@code 'd'} joints (metadata 0 to 3).
     */
    public static String[] rows(int ring) {
        int r = RADIUS[ring];
        char[][] g = new char[2 * r + 1][2 * r + 1];
        for (char[] row : g) java.util.Arrays.fill(row, ' ');
        g[r][r] = 'O';
        for (Cell c : upTo(ring)) g[c.dz + r][c.dx + r] = symbol(c);
        String[] out = new String[g.length];
        for (int i = 0; i < g.length; i++) out[i] = new String(g[i]);
        return out;
    }

    public static char symbol(Cell c) {
        switch (c.kind) {
            case EMBER:
                return c.grade() >= 2 ? 'F' : 'E';
            case STAR:
                return c.grade() >= 2 ? 'T' : 'S';
            case PLINTH:
                return 'P';
            default:
                return (char) ('a' + c.jointMeta());
        }
    }

    /** How many cells of each kind up to ring n: { ember, star, plinth, joint }. */
    public static int[] counts(int n) {
        int[] c = new int[4];
        for (Cell cell : upTo(n)) c[cell.kind.ordinal()]++;
        return c;
    }
}
