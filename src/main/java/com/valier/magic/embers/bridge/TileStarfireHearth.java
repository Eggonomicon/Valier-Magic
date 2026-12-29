package com.valier.magic.embers.bridge;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.FlowMeter;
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
 * <p>
 * Kindling: a Rock Crystal put in (by hand or pipe, slot 0) is fired with {@code bridge.kindleEmber} of its ember into
 * a
 * Kindled Crystal (slot 1), keeping the crystal's size, purity and cut.
 */
public class TileStarfireHearth extends TileInventory implements IEmberStorage, IStarlightHandler {

    public static final int CRYSTAL = 0, KINDLED = 1;

    final StarlightStorage starlight = new StarlightStorage(EmbersConfig.hearthStarlightCapacity, Double.MAX_VALUE, 0) {

        @Override
        public double addStarlight(double add, boolean simulate) {
            double a = super.addStarlight(add, simulate);
            if (a > 0 && !simulate) wake();
            return a;
        }
    };
    /** Self-tests: starlight burnt, ember made, crystals kindled. */
    public double starlightIn, emberOut;
    public int kindled;

    public TileStarfireHearth() {
        super(2);
        ember = new EmberStorage(EmbersConfig.hearthEmberCapacity);
    }

    public static boolean isRockCrystal(ItemStack s) {
        if (s == null) return false;
        for (int id : OreDictionary.getOreIDs(s)) if ("crystalRock".equals(OreDictionary.getOreName(id))) return true;
        return false;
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
            countIn(ember.addEmber(burn * EmbersConfig.emberPerStarlight, false));
            artWork(30);
            starIn.add(now, burn);
            starlightIn += burn;
            emberOut += burn * EmbersConfig.emberPerStarlight;
            syncSoon();
        }
        boolean waiting = false;
        if (isRockCrystal(slots[CRYSTAL]) && slots[KINDLED] == null) {
            if (ember.getEmber() + 1e-9 >= EmbersConfig.kindleEmber) {
                ember.removeEmber(EmbersConfig.kindleEmber, false);
                countOut(EmbersConfig.kindleEmber);
                ItemStack out = new ItemStack(Content.kindledCrystal);
                if (slots[CRYSTAL].hasTagCompound()) out.setTagCompound(
                    (NBTTagCompound) slots[CRYSTAL].getTagCompound()
                        .copy());
                decrStackSize(CRYSTAL, 1);
                slots[KINDLED] = out;
                kindled++;
                onSlotsChanged();
            } else waiting = true;
        }
        return neighbour || starlight.getStarlight() > 0 || waiting ? 20 : MagicScheduler.SLEEP;
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    // ---- crystal slots: hands and pipes
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot == CRYSTAL && isRockCrystal(s);
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { CRYSTAL };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { KINDLED, CRYSTAL };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { CRYSTAL, KINDLED };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slot == CRYSTAL && isRockCrystal(s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == KINDLED;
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
    private final FlowMeter starIn = new FlowMeter();

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("S", starlight.getStarlight());
        t.setDouble("SC", starlight.getMaxStarlight());
        t.setDouble("SIn", starIn.perSecond(MagicScheduler.INSTANCE.now()));
        t.setDouble("Rate", EmbersConfig.emberPerStarlight);
        if (isRockCrystal(slots[CRYSTAL]) && slots[KINDLED] == null) t.setDouble("Kindle", EmbersConfig.kindleEmber);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr("starlight", fmt(t.getDouble("S")), fmt(t.getDouble("SC"))));
        double in = t.getDouble("SIn");
        if (in > 0) tip.add(EmbersWaila.tr("hearth.burn", fmt(in), fmt(in * t.getDouble("Rate"))));
        else tip.add(EmbersWaila.tr("hearth.idle"));
        if (t.hasKey("Kindle")) tip.add(EmbersWaila.tr("hearth.kindle", fmt(t.getDouble("Kindle"))));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
