package com.valier.magic.perf;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.valier.magic.ValierMagic;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * How much server time Valier Magic takes, by part ("Retro-gen", "Embers machines", ...), the way Valier Tweaks'
 * {@code /valier cost} does it: two clock reads around each piece of work, summed per tick into a one-minute ring.
 * {@code /vmagic cost} shows the last 10 seconds, the last minute and the worst tick. When Valier Tweaks is loaded and
 * its
 * {@code ValierCost.Part} has a {@code MAGIC} entry, the same time is also added there (soft, by reflection), so
 * {@code /valier cost} shows Valier Magic beside pipes, grid and barrels.
 */
public final class Cost {

    private Cost() {}

    static final int MINUTE = 1200, SHORT = 200;

    private static final class Part {

        final String name;
        long now;
        final long[] ring = new long[MINUTE];

        Part(String name) {
            this.name = name;
        }
    }

    private static final Map<String, Part> PARTS = new LinkedHashMap<>();
    private static int at;
    private static long ticks;
    public static final Ticker TICKER = new Ticker();

    // Valier Tweaks soft hook
    private static boolean vtTried;
    private static Method vtAdd;
    private static Object vtPart;

    public static long start() {
        return System.nanoTime();
    }

    /** Work for {@code part} that began at {@code t0} is done. Server thread only. */
    public static void add(String part, long t0) {
        long d = System.nanoTime() - t0;
        Part p = PARTS.get(part);
        if (p == null) {
            p = new Part(part);
            PARTS.put(part, p);
        }
        p.now += d;
        if (!vtTried) hookValierTweaks();
        if (vtAdd != null) {
            try {
                vtAdd.invoke(null, vtPart, t0);
            } catch (Throwable t) {
                vtAdd = null;
            }
        }
    }

    private static void hookValierTweaks() {
        vtTried = true;
        if (!Loader.isModLoaded("valiertweaks")) return;
        try {
            Class<?> cost = Class.forName("com.valier.tweaks.ValierCost");
            Class<?> partEnum = Class.forName("com.valier.tweaks.ValierCost$Part");
            for (Object c : partEnum.getEnumConstants()) if ("MAGIC".equals(((Enum<?>) c).name())) vtPart = c;
            if (vtPart != null) {
                vtAdd = cost.getMethod("add", partEnum, long.class);
                ValierMagic.LOG.info("Valier Magic reports its time to /valier cost");
            } else ValierMagic.LOG
                .info("Valier Tweaks' /valier cost has no MAGIC part yet; Valier Magic's time is in /vmagic cost");
        } catch (Throwable t) {
            vtAdd = null;
        }
    }

    /** True when the time also goes to Valier Tweaks' /valier cost. */
    public static boolean reportsToValierTweaks() {
        if (!vtTried) hookValierTweaks();
        return vtAdd != null;
    }

    static void roll() {
        at = (at + 1) % MINUTE;
        for (Part p : PARTS.values()) {
            p.ring[at] = p.now;
            p.now = 0;
        }
        ticks++;
    }

    /** {last 10 s average, last minute average, worst tick of the minute} in ms, for a part. */
    public static double[] stats(String part) {
        Part p = PARTS.get(part);
        if (p == null) return new double[3];
        int n = (int) Math.min(ticks, MINUTE), s = Math.min(n, SHORT);
        long sum = 0, sumShort = 0, worst = 0;
        for (int i = 0; i < n; i++) {
            long v = p.ring[(at - i + MINUTE) % MINUTE];
            sum += v;
            if (i < s) sumShort += v;
            if (v > worst) worst = v;
        }
        return new double[] { s == 0 ? 0 : sumShort / 1e6 / s, n == 0 ? 0 : sum / 1e6 / n, worst / 1e6 };
    }

    public static List<String> describe() {
        List<String> out = new ArrayList<>();
        out.add(
            "Valier Magic server time per tick (last 10 s / last minute / worst tick)"
                + (reportsToValierTweaks() ? ", also in /valier cost" : ""));
        if (PARTS.isEmpty()) out.add(" nothing has run yet");
        for (Part p : PARTS.values()) {
            double[] s = stats(p.name);
            out.add(String.format(" %s: %.3f / %.3f / %.3f ms", p.name, s[0], s[1], s[2]));
        }
        return out;
    }

    /** Public for FML's event bus. */
    public static final class Ticker {

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onTick(TickEvent.ServerTickEvent e) {
            if (e.phase == TickEvent.Phase.START) roll();
        }
    }
}
