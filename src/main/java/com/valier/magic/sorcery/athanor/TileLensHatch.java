package com.valier.magic.sorcery.athanor;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.confluence.athanor.AthanorIndex;
import com.valier.magic.confluence.athanor.IAthanorHatch;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/**
 * The Starlight Lens Hatch (1.2): the Athanor's starlight. It gathers starlight from the open night sky above it (twice
 * what a Luminous Crafting Table gathers there), and takes any amount from the Starlight Network (relays, lenses, the
 * ember bridge) on every side. Its sky also rules Distillation: a star salt distils only while its constellation is up
 * over the lens. Once a second on {@link MagicScheduler}; it wakes the Athanor when starlight comes in.
 */
public class TileLensHatch extends TileEntity implements IAthanorHatch, IStarlightHandler, MagicScheduler.Worker {

    public static final double CAPACITY = 64000, SKY_RATE = 2.0;
    /** Self-tests: false stops every lens hatch gathering from the sky (so a test can count what a run draws). */
    public static boolean skyForTests = true;

    public final StarlightStorage store = new StarlightStorage(CAPACITY) {

        @Override
        public double addStarlight(double add, boolean simulate) {
            double got = super.addStarlight(add, simulate);
            if (!simulate && got > 0) fed();
            return got;
        }
    };
    /** What the sky gave at the last look, per second (WAILA and self-tests). */
    public double lastSky;
    private boolean feeding;

    @Override
    public Kind hatchKind() {
        return Kind.STARLIGHT;
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return store;
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public int work(long now) {
        gather();
        com.valier.magic.sorcery.machine.StarModel.sync(this, renderState(), sentState);
        return 20;
    }

    /** One second of sky (public for self-tests). */
    public void gather() {
        if (worldObj == null || worldObj.isRemote || !skyForTests) return;
        double r = com.valier.magic.sorcery.realm.RealmSky.under(worldObj, xCoord, yCoord, zCoord)
            ? com.valier.magic.sorcery.realm.RealmSky.RATE * 20 * SKY_RATE // a Realm Lens: the realm's sky, any hour
            : worldObj.canBlockSeeTheSky(xCoord, yCoord + 1, zCoord)
                ? Math.max(0, Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, 20)) * 20
                    * SKY_RATE
                : 0;
        lastSky = r;
        if (r > 0) store.addStarlight(r, false);
    }

    /** Starlight came in: the Athanor near it looks again (it pauses when starlight runs short). */
    void fed() {
        if (feeding || worldObj == null || worldObj.isRemote) return;
        feeding = true; // a store change inside the Athanor's own draw never wakes it twice
        try {
            AthanorIndex.partFed(worldObj, xCoord, yCoord, zCoord);
        } finally {
            feeding = false;
        }
        markDirty();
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
        return "sorcery.lens_hatch";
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
        if (worldObj != null) {
            MagicScheduler.INSTANCE.remove(worldObj, this);
            AthanorIndex.partChanged(worldObj, xCoord, yCoord, zCoord);
        }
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

    // ---- what the art shows (StarModel): sent only when it changes
    /** Client: working and boosted, from the server. */
    public int clientState;
    private final int[] sentState = { -1 };

    private int renderState() {
        return lastSky > 0 ? com.valier.magic.sorcery.machine.StarModel.WORKING : 0;
    }

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        return com.valier.magic.sorcery.machine.StarModel.packet(this, renderState());
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager net,
        net.minecraft.network.play.server.S35PacketUpdateTileEntity p) {
        clientState = com.valier.magic.sorcery.machine.StarModel.read(p);
    }
}
