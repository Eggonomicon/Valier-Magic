package com.valier.magic.embers.bridge;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.FlowMeter;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Prism: the Embers school's ember refined into the Sorcery school's starlight, at a loss. A receptor on top (or
 * any ember source pushing into it) fills it; every {@code energy.emberPerStarlightOut} ember becomes one starlight,
 * which it pushes into neighbouring starlight stores that take it (a Starlight Generator, an altar) and which Sorcery
 * machines and the Starfire Hearth may also pull out on any side. It works only when ember arrives, starlight is taken
 * or a neighbour changes, and sleeps otherwise.
 */
public class TileEmberPrism extends TileBase implements IEmberStorage, IStarlightHandler {

    final StarlightStorage starlight = new StarlightStorage(EmbersConfig.prismStarlightCapacity, 0, Double.MAX_VALUE) {

        @Override
        public double removeStarlight(double take, boolean simulate) {
            double r = super.removeStarlight(take, simulate);
            if (r > 0 && !simulate) wake();
            return r;
        }
    };
    /** Self-tests: ember refined and starlight made. */
    public double emberIn, starlightOut;

    public TileEmberPrism() {
        ember = new EmberStorage(EmbersConfig.prismEmberCapacity);
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    protected int serverWork(long now) {
        double cost = EmbersConfig.emberPerStarlightOut;
        double make = Math
            .min(Math.floor(ember.getEmber() / cost), starlight.getMaxStarlight() - starlight.getStarlight());
        if (make >= 1) {
            make = Math.floor(make);
            ember.removeEmber(make * cost, false);
            countOut(make * cost);
            starlight.setStarlight(starlight.getStarlight() + make);
            emberIn += make * cost;
            starlightOut += make;
            artWork(30);
            syncSoon();
        }
        // push into neighbouring starlight stores that take it (a Starlight Generator, an altar, a Hearth)
        boolean pushed = false;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (starlight.getStarlight() <= 1e-9) break;
            IStarlightStorage to = StarlightApi.storage(worldObj, xCoord, yCoord, zCoord, d);
            double moved = to != null && to != starlight
                ? StarlightApi.transfer(starlight, to, starlight.getStarlight())
                : 0;
            if (moved > 0) {
                pushed = true;
                starOut.add(now, moved);
            }
        }
        if (pushed) {
            pushedOut = true;
            syncSoon();
        }
        // keep offering while something took starlight and some is left; otherwise sleep until ember or a taker comes
        return pushed && starlight.getStarlight() > 1e-9 ? 20 : MagicScheduler.SLEEP;
    }

    /** Self-tests: starlight was pushed into a neighbour at least once. */
    public boolean pushedOut;

    @Override
    public void neighborChanged() {
        wake(); // a new neighbour may take starlight
    }

    public double getStarlight() {
        return starlight.getStarlight();
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return true;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("Starlight", starlight.getStarlight());
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        starlight.setStarlight(tag.getDouble("Starlight"));
    }

    // ---- WAILA
    private final FlowMeter starOut = new FlowMeter();

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("S", starlight.getStarlight());
        t.setDouble("SC", starlight.getMaxStarlight());
        t.setDouble("SOut", starOut.perSecond(MagicScheduler.INSTANCE.now()));
        t.setDouble("Rate", EmbersConfig.emberPerStarlightOut);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr("starlight", fmt(t.getDouble("S")), fmt(t.getDouble("SC"))));
        double out = t.getDouble("SOut");
        if (out > 0) tip.add(EmbersWaila.tr("prism.push", fmt(out)));
        else if (t.getDouble("S") >= t.getDouble("SC") - 1e-9) tip.add(EmbersWaila.tr("prism.full"));
        else tip.add(EmbersWaila.tr("prism.idle", fmt(t.getDouble("Rate"))));
        super.wailaLines(t, tip, sneaking);
    }
}
