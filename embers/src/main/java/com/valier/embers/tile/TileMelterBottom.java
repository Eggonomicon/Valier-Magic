package com.valier.embers.tile;

import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidStack;

import com.valier.embers.EmbersConfig;
import com.valier.embers.ValierEmbers;
import com.valier.embers.recipe.MeltingRecipes;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;

/**
 * Melter bottom (Embers' TileEntityFurnaceBottom): while the top holds a meltable item and there is room for the
 * result, uses {@code melter.emberPerTick} each tick; after {@code melter.ticksPerItem} ticks one item becomes molten
 * metal in the top's tank.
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
    protected void serverTick() {
        boolean was = working;
        working = false;
        TileEntity t = worldObj.getTileEntity(xCoord, yCoord + 1, zCoord);
        if (t instanceof TileMelterTop top && top.slots[0] != null) {
            ItemStack in = top.slots[0];
            FluidStack out = MeltingRecipes.get(in);
            if (out != null && top.tank.fill(out, false) >= out.amount
                && ember.getEmber() >= EmbersConfig.melterEmberPerTick) {
                ember.removeEmber(EmbersConfig.melterEmberPerTick, false);
                working = true;
                if (++progress >= EmbersConfig.melterTime) {
                    progress = 0;
                    top.tank.fill(out, true);
                    in.stackSize--;
                    if (in.stackSize <= 0) top.slots[0] = null;
                    melted++;
                    top.syncSoon();
                }
                markDirty();
            }
        } else if (progress > 0) {
            progress = 0;
            markDirty();
        }
        if (working != was) sync();
    }

    @Override
    protected void clientTick() {
        if (!working) return;
        if (rand.nextInt(10) == 0) for (int i = 0; i < 6; i++) ValierEmbers.proxy.glow(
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
}
