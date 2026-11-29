package com.valier.magic.sorcery.confluence.boss;

import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/**
 * HV: the Cinder Warden, an Ancient Golem overfed with ember. Melee punches; an ember bolt every 4 s; every 8 s it
 * slams the ground (ember damage and knockback within 5 blocks); the ground around it burns players who stand on it
 * (entity fire only, no fire blocks). Fireproof. Called with an Ancient Motive Core, at night. Drops the Warden's
 * Heart.
 */
public class EntityCinderWarden extends EntityConfluenceBoss {

    public EntityCinderWarden(World w) {
        super(w);
        setSize(1.0f, 2.9f);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackOnCollide(this, 1.0, true));
        tasks.addTask(5, new EntityAIMoveTowardsRestriction(this, 1.0));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 16f));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, true));
    }

    @Override
    public String bossId() {
        return "cinder_warden";
    }

    @Override
    protected boolean fireproof() {
        return true;
    }

    @Override
    protected void bossTick() {
        int t = ticksExisted;
        if (t % 80 == 40 && getAttackTarget() != null)
            bolt(getAttackTarget(), ArtDamage.EMBER, damage() * 0.6f, 0.6, false);
        if (t % 160 == 0 && getAttackTarget() != null && getDistanceSqToEntity(getAttackTarget()) < 49)
            slam(5, damage() * 0.75f, ArtDamage.EMBER, 1.0);
        if (t % 40 == 20) { // burning ground: players standing near it catch fire
            for (EntityPlayer p : ConfluenceBosses.playersNear(worldObj, posX, posY, posZ, 6))
                if (p.onGround && !p.capabilities.isCreativeMode) p.setFire(2);
            particles("lava", 8, 3);
        }
    }
}
