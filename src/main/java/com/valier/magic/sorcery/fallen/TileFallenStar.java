package com.valier.magic.sorcery.fallen;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.perf.MagicScheduler;

/**
 * A fallen star's clock (1.5): it doesn't tick; a scheduler worker wakes it when it is due to fade. Also remembers a
 * Quench cast (cooled: safe to take).
 */
public class TileFallenStar extends TileEntity implements MagicScheduler.Worker {

    /** World time (total) it fades at. */
    public long fades;
    /** Cooled by a Quench cast: anyone may take it bare-handed. */
    public boolean cooled;

    void start(long fadesAt) {
        fades = fadesAt;
        markDirty();
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.schedule(worldObj, this, 1);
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
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public int work(long now) {
        long t = worldObj.getTotalWorldTime();
        if (fades <= 0) return MagicScheduler.SLEEP; // not started (start() schedules it)
        if (t < fades) return (int) Math.min(Integer.MAX_VALUE, Math.max(1, fades - t));
        if (worldObj.getBlock(xCoord, yCoord, zCoord) == FallenStars.block) {
            worldObj.setBlockToAir(xCoord, yCoord, zCoord);
            FallenStars.faded++;
        }
        return MagicScheduler.SLEEP;
    }

    @Override
    public boolean isWorkerValid() {
        return !isInvalid() && worldObj != null
            && worldObj.getChunkProvider()
                .chunkExists(xCoord >> 4, zCoord >> 4)
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    @Override
    public String costPart() {
        return "sorcery.fallen_star";
    }

    /** Minutes until it fades (WAILA). */
    public int minutesLeft() {
        return worldObj == null ? 0 : (int) Math.max(0, (fades - worldObj.getTotalWorldTime() + 1199) / 1200);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setLong("Fades", fades);
        tag.setBoolean("Cooled", cooled);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        fades = tag.getLong("Fades");
        cooled = tag.getBoolean("Cooled");
    }
}
