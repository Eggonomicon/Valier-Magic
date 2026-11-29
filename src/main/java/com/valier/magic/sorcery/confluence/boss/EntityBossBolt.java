package com.valier.magic.sorcery.confluence.boss;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/**
 * A boss's bolt of ember or starlight. It flies straight (or turns a little toward its target), hits the first player
 * in its way and is gone on any block: it never sets fire to blocks or breaks them (unlike vanilla fireballs). It lives
 * 5 seconds at most and is not saved with the world.
 */
public class EntityBossBolt extends Entity implements IEntityAdditionalSpawnData {

    private EntityConfluenceBoss owner;
    private EntityLivingBase target;
    private int art;
    private float damage;
    private int life;

    public EntityBossBolt(World w) {
        super(w);
        setSize(0.4f, 0.4f);
        noClip = true;
    }

    EntityBossBolt(World w, EntityConfluenceBoss owner, int art, float damage, double x, double y, double z, double mx,
        double my, double mz, EntityLivingBase homingTarget) {
        this(w);
        this.owner = owner;
        this.art = art;
        this.damage = damage;
        this.target = homingTarget;
        setPosition(x, y, z);
        motionX = mx;
        motionY = my;
        motionZ = mz;
    }

    public int art() {
        return art;
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            String p = art == ArtDamage.STAR ? "fireworksSpark" : art == ArtDamage.EMBER ? "flame" : "smoke";
            worldObj.spawnParticle(p, posX, posY, posZ, 0, 0, 0);
            posX += motionX;
            posY += motionY;
            posZ += motionZ;
            setPosition(posX, posY, posZ);
            return;
        }
        if (++life > 100 || owner == null || owner.isDead) {
            setDead();
            return;
        }
        if (target != null && !target.isDead && life % 5 == 0) { // turn a little toward the target
            double speed = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
            double dx = target.posX - posX, dy = target.posY + target.height * 0.5 - posY, dz = target.posZ - posZ;
            double len = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
            motionX = motionX * 0.8 + dx / len * speed * 0.2;
            motionY = motionY * 0.8 + dy / len * speed * 0.2;
            motionZ = motionZ * 0.8 + dz / len * speed * 0.2;
        }
        Vec3 from = Vec3.createVectorHelper(posX, posY, posZ);
        Vec3 to = Vec3.createVectorHelper(posX + motionX, posY + motionY, posZ + motionZ);
        MovingObjectPosition block = worldObj.func_147447_a(from, to, false, true, false);
        double reach = 1.0;
        if (block != null) reach = block.hitVec.distanceTo(from) / Math.max(1e-6, to.distanceTo(from));
        @SuppressWarnings("unchecked")
        List<Entity> near = worldObj.getEntitiesWithinAABBExcludingEntity(
            this,
            boundingBox.addCoord(motionX * reach, motionY * reach, motionZ * reach)
                .expand(0.3, 0.3, 0.3));
        EntityLivingBase aim = owner.getAttackTarget();
        for (Entity e : near) {
            if (!(e instanceof EntityLivingBase p) || e == owner || e instanceof EntityConfluenceBoss) continue;
            if (p instanceof EntityPlayer pl ? pl.capabilities.isCreativeMode : p != aim) continue;
            AxisAlignedBB box = p.boundingBox.expand(0.3, 0.3, 0.3);
            if (box.calculateIntercept(from, to) == null && !box.isVecInside(from)) continue;
            p.attackEntityFrom(
                art == ArtDamage.STAR ? ArtDamage.star(this, owner) : ArtDamage.ember(this, owner),
                damage);
            if (art == ArtDamage.EMBER) p.setFire(2);
            setDead();
            return;
        }
        if (block != null) {
            setDead();
            return;
        }
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
    }

    @Override
    public void setDead() {
        if (!isDead && !worldObj.isRemote && owner != null && owner.bolts > 0) owner.bolts--;
        super.setDead();
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound t) {
        return false; // never saved: a bolt lives 5 seconds
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound t) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound t) {}

    @Override
    public boolean isInRangeToRenderDist(double d) {
        return d < 64 * 64;
    }

    @Override
    public float getBrightness(float f) {
        return 1f;
    }

    @Override
    public int getBrightnessForRender(float f) {
        return 0xF000F0;
    }

    @Override
    public void writeSpawnData(ByteBuf b) {
        b.writeByte(art);
        b.writeFloat((float) motionX);
        b.writeFloat((float) motionY);
        b.writeFloat((float) motionZ);
    }

    @Override
    public void readSpawnData(ByteBuf b) {
        art = b.readByte();
        motionX = b.readFloat();
        motionY = b.readFloat();
        motionZ = b.readFloat();
    }
}
