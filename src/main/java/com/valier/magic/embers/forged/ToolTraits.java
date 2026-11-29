package com.valier.magic.embers.forged;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.StatCollector;

import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * The registry of forged-tool traits, a public API for both schools (Sorcery registers its starlit and attuned traits
 * here). A trait is a {@link SocketEffect}, so a trait and a socketable share one code path: forged tools call their
 * traits' hooks (breakSpeed, harvest, attack, use, tick, tooltip) from the same Forge events the socket framework
 * uses, with the trait's power, and only while the tool isn't broken.
 * <ul>
 * <li><b>Ids</b> are school-prefixed: {@code embers.kindling}, {@code sorcery.starlit}, {@code embers.radiant}. An id
 * that isn't registered but is a socket type (an etched rune, {@code embers.rune_haste}) uses that type's effect.</li>
 * <li><b>Level</b> (stored on a part as {@code {Id, Level}}): a trait of level L is as strong as a grade-I socketable
 * of tier L - 1 in the same tool, so power = 1.6^(L - 1) x (1 + 0.1 x host tier) ({@link #power}). An etched rune of
 * tier T is level T + 1.</li>
 * <li><b>Defaults:</b> Embers registers kindling and radiant, and a fallback starlit for Starmetal parts that
 * {@link #register} by Sorcery replaces (Sorcery may register before or after Embers).</li>
 * <li><b>Names:</b> lang {@code valiermagic.tool_trait.<id>}, else the socket type's name, else the id.</li>
 * </ul>
 */
public final class ToolTraits {

    private ToolTraits() {}

    private static final Map<String, SocketEffect> EFFECTS = new LinkedHashMap<>();
    private static final Set<String> FALLBACKS = new HashSet<>();

    /**
     * Registers a trait's effect. A fallback Embers registered under the same id is replaced; registering an id twice
     * otherwise is an error.
     */
    public static synchronized void register(String id, SocketEffect effect) {
        if (id == null || id.indexOf('.') < 0)
            throw new IllegalArgumentException("tool trait id needs a school: " + id);
        if (EFFECTS.containsKey(id) && !FALLBACKS.remove(id))
            throw new IllegalArgumentException("tool trait " + id + " registered twice");
        EFFECTS.put(id, effect);
    }

    /** Registers an effect only if nothing is registered under the id yet; a later {@link #register} replaces it. */
    static synchronized void registerFallback(String id, SocketEffect effect) {
        if (EFFECTS.containsKey(id)) return;
        EFFECTS.put(id, effect);
        FALLBACKS.add(id);
    }

    /** Whether the id's effect is still Embers' fallback (not replaced by its own school). */
    public static synchronized boolean isFallback(String id) {
        return FALLBACKS.contains(id);
    }

    /** The trait's effect: registered, else a socket type's (etched runes), else null. */
    public static SocketEffect effect(String id) {
        SocketEffect e = EFFECTS.get(id);
        if (e != null) return e;
        SocketType t = SocketTypes.get(id);
        return t == null ? null : t.effect;
    }

    public static Set<String> ids() {
        return Collections.unmodifiableSet(EFFECTS.keySet());
    }

    /** Power of a trait of {@code level} in a tool of {@code hostTier}: a grade-I socketable of tier level - 1. */
    public static double power(int level, int hostTier) {
        return SocketPower.tierBase(Math.max(0, level - 1)) * SocketPower.hostMult(hostTier);
    }

    /** The trait's display name. */
    public static String name(String id) {
        String key = "valiermagic.tool_trait." + id;
        if (StatCollector.canTranslate(key)) return StatCollector.translateToLocal(key);
        SocketType t = SocketTypes.get(id);
        return t != null ? StatCollector.translateToLocal(t.nameKey) : id;
    }

    /**
     * Traits a part can hold beyond its material's: a binding two (it adds a trait slot), any other part one (an ember
     * core, {@link ToolParts#CORE}, too: its one slot runs at full strength).
     */
    public static int maxTraits(int kind) {
        return kind == ToolParts.BINDING ? 2 : 1;
    }

    /** The level of a stored trait on a part, or 0. */
    public static int level(ItemStack part, String id) {
        NBTTagList l = ToolParts.traits(part);
        for (int i = 0; i < l.tagCount(); i++) if (id.equals(
            l.getCompoundTagAt(i)
                .getString(ToolParts.ID)))
            return l.getCompoundTagAt(i)
                .getInteger(ToolParts.LEVEL);
        return 0;
    }

    /**
     * The part with a trait added (or raised, if it has a lower level of it), as a new one-item stack of our part item
     * (a GT rod or ring becomes one); null if it isn't a part, it already holds the trait at this level or higher, or
     * it has no room ({@link #maxTraits}). The given stack is not changed.
     */
    public static ItemStack with(ItemStack part, String id, int level) {
        ItemStack p = ToolParts.asPart(part);
        if (p == null || id == null || level < 1) return null;
        int kind = ToolParts.kind(p);
        NBTTagCompound t = p.getTagCompound();
        NBTTagList old = t.getTagList(ToolParts.TRAITS, 10);
        NBTTagList list = new NBTTagList();
        boolean found = false;
        for (int i = 0; i < old.tagCount(); i++) {
            NBTTagCompound e = (NBTTagCompound) old.getCompoundTagAt(i)
                .copy();
            if (id.equals(e.getString(ToolParts.ID))) {
                if (e.getInteger(ToolParts.LEVEL) >= level) return null;
                e.setInteger(ToolParts.LEVEL, level);
                found = true;
            }
            list.appendTag(e);
        }
        if (!found) {
            if (old.tagCount() >= maxTraits(kind)) return null;
            NBTTagCompound e = new NBTTagCompound();
            e.setString(ToolParts.ID, id);
            e.setInteger(ToolParts.LEVEL, level);
            list.appendTag(e);
        }
        t.setTag(ToolParts.TRAITS, list);
        return p;
    }

    /** Adds a trait to one of our part items in place (see {@link #with}); false if it didn't fit. */
    public static boolean add(ItemStack part, String id, int level) {
        if (!ToolParts.isPartItem(part) && !ToolParts.isCoreItem(part)) return false;
        ItemStack p = with(part, id, level);
        if (p == null) return false;
        part.setTagCompound(p.getTagCompound());
        return true;
    }
}
