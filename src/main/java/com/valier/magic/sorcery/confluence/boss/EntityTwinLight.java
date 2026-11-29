package com.valier.magic.sorcery.confluence.boss;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/**
 * IV: the Twin Lights, two bosses, one of each art. Each floats a few blocks up, keeps its distance and fires bolts of
 * its own art every 2 s; each is warded against its own art for good, so the ember twin falls to starlight and the star
 * twin to ember. Each heals 1% a second while the other lives: bring them down together. The trophy (Twin Heart) drops
 * when the second dies. Called with an Ember Focus and a Star Focus.
 */
public class EntityTwinLight extends EntityConfluenceBoss {

    private static final int DW_ART = 22;
    private UUID twinId;
    private EntityTwinLight twin;

    public EntityTwinLight(World w) {
        super(w);
        setSize(1.2f, 1.2f);
    }

    @Override
    public String bossId() {
        return "twin_lights";
    }

    @Override
    public boolean flies() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DW_ART, (byte) ArtDamage.EMBER);
    }

    public int art() {
        return dataWatcher.getWatchableObjectByte(DW_ART);
    }

    void setArt(int art) {
        dataWatcher.updateObject(DW_ART, (byte) art);
        setWard(art);
    }

    @Override
    protected boolean fireproof() {
        return art() == ArtDamage.EMBER;
    }

    @Override
    protected void switchWard() {
        setWard(art()); // fixed: its own art
    }

    @Override
    void linkPair(List<EntityConfluenceBoss> all) {
        for (EntityConfluenceBoss b : all) if (b != this && b instanceof EntityTwinLight t) {
            twin = t;
            twinId = t.getUniqueID();
        }
    }

    private EntityTwinLight twin() {
        if ((twin == null || twin.isDead) && twinId != null && ticksExisted % 20 == 0) {
            EntityConfluenceBoss b = ConfluenceBosses.find(twinId);
            twin = b instanceof EntityTwinLight t ? t : null;
        }
        return twin != null && !twin.isDead && twin.getHealth() > 0 ? twin : null;
    }

    @Override
    protected void bossTick() {
        pickFlyingTarget(32);
        EntityLivingBase t = getAttackTarget();
        double side = art() == ArtDamage.EMBER ? 1 : -1;
        if (t != null) {
            double dx = posX - t.posX, dz = posZ - t.posZ, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
            // keep about 7 blocks off, each twin on its own side
            flyToward(
                t.posX + dx / d * 7 + side * dz / d * 3,
                t.posY + 3,
                t.posZ + dz / d * 7 - side * dx / d * 3,
                0.04,
                0.35);
            if (ticksExisted % 40 == (art() == ArtDamage.EMBER ? 0 : 20)) bolt(t, art(), damage() * 0.7f, 0.6, false);
        } else flyToward(homeX() + 0.5 + side * 3, homeY() + 4, homeZ() + 0.5, 0.03, 0.2);
        if (ticksExisted % 20 == 0 && twin() != null && getHealth() < getMaxHealth()) heal(getMaxHealth() * 0.01f);
    }

    @Override
    protected boolean dropsTrophy() {
        return twin() == null;
    }

    @Override
    protected void writeBoss(NBTTagCompound b) {
        b.setByte("art", (byte) art());
        if (twinId != null) b.setString("twin", twinId.toString());
    }

    @Override
    protected void readBoss(NBTTagCompound b) {
        setArt(b.getByte("art") == ArtDamage.STAR ? ArtDamage.STAR : ArtDamage.EMBER);
        try {
            twinId = b.hasKey("twin") ? UUID.fromString(b.getString("twin")) : null;
        } catch (IllegalArgumentException e) {
            twinId = null;
        }
    }
}
