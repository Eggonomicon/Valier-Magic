package com.valier.magic.confluence.athanor;

import java.util.ArrayList;
import java.util.List;

/**
 * The Athanor's two shapes, relative to its controller and the way the controller faces (the structure lies behind
 * it):
 * <ul>
 * <li><b>Athanor</b> (3x3x3): the bottom layer casings or hatches with the controller at its front centre; the middle
 * layer a ring of 8 coils round an empty centre; the top layer casings or hatches.</li>
 * <li><b>Grand Athanor</b> (5x5x5, coils from LuV): the bottom layer casings or hatches with the controller at its
 * front
 * centre; three layers of 16 coils round an empty 3x3; the top layer casings or hatches.</li>
 * </ul>
 * Every casing position may hold a hatch instead.
 */
public final class AthanorShape {

    private AthanorShape() {}

    public enum Part {
        CASING,
        COIL,
        AIR
    }

    public static final class Cell {

        /** Right, up, back from the controller (controller = 0, 0, 0). */
        public final int r, u, b;
        public final Part part;

        Cell(int r, int u, int b, Part part) {
            this.r = r;
            this.u = u;
            this.b = b;
            this.part = part;
        }
    }

    private static final List<Cell> NORMAL = build(1, 3), GRAND = build(2, 5);

    /** half = 1 (3x3) or 2 (5x5); height = 3 or 5. */
    private static List<Cell> build(int half, int height) {
        List<Cell> l = new ArrayList<>();
        for (int u = 0; u < height; u++) for (int r = -half; r <= half; r++) for (int b = 0; b <= 2 * half; b++) {
            if (u == 0 && r == 0 && b == 0) continue; // the controller
            boolean edge = Math.abs(r) == half || b == 0 || b == 2 * half;
            Part p;
            if (u == 0 || u == height - 1) p = Part.CASING;
            else p = edge ? Part.COIL : Part.AIR;
            l.add(new Cell(r, u, b, p));
        }
        return l;
    }

    public static List<Cell> cells(boolean grand) {
        return grand ? GRAND : NORMAL;
    }

    /** World offset of a cell for a controller facing {@code facing} (2 north, 3 south, 4 west, 5 east). */
    public static int[] offset(Cell c, int facing) {
        // "back" is away from the face; "right" is the controller's right when you look at its face
        int bx, bz, rx, rz;
        switch (facing) {
            case 2: // faces north: back is south (+z), right (seen from the front) is west (-x)
                bx = 0;
                bz = 1;
                rx = -1;
                rz = 0;
                break;
            case 3: // faces south
                bx = 0;
                bz = -1;
                rx = 1;
                rz = 0;
                break;
            case 4: // faces west: back is east
                bx = 1;
                bz = 0;
                rx = 0;
                rz = 1;
                break;
            default: // faces east
                bx = -1;
                bz = 0;
                rx = 0;
                rz = -1;
        }
        return new int[] { c.r * rx + c.b * bx, c.u, c.r * rz + c.b * bz };
    }

    /** Coils in each shape (all of one tier). */
    public static int coils(boolean grand) {
        int n = 0;
        for (Cell c : cells(grand)) if (c.part == Part.COIL) n++;
        return n;
    }
}
