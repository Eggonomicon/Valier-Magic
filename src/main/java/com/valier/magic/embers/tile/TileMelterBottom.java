package com.valier.magic.embers.tile;

import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.recipe.MeltingRecipes;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Melter bottom (Embers' TileEntityFurnaceBottom): while the top holds a meltable item and there is room for the
 * result, uses {@code melter.emberPerTick} each tick; after {@code melter.ticksPerItem} ticks one item becomes molten
 * metal in the top's tank. Works in steps of up to 10 ticks while melting; sleeps otherwise (the top's item or tank
 * changing, or ember arriving, wakes it).
 */
public class TileMelterBottom extends TileBase implements IEmberStorage {

    public int progress;
    public boolean working;
    private final Random rand = new Random();
    /** Self-tests: items melted. */
    public int melted;

    public TileMelterBottom() {
        ember = new EmberStorage(EmbersConfig.melterCapacity);
    }

    @Override
    protected boolean clientTicks() {
        return true;
    }

    @Override
    protected void onEmberChanged() {
        if (!working) wake();
    }

    @Override
    protected int serverWork(long now) {
        boolean was = working;
        int next = step(now, was);
        if (working != was) sync();
        return next;
    }

    private int step(long now, boolean was) {
        working = false;
        TileEntity t = worldObj.getTileEntity(xCoord, yCoord + 1, zCoord);
        if (!(t instanceof TileMelterTop top) || top.slots[0] == null) {
            if (progress > 0) {
                progress = 0;
                markDirty();
            }
            return MagicScheduler.SLEEP;
        }
        ItemStack in = top.slots[0];
        FluidStack out = MeltingRecipes.get(in);
        if (out == null || top.tank.fill(out, false) < out.amount) return MagicScheduler.SLEEP;
        // accelerators (EV) shorten the time; the ember per item stays the same
        int time = Accelerators.time(this, EmbersConfig.melterTime);
        if (progress >= time) progress = time - 1;
        double rate = EmbersConfig.melterEmberPerTick * EmbersConfig.melterTime / time;
        int k = Math.min(was ? elapsed(now, 10) : 1, time - progress); // no head start after a sleep
        if (rate > 0) k = (int) Math.min(k, Math.floor(ember.getEmber() / rate));
        if (k <= 0) return 10; // waiting for ember (arriving ember wakes it sooner)
        ember.removeEmber(k * rate, false);
        countOut(k * rate);
        progress += k;
        if (time < EmbersConfig.melterTime) Accelerators.run(this, k);
        working = true;
        artWork(15, time < EmbersConfig.melterTime);
        if (progress >= time) {
            progress = 0;
            top.tank.fill(out, true);
            com.valier.magic.embers.hv.TileGeoSeparator.melted(worldObj, top.xCoord, top.yCoord, top.zCoord, in);
            in.stackSize--;
            if (in.stackSize <= 0) top.slots[0] = null;
            melted++;
            top.syncSoon();
        }
        markDirty();
        return Math.max(1, Math.min(10, time - progress));
    }

    @Override
    protected void clientTick() {
        if (!working) return;
        if (rand.nextInt(10) == 0) for (int i = 0; i < 6; i++) EmbersModule.proxy.glow(
            worldObj,
            xCoord + 0.5 + 0.125 * (rand.nextFloat() - 0.5),
            yCoord + 1.25,
            zCoord + 0.5 + 0.125 * (rand.nextFloat() - 0.5),
            0.02 * (rand.nextFloat() - 0.5),
            0.03 + 0.03 * rand.nextFloat(),
            0.02 * (rand.nextFloat() - 0.5),
            0.25f,
            0.25f,
            0.25f,
            1.5f,
            60);
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Progress", progress);
        tag.setBoolean("Working", working);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        progress = tag.getInteger("Progress");
        working = tag.getBoolean("Working");
    }

    @Override
    protected void clientState() {
        if (working)
            com.valier.magic.embers.EmbersModule.proxy.machineSound(this, "block.melter.loop", 0.6F, () -> working);
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setFloat("P", progress / (float) Math.max(1, EmbersConfig.melterTime));
        t.setBoolean("W", working);
        t.setDouble("Rate", EmbersConfig.melterEmberPerTick);
        t.setInteger("Melted", melted);
        TileEntity te = worldObj.getTileEntity(xCoord, yCoord + 1, zCoord);
        if (te instanceof TileMelterTop top && top.slots[0] != null) {
            t.setTag("Melt", stackTag(top.slots[0]));
            FluidStack out = MeltingRecipes.get(top.slots[0]);
            if (out != null && out.getFluid() != null) t.setString(
                "F",
                out.getFluid()
                    .getName());
        }
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String in = stackName(t.getCompoundTag("Melt"));
        net.minecraftforge.fluids.Fluid f = t.hasKey("F")
            ? net.minecraftforge.fluids.FluidRegistry.getFluid(t.getString("F"))
            : null;
        if (in != null && f != null) {
            tip.add(
                EmbersWaila.tr("melter.melting", in, f.getLocalizedName(new FluidStack(f, 1)), pct(t.getFloat("P"))));
            if (!t.getBoolean("W") && t.getDouble("E") < t.getDouble("Rate")) tip.add(EmbersWaila.tr("waiting.ember"));
        } else if (in != null) tip.add(EmbersWaila.tr("melter.cannot", in));
        else tip.add(EmbersWaila.tr("melter.idle"));
        if (sneaking) tip.add(EmbersWaila.tr("melter.melted", t.getInteger("Melted")));
        super.wailaLines(t, tip, sneaking);
    }
}
