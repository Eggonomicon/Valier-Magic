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
