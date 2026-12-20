package com.valier.magic.fae.bower;

import net.minecraft.item.ItemStack;

import com.valier.magic.fae.mirror.MirrorConfig;
import com.valier.magic.fae.mirror.MirrorFairies;
import com.valier.magic.fae.mirror.MirrorLogic;
import com.valier.magic.fae.mirror.MirrorState;

/**
 * A Bower holding a mirrored fairy, on the Bower's clock: an Heir and a Sprite are paired at once; a Sovereign works
 * one Forestry cycle ({@link MirrorConfig#cycleTicks}) each booking, catching up on missed cycles when its chunk comes
 * back (at most {@link MirrorConfig#catchUpCycles}, stopping at the first that cannot work). Nothing ticks; an empty
 * or stopped Bower sleeps until its inventory changes or its next cycle. The bee's error is shown on the Bower's own
 * lamps ({@link #bits}) and, word for word, in WAILA.
 */
final class MirrorRun {

    private MirrorRun() {}

    static boolean sovereign(ItemStack s) {
        return MirrorFairies.isMirror(s) && s.getItemDamage() == MirrorFairies.SOVEREIGN;
    }

    static long onClock(TileFaeBower b, long now) {
        MirrorState st = b.mirrorState();
        int cyc = Math.max(1, MirrorConfig.cycleTicks);
        boolean changed = false;
        if (!sovereign(b.inv[TileFaeBower.QUEEN])) {
            changed = MirrorLogic.cycle(b); // an Heir: paired now if a Sprite waits
            finish(b, st, changed);
            if (sovereign(b.inv[TileFaeBower.QUEEN])) {
                b.lastCycle = now;
                return now + cyc;
            }
            return 0;
        }
        if (b.lastCycle <= 0 || b.lastCycle > now) b.lastCycle = now;
        long due = b.lastCycle + cyc;
        if (now < due) return due;
        long missed = (now - b.lastCycle) / cyc;
        b.lastCycle += missed * cyc;
        int n = (int) Math.min(missed, 1L + Math.max(0, MirrorConfig.catchUpCycles));
        for (int i = 0; i < n; i++) {
            if (!sovereign(b.inv[TileFaeBower.QUEEN])) break;
            changed |= MirrorLogic.cycle(b);
            if (!st.error.isEmpty()) break;
        }
        finish(b, st, changed);
        if (sovereign(b.inv[TileFaeBower.QUEEN])) return b.lastCycle + cyc;
        return 0;
    }

    private static void finish(TileFaeBower b, MirrorState st, boolean changed) {
        boolean sov = sovereign(b.inv[TileFaeBower.QUEEN]);
        int bits = !sov && !MirrorFairies.isMirror(b.inv[TileFaeBower.QUEEN]) ? TileFaeBower.EMPTY
            : !sov ? TileFaeBower.EMPTY : bits(st.error);
        b.mirrorWorking = sov && st.error.isEmpty();
        b.setStatus(bits);
        if (changed) b.mirrorChanged();
    }

    /** A bee error, as the Bower's lamp it lights (its exact words are in WAILA and the tooltip). */
    static int bits(String err) {
        if (err == null || err.isEmpty()) return 0;
        String e = err.toLowerCase();
        if (e.contains("flower")) return TileFaeBower.FANCY;
        if (e.contains("space") || e.contains("full")) return TileFaeBower.SPACE;
        if (e.contains("rain") || e.contains("weather")) return TileFaeBower.WEATHER;
        if (e.contains("night") || e.contains("day") || e.contains("dark") || e.contains("sky") || e.contains("light"))
            return TileFaeBower.HOURS;
        return TileFaeBower.HAUNT; // climate, biome, block below, dimension and the rest
    }
}
