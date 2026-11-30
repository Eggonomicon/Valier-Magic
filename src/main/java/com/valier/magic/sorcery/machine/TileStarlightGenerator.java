package com.valier.magic.sorcery.machine;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.sky.SkyEvents;

import gregtech.api.interfaces.tileentity.IEnergyConnected;

/**
 * The Starlight Generator: gathers starlight under the night sky (like a Luminous Crafting Table, at
 * {@link SorceryConfig#generatorRate} times its rate) into a bank, takes more from neighbours through the starlight API
 * (lenses, Valier Embers' Ember Prism), and pays it out as GregTech EU at {@link SorceryConfig#euPerStarlight} EU per
 * starlight: at most one amp at its tier's voltage a tick (Mk I: 32 V, LV), so it can't overload a cable. Any GT
 * energy acceptor next to it takes it, Valier Grid Plugs included.
 * <p>
 * Nothing ticks: it is a {@link MagicScheduler.Worker}. It runs every tick while it is sending, every 4 ticks while it
 * gathers at night, and every 2 seconds when there is nothing to do (day, empty bank, nobody to take power). Energy
 * acceptors around it are looked up again only after a neighbour changes.
 */
public class TileStarlightGenerator extends TileEntity
    implements MagicScheduler.Worker, IEnergyConnected, IStarlightHandler {

    // ---- what the client renderer shows (StarModel): sent only when it changes
    /** Client: the render state and the item the renderer shows, from the server. */
    public int clientState;
    public net.minecraft.item.ItemStack clientItem;
    private final int[] sentState = { -1, -1 };

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        return com.valier.magic.sorcery.machine.StarModel.packet(this, renderState(), null);
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager net,
        net.minecraft.network.play.server.S35PacketUpdateTileEntity p) {
        clientState = com.valier.magic.sorcery.machine.StarModel.read(p);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
    }

    protected void syncState() {
        com.valier.magic.sorcery.machine.StarModel.sync(this, renderState(), null, sentState);
    }

    @Override
    public void markDirty() {
        super.markDirty();
        syncState();
    }

    protected int renderState() {
        return (bank.getStarlight() >= 1 ? com.valier.magic.sorcery.machine.StarModel.LIT : 0)
            | ((worldObj != null && lastSentAt >= 0 && worldObj.getTotalWorldTime() - lastSentAt < 60)
                ? com.valier.magic.sorcery.machine.StarModel.WORKING
                : 0);
    }

    /** Per Mk (meta 0 = Mk I, LV ... 12 = Mk XIII, UXV, the last tier): GregTech's voltages, 32 x 4^meta. */
    public static final long[] VOLTS = new long[13];
    /** Sky gathering per Mk: Mk I-IV as before, then x4 a tier, so a Mk keeps pace with its voltage. */
    public static final double[] RATES = new double[13];
    /** Bank per Mk (x the configured Mk I buffer / 2000): x4 a tier. */
    public static final double[] BANKS = new double[13];
    /** Short voltage names per Mk. */
    public static final String[] VOLT_NAMES = { "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "UHV", "UEV", "UIV",
        "UMV", "UXV" };

    static {
        double[] first = { 2.0, 6.0, 16.0, 40.0 };
        for (int i = 0; i < 13; i++) {
            VOLTS[i] = 32L << (2 * i);
            RATES[i] = i < 4 ? first[i] : first[3] * Math.pow(4, i - 3);
            BANKS[i] = 2000 * Math.pow(4, i);
        }
    }

    public final StarlightStorage bank = new StarlightStorage(SorceryConfig.generatorBuffer, Double.MAX_VALUE, 0) {

        @Override
        public double addStarlight(double add, boolean simulate) {
            double ok = super.addStarlight(add, simulate);
            if (!simulate && ok > 0) wake();
            return ok;
        }
    };
    /** Self-tests and the status line: EU sent since placed (not saved), and starlight gathered at the last look. */
    public long euOut;
    /** World time it last sent EU (for WAILA); -1 if never since loading. */
    public long lastSentAt = -1;
    public double lastGather;
    /** World time of the last gather (-1: never); gathering counts the ticks since, so any wake-up time works. */
    private long lastGatherAt = -1;
    private final IEnergyConnected[] targets = new IEnergyConnected[6];
    private boolean rescan = true;
    private byte colour = -1;

    public int tier() {
        return worldObj == null ? 0 : Math.max(0, Math.min(VOLTS.length - 1, getBlockMetadata()));
    }

    public long volts() {
        return VOLTS[tier()];
    }

    /** Starlight its bank holds at its tier. */
    public double capacity() {
        return BANKS[tier()] * SorceryConfig.generatorBuffer / BANKS[0];
    }

    @Override
    public boolean canUpdate() {
        return false; // the scheduler drives it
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

    @Override
    public String costPart() {
        return "sorcery.generator";
    }

    void wake() {
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
    }

    /** A neighbour block changed: look the energy acceptors up again. */
    public void neighbourChanged() {
        rescan = true;
        wake();
    }

    /** Gathers {@code ticks} ticks' worth of starlight at once. */
    public void gather(int ticks) {
        double s = com.valier.magic.sorcery.sky.Gathering
            .rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, ticks) * SorceryConfig.generatorRate
            / RATES[0]
            * RATES[tier()];
        lastGather = s;
        if (s > 0) bank.addStarlight(s * ticks, false);
    }

    @Override
    public int work(long now) {
        int next = workStep(now);
        syncState();
        return next;
    }

    int workStep(long now) {
        double cap = capacity();
        if (bank.getMaxStarlight() != cap) bank.setMaxStarlight(cap);
        if (lastGatherAt < 0 || now - lastGatherAt >= 4) {
            gather(lastGatherAt < 0 ? 4 : (int) Math.min(40, now - lastGatherAt));
            lastGatherAt = now;
        }
        long v = volts();
        double perAmp = v / SorceryConfig.euPerStarlight;
        long amps = Math.min(1, (long) Math.floor(bank.getStarlight() / perAmp));
        if (amps > 0) {
            if (rescan) scan();
            long sent = 0;
            for (int s = 0; s < 6 && sent < amps; s++) {
                IEnergyConnected c = targets[s];
                if (c == null) continue;
                if (((TileEntity) c).isInvalid()) {
                    rescan = true;
                    continue;
                }
                ForgeDirection from = ForgeDirection.getOrientation(s)
                    .getOpposite();
                if (!c.inputEnergyFrom(from)) continue;
                long took = c.injectEnergyUnits(from, v, amps - sent);
                if (took > 0) sent += took;
            }
            if (sent > 0) {
                bank.setStarlight(bank.getStarlight() - sent * perAmp);
                euOut += sent * v;
                lastSentAt = now;
                markDirty();
                return 1;
            }
        }
        // Nothing sent: keep gathering at night (every 4 ticks), otherwise look again in 2 seconds.
        boolean full = bank.getStarlight() >= bank.getMaxStarlight();
        if (lastGather > 0 && !full) return (int) Math.max(1, 4 - (now - lastGatherAt));
        return 40;
    }

    private void scan() {
        rescan = false;
        for (int s = 0; s < 6; s++) {
            ForgeDirection d = ForgeDirection.getOrientation(s);
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            targets[s] = null;
            if (y < 0 || y > 255 || !worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (te instanceof IEnergyConnected && te != this) targets[s] = (IEnergyConnected) te;
        }
    }

    // ---- starlight API: anything can top the bank up, nothing takes from it

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return bank;
    }

    // ---- GregTech: a source on every side

    @Override
    public long injectEnergyUnits(ForgeDirection side, long voltage, long amperage) {
        return 0;
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return false;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return true;
    }

    @Override
    public byte getColorization() {
        return colour;
    }

    @Override
    public byte setColorization(byte c) {
        return colour = c;
    }

    // ---- saving

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        bank.writeToNBT(tag, "Starlight");
        tag.setByte("Colour", colour);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        bank.readFromNBT(tag, "Starlight");
        colour = tag.hasKey("Colour") ? tag.getByte("Colour") : -1;
        rescan = true;
    }
}
