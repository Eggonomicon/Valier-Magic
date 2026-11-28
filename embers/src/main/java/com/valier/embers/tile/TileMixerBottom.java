package com.valier.embers.tile;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.embers.EmbersConfig;
import com.valier.embers.recipe.MixingRecipes;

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

    @Override
    protected void serverTick() {
        TileEntity t = worldObj.getTileEntity(xCoord, yCoord + 1, zCoord);
        if (!(t instanceof TileMixerTop top)) return;
        if (top.getEmber() < EmbersConfig.mixerEmberPerTick) return;
        MixingRecipes.Recipe r = MixingRecipes.find(tanks);
        if (r == null || top.tank.fill(r.output, false) < r.output.amount) return;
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
        top.removeEmber(EmbersConfig.mixerEmberPerTick, false);
        mixed++;
        syncSoon();
        top.syncSoon();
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
        if (n > 0 && doFill) syncSoon();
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
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (int i = 0; i < 4; i++) {
            tanks[i].setFluid(null);
            tanks[i].readFromNBT(tag.getCompoundTag("Tank" + i));
        }
    }
}
