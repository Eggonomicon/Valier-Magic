package com.valier.magic.embers.entity;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.energy.ember.IEmberPacketTarget;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/**
 * A burst of ember flying from an emitter to its receptor (Embers' EntityEmberPacket): it homes in on the target,
 * steering
 * harder within 3 blocks, and delivers its ember to the first {@link IEmberPacketTarget} whose block centre it passes
 * through. Lives 80 ticks. Clients draw it as a trail of glowing sparks.
 */
public class EntityEmberPacket extends Entity implements IEntityAdditionalSpawnData {

    public int dx, dy, dz;
    public double value;
    public int lifetime = 80;

    public EntityEmberPacket(World w) {
        super(w);
        setSize(0.25f, 0.25f);
        noClip = true;
    }

    public EntityEmberPacket(World w, double x, double y, double z, double vx, double vy, double vz, int dx, int dy,
        int dz, double value) {
        this(w);
        setPosition(x, y, z);
        motionX = vx;
        motionY = vy;
        motionZ = vz;
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.value = value;
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (--lifetime <= 0) {
            setDead();
            return;
        }
        double tx = dx + 0.5 - posX, ty = dy + 0.5 - posY, tz = dz + 0.5 - posZ;
        double len = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (len > 1e-6) {
            tx *= 0.3 / len;
            ty *= 0.3 / len;
            tz *= 0.3 / len;
            double weight = len <= 3 ? 0.9 * ((3.0 - len) / 3.0) : 0;
            motionX = (0.9 - weight) * motionX + (0.1 + weight) * tx;
            motionY = (0.9 - weight) * motionY + (0.1 + weight) * ty;
            motionZ = (0.9 - weight) * motionZ + (0.1 + weight) * tz;
        }
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        if (worldObj.isRemote) {
            double ddx = posX - prevPosX, ddy = posY - prevPosY, ddz = posZ - prevPosZ;
            int n = (int) Math.ceil(Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz) * 20);
            for (int i = 0; i < n; i++) {
                double c = i / (double) n;
                EmbersModule.proxy.glow(
                    worldObj,
                    prevPosX + ddx * c,
                    prevPosY + ddy * c,
                    prevPosZ + ddz * c,
                    0.0125 * (rand.nextFloat() - 0.5),
                    0.0125 * (rand.nextFloat() - 0.5),
                    0.0125 * (rand.nextFloat() - 0.5),
                    1f,
                    0.25f,
                    0.0625f,
                    2f,
                    12);
            }
            return;
        }
        int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(posY), bz = MathHelper.floor_double(posZ);
        if (posX > bx + 0.25 && posX < bx + 0.75
            && posY > by + 0.25
            && posY < by + 0.75
            && posZ > bz + 0.25
            && posZ < bz + 0.75
            && worldObj.blockExists(bx, by, bz)) {
            TileEntity te = worldObj.getTileEntity(bx, by, bz);
            if (te instanceof IEmberPacketTarget t) {
                t.receivePacket(value);
                te.markDirty();
                EmbersNet.fx(worldObj, 1, posX, posY, posZ);
                worldObj.playSoundEffect(
                    posX,
                    posY,
                    posZ,
                    EmbersModule.SOUND + "block.ember_transfer.receive.small",
                    1f,
                    1f);
                setDead();
            }
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound t) {
        dx = t.getInteger("DX");
        dy = t.getInteger("DY");
        dz = t.getInteger("DZ");
        value = t.getDouble("Value");
        lifetime = t.getInteger("Life");
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound t) {
        t.setInteger("DX", dx);
        t.setInteger("DY", dy);
        t.setInteger("DZ", dz);
        t.setDouble("Value", value);
        t.setInteger("Life", lifetime);
    }

    @Override
    public void writeSpawnData(ByteBuf b) {
        b.writeInt(dx);
        b.writeInt(dy);
        b.writeInt(dz);
        b.writeDouble(motionX);
        b.writeDouble(motionY);
        b.writeDouble(motionZ);
    }

    @Override
    public void readSpawnData(ByteBuf b) {
        dx = b.readInt();
        dy = b.readInt();
        dz = b.readInt();
        motionX = b.readDouble();
        motionY = b.readDouble();
        motionZ = b.readDouble();
    }

    @Override
    public boolean isInRangeToRenderDist(double d) {
        return d < 64 * 64;
    }
}
