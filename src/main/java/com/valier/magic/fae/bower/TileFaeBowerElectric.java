package com.valier.magic.fae.bower;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.perf.MagicScheduler;

import gregtech.api.interfaces.tileentity.IEnergyConnected;

/**
 * The Electric Bower (1.9): a Bower on GregTech power. It ignores the fae's needs (haunt, fancy, hours, weather; for
 * bee fairies the climate, light, sky, rain and flowers) and takes {@link FaeConfig#electricEUt} EU a tick of work,
 * paid a whole cycle at a time from its buffer when the cycle comes (it never ticks). Cables fill the buffer up to two
 * cycles' worth, at most {@link FaeConfig#electricVoltage} (MV); more voltage is refused. Mutations need their block
 * under it ({@code genetics.Catalyst}).
 */
public class TileFaeBowerElectric extends TileFaeBower implements IEnergyConnected {

    /** EU stored. */
    public long eu;
    private long tickSeen = -1, euThisTick;
    private byte colour = -1;

    @Override
    public int kind() {
        return ELECTRIC;
    }

    /** EU one cycle costs. */
    public static long perCycle() {
        return (long) Math.max(1, FaeConfig.cycleTicks) * Math.max(1, FaeConfig.electricEUt);
    }

    public static long capacity() {
        return 2 * perCycle();
    }

    @Override
    public boolean fuel(boolean take) {
        long need = perCycle();
        if (eu < need) return false;
        if (take) {
            eu -= need;
            saveDirty();
        }
        return true;
    }

    @Override
    public long injectEnergyUnits(ForgeDirection side, long voltage, long amperage) {
        if (worldObj == null || worldObj.isRemote || voltage <= 0 || amperage <= 0) return 0;
        if (voltage > FaeConfig.electricVoltage) return 0;
        long now = MagicScheduler.INSTANCE.now();
        if (now != tickSeen) {
            tickSeen = now;
            euThisTick = 0;
        }
        long room = capacity() - eu;
        // At most two amps' worth a tick, so a full buffer refills in about a cycle.
        long budget = Math.min(room, 2L * FaeConfig.electricVoltage - euThisTick);
        long a = Math.min(amperage, budget / voltage);
        if (a <= 0) return 0;
        long got = a * voltage;
        euThisTick += got;
        boolean wasShort = eu < perCycle();
        eu += got;
        saveDirty();
        if (wasShort && eu >= perCycle()) wake(); // out of power until now: run when its cycle comes
        return a;
    }

    @Override
    public boolean inputEnergyFrom(ForgeDirection side) {
        return true;
    }

    @Override
    public boolean outputsEnergyTo(ForgeDirection side) {
        return false;
    }

    @Override
    public byte getColorization() {
        return colour;
    }

    @Override
    public byte setColorization(byte c) {
        return colour = c;
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setLong("EU", eu);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        eu = t.getLong("EU");
    }
}
