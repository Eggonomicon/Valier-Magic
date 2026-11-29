package com.valier.magic.embers.uev;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.tile.IEmberLinkSource;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;

/**
 * An edge of a UEV multiblock: holds nothing and does no work, only hands ember, packets, links, neighbour changes and
 * WAILA on to its centre (found from its metadata, the positions of {@link BlockEmberBore#EDGES}). So an emitter on any
 * block of the Heart of the Forge pulls from its store, and a frame changed under an edge wakes the centre.
 */
public class TileUevEdge extends TileBase implements IEmberStorage, IEmberPacketTarget, IEmberLinkSource {

    /** The centre's tile entity, or null (not loaded, or the edge is alone). */
    public TileBase centre() {
        if (worldObj == null) return null;
        int[] e = BlockEmberBore.EDGES[getBlockMetadata() & 7];
        int cx = xCoord - e[0], cz = zCoord - e[1];
        if (!worldObj.blockExists(cx, yCoord, cz)) return null;
        TileEntity te = worldObj.getTileEntity(cx, yCoord, cz);
        return te instanceof TileBase b && !(te instanceof TileUevEdge) ? b : null;
    }

    private IEmberStorage store() {
        return centre() instanceof IEmberStorage s ? s : null;
    }

    // ---- ember
    @Override
    public double getEmber() {
        IEmberStorage s = store();
        return s == null ? 0 : s.getEmber();
    }

    @Override
    public double getEmberCapacity() {
        IEmberStorage s = store();
        return s == null ? 0 : s.getEmberCapacity();
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        IEmberStorage s = store();
        return s == null ? 0 : s.addEmber(amount, simulate);
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        IEmberStorage s = store();
        return s == null ? 0 : s.removeEmber(amount, simulate);
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        IEmberStorage s = store();
        return s != null && s.acceptsEmberFrom(side);
    }

    @Override
    public boolean givesEmberTo(int side) {
        IEmberStorage s = store();
        return s != null && s.givesEmberTo(side);
    }

    // ---- packets and links
    @Override
    public double receivePacket(double amount) {
        return centre() instanceof IEmberPacketTarget t ? t.receivePacket(amount) : 0;
    }

    @Override
    public boolean wantsPacket() {
        return centre() instanceof IEmberPacketTarget t && t.wantsPacket();
    }

    @Override
    public boolean link(int x, int y, int z) {
        return centre() instanceof IEmberLinkSource l && l.link(x, y, z);
    }

    // ---- neighbours and WAILA
    @Override
    public void neighborChanged() {
        TileBase c = centre();
        if (c != null) c.neighborChanged();
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        TileBase c = centre();
        if (c != null) c.wailaData(t);
        else super.wailaData(t);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        TileBase c = centre();
        if (c != null) c.wailaLines(t, tip, sneaking);
        else super.wailaLines(t, tip, sneaking);
    }
}
