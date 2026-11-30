package com.valier.magic.sorcery.confluence.boss;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;

/**
 * UIV: the Warden of the Dim Isle, one of the three Realm Wardens (1.5), a starlight duellist. Every 6 s it blinks to
 * stand behind its foe. A melee hit puts it on guard for 2 s (phase 1): while on guard it takes only 40% and strikes
 * back a quarter of the blow as starlight. A fan of three star bolts every 5 s. It lives on the realm's Dim Isle (no
 * Calling); its key, with the other two Wardens' keys, opens the Heart isle.
 */
public class EntityDimWarden extends EntityConfluenceBoss {

    private int guardUntil;

    public EntityDimWarden(net.minecraft.world.World w) {
        super(w);
        setSize(0.8f, 2.4f);
        tasks.addTask(2, new EntityAIAttackOnCollide(this, 1.25, true));
        tasks.addTask(5, new EntityAIMoveTowardsRestriction(this, 1.0));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 16f));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, true));
    }

    @Override
    public String bossId() {
        return "dim_warden";
    }

    /** On guard after a melee hit (also drawn brighter on clients). */
    public boolean onGuard() {
        return phase() == 1;
    }

    @Override
    protected float artFactor(DamageSource s, int art) {
        return super.artFactor(s, art) * (onGuard() ? 0.4f : 1f);
    }

    static boolean melee(DamageSource s) {
        Entity src = s.getEntity();
        return src != null && src == s.getSourceOfDamage() && !s.isProjectile() && !s.isMagicDamage();
    }

    @Override
    public boolean attackEntityFrom(DamageSource s, float amount) {
        if (!worldObj.isRemote && melee(s) && s.getEntity() instanceof EntityLivingBase a) {
            if (onGuard() && a != this) {
                // the riposte: a quarter of the blow comes back as starlight (it never strikes for anyone else)
                a.attackEntityFrom(ArtDamage.star(this, this), amount * 0.25f);
                particles("fireworksSpark", 12, 0.6);
            } else {
                guardUntil = ticksExisted + 40;
                setPhase(1);
            }
        }
        return super.attackEntityFrom(s, amount);
    }

    @Override
    protected void bossTick() {
        if (onGuard() && ticksExisted >= guardUntil) setPhase(0);
        EntityLivingBase t = getAttackTarget();
        if (t == null) return;
        if (ticksExisted % 120 == 60) blinkBehind(t);
        if (ticksExisted % 100 == 0) {
            float d = damage() * 0.5f;
            bolt(t, ArtDamage.STAR, d, 0.7, false);
            fan(t, d, 0.3);
            fan(t, d, -0.3);
        }
    }

    /** Steps to 3 blocks behind the foe, if there is room to stand there; never through a wall it can't see past. */
    boolean blinkBehind(EntityLivingBase t) {
        double yaw = Math.toRadians(t.rotationYaw);
        double bx = t.posX + Math.sin(yaw) * 3, bz = t.posZ - Math.cos(yaw) * 3;
        int x = MathHelper.floor_double(bx), z = MathHelper.floor_double(bz);
        for (int y = MathHelper.floor_double(t.posY) + 1; y >= MathHelper.floor_double(t.posY) - 2; y--) {
            if (!worldObj.blockExists(x, y, z)) return false;
            if (!worldObj.getBlock(x, y - 1, z)
                .getMaterial()
                .blocksMovement() || !worldObj.isAirBlock(x, y, z)
                || !worldObj.isAirBlock(x, y + 1, z)
                || !worldObj.isAirBlock(x, y + 2, z)) continue;
            particles("portal", 24, 0.8);
            setPositionAndUpdate(x + 0.5, y, z + 0.5);
            faceEntity(t, 180, 90);
            particles("fireworksSpark", 16, 0.8);
            return true;
        }
        return false;
    }

    /** A star bolt aimed {@code angle} radians to one side of the target. */
    private void fan(EntityLivingBase t, float dmg, double angle) {
        if (bolts >= 6) return;
        double dx = t.posX - posX, dz = t.posZ - posZ, c = Math.cos(angle), s = Math.sin(angle);
        double ax = dx * c - dz * s, az = dx * s + dz * c;
        double sy = posY + height * 0.7, dy = t.posY + t.height * 0.5 - sy;
        double len = Math.max(0.01, Math.sqrt(ax * ax + dy * dy + az * az));
        EntityBossBolt b = new EntityBossBolt(
            worldObj,
            this,
            ArtDamage.STAR,
            dmg,
            posX,
            sy,
            posZ,
            ax / len * 0.7,
            dy / len * 0.7,
            az / len * 0.7,
            null);
        if (worldObj.spawnEntityInWorld(b)) bolts++;
    }
}
