package com.valier.magic.sorcery.confluence.boss;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

/**
 * UHV: the Aurora Serpent, a sky wyrm; the fight is in the air. It circles 10 to 16 blocks above its stone, fires three
 * aurora (star) bolts every 3 s, and every 5 s dives at its target, striking on contact, then climbs again. Only its
 * head has a body (2 x 2 blocks); the trailing coils are drawn on clients from where the head has been. Called with an
 * Aurora Focus under open sky. Drops the Aurora Scale.
 */
public class EntityAuroraSerpent extends EntityConfluenceBoss {

    /** Client only: where the head has been, newest first, for drawing the coils. */
    public final double[][] trail = new double[48][3];
    public int trailFilled;
    private int diveTicks;

    public EntityAuroraSerpent(World w) {
        super(w);
        setSize(2.0f, 2.0f);
    }

    @Override
    public String bossId() {
        return "aurora_serpent";
    }

    @Override
    public boolean flies() {
        return true;
    }

    @Override
    protected boolean fireproof() {
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            System.arraycopy(trail, 0, trail, 1, trail.length - 1);
            trail[0] = new double[] { posX, posY + height * 0.5, posZ };
            if (trailFilled < trail.length) trailFilled++;
        }
    }

    @Override
    protected void bossTick() {
        pickFlyingTarget(40);
        EntityLivingBase t = getAttackTarget();
        if (t != null && ticksExisted % 100 == 0) diveTicks = 40;
        if (diveTicks > 0 && t != null) {
            diveTicks--;
            flyToward(t.posX, t.posY + 1, t.posZ, 0.09, 0.9);
            if (getDistanceSqToEntity(t) < 6.5) {
                attackEntityAsMob(t);
                diveTicks = 0;
            }
            return;
        }
        double a = ticksExisted * 0.025, r = 12, h = 10 + 6 * Math.sin(ticksExisted * 0.01);
        flyToward(homeX() + 0.5 + Math.cos(a) * r, homeY() + h, homeZ() + 0.5 + Math.sin(a) * r, 0.05, 0.5);
        if (t != null && ticksExisted % 60 == 30) {
            float d = damage() * 0.5f;
            bolt(t, ArtDamage.STAR, d, 0.8, true);
            bolt(t, ArtDamage.STAR, d, 0.7, false);
            bolt(t, ArtDamage.STAR, d, 0.6, false);
        }
    }
}
