package com.valier.magic.embers.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;

/**
 * Ancient Golem (Embers' EntityAncientGolem): 40 health, 6 attack, knockback-proof, fireproof; every 5 seconds it fires
 * an ember bolt (4 damage) at its target. Drops 4-11 Archaic Bricks and an Ancient Motive Core, which the Ancient Codex
 * is made from.
 */
public class EntityAncientGolem extends EntityMob {

    public EntityAncientGolem(World w) {
        super(w);
        setSize(0.6f, 1.8f);
        experienceValue = 10;
        isImmuneToFire = true;
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackOnCollide(this, EntityPlayer.class, 0.46, true));
        tasks.addTask(5, new EntityAIMoveTowardsRestriction(this, 0.46));
        tasks.addTask(7, new EntityAIWander(this, 0.46));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 8f));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.5);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(6);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        rotationYaw = rotationYawHead;
        if (!worldObj.isRemote && !isDead && getHealth() > 0 && ticksExisted % 100 == 0 && getAttackTarget() != null) {
            Vec3 look = getLookVec();
            EntityEmberBolt bolt = new EntityEmberBolt(
                worldObj,
                this,
                posX,
                posY + 1.6,
                posZ,
                look.xCoord * 0.5,
                look.yCoord * 0.5,
                look.zCoord * 0.5);
            worldObj.spawnEntityInWorld(bolt);
            worldObj.playSoundAtEntity(this, "mob.ghast.fireball", 1f, 1f);
        }
    }

    @Override
    public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
        if (!worldObj.isRemote && source.getEntity() instanceof net.minecraft.entity.player.EntityPlayer p)
            com.valier.magic.codex.Codex.event(p, "embers.golem.met");
        return super.attackEntityFrom(source, amount);
    }

    /** A ruin's golem (persistent) tells players near it that they found a ruin, every two seconds. */
    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote || ticksExisted % 40 != 0 || !isNoDespawnRequired()) return;
        for (Object o : worldObj
            .getEntitiesWithinAABB(net.minecraft.entity.player.EntityPlayer.class, boundingBox.expand(12, 6, 12)))
            com.valier.magic.codex.Codex.event((net.minecraft.entity.player.EntityPlayer) o, "embers.ruins.found");
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        if (e instanceof net.minecraft.entity.player.EntityPlayer p)
            com.valier.magic.codex.Codex.event(p, "embers.golem.met");
        if (!super.attackEntityAsMob(e)) return false;
        playSound(EmbersModule.SOUND + "entity.ancient_golem.punch", 1f, 1f);
        return true;
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return EmbersModule.SOUND + "entity.ancient_golem.hurt";
    }

    @Override
    protected String getDeathSound() {
        return EmbersModule.SOUND + "entity.ancient_golem.death";
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {
        playSound(EmbersModule.SOUND + "entity.ancient_golem.step", 0.5f, 1f);
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        dropItem(Content.brickArchaic, 4 + rand.nextInt(8));
        dropItem(Content.ancientMotiveCore, 1);
    }
}
