package com.valier.magic.confluence.delving;

import net.minecraft.util.StatCollector;

/** The Delving Wand's shapes, in the order sneak + mouse wheel steps through them. */
public enum DelvingShape {

    /** The block you break and nothing else. */
    SINGLE("single"),
    /** Connected blocks of the same kind, diagonals included. */
    VEIN("vein"),
    /** One wide, straight into the face you hit. */
    LINE("line"),
    /** One wide and two high, into the face you hit. */
    SMALL_TUNNEL("small_tunnel"),
    /** Three by three, into the face you hit. */
    LARGE_TUNNEL("large_tunnel"),
    /** The small tunnel and every ore vein touching its walls. */
    MINING_TUNNEL("mining_tunnel"),
    /** One wide and three high, a block up each step, the way you face. */
    STAIRS_UP("stairs_up"),
    /** One wide and three high, a block down each step, the way you face. */
    STAIRS_DOWN("stairs_down"),
    /** A square of the clicked layer round the block. */
    FLAT_LAYER("flat_layer");

    public final String id;

    DelvingShape(String id) {
        this.id = id;
    }

    public static DelvingShape byIndex(int i) {
        DelvingShape[] v = values();
        return v[Math.floorMod(i, v.length)];
    }

    public static DelvingShape byId(String id) {
        for (DelvingShape s : values()) if (s.id.equals(id)) return s;
        return null;
    }

    public String displayName() {
        return StatCollector.translateToLocal("valiermagic.delving.shape." + id);
    }
}
