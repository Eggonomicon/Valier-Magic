package com.valier.magic.fae.genetics;

/**
 * When fae of each hours allele work, by the time of day (world time modulo 24,000: 0 is sunrise, 6,000 noon, 12,000
 * sunset, 18,000 midnight). Day fae work from sunrise to sunset, night fae from full dark to the first light, twilight
 * fae across dusk and dawn (a quarter of the day), ceaseless fae always. {@link Trait#HOURS_SHARE} holds each one's
 * share of a day for catching up a chunk that was away.
 */
public final class Hours {

    private Hours() {}

    public static boolean within(int hours, long worldTime) {
        int t = (int) (worldTime % 24000L);
        if (t < 0) t += 24000;
        switch (hours) {
            case Trait.DAY:
                return t < 12000;
            case Trait.NIGHT:
                return t >= 13000 && t < 23000;
            case Trait.TWILIGHT:
                return t >= 11000 && t < 14000 || t >= 22000 || t < 1000;
            default:
                return true;
        }
    }
}
