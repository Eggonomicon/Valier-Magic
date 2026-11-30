package com.valier.magic.sorcery.alchemy;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.alchemy.IStarEffects;

/**
 * Sorcery's side of the elixirs and oils for Embers' essence framework: the star aspect's effect ({@link StarEffects}).
 */
public final class SorceryStarEffects implements IStarEffects {

    @Override
    public void apply(EntityPlayer p, Aspect star, int level, int ticks, boolean steady) {
        if (star != null && star.art == Aspect.Art.STAR) StarEffects.apply(p, star.id, level, ticks, steady);
    }

    @Override
    public void onOiledHit(EntityPlayer attacker, EntityLivingBase target, Aspect star, int level) {
        if (star != null && star.art == Aspect.Art.STAR) StarEffects.onOiledHit(attacker, target, star.id, level);
    }
}
