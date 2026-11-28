package com.valier.magic.energy.starlight;

/**
 * A store of starlight: a Luminous Crafting Table's buffer, a generator's bank, a converter's tank.
 * <p>
 * Unit: 1 starlight is what a Luminous Crafting Table gathers in one tick at the best spot on a clear, full-moon
 * midnight (about 1.0). Amounts are doubles; stores may refuse part of an amount. With {@code simulate} nothing
 * changes,
 * the return value says what would happen.
 */
public interface IStarlightStorage {

    double getStarlight();

    double getMaxStarlight();

    /** Puts up to {@code amount} in; returns how much was (or would be) accepted. */
    double addStarlight(double amount, boolean simulate);

    /** Takes up to {@code amount} out; returns how much was (or would be) taken. */
    double removeStarlight(double amount, boolean simulate);
}
