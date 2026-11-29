package com.valier.magic.embers.uv;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;

/**
 * An edge of the Starfire Reactor: holds nothing itself and hands ember (receptors, emitter bursts) and starlight
 * (pushed in by an Ember Prism or a Sorcery store) to the centre, so every part of the ring is an input. A neighbour
 * changing here makes the centre look for starlight stores again. Never works on its own.
 */
public class TileStarfirePort extends TileBase implements IEmberStorage, IEmberPacketTarget, IStarlightHandler {

    /** The reactor centre, or null (broken ring, chunk edge). */
    public TileStarfireReactor centre() {
        if (worldObj == null) return null;
        int[] c = TileStarfireReactor.centreOf(xCoord, yCoord, zCoord, getBlockMetadata());
        if (!worldObj.blockExists(c[0], c[1], c[2])) return null;
        TileEntity te = worldObj.getTileEntity(c[0], c[1], c[2]);
        return te instanceof TileStarfireReactor r ? r : null;
    }

    @Override
    public void neighborChanged() {
        TileStarfireReactor r = centre();
        if (r != null) r.neighborChanged();
    }

    // ---- ember, to the centre
    @Override
    public double getEmber() {
        TileStarfireReactor r = centre();
        return r == null ? 0 : r.getEmber();
    }

    @Override
    public double getEmberCapacity() {
        TileStarfireReactor r = centre();
        return r == null ? 0 : r.getEmberCapacity();
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        TileStarfireReactor r = centre();
        return r == null ? 0 : r.addEmber(amount, simulate);
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        return 0;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public double receivePacket(double amount) {
        TileStarfireReactor r = centre();
        return r == null ? 0 : r.receivePacket(amount);
    }

    @Override
    public boolean wantsPacket() {
        TileStarfireReactor r = centre();
        return r != null && r.wantsPacket();
    }

    // ---- starlight, to the centre
    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        TileStarfireReactor r = centre();
        return r == null ? null : r.starlight;
    }

    // ---- WAILA: the centre's
    @Override
    public void wailaData(NBTTagCompound t) {
        TileStarfireReactor r = centre();
        if (r != null) r.wailaData(t);
        else t.setBoolean("Broken", true);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (t.getBoolean("Broken")) {
            tip.add(com.valier.magic.embers.compat.EmbersWaila.tr("uv.reactor.broken"));
            return;
        }
        TileStarfireReactor.lines(t, tip, sneaking);
        super.wailaLines(t, tip, sneaking);
    }
}
