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

import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.fluid.SorceryFluids;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;
import com.valier.magic.sorcery.socket.ItemConstellationGem;

/**
 * The Crystal Growth Pool (LuV): a crystal (a Rock Crystal, a Starlit Crystal or a constellation gem) laid in liquid
 * starlight grows: every {@value #CYCLE} ticks it drinks {@value #MB_PER_CYCLE} mB and gains {@value #SIZE_STEP} size
 * (up to {@link ItemRockCrystal#CULTIVATED_MAX}, twice what the ground grows), a point of purity and a point of cut
 * (up to 100). Under the open night sky it grows twice as fast, and inside a Confluence Kindling Vigil 1.25 times as
 * fast again. A fully grown crystal waits to be taken.
 * <p>
 * Liquid starlight comes in by pipe on any side; pipes put a crystal in from the top and sides (when the pool is empty)
 * and take it from the bottom once fully grown. Runs on {@link MagicScheduler}, once a second, asleep without a
 * crystal,
 * without liquid starlight, or with a fully grown crystal.
 */
public class TileCrystalPool extends TileEntity implements MagicScheduler.Worker, IFluidHandler, ISidedInventory {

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
        int s = (tank.getFluidAmount() > 0 ? com.valier.magic.sorcery.machine.StarModel.LIT : 0)
            | (growable(crystal) && !fullyGrown(crystal) && tank.getFluidAmount() >= MB_PER_CYCLE
                ? com.valier.magic.sorcery.machine.StarModel.WORKING
                : 0);
        if (worldObj != null && com.valier.magic.confluence.Kindling.factor(this) > 1) s |= com.valier.magic.sorcery.machine.StarModel.BOOSTED;
        return com.valier.magic.sorcery.machine.StarModel.withLevel(s, tank.getFluidAmount() / (double) TANK);
    }

    protected net.minecraft.item.ItemStack renderItem() {
        return crystal;
    }

    public static final int TANK = 16000, CYCLE = 1200, MB_PER_CYCLE = 250, SIZE_STEP = 8, STEP = 20;
    private static final int[] SLOT = { 0 };

    public final FluidTank tank = new FluidTank(TANK);
    private ItemStack crystal;
    public int progress;
    /** Self-tests and WAILA: growth steps since placed (not saved). */
    public int grown;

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
        return "sorcery.crystal_pool";
    }

    void wake() {
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
    }

    /** A crystal the pool can grow, or a forged-tool part it can soak starlit into. */
    public static boolean growable(ItemStack s) {
        return s != null && (s.getItem() == SorceryItems.rockCrystal || s.getItem() == SorceryItems.starlitCrystal
            || s.getItem() instanceof ItemConstellationGem
            || com.valier.magic.sorcery.socket.SorceryTraits.isPart(s));
    }

    /** Whether {@code s} has grown as far as a pool grows anything (a part: soaked all the starlit it can take). */
    public static boolean fullyGrown(ItemStack s) {
        if (com.valier.magic.sorcery.socket.SorceryTraits.isPart(s))
            return !com.valier.magic.sorcery.socket.SorceryTraits.canSoak(s);
        ItemRockCrystal.Props p = ItemRockCrystal.get(s);
        return p != null && p.size >= ItemRockCrystal.CULTIVATED_MAX && p.purity >= 100 && p.cut >= 100;
    }

    public ItemStack crystal() {
        return crystal;
    }

    @Override
    public int work(long now) {
        int next = workStep(now);
        syncState();
        return next;
    }

    int workStep(long now) {
        if (!growable(crystal) || fullyGrown(crystal) || tank.getFluidAmount() < MB_PER_CYCLE)
            return MagicScheduler.SLEEP;
        boolean sky = Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, 1) > 0;
        progress += (int) Math.round((sky ? 2 : 1) * STEP * com.valier.magic.confluence.Kindling.factor(this)); // Kindling:
                                                                                                                // 1.25x

        if (progress >= CYCLE) {
            progress -= CYCLE;
            grow();
        }
        markDirty();
        return STEP;
    }

    /** One growth step: drinks the liquid starlight and grows the crystal. */
    public void grow() {
        if (com.valier.magic.sorcery.socket.SorceryTraits.isPart(crystal)) { // a tool part: one more starlit level
            ItemStack soaked = com.valier.magic.sorcery.socket.SorceryTraits.soak(crystal);
            if (soaked == null) return;
            tank.drain(MB_PER_CYCLE, true);
            crystal = soaked;
            grown++;
            markDirty();
            return;
        }
        ItemRockCrystal.Props p = ItemRockCrystal.get(crystal);
        if (p == null) p = new ItemRockCrystal.Props(200, 50, 0);
        tank.drain(MB_PER_CYCLE, true);
        ItemRockCrystal.withProps(crystal, new ItemRockCrystal.Props(p.size + SIZE_STEP, p.purity + 1, p.cut + 1));
        grown++;
        markDirty();
    }

    // ---- fluid: liquid starlight in on every side, nothing out

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (resource == null || resource.getFluid() != SorceryFluids.liquidStarlight) return 0;
        int n = tank.fill(resource, doFill);
        if (doFill && n > 0) {
            markDirty();
            wake();
        }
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

    // ---- the crystal slot

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return crystal;
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (crystal == null) return null;
        ItemStack out = crystal;
        crystal = null;
        progress = 0;
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        ItemStack s = crystal;
        crystal = null;
        return s;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        crystal = s;
        if (s != null) s.stackSize = 1;
        progress = 0;
        markDirty();
        wake();
    }

    @Override
    public String getInventoryName() {
        return "valiersorcery.crystal_pool";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        return growable(s);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return SLOT;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return side != 0 && crystal == null && growable(s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return side == 0 && fullyGrown(crystal);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tank.writeToNBT(tag);
        if (crystal != null) {
            NBTTagCompound c = new NBTTagCompound();
            crystal.writeToNBT(c);
            tag.setTag("Crystal", c);
        }
        tag.setInteger("Progress", progress);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.readFromNBT(tag);
        crystal = tag.hasKey("Crystal") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Crystal")) : null;
        progress = tag.getInteger("Progress");
    }
}
