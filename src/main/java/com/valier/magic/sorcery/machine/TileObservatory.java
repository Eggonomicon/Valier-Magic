package com.valier.magic.sorcery.machine;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.item.ItemConstellationPaper;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Discovery;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/**
 * The Observatory (LuV): a great looking glass under the open sky. A player using it at night learns every
 * constellation in tonight's sky at once ({@value #LOOK_COST} starlight). Fed paper, it draws Star Charts of tonight's
 * constellations, one every {@value #CHART_TICKS} ticks of night for {@value #CHART_COST} starlight each, so a team can
 * share what the sky shows. Starlight comes from the sky (as a table) and from neighbours or the starlight network.
 * <p>
 * Pipes put paper in from the top and sides and take charts from the bottom. Runs on {@link MagicScheduler}, once a
 * second, asleep without paper or with a full output.
 */
public class TileObservatory extends TileEntity implements MagicScheduler.Worker, IStarlightHandler, ISidedInventory {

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
        return (starlight.getStarlight() >= 1 ? com.valier.magic.sorcery.machine.StarModel.LIT : 0)
            | (slots[PAPER] != null && worldObj != null && seesSky()
                ? com.valier.magic.sorcery.machine.StarModel.WORKING
                : 0);
    }

    protected net.minecraft.item.ItemStack renderItem() {
        return null;
    }

    public static final int PAPER = 0, OUT = 1, CHART_TICKS = 600, STEP = 20;
    public static final double LOOK_COST = 1000, CHART_COST = 500;
    private static final int[] IN_SLOTS = { PAPER }, OUT_SLOTS = { OUT };

    private final ItemStack[] slots = new ItemStack[2];
    public final StarlightStorage starlight = new StarlightStorage(8000, Double.MAX_VALUE, 0) {

        @Override
        public double addStarlight(double add, boolean simulate) {
            double ok = super.addStarlight(add, simulate);
            if (!simulate && ok > 0) wake();
            return ok;
        }
    };
    public int progress;
    /** The next of tonight's constellations to draw. */
    int nextChart;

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
        return "sorcery.observatory";
    }

    void wake() {
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
    }

    boolean seesSky() {
        return Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, 1) > 0;
    }

    /**
     * Server: {@code p} looks through it. At night under the open sky (and with the starlight) every constellation in
     * tonight's sky is discovered; returns how many were new, or -1 if it can't see the sky, -2 without starlight.
     */
    public int look(EntityPlayer p) {
        if (!seesSky()) return -1;
        if (starlight.getStarlight() < LOOK_COST) return -2;
        starlight.setStarlight(starlight.getStarlight() - LOOK_COST);
        int fresh = 0;
        for (Constellation c : Discovery.tonight(worldObj)) {
            if (!Discovery.knows(p, c)) fresh++;
            Discovery.discover(p, c);
        }
        markDirty();
        return fresh;
    }

    @Override
    public int work(long now) {
        int next = workStep(now);
        syncState();
        return next;
    }

    int workStep(long now) {
        starlight.addStarlight(
            Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, STEP) * STEP,
            false);
        ItemStack paper = slots[PAPER], out = slots[OUT];
        if (paper == null || paper.getItem() != Items.paper || out != null && out.stackSize >= out.getMaxStackSize())
            return MagicScheduler.SLEEP; // woken by paper or charts taken
        if (!seesSky() || starlight.getStarlight() < CHART_COST) return STEP * 3;
        progress += STEP;
        if (progress < CHART_TICKS) return STEP;
        List<Constellation> tonight = Discovery.tonight(worldObj);
        if (tonight.isEmpty()) return STEP * 3;
        Constellation c;
        if (out != null) { // more of the chart waiting in the output, while its constellation is up
            int i = out.getItemDamage();
            c = i >= 0 && i < com.valier.magic.sorcery.sky.Constellations.ALL.size()
                ? com.valier.magic.sorcery.sky.Constellations.ALL.get(i)
                : null;
            if (c == null || !tonight.contains(c)) return STEP * 3;
        } else c = tonight.get(Math.floorMod(nextChart++, tonight.size()));
        ItemStack chart = ItemConstellationPaper.of(c);
        progress = 0;
        starlight.setStarlight(starlight.getStarlight() - CHART_COST);
        if (--paper.stackSize <= 0) slots[PAPER] = null;
        if (out == null) slots[OUT] = chart;
        else out.stackSize++;
        markDirty();
        return STEP;
    }

    // ---- starlight in

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    // ---- inventory: paper in (top, sides), charts out (bottom)

    @Override
    public int getSizeInventory() {
        return 2;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return slots[i];
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (slots[i] == null) return null;
        ItemStack out = slots[i].splitStack(Math.min(n, slots[i].stackSize));
        if (slots[i].stackSize <= 0) slots[i] = null;
        markDirty();
        wake();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        ItemStack s = slots[i];
        slots[i] = null;
        return s;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        slots[i] = s;
        markDirty();
        wake();
    }

    @Override
    public String getInventoryName() {
        return "valiersorcery.observatory";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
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
        return i == PAPER && s != null && s.getItem() == Items.paper;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return side == 0 ? OUT_SLOTS : IN_SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return side != 0 && slot == PAPER && s != null && s.getItem() == Items.paper;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return side == 0 && slot == OUT;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        for (int i = 0; i < 2; i++) if (slots[i] != null) {
            NBTTagCompound s = new NBTTagCompound();
            slots[i].writeToNBT(s);
            tag.setTag("Slot" + i, s);
        }
        starlight.writeToNBT(tag, "Starlight");
        tag.setInteger("Progress", progress);
        tag.setInteger("NextChart", nextChart);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (int i = 0; i < 2; i++)
            slots[i] = tag.hasKey("Slot" + i) ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Slot" + i)) : null;
        starlight.readFromNBT(tag, "Starlight");
        progress = tag.getInteger("Progress");
        nextChart = tag.getInteger("NextChart");
    }
}
