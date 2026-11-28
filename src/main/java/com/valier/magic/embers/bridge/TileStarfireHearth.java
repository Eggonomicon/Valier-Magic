package com.valier.magic.embers.bridge;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Starfire Hearth: the Sorcery school's starlight burnt into the Embers school's ember. It pulls starlight from any
 * neighbouring starlight store (a Luminous Table's buffer, a collector, an Ember Prism) and turns each starlight into
 * {@code energy.emberPerStarlight} ember, which emitters pull out. Starlight can also be pushed into it on any side;
 * none comes back out. It looks for neighbours every 20 ticks while it has one, and sleeps without.
 */
public class TileStarfireHearth extends TileBase implements IEmberStorage, IStarlightHandler {

    final StarlightStorage starlight = new StarlightStorage(EmbersConfig.hearthStarlightCapacity, Double.MAX_VALUE, 0) {

        @Override
        public double addStarlight(double add, boolean simulate) {
            double a = super.addStarlight(add, simulate);
            if (a > 0 && !simulate) wake();
            return a;
        }
    };
    /** Self-tests: starlight burnt and ember made. */
    public double starlightIn, emberOut;

    public TileStarfireHearth() {
        ember = new EmberStorage(EmbersConfig.hearthEmberCapacity);
    }

    @Override
    protected int serverWork(long now) {
        boolean neighbour = false;
        double room = (ember.getEmberCapacity() - ember.getEmber()) / EmbersConfig.emberPerStarlight;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (starlight.getStarlight() >= starlight.getMaxStarlight()) break;
            IStarlightStorage s = StarlightApi.storage(worldObj, xCoord, yCoord, zCoord, d);
            if (s == null) continue;
            neighbour = true;
            StarlightApi.transfer(s, starlight, Math.min(room, starlight.getMaxStarlight() - starlight.getStarlight()));
        }
        double burn = Math.min(starlight.getStarlight(), room);
        if (burn > 1e-9) {
            starlight.setStarlight(starlight.getStarlight() - burn);
            ember.addEmber(burn * EmbersConfig.emberPerStarlight, false);
            starlightIn += burn;
            emberOut += burn * EmbersConfig.emberPerStarlight;
            syncSoon();
        }
        return neighbour || starlight.getStarlight() > 0 ? 20 : MagicScheduler.SLEEP;
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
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
}
