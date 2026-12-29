package com.valier.magic.sorcery.athanor;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemConstellationPaper;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Discovery;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/**
 * The Star Retort (LV, one block): the small base's Distillation. A Constellation Paper in its paper slot picks the
 * constellation (it stays); a Rock Crystal in its input slot, or 250 mB of the constellation's fraction in its tank, is
 * distilled in 20 s into one salt (four from the fraction), at night, under the open sky, while that constellation is
 * up. Each run takes {@link SorceryAthanor#DISTILL_STARLIGHT} starlight, gathered from the sky above it or fed by the
 * Starlight Network. Only the five major constellations (LV): the others need an Athanor whose coil is of their age.
 * Pipes put crystals in from the top and sides, fluid on any side, and take salts from the bottom.
 */
public class TileStarRetort extends TileEntity
    implements net.minecraft.inventory.ISidedInventory, IFluidHandler, IStarlightHandler, MagicScheduler.Worker {

    public static final int INPUT = 0, PAPER = 1, OUTPUT = 2, TICKS = 400, STEP = 20, TANK = 4000;
    private static final int[] TOP_SIDES = { INPUT, PAPER }, BOTTOM = { OUTPUT };

    private final ItemStack[] slots = new ItemStack[3];
    public final FluidTank tank = new FluidTank(TANK);
    public final StarlightStorage store = new StarlightStorage(4000);
    public int progress;
    /** Why it waits (a lang key suffix for WAILA), empty while it works. */
    public String waiting = "";
    /** Who placed it (1.5: their team's Engine tops it up). */
    public java.util.UUID owner;
    /** Looks only: an Astrolabe sped its last step. */
    private boolean hurried;

    /** The constellation its paper picks, if it is one the Retort can distil (the major five). */
    public Constellation constellation() {
        ItemStack p = slots[PAPER];
        Constellation c = p == null || p.getItem() != SorceryItems.constellationPaper ? null
            : ItemConstellationPaper.of(p);
        if (c == null || c.kind != Constellation.Kind.MAJOR) return null;
        return c;
    }

    @Override
    public int work(long now) {
        hurried = false;
        int next = distil(now);
        com.valier.magic.sorcery.machine.StarModel.sync(this, renderState(), sentState);
        return next;
    }

    private int distil(long now) {
        Constellation c = constellation();
        boolean fraction = c != null && tank.getFluidAmount() >= SorceryAthanor.FRACTION_MB
            && tank.getFluid()
                .getFluid() == SorceryAthanor.fraction(c);
        boolean crystal = slots[INPUT] != null && slots[INPUT].getItem() == SorceryItems.rockCrystal;
        boolean realm = com.valier.magic.sorcery.realm.RealmSky.under(worldObj, xCoord, yCoord, zCoord);
        if (c == null) waiting = "paper";
        else if (!fraction && !crystal) waiting = "input";
        else if (!roomFor(fraction ? 4 : 1, c)) waiting = "output";
        else if (realm) waiting = ""; // under a Realm Lens: any aspect, any hour
        else if (!worldObj.canBlockSeeTheSky(xCoord, yCoord + 1, zCoord)) waiting = "sky";
        else if (Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, 1) <= 0) waiting = "day";
        else if (!Discovery.tonight(worldObj)
            .contains(c)) waiting = "not_tonight";
        else waiting = "";
        if (realm) store.addStarlight(com.valier.magic.sorcery.realm.RealmSky.RATE * STEP, false);
        else if (worldObj.canBlockSeeTheSky(xCoord, yCoord + 1, zCoord)) store.addStarlight(
            Math.max(0, Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, STEP)) * STEP,
            false);
        if (!waiting.isEmpty()) {
            if (progress > 0 && ("paper".equals(waiting) || "input".equals(waiting))) progress = 0;
            return STEP * 2;
        }
        int speed = com.valier.magic.sorcery.gear.StarBaubles.astrolabeNear(worldObj, xCoord, yCoord, zCoord) ? 2 : 1;
        hurried = speed > 1;
        double step = SorceryAthanor.DISTILL_STARLIGHT * STEP * speed / TICKS; // the same starlight a salt
        if (store.getStarlight() + 1e-9 < step && owner != null) store.addStarlight(
            com.valier.magic.sorcery.realm.EngineStar.draw(worldObj, owner, step - store.getStarlight()),
            false);
        if (store.getStarlight() + 1e-9 < step) {
            waiting = "starlight";
            return STEP * 2;
        }
        store.removeStarlight(step, false);
        progress += STEP * speed;
        if (progress >= TICKS) {
            progress = 0;
            Aspect a = Aspect.byId(c.name);
            if (fraction) {
                tank.drain(SorceryAthanor.FRACTION_MB, true);
                put(AthanorRecipesEmbers.salt(a, 4));
            } else {
                decrStackSize(INPUT, 1);
                put(AthanorRecipesEmbers.salt(a, 1));
            }
        }
        markDirty();
        return STEP;
    }

    private boolean roomFor(int n, Constellation c) {
        ItemStack o = slots[OUTPUT];
        if (o == null) return true;
        ItemStack want = AthanorRecipesEmbers.salt(Aspect.byId(c.name), n);
        return o.isItemEqual(want) && o.stackSize + n <= o.getMaxStackSize();
    }

    private void put(ItemStack s) {
        if (slots[OUTPUT] == null) slots[OUTPUT] = s;
        else slots[OUTPUT].stackSize += s.stackSize;
    }

    // ---- scheduler

    @Override
    public boolean canUpdate() {
        return false;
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
        return "sorcery.star_retort";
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

    void wake() {
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
    }

    // ---- inventory

    @Override
    public int getSizeInventory() {
        return slots.length;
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
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        slots[i] = s;
        markDirty();
        wake();
    }

    @Override
    public String getInventoryName() {
        return "valiersorcery.star_retort";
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
        return p.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        if (s == null) return false;
        if (i == INPUT) return s.getItem() == SorceryItems.rockCrystal;
        if (i == PAPER) return s.getItem() == SorceryItems.constellationPaper;
        return false;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return side == 0 ? BOTTOM : TOP_SIDES;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return side != 0 && isItemValidForSlot(slot, s) && (slot != PAPER || slots[PAPER] == null);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return side == 0 && slot == OUTPUT;
    }

    // ---- fluids: the three fractions only

    static boolean isFraction(Fluid f) {
        return f != null && (f == com.valier.magic.sorcery.fluid.StarFractions.dawn
            || f == com.valier.magic.sorcery.fluid.StarFractions.dusk
            || f == com.valier.magic.sorcery.fluid.StarFractions.midnight);
    }

    @Override
    public int fill(ForgeDirection from, FluidStack res, boolean doFill) {
        if (res == null || !isFraction(res.getFluid())) return 0;
        int n = tank.fill(res, doFill);
        if (doFill && n > 0) wake();
        return n;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack res, boolean doDrain) {
        return null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        return null;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid f) {
        return isFraction(f);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        return false;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { tank.getInfo() };
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return store;
    }

    // ---- NBT

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (owner != null) tag.setString("Owner", owner.toString());
        for (int i = 0; i < slots.length; i++)
            if (slots[i] != null) tag.setTag("Slot" + i, slots[i].writeToNBT(new NBTTagCompound()));
        tank.writeToNBT(tag);
        store.writeToNBT(tag, "Starlight");
        tag.setInteger("Progress", progress);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        owner = tag.getString("Owner")
            .isEmpty() ? null : java.util.UUID.fromString(tag.getString("Owner"));
        for (int i = 0; i < slots.length; i++)
            slots[i] = tag.hasKey("Slot" + i) ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Slot" + i)) : null;
        tank.readFromNBT(tag);
        store.readFromNBT(tag, "Starlight");
        progress = tag.getInteger("Progress");
    }

    // ---- what the art shows (StarModel): sent only when it changes
    /** Client: working and boosted, from the server. */
    public int clientState;
    private final int[] sentState = { -1 };

    private int renderState() {
        return (waiting.isEmpty() && progress > 0 ? com.valier.magic.sorcery.machine.StarModel.WORKING : 0) | (hurried ? com.valier.magic.sorcery.machine.StarModel.BOOSTED : 0);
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
