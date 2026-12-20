package com.valier.magic.fae.look;

/**
 * Where the fae round a working Bower fly: a pure function of time, so the client draws them with no entity, no packet
 * and no state (the design: "a Bower sparkles only on clients near it, with no entities on the server"; the user, 4
 * Dec:
 * working fae drawn flying round their Bower, client-side only). Each of {@code n} fae loops round the Bower on its own
 * slow orbit, swinging in and out and rising and dipping, never further than {@link #MAX_OUT} blocks from the Bower's
 * middle nor outside {@link #MIN_Y}..{@link #MAX_Y} above its base. The self-tests check those bounds.
 */
public final class BowerFlight {

    private BowerFlight() {}

    /** Bounds of every path (blocks from the Bower's middle, and above its base). */
    public static final double MAX_OUT = 1.8, MIN_Y = 0.35, MAX_Y = 2.15;

    /**
     * Fae {@code i} of {@code n} at {@code time} (ticks, fractional): {@code out} gets x and z from the Bower's middle,
     * y above its base, the yaw it faces (degrees, along its path) and its scale (the first, the Sovereign, is larger).
     * {@code salt} varies each Bower's paths (its position's hash).
     */
    public static void at(double time, int i, int n, int salt, double[] out) {
        double phase = i * (Math.PI * 2 / Math.max(1, n)) + (salt & 255) * 0.0245;
        double w = (0.042 + 0.011 * i) * ((i & 1) == 0 ? 1 : -1); // alternate fae loop the other way
        double a = time * w + phase;
        double r = 1.2 + 0.45 * Math.sin(time * 0.019 + i * 1.7 + salt * 0.13);
        double y = 1.2 + 0.5 * Math.sin(time * 0.031 + i * 2.3) + 0.18 * Math.sin(time * 0.11 + i + salt);
        double x = Math.cos(a) * r, z = Math.sin(a) * r;
        // the direction of travel: the orbit's tangent, plus the radius' own drift (enough for the facing)
        double dr = 0.45 * 0.019 * Math.cos(time * 0.019 + i * 1.7 + salt * 0.13);
        double vx = -Math.sin(a) * r * w + Math.cos(a) * dr, vz = Math.cos(a) * r * w + Math.sin(a) * dr;
        out[0] = x;
        out[1] = y;
        out[2] = z;
        out[3] = Math.atan2(-vx, vz) * 180.0 / Math.PI;
        out[4] = i == 0 ? 0.5 : 0.38;
    }
}
