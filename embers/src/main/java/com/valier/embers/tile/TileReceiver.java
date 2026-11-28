package com.valier.embers.tile;

import net.minecraft.tileentity.TileEntity;

import com.valier.embers.EmbersConfig;
import com.valier.embers.block.BlockFacing;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;

/**
 * Ember Receptor (Embers' TileEntityReceiver): catches bursts (up to 2000 held; a burst that overflows loses the rest)
 * and every 2 ticks pushes {@code receptorPush} into the block it sits on.
 */
public class TileReceiver extends TileBase implements IEmberStorage, IEmberPacketTarget {

    /** Self-tests: bursts caught and ember received. */
    public int caught;
    public double received;

    public TileReceiver() {
        ember = new EmberStorage(EmbersConfig.receptorCapacity);
    }

    @Override
    protected void serverTick() {
        if (ticks % 2 != 0 || ember.getEmber() <= 0) return;
        int meta = getBlockMetadata();
        int[] b = BlockFacing.behind(xCoord, yCoord, zCoord, meta);
        TileEntity t = worldObj.getTileEntity(b[0], b[1], b[2]);
        if (t instanceof IEmberStorage s && s.acceptsEmberFrom(meta)) {
            double put = s.addEmber(Math.min(EmbersConfig.receptorPush, ember.getEmber()), false);
            if (put > 0) {
                ember.removeEmber(put, false);
                t.markDirty();
                markDirty();
            }
        }
    }

    @Override
    public double receivePacket(double amount) {
        caught++;
        received += amount;
        double took = ember.addEmber(amount, false);
        markDirty();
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
}
