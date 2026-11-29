package com.valier.magic.sorcery.confluence.boss;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

/**
 * UV: the Starless, a dark that eats starlight. Where it stands in the dark (block light under 8) it heals 1% a second,
 * takes only 40% and blinds players within 8 blocks for a moment; in light it takes 120%. So the arena must be kept
 * lit:
 * torches, lamps, glowing blocks. Melee and a star bolt every 4 s. Called with a Starmetal Lens Focus on a moonless
 * night. Drops the Starless Core.
 */
public class EntityStarless extends EntityConfluenceBoss {

    public EntityStarless(World w) {
        super(w);
        setSize(0.9f, 2.8f);
        tasks.addTask(2, new EntityAIAttackOnCollide(this, 1.15, true));
        tasks.addTask(5, new EntityAIMoveTowardsRestriction(this, 1.0));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 16f));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, true));
    }

    @Override
    public String bossId() {
        return "starless";
    }

    /** True while it stands in the dark (phase 1, also drawn darker on clients). */
    public boolean inDark() {
        return phase() == 1;
    }

    @Override
    protected float artFactor(DamageSource s, int art) {
        return super.artFactor(s, art) * (inDark() ? 0.4f : 1.2f);
    }

    @Override
    protected void bossTick() {
        if (ticksExisted % 20 == 0) {
            int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY + 1),
                z = MathHelper.floor_double(posZ);
            boolean dark = worldObj.getSavedLightValue(EnumSkyBlock.Block, x, y, z) < 8;
            setPhase(dark ? 1 : 0);
            if (dark && getHealth() < getMaxHealth()) heal(getMaxHealth() * 0.01f);
        }
        if (ticksExisted % 100 == 0 && inDark()) {
            for (EntityPlayer p : ConfluenceBosses.playersNear(worldObj, posX, posY, posZ, 8))
                if (!p.capabilities.isCreativeMode) p.addPotionEffect(new PotionEffect(Potion.blindness.id, 50, 0));
            particles("largesmoke", 30, 1.5);
        }
        EntityLivingBase t = getAttackTarget();
        if (t != null && ticksExisted % 80 == 40) bolt(t, ArtDamage.STAR, damage() * 0.6f, 0.7, true);
    }
}
