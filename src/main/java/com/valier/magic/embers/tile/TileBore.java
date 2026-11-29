package com.valier.magic.embers.tile;

import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.AxisAlignedBB;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.world.EmberDensity;
import com.valier.magic.perf.MagicScheduler;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Ember Bore (Embers' TileEntityEmberBore): burns {@code bore.fuelPerTick} furnace burn-ticks a tick; every
 * {@code bore.digTicks} ticks, at or below {@code bore.maxY}, a dig succeeds with the chance of the ember density at
 * its
 * x, z and yields one Ember Crystal, Shard or Grit (weights 20/60/20). Slots 0-7 are output, slot 8 is fuel. It works
 * every tick while it has fuel and sleeps without (fuel going in wakes it).
 */
public class TileBore extends TileInventory {

    public static final int FUEL = 8;
    private static final int[] OUT = { 0, 1, 2, 3, 4, 5, 6, 7 }, ALL = { 0, 1, 2, 3, 4, 5, 6, 7, 8 };

    public double ticksFueled;
    public boolean running;
    private final Random rand = new Random();
    private long digClock;
    /** Self-tests: successful digs and items made. */
    public int digs, made;

    @SideOnly(Side.CLIENT)
    public float angle, lastAngle;

    public TileBore() {
        super(9);
    }

    public boolean canMine() {
        return yCoord <= EmbersConfig.boreMaxY;
    }

    @Override
    protected boolean clientTicks() {
        return true;
    }

    @Override
    protected int serverWork(long now) {
        boolean was = running;
        int n = elapsed(now, 20); // normally 1; catches up if the scheduler's budget made it wait
        for (int i = 0; i < n; i++) tickOnce();
        if (running != was) sync();
        boolean hasFuel = ticksFueled >= EmbersConfig.boreFuelPerTick
            || slots[FUEL] != null && TileEntityFurnace.getItemBurnTime(slots[FUEL]) > 0;
        return hasFuel ? 1 : MagicScheduler.SLEEP;
    }

    private void tickOnce() {
        running = false;
        digClock++;
        if (ticksFueled >= EmbersConfig.boreFuelPerTick) {
            running = true;
            ticksFueled -= EmbersConfig.boreFuelPerTick;
            if (canMine() && digClock % EmbersConfig.boreTime == 0
                && rand.nextFloat() < EmberDensity.get(worldObj, xCoord, zCoord)) {
                ItemStack out = roll();
                if (out != null && insert(out, OUT, true, false) == null) {
                    insert(out, OUT, false, false);
                    digs++;
                    made += out.stackSize;
                    if (digs <= 3) ownerEvent("embers.first.bore");
                }
            }
        } else {
            ticksFueled = 0;
            ItemStack fuel = slots[FUEL];
            if (fuel != null) {
                int burn = TileEntityFurnace.getItemBurnTime(fuel);
                if (burn > 0) {
                    ticksFueled = burn;
                    ItemStack container = fuel.getItem()
                        .getContainerItem(fuel);
                    fuel.stackSize--;
                    if (fuel.stackSize <= 0) slots[FUEL] = container;
                    markDirty();
                }
            }
        }
    }

    private ItemStack roll() {
        int a = EmbersConfig.boreWeightCrystal, b = EmbersConfig.boreWeightShard, c = EmbersConfig.boreWeightGrit;
        int total = a + b + c;
        if (total <= 0) return null;
        int r = rand.nextInt(total);
        if (r < a) return new ItemStack(Content.crystalEmber);
        if (r < a + b) return new ItemStack(Content.shardEmber);
        return new ItemStack(Content.dustEmber);
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected void clientTick() {
        lastAngle = angle;
        if (running) angle += 12f;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot == FUEL && TileEntityFurnace.getItemBurnTime(stack) > 0;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { FUEL };
    }

    @Override
    protected int[] handTakeSlots() {
        return OUT;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ALL;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return slot != FUEL;
    }

    @Override
    protected void onSlotsChanged() {
        markDirty();
        wake();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("Fueled", ticksFueled);
        tag.setBoolean("Running", running);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        ticksFueled = tag.getDouble("Fueled");
        running = tag.getBoolean("Running");
    }

    /** Client: the running state the last update brought, and whether one came yet (start/stop sounds on a change). */
    private boolean heardRunning, heard;

    @Override
    protected void clientState() {
        if (heard && running != heardRunning) worldObj.playSound(
            xCoord + 0.5,
            yCoord + 0.5,
            zCoord + 0.5,
            com.valier.magic.embers.EmbersModule.SOUND + (running ? "block.bore.start" : "block.bore.stop"),
            0.7F,
            1F,
            false);
        heard = true;
        heardRunning = running;
        if (running)
            com.valier.magic.embers.EmbersModule.proxy.machineSound(this, "block.bore.loop", 0.7F, () -> running);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - 1, yCoord - 2, zCoord - 1, xCoord + 2, yCoord + 1, zCoord + 2);
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setBoolean("Run", running);
        t.setBoolean("Deep", canMine());
        t.setInteger("MaxY", EmbersConfig.boreMaxY);
        t.setFloat("Dens", EmberDensity.get(worldObj, xCoord, zCoord));
        t.setInteger("Fuel", (int) (ticksFueled / Math.max(1e-9, EmbersConfig.boreFuelPerTick)));
        t.setInteger("Digs", digs);
        t.setInteger("Made", made);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (!t.getBoolean("Deep")) tip.add(EmbersWaila.tr("bore.toohigh", t.getInteger("MaxY")));
        tip.add(EmbersWaila.tr(t.getBoolean("Run") ? "bore.running" : "bore.idle", pct(t.getFloat("Dens"))));
        int fuel = t.getInteger("Fuel");
        tip.add(fuel > 0 ? EmbersWaila.tr("bore.fuel", fmt(fuel / 20.0)) : EmbersWaila.tr("bore.nofuel"));
        if (sneaking) tip.add(EmbersWaila.tr("bore.made", t.getInteger("Digs"), t.getInteger("Made")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
