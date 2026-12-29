package com.valier.magic.embers.tile;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.block.BlockFacing;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Receptor (Embers' TileEntityReceiver): catches bursts (up to 2000 held; a burst that overflows loses the rest)
 * and pushes {@code receptorPush} every 2 ticks into the block it sits on. Sleeps while empty; a burst wakes it.
 */
public class TileReceiver extends TileBase implements IEmberStorage, IEmberPacketTarget {

    /** Self-tests: bursts caught and ember received. */
    public int caught;
    public double received;

    public TileReceiver() {
        ember = new EmberStorage(EmbersConfig.receptorCapacity);
    }

    @Override
    protected int serverWork(long now) {
        if (ember.getEmber() <= 0) return MagicScheduler.SLEEP;
        int meta = getBlockMetadata();
        int[] b = BlockFacing.behind(xCoord, yCoord, zCoord, meta);
        TileEntity t = worldObj.getTileEntity(b[0], b[1], b[2]);
        if (!(t instanceof IEmberStorage s) || !s.acceptsEmberFrom(meta)) return 20;
        double want = EmbersConfig.receptorPush * Math.max(1, elapsed(now, 20) / 2);
        double put = s.addEmber(Math.min(want, ember.getEmber()), false);
        if (put <= 0) return 20; // the block behind is full: look again in a second
        ember.removeEmber(put, false);
        countOut(put);
        t.markDirty();
        markDirty();
        return ember.getEmber() > 0 ? 2 : MagicScheduler.SLEEP;
    }

    @Override
    public double receivePacket(double amount) {
        caught++;
        artWork(30);
        received += amount;
        double took = ember.addEmber(amount, false);
        countIn(took);
        markDirty();
        wake();
        return took;
    }

    @Override
    public boolean wantsPacket() {
        return ember.getEmber() < ember.getEmberCapacity();
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setInteger("Caught", caught);
        t.setDouble("Got", received);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (sneaking) tip.add(EmbersWaila.tr("receiver.caught", t.getInteger("Caught"), fmt(t.getDouble("Got"))));
        super.wailaLines(t, tip, sneaking);
    }
}
