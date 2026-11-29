package com.valier.magic.embers.iv;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.perf.MagicScheduler;

/**
 * An Archaic Geyser (IV, world generation): an ember vent the old smiths built over in the Nether. It never works on
 * its own; a Geyser Tap set on it draws {@link #rate()} ember a second from it. Its strength (1 to
 * {@code geyserMaxStrength}) is rolled from the world seed when the geyser is placed. On the client it puffs embers
 * while nothing caps it.
 */
public class TileArchaicGeyser extends TileBase {

    public double strength = 1;

    /** Ember a second a tap draws. */
    public double rate() {
        return IvConfig.geyserEmber * strength;
    }

    @Override
    protected int serverWork(long now) {
        return MagicScheduler.SLEEP;
    }

    @Override
    protected boolean clientTicks() {
        return true;
    }

    @Override
    protected void clientTick() {
        if (worldObj.getTotalWorldTime() % 8 != 0 || worldObj.getTileEntity(xCoord, yCoord + 1, zCoord) != null) return;
        for (int i = 0; i < 3; i++) EmbersModule.proxy.glow(
            worldObj,
            xCoord + 0.5 + 0.2 * (worldObj.rand.nextFloat() - 0.5),
            yCoord + 1.15,
            zCoord + 0.5 + 0.2 * (worldObj.rand.nextFloat() - 0.5),
            0.02 * (worldObj.rand.nextFloat() - 0.5),
            0.06 + 0.06 * worldObj.rand.nextFloat(),
            0.02 * (worldObj.rand.nextFloat() - 0.5),
            1f,
            0.25f,
            0.0625f,
            3f,
            30);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("Strength", strength);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        strength = tag.hasKey("Strength") ? Math.max(1, tag.getDouble("Strength")) : 1;
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("Rate", rate());
        t.setBoolean("Tapped", worldObj.getTileEntity(xCoord, yCoord + 1, zCoord) instanceof TileGeyserTap);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr("iv.geyser.rate", fmt(t.getDouble("Rate"))));
        tip.add(EmbersWaila.tr(t.getBoolean("Tapped") ? "iv.geyser.tapped" : "iv.geyser.untapped"));
        super.wailaLines(t, tip, sneaking);
    }
}
