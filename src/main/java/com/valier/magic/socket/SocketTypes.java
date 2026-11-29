package com.valier.magic.socket;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** The registry of socketable kinds, by id and by item. */
public final class SocketTypes {

    private SocketTypes() {}

    private static final Map<String, SocketType> BY_ID = new LinkedHashMap<>();
    private static final Map<Item, SocketType> BY_ITEM = new IdentityHashMap<>();

    public static SocketType register(SocketType t) {
        if (BY_ID.containsKey(t.id)) throw new IllegalArgumentException("socket type " + t.id + " registered twice");
        if (BY_ITEM.containsKey(t.item)) throw new IllegalArgumentException(t.item + " is already a socketable");
        BY_ID.put(t.id, t);
        BY_ITEM.put(t.item, t);
        return t;
    }

    public static SocketType get(String id) {
        return BY_ID.get(id);
    }

    /** The type of a socketable stack, or null if it isn't one. */
    public static SocketType of(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return null;
        if (stack.getItem() instanceof ISocketable s) return BY_ID.get(s.socketId(stack));
        return BY_ITEM.get(stack.getItem());
    }

    // ---- multi-constellation gems (the user's choice: each constellation at 70% with two, 60% with three)

    /** Item NBT key: the extra gem type ids a multi-constellation gem also carries (a list of strings). */
    public static final String EXTRA = "ValierMagic.Extra";
    /** The most constellations one gem carries (UXV's Constellation Forge Prime makes four). */
    public static final int MAX_CONSTELLATIONS = 4;

    /**
     * Each constellation's share of a gem's power when it carries {@code n}: all of it alone, {@code share2} (0.7) with
     * two, {@code share3} (0.6) with three, {@code share4} (0.5) with four.
     */
    public static double share(int n) {
        if (n <= 1) return 1.0;
        if (n == 2) return com.valier.magic.config.MagicConfig.socketShare2;
        if (n == 3) return com.valier.magic.config.MagicConfig.socketShare3;
        return com.valier.magic.config.MagicConfig.socketShare4;
    }

    /** The extra types a socketable also carries, in order (known gem types only, no repeats); empty for most. */
    public static java.util.List<SocketType> extras(ItemStack stack) {
        java.util.List<SocketType> out = new java.util.ArrayList<>();
        SocketType primary = of(stack);
        if (primary == null || !stack.hasTagCompound()
            || !stack.getTagCompound()
                .hasKey(EXTRA, 9))
            return out;
        net.minecraft.nbt.NBTTagList l = stack.getTagCompound()
            .getTagList(EXTRA, 8);
        for (int i = 0; i < l.tagCount() && out.size() < MAX_CONSTELLATIONS - 1; i++) {
            SocketType t = BY_ID.get(l.getStringTagAt(i));
            if (t != null && t != primary && t.kind == SocketKind.GEM && !out.contains(t)) out.add(t);
        }
        return out;
    }

    /** Every type a socketable carries: its own first, then the extras. */
    public static java.util.List<SocketType> typesOf(ItemStack stack) {
        java.util.List<SocketType> out = new java.util.ArrayList<>();
        SocketType primary = of(stack);
        if (primary == null) return out;
        out.add(primary);
        out.addAll(extras(stack));
        return out;
    }

    /**
     * A copy of this gem (one of it) also carrying {@code ids} (constellation forging); null unless it and every id are
     * gem types, none repeats, and the total stays within {@link #MAX_CONSTELLATIONS}.
     */
    public static ItemStack withExtras(ItemStack gem, String... ids) {
        SocketType primary = of(gem);
        if (primary == null || primary.kind != SocketKind.GEM || ids == null || ids.length == 0) return null;
        java.util.List<SocketType> all = typesOf(gem);
        for (String id : ids) {
            SocketType t = BY_ID.get(id);
            if (t == null || t.kind != SocketKind.GEM || all.contains(t)) return null;
            all.add(t);
        }
        if (all.size() > MAX_CONSTELLATIONS) return null;
        ItemStack out = gem.copy();
        out.stackSize = 1;
        if (!out.hasTagCompound()) out.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        net.minecraft.nbt.NBTTagList l = new net.minecraft.nbt.NBTTagList();
        for (int i = 1; i < all.size(); i++) l.appendTag(new net.minecraft.nbt.NBTTagString(all.get(i).id));
        out.getTagCompound()
            .setTag(EXTRA, l);
        return out;
    }

    public static Collection<SocketType> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    /** Counts per school, for {@code /vmagic sockets} and the self-tests. */
    public static Map<String, Integer> counts() {
        Map<String, Integer> m = new HashMap<>();
        for (SocketType t : BY_ID.values()) m.merge(t.school(), 1, Integer::sum);
        return m;
    }
}
