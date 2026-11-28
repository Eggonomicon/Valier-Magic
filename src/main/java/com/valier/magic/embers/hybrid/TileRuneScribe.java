package com.valier.magic.embers.hybrid;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketPower;

/**
 * Rune Scribe (LV, both schools): cuts a rune from GregTech plates, with ember for the heat and starlight for the
 * inscription. Slot 0: plates; slot 1: a Rune Stencil (kept), which says which rune; slot 2: the rune. The plate's
 * material gives the rune's tier ({@link #PLATES}); a cut takes {@link #PLATES_PER_RUNE} plates and
 * {@code runeEmber}/{@code runeStarlight} x 1.6^tier.
 */
public class TileRuneScribe extends TileHybrid {

    public static final int PLATE = 0, STENCIL = 1, OUT = 2, PLATES_PER_RUNE = 2;
    /** Ore dictionary plate -> rune tier. */
    public static final Map<String, Integer> PLATES = new LinkedHashMap<>();

    static {
        PLATES.put("plateSteel", 1);
        PLATES.put("plateAluminium", 2);
        PLATES.put("plateStainlessSteel", 3);
        PLATES.put("plateTitanium", 4);
        PLATES.put("plateTungstenSteel", 5);
    }

    /** Self-tests: runes cut. */
    public int cut;

    public TileRuneScribe() {
        super(3, 8000, 400);
    }

    /** The rune tier a plate makes, or -1. */
    public static int tierOf(ItemStack plate) {
        if (plate == null) return -1;
        for (int id : OreDictionary.getOreIDs(plate)) {
            Integer t = PLATES.get(OreDictionary.getOreName(id));
            if (t != null) return t;
        }
        return -1;
    }

    public static double emberCost(int tier) {
        return EmbersConfig.runeEmber * SocketPower.tierBase(tier);
    }

    public static double starlightCost(int tier) {
        return EmbersConfig.runeStarlight * SocketPower.tierBase(tier);
    }

    @Override
    protected int serverWork(long now) {
        ItemStack plate = slots[PLATE], stencil = slots[STENCIL];
        if (plate == null || stencil == null || plate.stackSize < PLATES_PER_RUNE) return MagicScheduler.SLEEP;
        int tier = tierOf(plate);
        ItemStack rune = ItemRuneStencil.runeOf(stencil, tier);
        if (tier < 0 || rune == null) return MagicScheduler.SLEEP;
        ItemStack out = slots[OUT];
        if (out != null && (!out.isItemEqual(rune) || out.stackSize >= out.getMaxStackSize()))
            return MagicScheduler.SLEEP;
        boolean neighbours = pullStarlight(starlightCost(tier));
        if (!pay(emberCost(tier), starlightCost(tier))) return neighbours ? 20 : MagicScheduler.SLEEP;
        decrStackSize(PLATE, PLATES_PER_RUNE);
        if (out == null) slots[OUT] = rune;
        else out.stackSize++;
        cut++;
        onSlotsChanged();
        return 20;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        if (slot == PLATE) return tierOf(s) >= 0;
        if (slot == STENCIL) return s.getItem() == Content.runeStencil;
        return false;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { PLATE, STENCIL };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { OUT, PLATE, STENCIL };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { PLATE, STENCIL, OUT };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return (slot == PLATE || slot == STENCIL) && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == OUT;
    }
}
