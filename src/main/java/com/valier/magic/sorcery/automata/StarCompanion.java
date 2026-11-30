package com.valier.magic.sorcery.automata;

import net.minecraft.entity.player.EntityPlayer;

import com.valier.magic.sorcery.alchemy.StarEffects;

/**
 * The Lantern Companion's boons (1.4): its star aspect gives its owner that aspect's elixir effect while it is out
 * (Embers' companion calls {@link #boon} every few seconds). All 16 star aspects have one, through
 * {@link StarEffects#apply}. The boon grows with the companion: level 1 from MV, 2 from IV, 3 from UV; resistance and
 * strength stop at 2.
 */
public final class StarCompanion {

    private StarCompanion() {}

    /** How long one call's effect lasts: a little past the next call, so it never flickers. */
    public static final int TICKS = 140;

    /** The boon's level for a companion of this level (one level an age, 1 at MV). */
    public static int level(String star, int companionLevel) {
        int l = 1 + Math.max(0, companionLevel - 1) / 3;
        if ("armara".equals(star) || "discidia".equals(star)) l = Math.min(l, 2);
        return Math.min(l, 3);
    }

    /** Gives the owner the companion's boon; false for an unknown aspect or no owner. */
    public static boolean boon(EntityPlayer owner, String star, int companionLevel) {
        return owner != null && StarEffects.apply(owner, star, level(star, companionLevel), TICKS, true);
    }
}
