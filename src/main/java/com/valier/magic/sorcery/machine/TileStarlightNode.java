package com.valier.magic.sorcery.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * The starlight network (IV): a node shares its starlight, once a second, with every starlight user within
 * {@value #RANGE} blocks (altars, tables, generators, Lightwells, pedestals... anything with the starlight API), so
 * machines under a roof can run on the sky. A {@link TileStarlightCollector} gathers from the open sky; a
 * {@link TileStarlightRelay} only passes on what reaches it. Collectors never feed collectors, relays never feed relays
 * (no loops). Who is in reach is looked up from the chunks' tile entities every ten seconds, not every second.
 */
public abstract class TileStarlightNode extends TileEntity implements MagicScheduler.Worker, IStarlightHandler {

    public static final int RANGE = 8, STEP = 20, RESCAN = 200;
    public final StarlightStorage store;
    /** Self-tests and WAILA: starlight passed on last second, and how many users are in reach. */
    public double lastSent;
    public int targetCount;
    private final List<TileEntity> targets = new ArrayList<>();
    private long scannedAt = Long.MIN_VALUE / 2; // (not MIN_VALUE: now - MIN_VALUE overflows)

    protected TileStarlightNode(double capacity) {
        store = new StarlightStorage(capacity, Double.MAX_VALUE, 0) {

            @Override
            public double addStarlight(double add, boolean simulate) {
                double ok = super.addStarlight(add, simulate);
                if (!simulate && ok > 0) wake();
                return ok;
            }
        };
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
    public boolean isWorkerValid() {
        // the chunk first, so a stale copy never loads it
        return !isInvalid() && worldObj != null
            && worldObj.getChunkProvider()
                .chunkExists(xCoord >> 4, zCoord >> 4)
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    void wake() {
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
    }

    /** How far it reaches, in blocks. */
    public int range() {
        return RANGE;
    }

    /** Gathers what this node gathers by itself in {@code ticks} ticks (collectors: the sky; relays: nothing). */
    protected abstract void gather(int ticks);

    /** Whether this node may give starlight to {@code te}. */
    protected abstract boolean feeds(TileEntity te);

    @Override
    public int work(long now) {
        gather(STEP);
        if (now - scannedAt >= RESCAN || now < scannedAt) scan(now);
        lastSent = 0;
        if (store.getStarlight() > 0 && !targets.isEmpty()) {
            double share = store.getStarlight() / targets.size();
            for (TileEntity te : targets) {
                if (te.isInvalid()) continue;
                IStarlightStorage s = ((IStarlightHandler) te).getStarlightStorage(ForgeDirection.UNKNOWN);
                if (s == null) continue;
                double given = s.addStarlight(Math.min(share, store.getStarlight()), false);
                if (given > 0) {
                    store.setStarlight(store.getStarlight() - given);
                    lastSent += given;
                }
            }
        }
        syncState();
        return STEP;
    }

    /** Gathering from the sky right now (collectors and arrays). */
    protected boolean gathering() {
        return false;
    }

    protected int renderState() {
        return (store.getStarlight() >= 1 ? StarModel.LIT : 0) | (gathering() ? StarModel.WORKING : 0)
            | (lastSent > 0 ? StarModel.SENDING : 0);
    }

    // ---- what the client renderer shows (StarModel): sent only when it changes
    /** Client: the render state from the server ({@link com.valier.magic.sorcery.machine.StarModel} bits). */
    public int clientState;
    private final int[] sentState = { -1 };

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        return StarModel.packet(this, renderState());
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager net,
        net.minecraft.network.play.server.S35PacketUpdateTileEntity p) {
        clientState = StarModel.read(p);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
    }

    protected void syncState() {
        StarModel.sync(this, renderState(), sentState);
    }

    /** Looks for starlight users in reach (from the tile entities of the chunks the reach touches). */
    public void scan(long now) {
        scannedAt = now;
        targets.clear();
        int range = range();
        int cx0 = (xCoord - range) >> 4, cx1 = (xCoord + range) >> 4, cz0 = (zCoord - range) >> 4,
            cz1 = (zCoord + range) >> 4;
        for (int cx = cx0; cx <= cx1; cx++) for (int cz = cz0; cz <= cz1; cz++) {
            if (!worldObj.getChunkProvider()
                .chunkExists(cx, cz)) continue;
            Chunk c = worldObj.getChunkFromChunkCoords(cx, cz);
            for (Object o : c.chunkTileEntityMap.values()) {
                TileEntity te = (TileEntity) o;
                if (te == this || te.isInvalid() || !(te instanceof IStarlightHandler)) continue;
                if (Math.abs(te.xCoord - xCoord) > range || Math.abs(te.yCoord - yCoord) > range
                    || Math.abs(te.zCoord - zCoord) > range) continue;
                if (feeds(te)) targets.add(te);
            }
        }
        targetCount = targets.size();
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return store;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        store.writeToNBT(tag, "Starlight");
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        store.readFromNBT(tag, "Starlight");
    }
}
