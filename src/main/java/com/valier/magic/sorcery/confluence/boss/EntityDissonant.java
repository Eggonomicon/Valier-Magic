package com.valier.magic.sorcery.confluence.boss;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import com.valier.magic.sorcery.confluence.ConfluenceConfig;

/**
 * ZPM: the Dissonant, magic out of balance. It floats and fights with one art at a time, switching every 10 to 20 s;
 * its shield takes only the art it is not using: its own art does nothing, plain damage half, the other art 125%. It
 * fires a fan of three bolts of its art every 3 s. Called with two Unbalanced Foci. Drops the Dissonant Shard.
 */
public class EntityDissonant extends EntityConfluenceBoss {

    public EntityDissonant(World w) {
        super(w);
        setSize(1.4f, 1.8f);
    }

    @Override
    public String bossId() {
        return "dissonant";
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
    protected float artFactor(DamageSource s, int art) {
        int own = ward();
        if (art == ArtDamage.PLAIN) return 0.5f;
        return art == own ? 0f : (float) ConfluenceConfig.otherArt;
    }

    @Override
    protected void bossTick() {
        pickFlyingTarget(32);
        EntityLivingBase t = getAttackTarget();
        if (t == null) {
            flyToward(homeX() + 0.5, homeY() + 5, homeZ() + 0.5, 0.03, 0.2);
            return;
        }
        double a = ticksExisted * 0.03, r = 8;
        flyToward(t.posX + Math.cos(a) * r, t.posY + 4, t.posZ + Math.sin(a) * r, 0.04, 0.4);
        if (ticksExisted % 60 == 0) {
            float d = damage() * 0.55f;
            bolt(t, ward(), d, 0.6, false);
            fan(t, d, 0.35);
            fan(t, d, -0.35);
        }
    }

    /** A bolt aimed {@code angle} radians to one side of the target. */
    private void fan(EntityLivingBase t, float dmg, double angle) {
        double dx = t.posX - posX, dz = t.posZ - posZ;
        double c = Math.cos(angle), s = Math.sin(angle);
        double rx = posX + dx * c - dz * s, rz = posZ + dx * s + dz * c;
        double sy = posY + height * 0.7, dy = t.posY + t.height * 0.5 - sy; // the target, turned around the boss
        double ax = rx - posX, az = rz - posZ, len = Math.max(0.01, Math.sqrt(ax * ax + dy * dy + az * az));
        if (bolts >= 6) return;
        EntityBossBolt b = new EntityBossBolt(
            worldObj,
            this,
            ward(),
            dmg,
            posX,
            sy,
            posZ,
            ax / len * 0.6,
            dy / len * 0.6,
            az / len * 0.6,
            null);
        if (worldObj.spawnEntityInWorld(b)) bolts++;
    }
}
