package com.valier.magic.sorcery.confluence.boss;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import com.valier.magic.sorcery.confluence.ConfluenceConfig;

/**
 * UXV: the Last Light (1.5), the last fight before Ascension, on the realm's Heart isle. A floating light that
 * remembers both arts, in three phases by its health:
 * <ul>
 * <li>above two thirds: it wards against one art at a time (switching every 10 to 20 s) and fires star bolts;</li>
 * <li>two thirds to one third: also a nova around it every 8 s (both arts in turn), so foes keep moving;</li>
 * <li>below one third: it heals half a percent a second while no foe is within 5 blocks, and pulls foes within 16
 * blocks toward it every 10 s, so it must be fought up close.</li>
 * </ul>
 * Drops the Last Light, Ascension's final token.
 */
public class EntityLastLight extends EntityConfluenceBoss {

    public EntityLastLight(World w) {
        super(w);
        setSize(1.6f, 2.2f);
    }

    @Override
    public String bossId() {
        return "last_light";
    }

    @Override
    public boolean flies() {
        return true;
    }

    @Override
    protected boolean fireproof() {
        return true;
    }

    /** 0, 1 or 2 by health: above two thirds, to one third, below. */
    int stage() {
        float f = getHealth() / Math.max(1, getMaxHealth());
        return f > 2f / 3 ? 0 : f > 1f / 3 ? 1 : 2;
    }

    @Override
    protected float artFactor(DamageSource s, int art) {
        int own = ward();
        if (art == ArtDamage.PLAIN) return 0.5f;
        return art == own ? 0.1f : (float) ConfluenceConfig.otherArt;
    }

    @Override
    protected void bossTick() {
        int st = stage();
        if (phase() != st) setPhase(st);
        if (ward() == ArtDamage.PLAIN) switchWard();
        pickFlyingTarget(32);
        EntityLivingBase t = getAttackTarget();
        if (t == null) {
            flyToward(homeX() + 0.5, homeY() + 4, homeZ() + 0.5, 0.03, 0.2);
            return;
        }
        double a = ticksExisted * 0.025, r = st == 2 ? 3 : 7;
        flyToward(t.posX + Math.cos(a) * r, t.posY + (st == 2 ? 1.5 : 3.5), t.posZ + Math.sin(a) * r, 0.04, 0.4);
        if (ticksExisted % 60 == 0) bolt(t, ArtDamage.STAR, damage() * 0.5f, 0.65, st >= 1);
        if (st >= 1 && ticksExisted % 160 == 80) {
            slam(6, damage() * 0.6f, (ticksExisted / 160) % 2 == 0 ? ArtDamage.STAR : ArtDamage.EMBER, 1.2);
            particles("fireworksSpark", 40, 3);
        }
        if (st == 2) {
            if (ticksExisted % 20 == 0 && nearestPlayer(5) == null && getHealth() < getMaxHealth())
                heal(getMaxHealth() * 0.005f);
            if (ticksExisted % 200 == 100)
                for (EntityPlayer p : ConfluenceBosses.playersNear(worldObj, posX, posY, posZ, 16)) {
                    if (p.capabilities.isCreativeMode) continue;
                    double dx = posX - p.posX, dy = posY - p.posY, dz = posZ - p.posZ;
                    double len = Math.max(0.5, Math.sqrt(dx * dx + dy * dy + dz * dz));
                    p.addVelocity(dx / len * 1.2, Math.max(0.2, dy / len * 0.6), dz / len * 1.2);
                    p.velocityChanged = true;
                }
        }
    }
}
