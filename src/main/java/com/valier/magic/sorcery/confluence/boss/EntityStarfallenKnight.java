package com.valier.magic.sorcery.confluence.boss;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.valier.magic.sorcery.confluence.ConfluenceConfig;

/**
 * EV: the Starfallen Knight, a suit of armour moved by a fallen star. Melee; a star bolt every 5 s; every 10 s it
 * blinks
 * along starlight to behind its target. At night it is shielded: anything but starlight does half. Called with a
 * Celestial Focus under a full moon. Drops the Starfallen Crest.
 */
public class EntityStarfallenKnight extends EntityConfluenceBoss {

    public EntityStarfallenKnight(World w) {
        super(w);
        setSize(0.8f, 2.6f);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackOnCollide(this, 1.1, true));
        tasks.addTask(5, new EntityAIMoveTowardsRestriction(this, 1.0));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 16f));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, true));
    }

    @Override
    public String bossId() {
        return "starfallen_knight";
    }

    @Override
    protected float artFactor(DamageSource s, int art) {
        float f = super.artFactor(s, art);
        if (!worldObj.isDaytime() && art != ArtDamage.STAR) f *= 0.5f; // the night shield
        return f;
    }

    @Override
    protected void bossTick() {
        EntityLivingBase t = getAttackTarget();
        setPhase(worldObj.isDaytime() ? 0 : 1); // the client draws the shield at night
        if (t == null) return;
        if (ticksExisted % 100 == 50) bolt(t, ArtDamage.STAR, damage() * 0.6f, 0.7, true);
        if (ticksExisted % 200 == 0) blink(t);
    }

    /** To about 3 blocks behind the target, if there is room and it stays in the arena. */
    private void blink(EntityLivingBase t) {
        float yaw = t.rotationYaw * (float) Math.PI / 180f;
        double bx = t.posX + MathHelper.sin(yaw) * 3, bz = t.posZ - MathHelper.cos(yaw) * 3;
        double hx = bx - (homeX() + 0.5), hz = bz - (homeZ() + 0.5);
        if (hx * hx + hz * hz > ConfluenceConfig.leashRadius * ConfluenceConfig.leashRadius) return;
        for (int dy = 1; dy >= -2; dy--) {
            double by = Math.floor(t.posY) + dy;
            int ix = MathHelper.floor_double(bx), iy = MathHelper.floor_double(by), iz = MathHelper.floor_double(bz);
            if (!worldObj.getBlock(ix, iy - 1, iz)
                .getMaterial()
                .blocksMovement()) continue;
            AxisAlignedBB box = AxisAlignedBB
                .getBoundingBox(bx - width / 2, by, bz - width / 2, bx + width / 2, by + height, bz + width / 2);
            if (!worldObj.getCollidingBoundingBoxes(this, box)
                .isEmpty() || worldObj.isAnyLiquid(box)) continue;
            particles("fireworksSpark", 30, 0.6);
            setPositionAndUpdate(bx, by, bz);
            particles("fireworksSpark", 30, 0.6);
            return;
        }
    }
}
