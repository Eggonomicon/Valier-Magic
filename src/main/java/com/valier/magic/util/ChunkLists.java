package com.valier.magic.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** Get-or-create for the per-chunk lists of the position indices (fastutil maps, no key boxing). */
public final class ChunkLists {

    private ChunkLists() {}

    /** The list at {@code key}, made (with {@code capacity}) when there is none yet. */
    public static <T> List<T> at(HashMap<Long, List<T>> m, long key, int capacity) {
        List<T> l = m.get(key);
        if (l == null) m.put(key, l = new ArrayList<>(capacity));
        return l;
    }
}
