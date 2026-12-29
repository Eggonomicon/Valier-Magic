package com.valier.magic.embers.hv;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileBase;

import gregtech.api.enums.Materials;
import gregtech.api.objects.ItemData;
import gregtech.api.util.GTOreDictUnificator;

/**
 * Geologic Separator (HV): set beside a Melter's top, it catches the ore's byproduct as the Melter melts an ore:
 * {@code separatorAmount} mB of the first of GregTech's own byproducts for that ore that has a molten form (less than
 * GT's ore lines give, as Valier's balance asks). Pipes drain it; it never takes fluid in.
 */
public class TileGeoSeparator extends TileBase implements IFluidHandler {

    public final FluidTank tank = new FluidTank(EmbersConfig.separatorTank);
    /** Self-tests: byproducts caught. */
    public int caught;

    /** GT's molten byproduct for an ore, or null (not a GT ore, or no byproduct melts). */
    public static FluidStack byproduct(ItemStack ore, int amount) {
        if (ore == null || amount <= 0) return null;
        ItemData d = GTOreDictUnificator.getAssociation(ore);
        if (d == null || d.mPrefix == null
            || !d.mPrefix.name()
                .startsWith("ore")
            || d.mMaterial == null
            || d.mMaterial.mMaterial == null) return null;
        List<Materials> by = d.mMaterial.mMaterial.mOreByProducts;
        if (by == null) return null;
        for (Materials m : by) {
            if (m == null || m == d.mMaterial.mMaterial) continue;
            FluidStack f = m.getMolten(amount);
            if (f != null && f.getFluid() != null) return f;
        }
        return null;
    }

    /** Called by the Melter when it melts {@code ore} in its top at x, y, z: fills a separator beside it. */
    public static void melted(World w, int x, int y, int z, ItemStack ore) {
        FluidStack f = null;
        for (ForgeDirection d : new ForgeDirection[] { ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.WEST,
            ForgeDirection.EAST }) {
            int sx = x + d.offsetX, sz = z + d.offsetZ;
            if (!w.blockExists(sx, y, sz)) continue;
            TileEntity te = w.getTileEntity(sx, y, sz);
            if (!(te instanceof TileGeoSeparator sep)) continue;
            if (f == null) f = byproduct(ore, EmbersConfig.separatorAmount);
            if (f == null) return;
            if (sep.tank.fill(f, true) > 0) {
                sep.caught++;
                sep.artWork(40);
                sep.syncSoon();
            }
            return; // one separator per Melter
        }
    }

    // ---- IFluidHandler: drain only
    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return 0;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null || tank.getFluid() == null
            || !tank.getFluid()
                .isFluidEqual(resource))
            return null;
        return drain(from, resource.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        FluidStack d = tank.drain(maxDrain, doDrain);
        if (d != null && doDrain) syncSoon();
        return d;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return false;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return true;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { tank.getInfo() };
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tank.writeToNBT(tag);
        tag.setInteger("Caught", caught);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.readFromNBT(tag);
        caught = tag.getInteger("Caught");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setInteger("Caught", caught);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (sneaking) tip.add(EmbersWaila.tr("separator.caught", t.getInteger("Caught")));
        super.wailaLines(t, tip, sneaking);
    }
}
