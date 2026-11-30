package com.valier.magic.sorcery.machine;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.fluid.SorceryFluids;

import gregtech.api.interfaces.tileentity.IEnergyConnected;

/**
 * The Celestial Engine (UMV): burns liquid starlight, day and night, sending one amp at UMV ({@value #VOLTS} V) to
 * every GregTech acceptor beside it while it has {@value #MB_PER_TICK} mB a tick to burn. Liquid starlight comes in by
 * pipe on any side ({@value #TANK} mB). Runs on {@link MagicScheduler}: every tick while burning, asleep with an empty
 * tank.
 */
public class TileCelestialEngine extends TileEntity implements MagicScheduler.Worker, IFluidHandler, IEnergyConnected {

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
        int s = (tank.getFluidAmount() > 0 ? com.valier.magic.sorcery.machine.StarModel.LIT : 0)
            | ((worldObj != null && lastSentAt >= 0 && worldObj.getTotalWorldTime() - lastSentAt < 60)
                ? com.valier.magic.sorcery.machine.StarModel.WORKING
                : 0);
        return com.valier.magic.sorcery.machine.StarModel.withLevel(s, tank.getFluidAmount() / (double) TANK);
    }

    public static final long VOLTS = 134217728L; // UMV (GregTech V[12]; 33,554,432 is UIV)
    public static final int TANK = 256000, MB_PER_TICK = 100;
    public final FluidTank tank = new FluidTank(TANK);
    /** Self-tests and WAILA: EU sent since placed (not saved). */
    public long euOut;
    public long lastSentAt = -1;
    private byte colour = -1;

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

    @Override
    public String costPart() {
        return "sorcery.celestial_engine";
    }

    @Override
    public int work(long now) {
        int next = workStep(now);
        syncState();
        return next;
    }

    int workStep(long now) {
        if (tank.getFluidAmount() < MB_PER_TICK) return MagicScheduler.SLEEP; // woken by liquid starlight
        long sent = 0;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            TileEntity te = worldObj.getTileEntity(xCoord + d.offsetX, yCoord + d.offsetY, zCoord + d.offsetZ);
            if (!(te instanceof IEnergyConnected) || te instanceof TileCelestialEngine) continue;
            IEnergyConnected c = (IEnergyConnected) te;
            ForgeDirection from = d.getOpposite();
            if (!c.inputEnergyFrom(from)) continue;
            if (c.injectEnergyUnits(from, VOLTS, 1) > 0) {
                sent++;
                break; // one amp a tick
            }
        }
        if (sent > 0) {
            tank.drain(MB_PER_TICK, true);
            euOut += VOLTS;
            lastSentAt = now;
            markDirty();
        }
        return sent > 0 ? 1 : 20;
    }

    // ---- fluid in

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (resource == null || resource.getFluid() != SorceryFluids.liquidStarlight) return 0;
        int n = tank.fill(resource, doFill);
        if (doFill && n > 0 && worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
        return n;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        return null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        return null;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return fluid == SorceryFluids.liquidStarlight;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return false;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { tank.getInfo() };
    }

    // ---- GregTech energy: it only gives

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
        colour = c;
        return colour;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tank.writeToNBT(tag);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.readFromNBT(tag);
    }
}
