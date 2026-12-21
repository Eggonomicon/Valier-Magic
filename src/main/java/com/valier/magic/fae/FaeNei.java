package com.valier.magic.fae;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeMutations;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.genetics.Haunt;
import com.valier.magic.fae.genetics.Trait;
import com.valier.magic.fae.item.ItemFae;
import com.valier.magic.fae.world.BlockFaeHollow;
import com.valier.magic.fae.world.FaeWorldGen;

/**
 * The fairies' three NEI pages, as data (the NEI and UI sweep, 3.3): their ids, their row counts for the page catalog's
 * coverage step ({@code nei.NeiPages.ROWS}), and what the pages read: the stacks of a species, which species a stack
 * stands for (always through its genome, never NEI's stack equality), and the numbers the Bower and the mutation table
 * really use. Common code, no NEI or client class; the pages are {@code fae.client.nei}.
 */
public final class FaeNei {

    private FaeNei() {}

    public static final String MUTATION = "valiermagic.fae_mutation", SPECIES = "valiermagic.fae_species",
        BOWER = "valiermagic.fae_bower";

    /** Whether the fae are loaded (the module may be off). */
    public static boolean loaded() {
        return FaeContent.fae != null && FaeContent.dust != null;
    }

    // ---- row counts (the page catalog's coverage step)
    /** Fairy Mutations: one row per mutation. */
    public static int mutationRows() {
        return loaded() ? FaeMutations.all()
            .size() : 0;
    }

    /** Fairy Species: one row per species. */
    public static int speciesRows() {
        return loaded() ? FaeSpecies.count() : 0;
    }

    /** Fairy Bower: one row per species. */
    public static int bowerRows() {
        return loaded() ? FaeSpecies.count() : 0;
    }

    // ---- a species' stacks (read, so a hover shows its traits; the same stacks NEI's item list holds)
    public static ItemStack heir(FaeSpecies s) {
        return ItemFae.make(ItemFae.HEIR, s.template(), true);
    }

    public static ItemStack sprite(FaeSpecies s, int n) {
        ItemStack st = ItemFae.make(ItemFae.SPRITE, s.template(), true);
        st.stackSize = Math.max(1, n);
        return st;
    }

    public static ItemStack dust(FaeSpecies s, int n) {
        return FaeContent.dust(s, Math.max(1, n));
    }

    /** The species' Fairy Hollow, or null when no hollow holds it. */
    public static ItemStack hollow(FaeSpecies s) {
        int meta = BlockFaeHollow.metaOf(s);
        return meta < 0 || FaeContent.hollow == null ? null : new ItemStack(FaeContent.hollow, 1, meta);
    }

    /** What its dust crafts into (FaeRecipes' row), or null for none. */
    public static ItemStack product(FaeSpecies s) {
        if (s.product == null || s.productDust <= 0) return null;
        ItemStack out = s.product.get();
        return out == null || out.getItem() == null ? null : out;
    }

    // ---- which species a stack stands for
    public static boolean isFairy(ItemStack st) {
        return st != null && FaeContent.fae != null && st.getItem() == FaeContent.fae;
    }

    /** A fairy's species (the copy that shows), or null when the stack is no fairy. */
    public static FaeSpecies fairySpecies(ItemStack st) {
        if (!isFairy(st)) return null;
        FaeGenome g = ItemFae.genome(st);
        return g == null ? null : g.species();
    }

    /**
     * The species a fairy can parent a mutation as: the copy that shows, and the hidden copy too once a Lens has read
     * it (crossing rolls both copies; an unread fairy keeps its hidden one hidden). Empty for no fairy.
     */
    public static List<FaeSpecies> parentSpecies(ItemStack st) {
        if (!isFairy(st)) return Collections.emptyList();
        FaeGenome g = ItemFae.genome(st);
        if (g == null) return Collections.emptyList();
        List<FaeSpecies> out = new ArrayList<>(2);
        out.add(FaeSpecies.byIndex(g.shown(Trait.SPECIES)));
        if (ItemFae.isRead(st)) {
            FaeSpecies h = FaeSpecies.byIndex(g.hidden(Trait.SPECIES));
            if (!out.contains(h)) out.add(h);
        }
        return out;
    }

    /** A Fairy Dust's species, or null. */
    public static FaeSpecies dustSpecies(ItemStack st) {
        if (st == null || FaeContent.dust == null || st.getItem() != FaeContent.dust) return null;
        return FaeSpecies.byIndex(st.getItemDamage());
    }

    /** A Fairy Hollow's species, or null. */
    public static FaeSpecies hollowSpecies(ItemStack st) {
        if (st == null || FaeContent.hollow == null || st.getItem() == null) return null;
        Item h = Item.getItemFromBlock(FaeContent.hollow);
        return h != null && st.getItem() == h ? BlockFaeHollow.species(st.getItemDamage()) : null;
    }

    /** The species of a fairy, its dust or its Hollow, or null. */
    public static FaeSpecies speciesOf(ItemStack st) {
        FaeSpecies s = fairySpecies(st);
        if (s == null) s = dustSpecies(st);
        if (s == null) s = hollowSpecies(st);
        return s;
    }

    public static boolean isBower(ItemStack st) {
        if (st == null || FaeContent.bower == null || st.getItem() == null) return false;
        Item it = st.getItem();
        return it == Item.getItemFromBlock(FaeContent.bower)
            || FaeContent.bowerArcane != null && it == Item.getItemFromBlock(FaeContent.bowerArcane)
            || FaeContent.bowerElectric != null && it == Item.getItemFromBlock(FaeContent.bowerElectric);
    }

    // ---- the numbers the game uses
    /** A mutation's chance for each parent's copy at a Bower (its place factor is 1), capped at 1. */
    public static double mutationChance(FaeMutations.Mutation m) {
        return Math.max(0, Math.min(1, m.chance * FaeConfig.mutationFactor));
    }

    /**
     * Dust a working cycle at the species' own glamour, on average: {@code TileFaeBower.makeDust}'s
     * {@code dustChance x glamour x dustFactor} (the whole part always, the rest as a chance).
     */
    public static double dustPerCycle(FaeSpecies s) {
        return s.dustChance * s.template()
            .glamour() * FaeConfig.dustFactor;
    }

    /** Whether the species glows brighter in rain (the Bower's x1.5 for a stormborn Sovereign). */
    public static boolean stormborn(FaeSpecies s) {
        return s.template()
            .weather() == Trait.STORMBORN;
    }

    // ---- where it is found
    /** The themed biomes whose Fairy Hollows (and wild fairies) hold the species, the likeliest first. */
    public static List<String> hollowBiomes(FaeSpecies s) {
        List<Map.Entry<String, Object[]>> rows = new ArrayList<>(FaeWorldGen.BIOMES.entrySet());
        rows.sort((x, y) -> {
            int c = Double.compare((Double) y.getValue()[1], (Double) x.getValue()[1]);
            return c != 0 ? c
                : x.getKey()
                    .compareTo(y.getKey());
        });
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Object[]> e : rows) {
            for (FaeSpecies k : (FaeSpecies[]) e.getValue()[0]) if (k == s) {
                out.add(e.getKey());
                break;
            }
        }
        return out;
    }

    private static volatile Set<Integer> ordinary;

    /**
     * Whether ordinary (unthemed) biomes' hollows and wild fairies hold the species: worked out once from the
     * registered biomes through {@code FaeWorldGen.pick}, the same code world-gen and the wild spawns run.
     */
    public static boolean ordinary(FaeSpecies s) {
        Set<Integer> o = ordinary;
        if (o == null) o = ordinaryOnce();
        return o.contains(s.index);
    }

    private static synchronized Set<Integer> ordinaryOnce() {
        if (ordinary != null) return ordinary;
        Set<Integer> out = new HashSet<>();
        Random r = new Random(0);
        for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray()) {
            if (b == null || FaeWorldGen.BIOMES.containsKey(b.biomeName) || FaeWorldGen.perChunk(b) <= 0) continue;
            FaeSpecies s = FaeWorldGen.pick(b, r);
            if (s != null) out.add(s.index);
        }
        ordinary = out;
        return out;
    }

    /** A haunt's themed biomes, sorted (empty for the Wanderer). */
    public static List<String> hauntBiomes(Haunt h) {
        List<String> out = new ArrayList<>(h.biomeNames());
        Collections.sort(out);
        return out;
    }

    /** A haunt's biome-dictionary types, as lower-case words ("forest", "jungle"). */
    public static List<String> hauntTypes(Haunt h) {
        List<String> out = new ArrayList<>();
        for (BiomeDictionary.Type t : h.biomeTypes()) out.add(
            t.name()
                .toLowerCase(Locale.ROOT));
        return out;
    }

    // ---- numbers as text
    /** 0.4 as "0.4", 0.455 as "0.46", 27.5 as "27.5", 3 as "3". */
    public static String num(double v) {
        String s = String.format(Locale.ROOT, "%.2f", v);
        if (s.indexOf('.') >= 0) {
            int end = s.length();
            while (end > 0 && s.charAt(end - 1) == '0') end--;
            if (end > 0 && s.charAt(end - 1) == '.') end--;
            s = s.substring(0, end);
        }
        return s;
    }

    /** 0.12 as "12 %", 0.135 as "13.5 %". */
    public static String percent(double fraction) {
        return num(Math.round(fraction * 1000) / 10.0) + " %";
    }
}
