package com.valier.magic.fae.mirror;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.mojang.authlib.GameProfile;

/**
 * What a mirrored fairy needs from the Bower that holds it: its place, its two fairy slots and its output. The Bower
 * implements this; {@link MirrorLogic} never touches the tile directly, so the bee logic stays in this package.
 */
public interface MirrorHost {

    World mirrorWorld();

    int mirrorX();

    int mirrorY();

    int mirrorZ();

    /** The Sovereign or Heir slot. */
    ItemStack mirrorQueen();

    void setMirrorQueen(ItemStack s);

    /** The Sprite (mate) slot. */
    ItemStack mirrorMate();

    void setMirrorMate(ItemStack s);

    /**
     * Puts {@code s} into the output slots. With {@code all}, adds only if the whole stack fits; else adds what fits
     * and shrinks {@code s}. True if all of it went in.
     */
    boolean mirrorAddOutput(ItemStack s, boolean all);

    /** Whether the output has room for at least one more stack of anything. */
    boolean mirrorHasSpace();

    /** The player who placed the Bower (breeding records, research-gated mutations); may be null. */
    GameProfile mirrorOwner();

    /** The Bower's mirror state (saved with the tile). */
    MirrorState mirrorState();

    /** Something changed: save and send the small client update. */
    void mirrorChanged();

    /**
     * A powered Bower (Arcane, Electric): the bee's working needs are ignored; a block under stands in for a mutation's
     * conditions.
     */
    default boolean mirrorPowered() {
        return false;
    }

    /** Powered Bowers: whether there is fuel for a cycle; with {@code take}, uses it. */
    default boolean mirrorFuel(boolean take) {
        return true;
    }

    /** The target the player picked (a bee species UID, {@code keep}, or empty for the first choice). */
    default String mirrorTarget() {
        return "";
    }
}
