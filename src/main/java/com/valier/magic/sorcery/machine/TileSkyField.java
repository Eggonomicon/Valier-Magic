package com.valier.magic.sorcery.machine;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.sky.SkyFields;

/**
 * The late ages' sky fields, kept warm with ember ({@value #EMBER_PER_SECOND} a second): the Firmament Ward (UMV,
 * reach {@value #WARD_RANGE}) makes every gatherer in reach drink as under a full open night sky; the Throne of Stars
 * (MAX, reach {@value #THRONE_RANGE}, one per world) doubles every gatherer in reach and gives the players near it the
 * five great constellations' perks at their height. Without ember the field fades.
 */
public class TileSkyField extends TileEntity
    implements MagicScheduler.Worker, SkyFields.Field, IEmberStorage, IEmberPacketTarget {

    public static final int WARD_RANGE = 24, THRONE_RANGE = 32;
    public static final double EMBER_PER_SECOND = 50;
    public final EmberStorage ember = new EmberStorage(64000);
    public boolean active;

    public boolean isThrone() {
        return getBlockMetadata() == BlockEndgameMachine.THRONE;
    }

    public int range() {
        return isThrone() ? THRONE_RANGE : WARD_RANGE;
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void validate() {
        super.validate();
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.schedule(worldObj, this, 1);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        SkyFields.remove(this);
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        SkyFields.remove(this);
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public boolean isWorkerValid() {
        return !isInvalid() && worldObj != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    @Override
    public String costPart() {
        return isThrone() ? "sorcery.throne" : "sorcery.ward";
    }

    @Override
    public int work(long now) {
        boolean was = active;
        active = ember.getEmber() >= EMBER_PER_SECOND;
        if (active) {
            ember.removeEmber(EMBER_PER_SECOND, false);
            SkyFields.add(this);
        } else SkyFields.remove(this);
        if (active != was) markDirty();
        return 20;
    }

    @Override
    public boolean covers(World w, int x, int y, int z) {
        return active && SkyFields.within(this, w, x, y, z, range());
    }

    @Override
    public boolean throne() {
        return isThrone();
    }

    // ---- ember in

    @Override
    public double getEmber() {
        return ember.getEmber();
    }

    @Override
    public double getEmberCapacity() {
        return ember.getEmberCapacity();
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        double ok = ember.addEmber(amount, simulate);
        if (!simulate && ok > 0) markDirty();
        return ok;
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        return 0;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return true;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return !ember.isFull();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        ember.writeToNBT(tag, "Ember");
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        ember.readFromNBT(tag, "Ember");
    }
}
