package com.valier.magic.embers.tile;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.recipe.MixingRecipes;
import com.valier.magic.perf.MagicScheduler;

/**
 * Mixer Centrifuge bottom (Embers' TileEntityMixerBottom): four 8000 mB input tanks, one per side (north, south, west,
 * east; filling from above or below picks a tank that already has that fluid, or an empty one). Each tick a matching
 * recipe mixes one unit into the top's output tank, using {@code mixer.emberPerTick} of the top's ember.
 */
public class TileMixerBottom extends TileBase implements IFluidHandler {

    public final FluidTank[] tanks = new FluidTank[4];
    /** Self-tests: recipe units mixed. */
    public int mixed;

    public TileMixerBottom() {
        for (int i = 0; i < 4; i++) tanks[i] = new FluidTank(EmbersConfig.mixerTank);
    }

    private boolean active;

    /**
     * Mixes one recipe unit per tick, in steps of up to 5 ticks while a recipe matches; sleeps otherwise (filling a
     * tank, draining the output, or ember arriving at the top wakes it).
     */
    @Override
    protected int serverWork(long now) {
        boolean was = active;
        int next = mix(now, was);
        if (was && !active) syncSoon(); // stopped: the client's loop sound stops with it
        return next;
    }

    private int mix(long now, boolean was) {
        active = false;
        TileEntity t = worldObj.getTileEntity(xCoord, yCoord + 1, zCoord);
        if (!(t instanceof TileMixerTop top)) return MagicScheduler.SLEEP;
        MixingRecipes.Recipe r = MixingRecipes.find(tanks);
        if (r == null) return MagicScheduler.SLEEP;
        int units = was ? elapsed(now, 5) : 1;
        double speed = Accelerators.speed(this); // accelerators (EV): more units a tick, the same ember a unit
        if (speed > 1) units = (int) Math.floor(units * speed + 1e-9);
        double rate = EmbersConfig.mixerEmberPerTick;
        if (rate > 0) units = (int) Math.min(units, Math.floor(top.getEmber() / rate));
        if (units <= 0) return 10; // waiting for ember
        int done = 0;
        for (; done < units; done++) {
            if (MixingRecipes.find(tanks) != r || top.tank.fill(r.output, false) < r.output.amount) break;
            for (FluidStack need : r.inputs) {
                int left = need.amount;
                for (FluidTank tk : tanks) {
                    if (left <= 0) break;
                    if (tk.getFluid() != null && tk.getFluid()
                        .isFluidEqual(need)) {
                        FluidStack d = tk.drain(left, true);
                        if (d != null) left -= d.amount;
                    }
                }
            }
            top.tank.fill(r.output.copy(), true);
            mixed++;
        }
        if (done == 0) return MagicScheduler.SLEEP; // output full: draining it wakes us
        top.removeEmber(done * rate, false);
        if (speed > 1) Accelerators.run(this, (int) Math.ceil(done / speed));
        active = true;
        artWork(15, speed > 1);
        syncSoon();
        top.syncSoon();
        return 5;
    }

    private static int sideTank(ForgeDirection from) {
        return switch (from) {
            case NORTH -> 0;
            case SOUTH -> 1;
            case WEST -> 2;
            case EAST -> 3;
            default -> -1;
        };
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (resource == null) return 0;
        int i = sideTank(from);
        if (i < 0) { // from above/below or unknown: a tank with this fluid, else an empty one
            for (int k = 0; k < 4 && i < 0; k++) if (tanks[k].getFluid() != null && tanks[k].getFluid()
                .isFluidEqual(resource)) i = k;
            for (int k = 0; k < 4 && i < 0; k++) if (tanks[k].getFluid() == null) i = k;
            if (i < 0) return 0;
        }
        int n = tanks[i].fill(resource, doFill);
        if (n > 0 && doFill) {
            syncSoon();
            if (!active) wake();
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
        return true;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return false;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        FluidTankInfo[] out = new FluidTankInfo[4];
        for (int i = 0; i < 4; i++) out[i] = tanks[i].getInfo();
        return out;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        for (int i = 0; i < 4; i++) tag.setTag("Tank" + i, tanks[i].writeToNBT(new NBTTagCompound()));
        tag.setBoolean("Active", active);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (int i = 0; i < 4; i++) {
            tanks[i].setFluid(null);
            tanks[i].readFromNBT(tag.getCompoundTag("Tank" + i));
        }
        // only the client takes it (for its loop sound); the server starts every load idle, as before
        if (worldObj != null && worldObj.isRemote) active = tag.getBoolean("Active");
    }

    @Override
    protected void clientState() {
        if (active)
            com.valier.magic.embers.EmbersModule.proxy.machineSound(this, "block.mixer.loop", 0.6F, () -> active);
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setBoolean("W", active);
        t.setInteger("Mixed", mixed);
        MixingRecipes.Recipe r = MixingRecipes.find(tanks);
        if (r != null && r.output.getFluid() != null) t.setString(
            "Mix",
            r.output.getFluid()
                .getName());
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        Fluid f = t.hasKey("Mix") ? net.minecraftforge.fluids.FluidRegistry.getFluid(t.getString("Mix")) : null;
        if (f != null) tip.add(
            EmbersWaila
                .tr(t.getBoolean("W") ? "mixer.mixing" : "mixer.ready", f.getLocalizedName(new FluidStack(f, 1))));
        else tip.add(EmbersWaila.tr("mixer.idle"));
        if (sneaking) tip.add(EmbersWaila.tr("mixer.mixed", t.getInteger("Mixed")));
        super.wailaLines(t, tip, sneaking);
    }
}
