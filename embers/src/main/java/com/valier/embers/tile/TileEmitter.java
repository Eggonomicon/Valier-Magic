package com.valier.embers.tile;

import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.embers.EmbersConfig;
import com.valier.embers.ValierEmbers;
import com.valier.embers.block.BlockFacing;
import com.valier.embers.entity.EntityEmberPacket;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;

/**
 * Ember Emitter (Embers' TileEntityEmitter): every 5 ticks pulls {@code emitterPull} from the block behind it; once a
 * second, while powered by redstone, fires a burst of up to {@code emitterBurst} at its linked receptor (linked with
 * the
 * Tinker's Hammer), if the receptor isn't full.
 */
public class TileEmitter extends TileBase implements IEmberStorage {

    public static final int MAX_LINK = 32;

    public boolean hasTarget;
    public int tx, ty, tz;
    private final int offset = new Random().nextInt(20);
    /** Self-tests: bursts fired. */
    public int bursts;

    public TileEmitter() {
        ember = new EmberStorage(EmbersConfig.emitterCapacity);
    }

    public void setTarget(int x, int y, int z) {
        hasTarget = true;
        tx = x;
        ty = y;
        tz = z;
        sync();
    }

    @Override
    protected void serverTick() {
        int meta = getBlockMetadata();
        if (ticks % 5 == 0 && ember.getEmber() < ember.getEmberCapacity()) {
            int[] b = BlockFacing.behind(xCoord, yCoord, zCoord, meta);
            TileEntity src = worldObj.getTileEntity(b[0], b[1], b[2]);
            if (src instanceof IEmberStorage s && s.givesEmberTo(meta) && s.getEmber() > 0) {
                double got = s.removeEmber(
                    Math.min(EmbersConfig.emitterPull, ember.getEmberCapacity() - ember.getEmber()),
                    false);
                ember.addEmber(got, false);
                if (got > 0) markDirty();
            }
        }
        if ((ticks + offset) % 20 == 0 && hasTarget
            && ember.getEmber() > EmbersConfig.emitterPull
            && worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord)
            && worldObj.blockExists(tx, ty, tz)) {
            TileEntity t = worldObj.getTileEntity(tx, ty, tz);
            if (t instanceof IEmberPacketTarget target && target.wantsPacket()) {
                double v = Math.min(EmbersConfig.emitterBurst, ember.getEmber());
                ember.removeEmber(v, false);
                int[] d = com.valier.embers.block.BlockModelBase.DIRS[meta % 6];
                double vy = d[1] != 0 ? 0.5 * d[1] : -0.01;
                EntityEmberPacket p = new EntityEmberPacket(
                    worldObj,
                    xCoord + 0.5,
                    yCoord + 0.5,
                    zCoord + 0.5,
                    0.5 * d[0],
                    vy,
                    0.5 * d[2],
                    tx,
                    ty,
                    tz,
                    v);
                worldObj.spawnEntityInWorld(p);
                worldObj.playSoundEffect(
                    xCoord + 0.5,
                    yCoord + 0.5,
                    zCoord + 0.5,
                    ValierEmbers.MODID + ":block.ember_transfer.emit.small",
                    1f,
                    1f);
                bursts++;
                markDirty();
            }
        }
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("HasTarget", hasTarget);
        tag.setInteger("TX", tx);
        tag.setInteger("TY", ty);
        tag.setInteger("TZ", tz);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        hasTarget = tag.getBoolean("HasTarget");
        tx = tag.getInteger("TX");
        ty = tag.getInteger("TY");
        tz = tag.getInteger("TZ");
    }
}
