package com.valier.magic.socket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The registry of set bonuses (preInit or init). */
public final class SocketSets {

    private SocketSets() {}

    private static final List<SocketSet> SETS = new ArrayList<>();

    public static SocketSet register(SocketSet s) {
        for (SocketSet o : SETS)
            if (o.id.equals(s.id)) throw new IllegalArgumentException("set " + s.id + " registered twice");
        SETS.add(s);
        return s;
    }

    public static List<SocketSet> all() {
        return Collections.unmodifiableList(SETS);
    }

    public static SocketSet get(String id) {
        for (SocketSet s : SETS) if (s.id.equals(id)) return s;
        return null;
    }
}
