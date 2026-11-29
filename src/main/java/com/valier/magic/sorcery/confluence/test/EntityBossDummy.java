package com.valier.magic.sorcery.confluence.test;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/**
 * Self-tests only: a stand-in for a player for the bosses to fight (no real player is online on the test server). It
 * stands still, never dies (healed every tick) and counts the hits it takes. Registered only on a self-test server.
 */
public class EntityBossDummy extends EntityCreature {

    public int hits;
    public float damageTaken;

    public EntityBossDummy(World w) {
        super(w);
        setSize(0.6f, 1.8f);
        func_110163_bv();
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(1000);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
    }

    @Override
    protected boolean isAIEnabled() {
        return false;
    }

    @Override
    public boolean attackEntityFrom(DamageSource s, float amount) {
        if (s == DamageSource.outOfWorld) return super.attackEntityFrom(s, amount);
        if (s.getEntity() == null && s.getSourceOfDamage() == null) return false; // only the bosses' blows count
        hits++;
        damageTaken += amount;
        hurtResistantTime = 0;
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote) {
            setHealth(getMaxHealth());
            extinguish();
            motionX = motionZ = 0;
        }
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }
}
