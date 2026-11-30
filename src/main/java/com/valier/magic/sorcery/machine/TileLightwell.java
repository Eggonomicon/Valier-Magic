package com.valier.magic.sorcery.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.fluid.SorceryFluids;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/**
 * The Lightwell: a rock crystal or an aquamarine in its catalyst slot turns starlight into liquid starlight. Each
 * catalyst holds a charge of fluid (a crystal: 400 + 2 x size mB; an aquamarine: 250 mB); starlight from the night sky
 * (lenses help) or from neighbours through the starlight API turns that charge into fluid at {@link #MB_PER_STARLIGHT}
 * mB per starlight, into an {@link #TANK} mB tank.
 * <p>
 * Pipes and hoppers put catalysts in from the top and sides; fluid comes out on every side (Valier fluid pipes, GT
 * pipes, buckets by hand). It runs on {@link MagicScheduler}: every 4 ticks while it has charge to work, asleep without
 * a catalyst or with a full tank until something changes.
 */
public class TileLightwell extends TileEntity
    implements MagicScheduler.Worker, IFluidHandler, ISidedInventory, IStarlightHandler {

    // ---- what the client renderer shows (StarModel): sent only when it changes
    /** Client: the render state and the item the renderer shows, from the server. */
    public int clientState;
    public net.minecraft.item.ItemStack clientItem;
    private final int[] sentState = { -1, -1 };

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        return com.valier.magic.sorcery.machine.StarModel.packet(this, renderState(), renderItem());
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager net,
        net.minecraft.network.play.server.S35PacketUpdateTileEntity p) {
        clientState = com.valier.magic.sorcery.machine.StarModel.read(p);
        clientItem = com.valier.magic.sorcery.machine.StarModel.readItem(p);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
    }

    protected void syncState() {
        com.valier.magic.sorcery.machine.StarModel.sync(this, renderState(), renderItem(), sentState);
    }

    @Override
    public void markDirty() {
        super.markDirty();
        syncState();
    }

    protected int renderState() {
        int s = (catalyst != null ? com.valier.magic.sorcery.machine.StarModel.LIT : 0)
            | (catalyst != null && tank.getFluidAmount() < TANK ? com.valier.magic.sorcery.machine.StarModel.WORKING
                : 0);
        return com.valier.magic.sorcery.machine.StarModel.withLevel(s, tank.getFluidAmount() / (double) TANK);
    }

    protected net.minecraft.item.ItemStack renderItem() {
        return catalyst;
    }

    public static final int TANK = 8000, MB_PER_STARLIGHT = 20;
    private static final int[] SLOT = { 0 };

    public final FluidTank tank = new FluidTank(TANK);
    /** Starlight from neighbours waiting to be used, on top of the sky's. */
    public final StarlightStorage fed = new StarlightStorage(2000, Double.MAX_VALUE, 0) {

        @Override
        public double addStarlight(double add, boolean simulate) {
            double ok = super.addStarlight(add, simulate);
            if (!simulate && ok > 0) wake();
            return ok;
        }
    };
    private ItemStack catalyst;
    /** mB of fluid left in the catalyst being worked. */
    public int charge;
    /** Self-tests: mB made since placed (not saved); what the sky gave at the last look. */
    public long made;
    public double lastGather;
    private long lastGatherAt = -1;

    /** mB a catalyst holds; 0 if it isn't one. */
    public static int chargeOf(ItemStack s) {
        if (s == null) return 0;
        if (s.getItem() == SorceryItems.rockCrystal) {
            ItemRockCrystal.Props p = ItemRockCrystal.get(s);
            return 400 + 2 * (p == null ? 200 : p.size);
        }
        if (s.getItem() == SorceryItems.component && s.getItemDamage() == ItemComponent.AQUAMARINE) return 250;
        if (s.getItem() == SorceryItems.component && s.getItemDamage() == ItemComponent.STARDUST) return 80; // 1.2
        return 0;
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

    @Override
    public String costPart() {
        return "sorcery.lightwell";
    }

    void wake() {
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
    }

    @Override
    public int work(long now) {
        int next = workStep(now);
        syncState();
        return next;
    }

    int workStep(long now) {
        if (charge <= 0 && catalyst != null) { // start the next catalyst
            charge = chargeOf(catalyst);
            if (--catalyst.stackSize <= 0) catalyst = null;
            markDirty();
        }
        if (charge <= 0 || tank.getFluidAmount() >= TANK) {
            lastGatherAt = -1;
            return MagicScheduler.SLEEP; // woken by a catalyst, a drain or fed starlight
        }
        int ticks = lastGatherAt < 0 ? 4 : (int) Math.min(40, now - lastGatherAt);
        lastGatherAt = now;
        double sky = Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, ticks);
        lastGather = sky;
        double starlight = sky * ticks + fed.getStarlight();
        int mb = (int) Math
            .min(Math.min(charge, TANK - tank.getFluidAmount()), Math.floor(starlight * MB_PER_STARLIGHT));
        if (mb > 0) {
            double used = mb / (double) MB_PER_STARLIGHT, fromSky = Math.min(used, sky * ticks);
            fed.setStarlight(fed.getStarlight() - (used - fromSky));
            tank.fill(SorceryFluids.stack(mb), true);
            charge -= mb;
            made += mb;
            markDirty();
        }
        return 4;
    }

    // ---- fluid: out on every side, nothing in

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return 0;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null || resource.getFluid() != SorceryFluids.liquidStarlight) return null;
        return drain(from, resource.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        FluidStack out = tank.drain(maxDrain, doDrain);
        if (doDrain && out != null && out.amount > 0) {
            markDirty();
            wake();
        }
        return out;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return false;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return fluid == null || fluid == SorceryFluids.liquidStarlight;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { tank.getInfo() };
    }

    // ---- starlight from neighbours

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return fed;
    }

    // ---- the catalyst slot

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return catalyst;
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (catalyst == null) return null;
        ItemStack out = catalyst.splitStack(Math.min(n, catalyst.stackSize));
        if (catalyst.stackSize <= 0) catalyst = null;
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        ItemStack s = catalyst;
        catalyst = null;
        return s;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        catalyst = s;
        markDirty();
        wake();
    }

    @Override
    public String getInventoryName() {
        return "valiersorcery.lightwell";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 16;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && p.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        if (chargeOf(s) <= 0) return false;
        // Crystals don't stack; aquamarine does, and only with aquamarine.
        return catalyst == null || catalyst.isItemEqual(s) && ItemStack.areItemStackTagsEqual(catalyst, s);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return side == 0 ? new int[0] : SLOT;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return side != 0 && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return false;
    }

    // ---- saving

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tank.writeToNBT(tag);
        fed.writeToNBT(tag, "Fed");
        tag.setInteger("Charge", charge);
        if (catalyst != null) tag.setTag("Catalyst", catalyst.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.readFromNBT(tag);
        fed.readFromNBT(tag, "Fed");
        charge = tag.getInteger("Charge");
        catalyst = tag.hasKey("Catalyst") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Catalyst")) : null;
    }
}
