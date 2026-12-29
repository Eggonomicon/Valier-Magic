package com.valier.magic.embers.zpm;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.ev.ItemAspectAsh;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.tile.Accelerators;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Infusion Matrix (ZPM, the top of Embers' alchemy; a 3x3 multiblock): infuses forged gear with traits in
 * batches. The host slot takes forged parts (a GT rod or ring too), ember cores or forged tools with an ember core; the
 * catalyst slot a rune or a material plate ({@link InfusionRecipes}); three slots take Aspect Ash. Each batch infuses
 * up to {@code matrixParallel} hosts with the catalyst's trait at its (capped) level, for one catalyst, the recipe's
 * ash per item and {@link InfusionRecipes#ember} per item, spread over {@code matrixTicks} ticks. A part takes a trait
 * only where it has room ({@link ToolTraits#with}); a cored tool takes it into its core. Pipes and receptors reach it
 * from above and below; accelerators there speed it up. It sleeps while it has no work.
 */
public class TileInfusionMatrix extends TileInventory implements IEmberStorage {

    public static final int HOST = 0, CATALYST = 1, ASH0 = 2, ASH1 = 3, ASH2 = 4, OUT = 5;
    private static final int[] ASH = { ASH0, ASH1, ASH2 };

    private int progress;
    /** Self-tests: batches done and items infused. */
    public int batches, infused;

    public TileInfusionMatrix() {
        super(6);
        ember = new EmberStorage(ZpmConfig.matrixCapacity);
    }

    /** One batch the Matrix can work now. */
    public static final class Plan {

        public final InfusionRecipes.Infusion infusion;
        public final String trait;
        public final int level, count;
        /** One infused host. */
        public final ItemStack out;
        public final double ember;

        Plan(InfusionRecipes.Infusion infusion, String trait, int level, int count, ItemStack out) {
            this.infusion = infusion;
            this.trait = trait;
            this.level = level;
            this.count = count;
            this.out = out;
            this.ember = count * InfusionRecipes.ember(level);
        }
    }

    /** One host with the trait added, or null if it can't take it. */
    public static ItemStack infused(ItemStack host, String trait, int level) {
        if (host == null || trait == null || ToolTraits.effect(trait) == null) return null;
        if (ForgedTools.isTool(host)) {
            ItemStack t = host.copy();
            t.stackSize = 1;
            return ForgedTools.addCoreTrait(t, trait, level) ? t : null;
        }
        return ToolParts.kind(host) >= 0 ? ToolTraits.with(host, trait, level) : null;
    }

    public static boolean isHost(ItemStack s) {
        return s != null && (ForgedTools.isTool(s) ? ForgedTools.core(s) != null : ToolParts.kind(s) >= 0);
    }

    /** Ash per aspect in the ash slots. */
    public int[] ash() {
        int[] have = new int[ItemAspectAsh.ASPECTS.length];
        for (int s : ASH) {
            ItemStack a = slots[s];
            if (a != null && a.getItem() == EvContent.aspectAsh) have[ItemAspectAsh.aspect(a)] += a.stackSize;
        }
        return have;
    }

    /**
     * Why it can't work now, as a WAILA key suffix ("" when it can): empty, catalyst, host (it can't take that trait),
     * ash, full.
     */
    public String state() {
        ItemStack host = slots[HOST], cat = slots[CATALYST];
        if (host == null) return "empty";
        InfusionRecipes.Infusion inf = InfusionRecipes.find(cat);
        if (inf == null) return "catalyst";
        String trait = inf.traitFor(cat);
        int level = inf.levelFor(cat);
        ItemStack one = infused(host, trait, level);
        if (one == null) return "host";
        if (batchSize(inf, one) <= 0) {
            int[] have = ash();
            for (int a = 0; a < have.length; a++) if (have[a] < inf.ash[a]) return "ash";
            return "full";
        }
        return "";
    }

    /** Items this batch can take: hosts, ash for each, room in the output. */
    private int batchSize(InfusionRecipes.Infusion inf, ItemStack one) {
        int n = Math.min(slots[HOST].stackSize, ZpmConfig.matrixParallel);
        int[] have = ash();
        for (int a = 0; a < have.length; a++) if (inf.ash[a] > 0) n = Math.min(n, have[a] / inf.ash[a]);
        ItemStack o = slots[OUT];
        if (o != null) {
            if (!o.isItemEqual(one) || !ItemStack.areItemStackTagsEqual(o, one)) return 0;
            n = Math.min(n, Math.min(getInventoryStackLimit(), o.getMaxStackSize()) - o.stackSize);
        } else n = Math.min(n, one.getMaxStackSize());
        return Math.max(0, n);
    }

    /** The batch it would work now, or null. No side effects (WAILA and the work loop both call it). */
    public Plan plan() {
        if (!state().isEmpty()) return null;
        ItemStack cat = slots[CATALYST];
        InfusionRecipes.Infusion inf = InfusionRecipes.find(cat);
        String trait = inf.traitFor(cat);
        int level = inf.levelFor(cat);
        ItemStack one = infused(slots[HOST], trait, level);
        return new Plan(inf, trait, level, batchSize(inf, one), one);
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    protected int serverWork(long now) {
        Plan p = plan();
        if (p == null) {
            if (progress != 0) {
                progress = 0;
                markDirty();
            }
            return MagicScheduler.SLEEP; // an item or ember arriving wakes it
        }
        int time = Accelerators.time(this, ZpmConfig.matrixTime);
        if (progress >= time) progress = time - 1;
        double perTick = p.ember / time;
        int k = Math.min(elapsed(now, 10), time - progress);
        if (perTick > 0) k = (int) Math.min(k, Math.floor(ember.getEmber() / perTick + 1e-9));
        if (k <= 0) return 10; // waiting for ember
        ember.removeEmber(k * perTick, false);
        countOut(k * perTick);
        progress += k;
        artWork(15, time < ZpmConfig.matrixTime);
        if (time < ZpmConfig.matrixTime) Accelerators.run(this, k);
        if (progress < time) {
            markDirty();
            return Math.min(10, time - progress);
        }
        progress = 0;
        finish(p);
        return 1;
    }

    private void finish(Plan p) {
        int[] need = new int[p.infusion.ash.length];
        for (int a = 0; a < need.length; a++) need[a] = p.infusion.ash[a] * p.count;
        for (int s : ASH) {
            ItemStack a = slots[s];
            if (a == null || a.getItem() != EvContent.aspectAsh) continue;
            int asp = ItemAspectAsh.aspect(a), n = Math.min(need[asp], a.stackSize);
            if (n <= 0) continue;
            a.stackSize -= n;
            need[asp] -= n;
            if (a.stackSize <= 0) slots[s] = null;
        }
        slots[CATALYST].stackSize--;
        if (slots[CATALYST].stackSize <= 0) slots[CATALYST] = null;
        slots[HOST].stackSize -= p.count;
        if (slots[HOST].stackSize <= 0) slots[HOST] = null;
        if (slots[OUT] == null) {
            slots[OUT] = p.out.copy();
            slots[OUT].stackSize = p.count;
        } else slots[OUT].stackSize += p.count;
        batches++;
        infused += p.count;
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, "random.fizz", 0.8f, 0.9f);
        for (int i = 0; i < 3; i++)
            EmbersNet.fx(worldObj, i == 0 ? 0 : 1, xCoord + 0.5, yCoord + 1.1 + 0.3 * i, zCoord + 0.5);
        ownerEvent("embers.zpm.infused");
        onSlotsChanged();
    }

    // ---- hands and pipes

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        if (s == null) return false;
        if (slot == HOST) return isHost(s);
        if (slot == CATALYST) return InfusionRecipes.find(s) != null;
        if (slot == ASH0 || slot == ASH1 || slot == ASH2) return s.getItem() == EvContent.aspectAsh;
        return false;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { HOST, CATALYST, ASH0, ASH1, ASH2 };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, HOST, CATALYST, ASH0, ASH1, ASH2 };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { HOST, CATALYST, ASH0, ASH1, ASH2, OUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        if (!isItemValidForSlot(slot, s)) return false;
        if (slot == ASH0 || slot == ASH1 || slot == ASH2) {
            // one aspect per slot: ash goes where its aspect is, else into an empty slot when no slot has it
            ItemStack in = slots[slot];
            if (in != null) return in.isItemEqual(s);
            for (int a : ASH) if (slots[a] != null && slots[a].isItemEqual(s)) return false;
        }
        return true;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == OUT;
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
        tag.setInteger("Progress", progress);
        tag.setInteger("Batches", batches);
        tag.setInteger("Infused", infused);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        progress = tag.getInteger("Progress");
        batches = tag.getInteger("Batches");
        infused = tag.getInteger("Infused");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        String st = state();
        t.setString("St", st);
        ItemStack cat = slots[CATALYST];
        InfusionRecipes.Infusion inf = InfusionRecipes.find(cat);
        if (inf != null) {
            String trait = inf.traitFor(cat);
            if (trait != null) t.setString("Tr", trait);
            t.setInteger("Lv", inf.levelFor(cat));
            t.setIntArray("Need", inf.ash);
        }
        Plan p = st.isEmpty() ? plan() : null;
        if (p != null) {
            t.setInteger("N", p.count);
            t.setDouble("Cost", p.ember);
        }
        t.setFloat("P", progress / (float) Math.max(1, ZpmConfig.matrixTime));
        t.setInteger("Done", infused);
    }

    /** "2 lead, 2 silver" for an ash array (empty: "no ash"). */
    static String ashLine(int[] a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length && i < ItemAspectAsh.ASPECTS.length; i++) {
            if (a[i] <= 0) continue;
            if (b.length() > 0) b.append(", ");
            b.append(a[i])
                .append(' ')
                .append(EmbersWaila.tr("ev.aspect." + ItemAspectAsh.ASPECTS[i]));
        }
        return b.length() == 0 ? EmbersWaila.tr("ev.tablet.no_ash") : b.toString();
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        String st = t.getString("St");
        String trait = t.hasKey("Tr") ? ToolTraits.name(t.getString("Tr")) : "?";
        int lv = t.getInteger("Lv");
        if (st.isEmpty()) {
            tip.add(EmbersWaila.tr("zpm.matrix.working", trait, lv, t.getInteger("N"), pct(t.getFloat("P"))));
            tip.add(EmbersWaila.tr("zpm.matrix.cost", fmt(t.getDouble("Cost")), ashLine(t.getIntArray("Need"))));
        } else tip.add(EmbersWaila.tr("zpm.matrix." + st, trait, lv, ashLine(t.getIntArray("Need"))));
        tip.add(EmbersWaila.tr("zpm.matrix.cap", ZpmConfig.matrixMaxLevel, ZpmConfig.matrixParallel));
        if (sneaking) tip.add(EmbersWaila.tr("zpm.matrix.done", t.getInteger("Done")));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
