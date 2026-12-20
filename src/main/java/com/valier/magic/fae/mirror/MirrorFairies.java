package com.valier.magic.fae.mirror;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.EnumBeeType;
import forestry.api.apiculture.IAlleleBeeSpecies;
import forestry.api.apiculture.IBee;
import forestry.api.genetics.AlleleManager;
import forestry.api.genetics.IAllele;
import forestry.api.genetics.IMutation;

/**
 * The mirror: one fairy for every bee species the pack registers (Forestry, Extra Bees, MagicBees, GregTech and any
 * other), found once after every mod has loaded. A mirrored fairy is the bee itself under another name: its item
 * carries the bee's own NBT (genome, mate, health, analysis), so its genes, mutations, products, flowers and climate
 * are the bee mods' own, and a pack update's new bees get fairies with no change here. Nothing is saved by index, so
 * the list may change between versions.
 * <p>
 * Castes: a Sprite is a drone, an Heir a princess, a Sovereign a mated queen.
 */
public final class MirrorFairies {

    private MirrorFairies() {}

    public static final int SPRITE = 0, HEIR = 1, SOVEREIGN = 2;
    public static final String[] CASTES = { "sprite", "heir", "sovereign" };

    public static ItemMirrorFairy item;

    private static List<IAlleleBeeSpecies> species = Collections.emptyList();
    private static final Map<String, Integer> INDEX = new HashMap<>();
    private static Set<String> roots = Collections.emptySet();
    private static boolean collected;

    /** After every mod's post-init (FMLLoadCompleteEvent): the species list, sorted by UID, and the root species. */
    public static void collect() {
        collected = true;
        Set<String> skip = new HashSet<>(Arrays.asList(MirrorConfig.blacklist));
        List<IAlleleBeeSpecies> out = new ArrayList<>();
        for (IAllele a : AlleleManager.alleleRegistry.getRegisteredAlleles()
            .values()) {
            if (!(a instanceof IAlleleBeeSpecies)) continue;
            if (skip.contains(a.getUID())) continue;
            if (!out.contains(a)) out.add((IAlleleBeeSpecies) a);
        }
        out.sort(
            (x, y) -> x.getUID()
                .compareTo(y.getUID()));
        species = Collections.unmodifiableList(out);
        INDEX.clear();
        for (int i = 0; i < out.size(); i++) INDEX.put(
            out.get(i)
                .getUID(),
            i);
        // Roots: species no mutation makes (they come from hives, loot or villagers in the bee mods).
        Set<String> made = new HashSet<>();
        for (IMutation m : BeeManager.beeRoot.getMutations(false)) {
            IAllele[] t = m.getTemplate();
            if (t != null && t.length > 0 && t[0] != null) made.add(t[0].getUID());
        }
        Set<String> r = new HashSet<>();
        for (IAlleleBeeSpecies s : out) if (!made.contains(s.getUID())) r.add(s.getUID());
        roots = Collections.unmodifiableSet(r);
    }

    public static List<IAlleleBeeSpecies> species() {
        if (!collected) collect();
        return species;
    }

    public static int indexOf(IAlleleBeeSpecies s) {
        if (!collected) collect();
        Integer i = s == null ? null : INDEX.get(s.getUID());
        return i == null ? -1 : i;
    }

    public static boolean isRoot(IAlleleBeeSpecies s) {
        if (!collected) collect();
        return s != null && roots.contains(s.getUID());
    }

    public static Set<String> rootUids() {
        if (!collected) collect();
        return roots;
    }

    // ---- items
    public static boolean isMirror(ItemStack s) {
        return s != null && item != null && s.getItem() == item;
    }

    public static boolean isBee(ItemStack s) {
        return s != null && BeeManager.beeRoot != null && BeeManager.beeRoot.isMember(s);
    }

    static EnumBeeType typeOf(int caste) {
        return caste == SOVEREIGN ? EnumBeeType.QUEEN : caste == HEIR ? EnumBeeType.PRINCESS : EnumBeeType.DRONE;
    }

    static int casteOf(EnumBeeType t) {
        return t == EnumBeeType.QUEEN ? SOVEREIGN : t == EnumBeeType.PRINCESS ? HEIR : SPRITE;
    }

    /** The bee a mirrored fairy is (a new stack; null for anything else). */
    public static ItemStack toBee(ItemStack fairy) {
        if (!isMirror(fairy) || !fairy.hasTagCompound()) return null;
        IBee b = BeeManager.beeRoot.getMember(fairy.getTagCompound());
        if (b == null) return null;
        ItemStack s = BeeManager.beeRoot.getMemberStack(b, typeOf(fairy.getItemDamage()).ordinal());
        if (s == null) return null;
        s.stackSize = fairy.stackSize;
        // Keep every tag the bee mods wrote (health, mate, analysis, generation), not only what getMember read.
        s.setTagCompound(
            (NBTTagCompound) fairy.getTagCompound()
                .copy());
        return s;
    }

    /** The fairy a bee becomes (a new stack; larvae and non-bees give null). */
    public static ItemStack fromBee(ItemStack bee) {
        if (bee == null) return null;
        if (isMirror(bee)) return bee;
        if (!isBee(bee) || !bee.hasTagCompound()) return null;
        EnumBeeType t = BeeManager.beeRoot.getType(bee);
        if (t == null || t == EnumBeeType.LARVAE || t == EnumBeeType.NONE) return null;
        ItemStack s = new ItemStack(item, bee.stackSize, casteOf(t));
        s.setTagCompound(
            (NBTTagCompound) bee.getTagCompound()
                .copy());
        return s;
    }

    /** A pure-bred fairy of {@code sp} (its default template), as found wild or listed in NEI. */
    public static ItemStack pure(IAlleleBeeSpecies sp, int caste) {
        IAllele[] t = BeeManager.beeRoot.getTemplate(sp.getUID());
        if (t == null) return null;
        IBee b = BeeManager.beeRoot.templateAsIndividual(t);
        if (caste == SOVEREIGN) b.mate(BeeManager.beeRoot.templateAsIndividual(t));
        NBTTagCompound n = new NBTTagCompound();
        b.writeToNBT(n);
        ItemStack s = new ItemStack(item, 1, caste);
        s.setTagCompound(n);
        return s;
    }

    private static final Map<String, Integer> LOOK = new HashMap<>();

    /**
     * Which of the fairies' own looks a mirrored species flies with round a Bower: the one whose glow is nearest the
     * bee's own colour (so a copper bee's fairy is warm, an ender bee's dark violet), worked out once per species.
     */
    public static int lookIndex(IAlleleBeeSpecies sp) {
        if (sp == null) return 0;
        Integer i = LOOK.get(sp.getUID());
        if (i != null) return i;
        int c = sp.getIconColour(0), best = 0;
        long bestD = Long.MAX_VALUE;
        for (com.valier.magic.fae.genetics.FaeSpecies f : com.valier.magic.fae.genetics.FaeSpecies.all()) {
            int g = f.glowColor;
            long dr = ((c >> 16) & 255) - ((g >> 16) & 255), dg = ((c >> 8) & 255) - ((g >> 8) & 255),
                db = (c & 255) - (g & 255);
            long d = 3 * dr * dr + 4 * dg * dg + 2 * db * db;
            if (d < bestD) {
                bestD = d;
                best = f.index;
            }
        }
        LOOK.put(sp.getUID(), best);
        return best;
    }

    /** The bee behind a mirrored fairy, or null. */
    public static IBee bee(ItemStack fairy) {
        return isMirror(fairy) && fairy.hasTagCompound() ? BeeManager.beeRoot.getMember(fairy.getTagCompound()) : null;
    }
}
