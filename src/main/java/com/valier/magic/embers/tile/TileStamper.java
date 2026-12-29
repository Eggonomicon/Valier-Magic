package com.valier.magic.embers.tile;

import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.block.BlockFacing;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.recipe.StampingRecipes;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Stamper (Embers' TileEntityStamper): with a Stamp Base two blocks in front, a stamp inside and a matching recipe,
 * every {@code stamper.stampTime} ticks it uses {@code stamper.emberPerStamp} and stamps; the result goes into a Bin
 * three
 * blocks in front (under the base), or drops in the gap.
 */
public class TileStamper extends TileInventory implements IEmberStorage {

    public boolean powered, prevPowered;
    private long clock; // scheduler tick of the last stamp, retract or first sight of a recipe
    /** Self-tests: stamps made. */
    public int stamped;

    public TileStamper() {
        super(1);
        ember = new EmberStorage(EmbersConfig.stamperCapacity);
    }

    @Override
    protected boolean clientTicks() {
        return true; // the arm's animation
    }

    @Override
    protected void clientTick() {
        prevPowered = powered;
    }

    @Override
    protected void onEmberChanged() {
        if (!powered) wake();
    }

    /**
     * One stamp every {@code stamper.stampTime} ticks while a recipe matches; the arm goes back up
     * {@code stamper.retractTime} ticks after each stamp. Sleeps while nothing matches (the stamp, the base's item or
     * metal changing, or ember arriving, wakes it).
     */
    @Override
    protected int serverWork(long now) {
        int meta = getBlockMetadata();
        int stampTime = Accelerators.time(this, EmbersConfig.stampTime); // accelerators (EV) stamp sooner
        if (powered) {
            long left = EmbersConfig.retractTime - (now - clock);
            if (left > 0) return (int) left;
            retract();
            clock = now;
            return stampTime;
        }
        int[] b = BlockFacing.front(xCoord, yCoord, zCoord, meta, 2);
        TileEntity bt = worldObj.getTileEntity(b[0], b[1], b[2]);
        if (!(bt instanceof TileStampBase base)) return MagicScheduler.SLEEP;
        FluidStack fluid = base.tank.getFluid();
        StampingRecipes.Recipe r = StampingRecipes.find(slots[0], base.slots[0], fluid);
        if (r == null) return MagicScheduler.SLEEP;
        if (clock <= 0) clock = now; // first sight of a recipe: the stamp time starts
        long left = stampTime - (now - clock);
        if (ember.getEmber() >= EmbersConfig.stamperEmber) {
            int show = (int) Math.max(left, 0) + EmbersConfig.retractTime + 5;
            artWork(show, stampTime < EmbersConfig.stampTime);
            base.artWork(show, stampTime < EmbersConfig.stampTime);
        }
        if (left > 0) return (int) left;
        if (ember.getEmber() < EmbersConfig.stamperEmber) return 20;
        ember.removeEmber(EmbersConfig.stamperEmber, false);
        countOut(EmbersConfig.stamperEmber);
        if (stampTime < EmbersConfig.stampTime) Accelerators.run(this, stampTime);
        powered = true;
        clock = now;
        ItemStack out = r.output.copy();
        if (r.consumesItem) {
            base.slots[0].stackSize--;
            if (base.slots[0].stackSize <= 0) base.slots[0] = null;
        }
        if (r.fluidAmount > 0) base.tank.drain(r.fluidAmount, true);
        base.syncSoon();
        int[] o = BlockFacing.front(xCoord, yCoord, zCoord, meta, 3);
        TileEntity ot = worldObj.getTileEntity(o[0], o[1], o[2]);
        if (ot instanceof TileBin bin) out = bin.insert(out, new int[] { 0 }, false);
        if (ot instanceof TileBin bin) bin.artWork(30);
        if (out != null) {
            int[] g = BlockFacing.front(xCoord, yCoord, zCoord, meta, 1);
            EntityItem e = new EntityItem(worldObj, g[0] + 0.5, g[1] + 0.5, g[2] + 0.5, out);
            e.motionX = e.motionY = e.motionZ = 0;
            worldObj.spawnEntityInWorld(e);
        }
        stamped++;
        if (r.event != null) ownerEvent(r.event); // e.g. the first forged-tool part of a kind
        worldObj.playSoundEffect(
            xCoord + 0.5,
            yCoord + 0.5,
            zCoord + 0.5,
            EmbersModule.SOUND + "block.stamper.down",
            1f,
            1f);
        EmbersNet.fx(worldObj, 2, b[0] + 0.5, b[1] + 1.0, b[2] + 0.5);
        sync();
        return EmbersConfig.retractTime;
    }

    private void retract() {
        powered = false;
        worldObj
            .playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, EmbersModule.SOUND + "block.stamper.up", 1f, 1f);
        sync();
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return StampingRecipes.isStamp(stack);
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { 0 };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { 0 };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[0];
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return false;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return false;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("Powered", powered);

    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        powered = tag.getBoolean("Powered");
        clock = 0;
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("Need", EmbersConfig.stamperEmber);
        t.setInteger("Made", stamped);
        int[] b = BlockFacing.front(xCoord, yCoord, zCoord, getBlockMetadata(), 2);
        TileEntity bt = worldObj.getTileEntity(b[0], b[1], b[2]);
        if (!(bt instanceof TileStampBase base)) return;
        StampingRecipes.Recipe r = StampingRecipes.find(slots[0], base.slots[0], base.tank.getFluid());
        if (r == null) return;
        long now = MagicScheduler.INSTANCE.now();
        long left = powered ? EmbersConfig.retractTime - (now - clock) + EmbersConfig.stampTime
            : clock <= 0 ? EmbersConfig.stampTime : EmbersConfig.stampTime - (now - clock);
        t.setTag("Make", stackTag(r.output));
        t.setInteger("Left", (int) Math.max(0, left));
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String out = stackName(t.getCompoundTag("Make"));
        if (out != null) {
            tip.add(EmbersWaila.tr("stamper.next", out, fmt(t.getInteger("Left") / 20.0)));
            if (t.getDouble("E") < t.getDouble("Need"))
                tip.add(EmbersWaila.tr("stamper.ember", fmt(t.getDouble("Need"))));
        } else tip.add(EmbersWaila.tr("stamper.norecipe"));
        if (sneaking) tip.add(EmbersWaila.tr("stamper.made", t.getInteger("Made")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
