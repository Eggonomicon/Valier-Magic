package com.valier.magic.sorcery.confluence.boss;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/**
 * LuV: the Hollow Colossus, a giant automaton gone wrong. Slow. Its plating takes only a third of every hit; every 15 s
 * its core opens for 5 s and takes double. Every 6 s it stamps the ground (plain damage, a strong throw, 7 blocks).
 * Called with a Broken Automaton Core. Drops the Colossus Gear.
 */
public class EntityHollowColossus extends EntityConfluenceBoss {

    private static final int CYCLE = 300, OPEN = 100;

    public EntityHollowColossus(World w) {
        super(w);
        setSize(1.8f, 4.6f);
        stepHeight = 1.5f;
        tasks.addTask(2, new EntityAIAttackOnCollide(this, 1.0, true));
        tasks.addTask(5, new EntityAIMoveTowardsRestriction(this, 1.0));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 20f));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, true));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.2);
    }

    @Override
    public String bossId() {
        return "hollow_colossus";
    }

    public boolean coreOpen() {
        return phase() == 1;
    }

    @Override
    protected float artFactor(DamageSource s, int art) {
        return super.artFactor(s, art) * (coreOpen() ? 2.0f : 0.35f);
    }

    @Override
    protected void bossTick() {
        int c = ticksExisted % CYCLE;
        boolean open = c >= CYCLE - OPEN;
        if (open != coreOpen()) {
            setPhase(open ? 1 : 0);
            if (open) particles("crit", 30, 0.8);
        }
        if (ticksExisted % 120 == 60 && getAttackTarget() != null && getDistanceSqToEntity(getAttackTarget()) < 81)
            slam(7, damage() * 0.8f, ArtDamage.PLAIN, 1.6);
    }
}
