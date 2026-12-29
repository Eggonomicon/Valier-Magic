package com.valier.magic.embers.tile;

import java.util.List;
import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.block.BlockFacing;
import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.entity.EntityEmberPacket;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Emitter (Embers' TileEntityEmitter): every 5 ticks pulls {@code emitterPull} from the block behind it; once a
 * second, while powered by redstone, fires a burst of up to {@code emitterBurst} at its linked receptor (linked with
 * the
 * Tinker's Hammer), if the receptor isn't full. Sleeps when it is full and can't fire (a redstone or neighbour change,
 * or
 * a new link, wakes it); looks again only every second while its source is empty.
 */
public class TileEmitter extends TileBase implements IEmberStorage, IEmberLinkSource {

    public static final int MAX_LINK = 32;

    public boolean hasTarget;
    public int tx, ty, tz;
    private boolean powered, poweredKnown;
    private long lastFire = -1000;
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
        wake();
    }

    @Override
    public boolean link(int x, int y, int z) {
        if (x == xCoord && y == yCoord && z == zCoord) return false;
        setTarget(x, y, z);
        return true;
    }

    @Override
    public void neighborChanged() {
        poweredKnown = false;
        wake();
    }

    @Override
    protected int serverWork(long now) {
        int meta = getBlockMetadata();
        if (!poweredKnown) {
            powered = worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord);
            poweredKnown = true;
        }
        boolean pulled = false, sourceEmpty = true;
        if (ember.getEmber() < ember.getEmberCapacity()) {
            int[] b = BlockFacing.behind(xCoord, yCoord, zCoord, meta);
            TileEntity src = worldObj.getTileEntity(b[0], b[1], b[2]);
            if (src instanceof IEmberStorage s && s.givesEmberTo(meta) && s.getEmber() > 0) {
                sourceEmpty = false;
                double got = s.removeEmber(
                    Math.min(
                        EmbersConfig.emitterPull * Math.max(1, elapsed(now, 20) / 5),
                        ember.getEmberCapacity() - ember.getEmber()),
                    false);
                ember.addEmber(got, false);
                countIn(got);
                pulled = got > 0;
            }
        }
        boolean canFire = hasTarget && powered;
        if (canFire && now - lastFire >= 20
            && (now + offset) % 20 < 5
            && ember.getEmber() > EmbersConfig.emitterPull
            && worldObj.blockExists(tx, ty, tz)) {
            TileEntity t = worldObj.getTileEntity(tx, ty, tz);
            if (t instanceof IEmberPacketTarget target && target.wantsPacket()) {
                double v = Math.min(EmbersConfig.emitterBurst, ember.getEmber());
                ember.removeEmber(v, false);
                countOut(v);
                int[] d = BlockModelBase.DIRS[meta % 6];
                double vy = d[1] != 0 ? 0.5 * d[1] : -0.01;
                worldObj.spawnEntityInWorld(
                    new EntityEmberPacket(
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
                        v));
                worldObj.playSoundEffect(
                    xCoord + 0.5,
                    yCoord + 0.5,
                    zCoord + 0.5,
                    EmbersModule.SOUND + "block.ember_transfer.emit.small",
                    1f,
                    1f);
                bursts++;
                artWork(30);
                lastFire = now;
            }
        }
        if (pulled || canFire) markDirty();
        boolean full = ember.getEmber() >= ember.getEmberCapacity();
        if (!canFire && (full || sourceEmpty && ember.getEmber() <= 0)) return full ? MagicScheduler.SLEEP : 20;
        return sourceEmpty && !canFire ? 20 : 5;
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

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setBoolean("T", hasTarget);
        if (hasTarget) t.setIntArray("At", new int[] { tx, ty, tz });
        t.setBoolean("Pow", worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord));
        t.setInteger("Bursts", bursts);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        int[] at = t.getIntArray("At");
        if (t.getBoolean("T") && at.length == 3) tip.add(EmbersWaila.tr("emitter.target", at[0], at[1], at[2]));
        else tip.add(EmbersWaila.tr("emitter.notarget"));
        if (!t.getBoolean("Pow")) tip.add(EmbersWaila.tr("emitter.redstone"));
        if (sneaking) tip.add(EmbersWaila.tr("emitter.bursts", t.getInteger("Bursts")));
        super.wailaLines(t, tip, sneaking);
    }
}
