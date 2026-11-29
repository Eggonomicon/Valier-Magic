package com.valier.magic.embers.luv;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;

/**
 * An edge of the Dawn Reactor: no work of its own. Emitters on it draw the reactor's ember, starlight stores beside it
 * give the reactor coolant, and WAILA on it shows the reactor.
 */
public class TileDawnEdge extends TileBase implements IEmberStorage, IStarlightHandler {

    /** The reactor this edge belongs to, or null (the centre gone, or its chunk not loaded). */
    public TileDawnReactor core() {
        if (worldObj == null) return null;
        int[] e = BlockEmberBore.EDGES[getBlockMetadata() & 7];
        int x = xCoord - e[0], z = zCoord - e[1];
        if (!worldObj.blockExists(x, yCoord, z)) return null;
        TileEntity te = worldObj.getTileEntity(x, yCoord, z);
        return te instanceof TileDawnReactor r ? r : null;
    }

    @Override
    public double getEmber() {
        TileDawnReactor r = core();
        return r == null ? 0 : r.getEmber();
    }

    @Override
    public double getEmberCapacity() {
        TileDawnReactor r = core();
        return r == null ? 0 : r.getEmberCapacity();
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        return 0;
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        TileDawnReactor r = core();
        return r == null ? 0 : r.removeEmber(amount, simulate);
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return true;
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        TileDawnReactor r = core();
        return r == null ? null : r.coolant;
    }

    @Override
    public void neighborChanged() {
        TileDawnReactor r = core();
        if (r != null) r.neighborChanged();
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        TileDawnReactor r = core();
        if (r != null) r.wailaData(t);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        TileDawnReactor r = core();
        if (r != null) r.wailaLines(t, tip, sneaking);
    }
}
