package com.valier.magic.embers.hybrid;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.energy.starlight.StarlightStorage;

/**
 * Base for machines that run on both energies: ember comes in from a receptor or any ember source that pushes into it,
 * starlight is pulled from any neighbouring starlight store (or pushed in). Neither comes back out. Subclasses do their
 * work in {@link #serverWork} and use {@link #pay} for a job's cost.
 */
public abstract class TileHybrid extends TileInventory implements IEmberStorage, IStarlightHandler {

    protected final StarlightStorage starlight;

    protected TileHybrid(int slots, double emberCapacity, double starlightCapacity) {
        super(slots);
        ember = new EmberStorage(emberCapacity);
        starlight = new StarlightStorage(starlightCapacity, Double.MAX_VALUE, 0) {

            @Override
            public double addStarlight(double add, boolean simulate) {
                double a = super.addStarlight(add, simulate);
                if (a > 0 && !simulate) wake();
                return a;
            }
        };
    }

    /** Pulls starlight from the neighbours up to {@code want} held; true if any neighbour has a starlight store. */
    protected boolean pullStarlight(double want) {
        boolean any = false;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            double room = Math.min(want, starlight.getMaxStarlight()) - starlight.getStarlight();
            IStarlightStorage s = StarlightApi.storage(worldObj, xCoord, yCoord, zCoord, d);
            if (s == null) continue;
            any = true;
            if (room > 0) StarlightApi.transfer(s, starlight, room);
        }
        return any;
    }

    /** Takes both costs if both are there; false (taking nothing) otherwise. */
    protected boolean pay(double emberCost, double starlightCost) {
        if (ember.getEmber() + 1e-9 < emberCost || starlight.getStarlight() + 1e-9 < starlightCost) return false;
        ember.removeEmber(emberCost, false);
        starlight.setStarlight(starlight.getStarlight() - starlightCost);
        artWork(30);
        syncSoon();
        return true;
    }

    public double getStarlight() {
        return starlight.getStarlight();
    }

    @Override
    protected void onEmberChanged() {
        wake();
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

    // ---- WAILA: starlight, the next job and its cost, or what the machine is missing

    /** What the machine would do next and what it costs. */
    public static final class Job {

        /** Lang key {@code valiermagic.embers.waila.job.<kind>} (args: the item's name, the tier or level). */
        public final String kind;
        public final ItemStack item;
        public final int tier;
        public final double ember, starlight;

        public Job(String kind, ItemStack item, int tier, double ember, double starlight) {
            this.kind = kind;
            this.item = item;
            this.tier = tier;
            this.ember = ember;
            this.starlight = starlight;
        }
    }

    /** The job this machine would do now, or null. Has no side effects (WAILA and the work loop both call it). */
    public Job job() {
        return null;
    }

    // ---- extra job kinds from other packages (forged tools: rune etching, head folding)

    /**
     * A job kind another package adds to a hybrid machine without changing the machine's own work (forged tools:
     * etching a rune into a tool part at the Rune Scribe, folding a head at the Starforge). A machine that takes extra
     * jobs keeps a static list of them; it asks for its own job first, pays an extra job's ember and starlight the same
     * way, then calls {@link #finish}.
     */
    public interface ExtraJob {

        /** Can {@code s} go into {@code slot} for this job (on top of the machine's own rules)? */
        boolean accepts(TileHybrid machine, int slot, ItemStack s);

        /** The job the machine's slots allow now, or null. No side effects (WAILA calls it too). */
        Job job(TileHybrid machine);

        /** Does the job, already paid for: takes its inputs from the machine's slots and fills the output. */
        void finish(TileHybrid machine, Job job);
    }

    /** The first extra job with work now, or null. */
    protected final ExtraJob extraFor(List<ExtraJob> extras) {
        for (ExtraJob x : extras) if (x.job(this) != null) return x;
        return null;
    }

    /** Whether any extra job takes {@code s} in {@code slot}. */
    protected final boolean extraAccepts(List<ExtraJob> extras, int slot, ItemStack s) {
        for (ExtraJob x : extras) if (x.accepts(this, slot, s)) return true;
        return false;
    }

    /** Runs one extra job as the machine runs its own: starlight pulled, both costs paid, then done. */
    protected final int runExtra(ExtraJob x, Job j, int again) {
        boolean neighbours = pullStarlight(j.starlight);
        if (!pay(j.ember, j.starlight)) return neighbours ? 20 : com.valier.magic.perf.MagicScheduler.SLEEP;
        x.finish(this, j);
        onSlotsChanged();
        return again;
    }

    /** The WAILA line when there is no job: {@code valiermagic.embers.waila.<key>}. */
    protected String idleKey() {
        return "hybrid.idle";
    }

    @Override
    protected boolean showContents() {
        return true;
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("S", starlight.getStarlight());
        t.setDouble("SC", starlight.getMaxStarlight());
        Job j = job();
        if (j == null) return;
        NBTTagCompound k = stackTag(j.item);
        k.setString("K", j.kind);
        k.setInteger("T", j.tier);
        k.setDouble("E", j.ember);
        k.setDouble("S", j.starlight);
        t.setTag("Job", k);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (t.hasKey("Job")) {
            NBTTagCompound k = t.getCompoundTag("Job");
            String name = stackName(k);
            tip.add(EmbersWaila.tr("job." + k.getString("K"), name == null ? "?" : name, k.getInteger("T")));
            tip.add(EmbersWaila.tr("hybrid.cost", fmt(k.getDouble("E")), fmt(k.getDouble("S"))));
            if (t.getDouble("E") + 1e-9 < k.getDouble("E")) tip.add(EmbersWaila.tr("waiting.ember"));
            if (t.getDouble("S") + 1e-9 < k.getDouble("S")) tip.add(EmbersWaila.tr("waiting.starlight"));
        } else tip.add(EmbersWaila.tr(idleKey()));
        tip.add(EmbersWaila.tr("starlight", fmt(t.getDouble("S")), fmt(t.getDouble("SC"))));
        super.wailaLines(t, tip, sneaking);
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
