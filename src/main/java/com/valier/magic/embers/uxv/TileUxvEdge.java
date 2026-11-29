package com.valier.magic.embers.uxv;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;

/**
 * An edge of a UXV multiblock: holds nothing and does no work, only hands ember, packets, starlight, neighbour changes
 * and WAILA on to its centre (found from its metadata, the positions of {@link BlockEmberBore#EDGES}), whose own rules
 * apply: the Eternal Forge takes and gives ember on every block, the Stellar Hearth only takes it.
 */
public class TileUxvEdge extends TileBase implements IEmberStorage, IEmberPacketTarget, IStarlightHandler {

    /** The centre's tile entity, or null (not loaded, or the edge is alone). */
    public TileBase centre() {
        if (worldObj == null) return null;
        int[] e = BlockEmberBore.EDGES[getBlockMetadata() & 7];
        int cx = xCoord - e[0], cz = zCoord - e[1];
        if (!worldObj.blockExists(cx, yCoord, cz)) return null;
        TileEntity te = worldObj.getTileEntity(cx, yCoord, cz);
        return te instanceof TileBase b && !(te instanceof TileUxvEdge) ? b : null;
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

    // ---- packets
    @Override
    public double receivePacket(double amount) {
        return centre() instanceof IEmberPacketTarget t ? t.receivePacket(amount) : 0;
    }

    @Override
    public boolean wantsPacket() {
        return centre() instanceof IEmberPacketTarget t && t.wantsPacket();
    }

    // ---- starlight
    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return centre() instanceof IStarlightHandler h ? h.getStarlightStorage(side) : null;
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
        else t.setBoolean("Broken", true);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (t.getBoolean("Broken")) {
            tip.add(EmbersWaila.tr("uxv.edge.broken"));
            return;
        }
        TileBase c = centre();
        if (c != null) c.wailaLines(t, tip, sneaking);
        else super.wailaLines(t, tip, sneaking);
    }
}
