package com.valier.magic.energy;

/**
 * Counts an amount flowing (ember in or out, EU, starlight) per second for WAILA and HUDs: O(1) per add, no ticking. It
 * reports the last full second, or the current one if no full second has passed yet.
 */
public final class FlowMeter {

    private long second = Long.MIN_VALUE;
    private double current, last;

    /** Records {@code amount} at scheduler/world tick {@code now}. */
    public void add(long now, double amount) {
        roll(now / 20);
        current += amount;
    }

    /** Amount per second around tick {@code now}. */
    public double perSecond(long now) {
        long s = now / 20;
        if (s == second) return Math.max(last, current);
        if (s == second + 1) return current;
        return 0;
    }

    /** Per tick (EU/t). */
    public double perTick(long now) {
        return perSecond(now) / 20.0;
    }

    private void roll(long s) {
        if (s == second) return;
        last = s == second + 1 ? current : 0;
        current = 0;
        second = s;
    }
}
