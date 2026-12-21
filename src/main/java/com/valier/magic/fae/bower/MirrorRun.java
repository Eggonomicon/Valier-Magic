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
        if (com.valier.magic.fae.mirror.MirrorLogic.NO_FUEL.equals(err)) return TileFaeBower.NOFUEL;
        String e = err.toLowerCase();
        if (e.contains("flower")) return TileFaeBower.FANCY;
        if (e.contains("space") || e.contains("full")) return TileFaeBower.SPACE;
        if (e.contains("rain") || e.contains("weather")) return TileFaeBower.WEATHER;
        if (e.contains("night") || e.contains("day") || e.contains("dark") || e.contains("sky") || e.contains("light"))
            return TileFaeBower.HOURS;
        return TileFaeBower.HAUNT; // climate, biome, block below, dimension and the rest
    }

    // ---- the target button for bee fairies (1.9)
    /** The bee pair in the Bower: the Heir's or Sovereign's genome and its mate's (null when not yet known). */
    static forestry.api.apiculture.IBeeGenome[] pair(TileFaeBower b) {
        forestry.api.apiculture.IBee q = MirrorFairies.bee(b.inv[TileFaeBower.QUEEN]);
        if (q == null) return null;
        forestry.api.apiculture.IBeeGenome g = q.getGenome(), m = q.getMate();
        if (m == null) {
            ItemStack s = b.inv[TileFaeBower.MATE];
            forestry.api.apiculture.IBee d = MirrorFairies.isMirror(s) && s.getItemDamage() == MirrorFairies.SPRITE
                ? MirrorFairies.bee(s)
                : null;
            m = d == null ? null : d.getGenome();
        }
        return new forestry.api.apiculture.IBeeGenome[] { g, m };
    }

    static java.util.List<com.valier.magic.fae.mirror.MirrorBreed.Target> targets(TileFaeBower b) {
        forestry.api.apiculture.IBeeGenome[] p = pair(b);
        if (p == null) return java.util.Collections.emptyList();
        return com.valier.magic.fae.mirror.MirrorBreed
            .targets(p[0].getPrimary(), p[1] == null ? null : p[1].getPrimary());
    }

    static String stepTarget(TileFaeBower b, int dir) {
        java.util.List<com.valier.magic.fae.mirror.MirrorBreed.Target> ts = targets(b);
        if (ts.isEmpty()) return b.target;
        int i = Math.floorMod(com.valier.magic.fae.mirror.MirrorBreed.index(ts, b.target) + dir, ts.size());
        return ts.get(i)
            .key();
    }

    static int targetIndex(TileFaeBower b) {
        return com.valier.magic.fae.mirror.MirrorBreed.index(targets(b), b.target);
    }

    static boolean targetMet(TileFaeBower b) {
        forestry.api.apiculture.IBeeGenome[] p = pair(b);
        if (p == null) return false;
        com.valier.magic.fae.mirror.MirrorBreed.Target t = com.valier.magic.fae.mirror.MirrorBreed.pick(
            com.valier.magic.fae.mirror.MirrorBreed.targets(p[0].getPrimary(), p[1] == null ? null : p[1].getPrimary()),
            b.target);
        return com.valier.magic.fae.mirror.MirrorBreed
            .met(t, com.valier.magic.fae.mirror.MirrorLogic.housingOf(b), p[0], p[1], b.powered());
    }

    static java.util.List<ItemStack> targetIcons(TileFaeBower b) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        for (com.valier.magic.fae.mirror.MirrorBreed.Target t : targets(b))
            out.add(MirrorFairies.pure(t.species, MirrorFairies.SPRITE));
        return out;
    }

    static java.util.List<String> targetLines(TileFaeBower b, int i) {
        java.util.List<String> out = new java.util.ArrayList<>();
        java.util.List<com.valier.magic.fae.mirror.MirrorBreed.Target> ts = targets(b);
        if (ts.isEmpty()) return out;
        com.valier.magic.fae.mirror.MirrorBreed.Target t = ts.get(Math.floorMod(i, ts.size()));
        out.add(
            net.minecraft.util.StatCollector.translateToLocalFormatted(
                t.mutation == null ? "valiermagic.fairy.target.keep" : "valiermagic.fairy.target.breed",
                t.species.getName()));
        if (t.mutation != null) {
            com.valier.magic.fae.genetics.Catalyst c = b.powered()
                ? com.valier.magic.fae.mirror.MirrorBreed.catalyst(t.mutation)
                : null;
            if (c != null) out.add(
                net.minecraft.util.StatCollector
                    .translateToLocalFormatted("valiermagic.fairy.target.under", c.displayName()));
            else out.add(
                net.minecraft.util.StatCollector.translateToLocal(
                    b.powered() ? "valiermagic.fairy.target.bee_powered" : "valiermagic.fairy.target.bee"));
            for (String sc : t.mutation.getSpecialConditions()) out.add("\u00a77" + sc);
        }
        return out;
    }
}
