package com.valier.magic.sorcery.automata;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;

/**
 * What a star-led automaton kind needs from its automaton (1.4). Embers' {@code confluence.automata.IAutomatonView}
 * backs it: the body, its owner, its workplace or none (an escort), its stores, and a bounded way to walk.
 */
public interface AutomatonWork {

    /** The automaton itself. */
    EntityCreature body();

    /** Its owner when online (escorts follow and guard them); may be null for a worker. */
    EntityPlayer owner();

    /** Acts for the owner: claims and protection checks; a fake player named for the owner. */
    EntityPlayer actor();

    /** The marked workplace {x0, y0, z0, x1, y1, z1} (inclusive), or null for an escort. */
    int[] workplace();

    /** The body's age (GT tier: 4 = EV Sunsteel). */
    int age();

    /** Takes ember and starlight from the automaton's stores (filled at its Dock). */
    boolean take(double ember, double star, boolean simulate);

    /** The Dock's inventory (seeds for the field worker, where harvests go), or null. */
    IInventory store();

    /**
     * Walks toward a place (inside the workplace for workers; the framework bounds the path search and waits after a
     * failure). Returns false if it can't go there now.
     */
    boolean moveTo(double x, double y, double z);

    /** An identity for per-automaton working state. */
    Object key();
}
