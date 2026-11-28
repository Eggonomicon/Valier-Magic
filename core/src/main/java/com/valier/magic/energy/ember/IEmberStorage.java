package com.valier.magic.energy.ember;

/**
 * Something that holds ember: a tile entity (activator, cell, receptor, machine) or, later, an item. Ember is a plain
 * double, as in Embers. Implemented by tile entities directly; other mods find it with {@code instanceof} (1.7.10 has
 * no
 * capabilities).
 */
public interface IEmberStorage {

    double getEmber();

    double getEmberCapacity();

    /** Adds up to {@code amount}; returns what was (or, with simulate, would be) added. */
    double addEmber(double amount, boolean simulate);

    /** Removes up to {@code amount}; returns what was (or would be) removed. */
    double removeEmber(double amount, boolean simulate);

    /** Side-aware: may ember come in or go out through this face (ForgeDirection ordinal)? Default: every face. */
    default boolean acceptsEmberFrom(int side) {
        return true;
    }

    default boolean givesEmberTo(int side) {
        return true;
    }
}
