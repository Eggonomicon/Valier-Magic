package com.valier.magic.confluence.alchemy;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

/**
 * The sixteen star-aspect effects of the elixirs, supplied by Sorcery ({@code Elixirs.setStarEffects} in preInit).
 * Embers' framework works out the level, the duration and who gets it from the ember modifier, then calls these.
 * Elixirs
 * never harm their drinker.
 */
public interface IStarEffects {

    /**
     * Gives the player the star aspect's effect: vanilla potions where they fit, otherwise a Valier boon (player data
     * with an expiry, no new potion ids). {@code steady}: milk doesn't clear it (damage never clears an elixir) (the
     * Lead modifier).
     */
    void apply(EntityPlayer p, Aspect star, int level, int ticks, boolean steady);

    /** An oiled weapon hit {@code target}: the star aspect's on-hit effect, once (Embers counts the hits left). */
    void onOiledHit(EntityPlayer attacker, EntityLivingBase target, Aspect star, int level);
}
