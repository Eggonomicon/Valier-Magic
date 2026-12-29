package com.valier.magic.embers.confluence;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.hybrid.TileHybrid;
import com.valier.magic.perf.MagicScheduler;

/**
 * Astral Forge (EV, both arts): a 3x3 ember heat chamber under the sky's light. Three inputs (any order), ember from a
 * receptor and starlight from a neighbouring store or Sorcery's collector network; a recipe takes its inputs and both
 * energies when it starts and gives its output {@link Recipe#ticks} later. It makes celestial parts (the Celestial
 * Core) and a slower, dearer route to Sunsteel than GregTech's blast furnace.
 */
public class TileAstralForge extends TileHybrid {

    public static final int IN0 = 0, IN1 = 1, IN2 = 2, OUT = 3;

    /** A recipe: up to three inputs (an ore name or an Item, with counts), an output, its ember, starlight and time. */
    public static final class Recipe {

        public final Object[] ores;
        public final int[] counts;
        public final ItemStack output;
        public final double ember, starlight;
        public final int ticks;

        public Recipe(ItemStack output, double ember, double starlight, int ticks, Object... in) {
            this.output = output;
            this.ember = ember;
            this.starlight = starlight;
            this.ticks = ticks;
            ores = new Object[in.length / 2];
            counts = new int[in.length / 2];
            for (int i = 0; i < ores.length; i++) {
                ores[i] = in[2 * i];
                counts[i] = (Integer) in[2 * i + 1];
            }
        }

        static boolean is(ItemStack s, Object in) {
            if (s == null) return false;
            if (in instanceof net.minecraft.item.Item it) return s.getItem() == it;
            for (int id : OreDictionary.getOreIDs(s)) if (in.equals(OreDictionary.getOreName(id))) return true;
            return false;
        }

        /** The input slot for each ore, or null if the inputs don't match (each slot used once). */
        int[] match(ItemStack[] in) {
            int[] slot = new int[ores.length];
            boolean[] used = new boolean[in.length];
            for (int i = 0; i < ores.length; i++) {
                slot[i] = -1;
                for (int j = 0; j < in.length; j++)
                    if (!used[j] && is(in[j], ores[i]) && in[j].stackSize >= counts[i]) {
                        slot[i] = j;
                        used[j] = true;
                        break;
                    }
                if (slot[i] < 0) return null;
            }
            for (int j = 0; j < in.length; j++) if (!used[j] && in[j] != null) return null; // nothing extra
            return slot;
        }
    }

    public static final List<Recipe> RECIPES = new ArrayList<>();

    private Recipe running;
    private int progress;
    /** Self-tests: recipes finished. */
    public int made;

    public TileAstralForge() {
        super(4, 32000, 1600);
    }

    /** The recipe the inputs match now, or null. */
    public Recipe recipe() {
        ItemStack[] in = { slots[IN0], slots[IN1], slots[IN2] };
        for (Recipe r : RECIPES) if (r.match(in) != null) return r;
        return null;
    }

    private boolean fits(ItemStack out) {
        ItemStack o = slots[OUT];
        return o == null || o.isItemEqual(out) && o.stackSize + out.stackSize <= o.getMaxStackSize();
    }

    @Override
    public Job job() {
        Recipe r = running != null ? null : recipe();
        return r == null || !fits(r.output) ? null : new Job("forge", r.output, 4, r.ember, r.starlight);
    }

    @Override
    protected String idleKey() {
        return running != null ? "astral.working" : "astral.idle";
    }

    @Override
    protected int serverWork(long now) {
        if (running != null) {
            progress += elapsed(now, 20);
            artWork(30);
            if (progress < running.ticks) {
                markDirty();
                return Math.min(20, running.ticks - progress);
            }
            ItemStack out = running.output.copy();
            if (!fits(out)) return 20;
            if (slots[OUT] == null) slots[OUT] = out;
            else slots[OUT].stackSize += out.stackSize;
            running = null;
            progress = 0;
            made++;
            worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.fizz", 0.7f, 1.4f);
            onSlotsChanged();
        }
        Recipe r = recipe();
        if (r == null || !fits(r.output)) return MagicScheduler.SLEEP;
        boolean neighbours = pullStarlight(r.starlight);
        if (!pay(r.ember, r.starlight)) return neighbours ? 20 : MagicScheduler.SLEEP;
        int[] slot = r.match(new ItemStack[] { slots[IN0], slots[IN1], slots[IN2] });
        for (int i = 0; i < slot.length; i++) decrStackSize(slot[i], r.counts[i]);
        running = r;
        artWork(30);
        progress = 0;
        onSlotsChanged();
        return Math.min(20, r.ticks);
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        if (slot == OUT || s == null) return false;
        for (Recipe r : RECIPES) for (Object o : r.ores) if (Recipe.is(s, o)) return true;
        return false;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { IN0, IN1, IN2 };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, IN0, IN1, IN2 };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { IN0, IN1, IN2, OUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slot != OUT && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == OUT;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Running", running == null ? -1 : RECIPES.indexOf(running));
        tag.setInteger("Progress", progress);
        tag.setInteger("Made", made);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        int i = tag.hasKey("Running") ? tag.getInteger("Running") : -1;
        running = i >= 0 && i < RECIPES.size() ? RECIPES.get(i) : null;
        progress = tag.getInteger("Progress");
        made = tag.getInteger("Made");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        if (running != null) {
            t.setTag("Forging", stackTag(running.output));
            t.setFloat("P", progress / (float) Math.max(1, running.ticks));
        }
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String f = stackName(t.getCompoundTag("Forging"));
        if (f != null) tip.add(EmbersWaila.tr("astral.forging", f, pct(t.getFloat("P"))));
        super.wailaLines(t, tip, sneaking);
    }
}
