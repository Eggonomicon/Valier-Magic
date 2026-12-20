package com.valier.magic.fae.genetics;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

/**
 * A fae's genes: two copies of each of the ten traits, one from its Sovereign ({@link #a}) and one from the Sprite its
 * Sovereign was crowned with ({@link #b}); the dominant one shows ({@link Trait#dominant}), and when both or neither
 * are dominant the first. Young get one copy of each trait from each parent, picked at random, so traits mix freely;
 * a mutation replaces the whole copy a parent passes on with the new species' own genes (so a mutant may first be
 * hidden, and the Fairy Lens finds it).
 */
public final class FaeGenome {

    public static final String TAG = "FaeGenome";

    public final int[] a, b;

    public FaeGenome(int[] a, int[] b) {
        this.a = a;
        this.b = b;
    }

    public FaeGenome copy() {
        return new FaeGenome(a.clone(), b.clone());
    }

    /** The allele that shows for a trait. */
    public int shown(Trait t) {
        int i = t.ordinal(), x = t.clamp(a[i]), y = t.clamp(b[i]);
        if (x == y) return x;
        boolean dx = t.dominant(x), dy = t.dominant(y);
        return !dx && dy ? y : x;
    }

    /** The allele that doesn't show (the same as {@link #shown} when both copies agree). */
    public int hidden(Trait t) {
        int i = t.ordinal(), x = t.clamp(a[i]), y = t.clamp(b[i]);
        return shown(t) == x ? y : x;
    }

    public boolean pure(Trait t) {
        return a[t.ordinal()] == b[t.ordinal()];
    }

    public FaeSpecies species() {
        return FaeSpecies.byIndex(shown(Trait.SPECIES));
    }

    public int lifespanCycles() {
        return Trait.LIFESPAN_CYCLES[shown(Trait.LIFESPAN)];
    }

    public double glamour() {
        return Trait.GLAMOUR_FACTOR[shown(Trait.GLAMOUR)];
    }

    /** Sprites a Sovereign leaves at its end. */
    public int brood() {
        return shown(Trait.BROOD) + 1;
    }

    public int haunt() {
        return shown(Trait.HAUNT);
    }

    public int hours() {
        return shown(Trait.HOURS);
    }

    public int weather() {
        return shown(Trait.WEATHER);
    }

    public int reach() {
        return Trait.REACH_BLOCKS[shown(Trait.REACH)];
    }

    public int boon() {
        return shown(Trait.BOON);
    }

    public int fancy() {
        return shown(Trait.FANCY);
    }

    // ---- NBT
    public void write(NBTTagCompound parent) {
        NBTTagCompound g = new NBTTagCompound();
        g.setIntArray("A", a);
        g.setIntArray("B", b);
        parent.setTag(TAG, g);
    }

    public NBTTagCompound toNBT() {
        NBTTagCompound t = new NBTTagCompound();
        write(t);
        return t;
    }

    /** The genome under {@link #TAG} in {@code parent}, or null. Short arrays (older saves) fill from the species. */
    public static FaeGenome read(NBTTagCompound parent) {
        if (parent == null || !parent.hasKey(TAG)) return null;
        NBTTagCompound g = parent.getCompoundTag(TAG);
        int[] a = g.getIntArray("A"), b = g.getIntArray("B");
        if (a.length == 0 || b.length == 0) return null;
        return new FaeGenome(fill(a), fill(b));
    }

    static int[] fill(int[] in) {
        if (in.length >= Trait.COUNT) return in.length == Trait.COUNT ? in : java.util.Arrays.copyOf(in, Trait.COUNT);
        int[] out = FaeSpecies.byIndex(in[0]).defaults.clone();
        System.arraycopy(in, 0, out, 0, in.length);
        return out;
    }

    // ---- breeding
    /**
     * A young fae of {@code sovereign} (the mother's genome) and {@code mate} (the Sprite it was crowned with): one
     * copy of each trait from each, and a chance for each parent's copy to mutate into a species their species make
     * under the conditions at {@code place}. {@code mutated} (may be null) gets the species a mutation made, if any.
     */
    public static FaeGenome cross(FaeGenome sovereign, FaeGenome mate, Random r, FaeMutations.Place place,
        int[] mutated) {
        int[] ca = inherit(sovereign, r), cb = inherit(mate, r);
        FaeMutations.Mutation m = FaeMutations.roll(sovereign, mate, r, place);
        if (m != null) {
            ca = m.result.defaults.clone();
            if (mutated != null) mutated[0] = m.result.index;
        }
        FaeMutations.Mutation m2 = FaeMutations.roll(mate, sovereign, r, place);
        if (m2 != null) {
            cb = m2.result.defaults.clone();
            if (mutated != null && mutated[0] < 0) mutated[0] = m2.result.index;
        }
        return new FaeGenome(ca, cb);
    }

    static int[] inherit(FaeGenome g, Random r) {
        int[] out = new int[Trait.COUNT];
        for (int i = 0; i < Trait.COUNT; i++) out[i] = r.nextBoolean() ? g.a[i] : g.b[i];
        return out;
    }

    // ---- reading (the Fairy Lens, tooltips)
    /** One line per trait: the allele that shows, and the hidden one in grey when they differ. */
    public List<String> describe() {
        List<String> out = new ArrayList<>();
        for (Trait t : Trait.ALL) out.add(line(t));
        return out;
    }

    public String line(Trait t) {
        int s = shown(t), h = hidden(t);
        String v = EnumChatFormatting.WHITE + t.alleleName(s);
        if (h != s) v += EnumChatFormatting.DARK_GRAY + " / " + t.alleleName(h);
        return EnumChatFormatting.GRAY + t.localName() + ": " + v;
    }

    /** "Sylvan / Petal" or "Sylvan": the species copies, for a one-line summary. */
    public String speciesPair() {
        int s = shown(Trait.SPECIES), h = hidden(Trait.SPECIES);
        String n = FaeSpecies.byIndex(s)
            .localName();
        return h == s ? n
            : n + " / "
                + FaeSpecies.byIndex(h)
                    .localName();
    }

    /** A plain one-line summary (no colours): species pair, life, glamour, brood, haunt, hours. */
    public String summary() {
        return StatCollector.translateToLocalFormatted(
            "valiermagic.fairy.summary",
            speciesPair(),
            Trait.LIFESPAN.alleleName(shown(Trait.LIFESPAN)),
            Trait.GLAMOUR.alleleName(shown(Trait.GLAMOUR)),
            brood(),
            Trait.HAUNT.alleleName(haunt()),
            Trait.HOURS.alleleName(hours()));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof FaeGenome g && java.util.Arrays.equals(a, g.a) && java.util.Arrays.equals(b, g.b);
    }

    @Override
    public int hashCode() {
        return java.util.Arrays.hashCode(a) * 31 + java.util.Arrays.hashCode(b);
    }
}
