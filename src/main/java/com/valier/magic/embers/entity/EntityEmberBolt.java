package com.valier.magic.embers.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.valier.magic.embers.EmbersModule;

/**
 * An ember bolt (the Ancient Golem's, the Caster Orb's): flies straight (no gravity), {@link #damage} to a creature it
 * hits, never harms blocks, gone after 3 seconds or on any hit.
 */
public class EntityEmberBolt extends EntityThrowable {

    /** Damage on a hit (the golem's 4; the Caster Orb sets its own). */
    public float damage = 4f;

    public EntityEmberBolt(World w) {
        super(w);
        setSize(0.25f, 0.25f);
    }

    public EntityEmberBolt(World w, EntityLivingBase shooter, double x, double y, double z, double vx, double vy,
        double vz) {
        super(w, shooter);
        setSize(0.25f, 0.25f);
        setPosition(x, y, z);
        motionX = vx;
        motionY = vy;
        motionZ = vz;
    }

    @Override
    protected float getGravityVelocity() {
        return 0;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (ticksExisted > 60) setDead();
        if (worldObj.isRemote) for (int i = 0; i < 3; i++) EmbersModule.proxy.glow(
            worldObj,
            posX + (rand.nextFloat() - 0.5) * 0.2,
            posY + (rand.nextFloat() - 0.5) * 0.2,
            posZ + (rand.nextFloat() - 0.5) * 0.2,
            0,
            0,
            0,
            1f,
            0.25f,
            0.0625f,
            3f,
            12);
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        if (hit.entityHit != null && hit.entityHit != getThrower()) hit.entityHit.attackEntityFrom(
            DamageSource.causeIndirectMagicDamage(this, getThrower())
                .setFireDamage(),
            damage);
        setDead();
    }
}
