package com.valier.magic.sorcery.confluence.boss;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import com.valier.magic.embers.entity.EntityAncientGolem;

/**
 * UEV: the Forge-Father, the spirit of the old dwarven smith-king of Embers' lore. Hammer blows; a volley of three
 * ember
 * bolts every 4 s; every 7 s a hammer slam (ember, 6 blocks). Every 20 s it wakes an Ancient Golem to fight for it, two
 * at most; they drop nothing and fall when it does. At half health its forge fury makes it faster and its attacks come
 * sooner. Fireproof. Called with a Reawakened Motive Core. Drops the Forge-Father's Hammerhead.
 */
public class EntityForgeFather extends EntityConfluenceBoss {

    private static final UUID FURY = UUID.fromString("7b0f4f1e-6c55-4d0e-9f0b-1c4f1f3b7e21");
    private final List<EntityLiving> minions = new ArrayList<>();

    public EntityForgeFather(World w) {
        super(w);
        setSize(1.3f, 2.9f);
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
        return "forge_father";
    }

    @Override
    protected boolean fireproof() {
        return true;
    }

    public boolean inFury() {
        return phase() == 1;
    }

    @Override
    protected void bossTick() {
        if (!inFury() && getHealth() < getMaxHealth() * 0.5f) {
            setPhase(1);
            getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .applyModifier(new AttributeModifier(FURY, "forge fury", 0.3, 1));
            particles("lava", 40, 1.2);
        }
        int slow = inFury() ? 7 : 10; // tenths: attacks come 30% sooner in fury
        EntityLivingBase t = getAttackTarget();
        if (t == null) return;
        if (ticksExisted % (8 * slow) == 0) {
            float d = damage() * 0.5f;
            bolt(t, ArtDamage.EMBER, d, 0.7, false);
            bolt(t, ArtDamage.EMBER, d, 0.6, true);
            bolt(t, ArtDamage.EMBER, d, 0.5, false);
        }
        if (ticksExisted % (14 * slow) == 7 * slow && getDistanceSqToEntity(t) < 49)
            slam(6, damage() * 0.8f, ArtDamage.EMBER, 1.2);
        if (ticksExisted % 400 == 200) wakeGolem(t);
    }

    private void wakeGolem(EntityLivingBase t) {
        minions.removeIf(m -> m == null || m.isDead || m.getHealth() <= 0);
        if (minions.size() >= 2) return;
        EntityAncientGolem g = new EntityAncientGolem(worldObj);
        double[] spot = ConfluenceBosses.spot(worldObj, this, homeX(), homeY(), homeZ(), rand.nextDouble() * 6.28);
        if (spot == null) return;
        g.setLocationAndAngles(spot[0], spot[1], spot[2], rand.nextFloat() * 360f, 0f);
        g.getEntityData()
            .setBoolean("ValierBossMinion", true);
        g.setAttackTarget(t);
        if (worldObj.spawnEntityInWorld(g)) {
            minions.add(g);
            particles("flame", 30, 1);
        }
    }

    @Override
    public void onDeath(net.minecraft.util.DamageSource s) {
        super.onDeath(s);
        dismissGolems(); // at once, not when the body is gone a second later
    }

    @Override
    public void setDead() {
        dismissGolems();
        super.setDead();
    }

    private void dismissGolems() {
        for (EntityLiving m : minions) if (m != null && !m.isDead) m.setDead();
        minions.clear();
    }
}
