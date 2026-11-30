package com.valier.magic.sorcery.confluence.sky;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.DerivedWorldInfo;
import net.minecraft.world.storage.WorldInfo;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.ValierMagic;
import com.valier.magic.sorcery.confluence.ConfluenceConfig;
import com.valier.magic.worldgen.WorldUtil;

/**
 * The weather and time rites' server rules (the user's decision): Weathercall sets a whole dimension's weather and
 * Dawncall or Duskcall moves its time, so each has a cooldown per dimension (20 and 30 minutes by default, in game
 * ticks of the Overworld) and an op switch ({@code /vmagic rites weather|time on|off|default}) that overrides the
 * config
 * until an op sets it back. Both are saved with the world ({@code data/valiermagic_skyrites.dat}).
 * <p>
 * Dimensions that share the Overworld's weather and time (vanilla's derived world info: most mod dimensions without a
 * sky of their own) share the Overworld's cooldown too, since changing one changes the other.
 */
public final class SkyRites extends WorldSavedData {

    public static final String NAME = "valiermagic_skyrites";
    public static final int CLEAR = 0, RAIN = 1, THUNDER = 2;

    /** -1: follow the config; 0: off; 1: on. */
    int weatherOverride = -1, timeOverride = -1;
    final Map<Integer, Long> weatherReady = new HashMap<>(), timeReady = new HashMap<>();

    public SkyRites(String name) {
        super(name);
    }

    public static SkyRites get() {
        WorldServer ow = DimensionManager.getWorld(0);
        if (ow == null) return null;
        SkyRites d = (SkyRites) ow.mapStorage.loadData(SkyRites.class, NAME);
        if (d == null) {
            d = new SkyRites(NAME);
            ow.mapStorage.setData(NAME, d);
        }
        return d;
    }

    private static long now() {
        WorldServer ow = DimensionManager.getWorld(0);
        return ow == null ? 0 : ow.getTotalWorldTime();
    }

    // ------------------------------------------------------------------ switches

    public static boolean weatherOn() {
        SkyRites d = get();
        return d == null || d.weatherOverride < 0 ? ConfluenceConfig.weatherRites : d.weatherOverride == 1;
    }

    public static boolean timeOn() {
        SkyRites d = get();
        return d == null || d.timeOverride < 0 ? ConfluenceConfig.timeRites : d.timeOverride == 1;
    }

    /** Which dimension's weather and time a world really changes: its own, or the Overworld's when it shares them. */
    public static int keyDim(World w) {
        return w.getWorldInfo() instanceof DerivedWorldInfo ? 0 : w.provider.dimensionId;
    }

    private static WorldInfo info(World w) {
        if (!(w.getWorldInfo() instanceof DerivedWorldInfo)) return w.getWorldInfo();
        WorldServer ow = DimensionManager.getWorld(0);
        return ow == null ? w.getWorldInfo() : ow.getWorldInfo();
    }

    /** No sky, no weather or time rite: the Nether, the End, a Personal Space without a sky. */
    private static String noSky(World w) {
        if (w.provider.hasNoSky) return "this dimension has no sky";
        if (WorldUtil.isPersonalSpace(w)) return "not in a Personal Space";
        return null;
    }

    // ------------------------------------------------------------------ weather

    /** Null when a Weathercall may run in this world now, else why not. */
    public static String weatherBlocked(World w) {
        if (!weatherOn()) return "weather rites are off on this server";
        String s = noSky(w);
        if (s != null) return s;
        SkyRites d = get();
        long left = d == null ? 0 : d.weatherReady.getOrDefault(keyDim(w), 0L) - now();
        if (left > 0) return "the weather here was called lately; again in " + minutes(left);
        return null;
    }

    /** Sets the weather for {@code ticks} and starts the dimension's cooldown. Check {@link #weatherBlocked} first. */
    public static void callWeather(World w, int kind, int ticks, String who) {
        WorldInfo i = info(w);
        switch (kind) {
            case RAIN -> {
                i.setRaining(true);
                i.setRainTime(ticks);
                i.setThundering(false);
                i.setThunderTime(ticks + 12000);
            }
            case THUNDER -> {
                i.setRaining(true);
                i.setRainTime(ticks);
                i.setThundering(true);
                i.setThunderTime(ticks);
            }
            default -> { // clear: rain and thunder only start again after the given time
                i.setRaining(false);
                i.setRainTime(ticks);
                i.setThundering(false);
                i.setThunderTime(ticks + 12000);
            }
        }
        SkyRites d = get();
        if (d != null) {
            d.weatherReady.put(keyDim(w), now() + ConfluenceConfig.weatherCooldownMin * 1200L);
            d.markDirty();
        }
        ValierMagic.LOG.info(
            "Valier Magic: Weathercall in dim {} ({}): {} for {} min, by {}",
            w.provider.dimensionId,
            keyDim(w) == w.provider.dimensionId ? "its own weather" : "shares the Overworld's",
            kind == RAIN ? "rain" : kind == THUNDER ? "thunder" : "clear",
            ticks / 1200,
            who);
    }

    // ------------------------------------------------------------------ time

    /** Self-tests only: lifts this dimension's time cooldown. */
    public static void clearTimeCooldownForTests(World w) {
        SkyRites d = get();
        if (d != null) d.timeReady.remove(keyDim(w));
    }

    /** Null when a Dawncall or Duskcall may run in this world now, else why not. */
    public static String timeBlocked(World w) {
        if (!timeOn()) return "time rites are off on this server";
        String s = noSky(w);
        if (s != null) return s;
        SkyRites d = get();
        long left = d == null ? 0 : d.timeReady.getOrDefault(keyDim(w), 0L) - now();
        if (left > 0) return "the time here was moved lately; again in " + minutes(left);
        return null;
    }

    /** The next dawn (time 0 of a day) or dusk (12000) after {@code t}; never earlier than {@code t}. */
    public static long next(long t, boolean dawn) {
        long day = t - Math.floorMod(t, 24000L), target = day + (dawn ? 0 : 12000);
        return target > t ? target : target + 24000;
    }

    /** Moves the time forward to the next dawn or dusk and starts the cooldown. Check {@link #timeBlocked} first. */
    public static long callTime(World w, boolean dawn, String who) {
        WorldInfo i = info(w);
        long t = i.getWorldTime(), to = next(t, dawn);
        i.setWorldTime(to);
        SkyRites d = get();
        if (d != null) {
            d.timeReady.put(keyDim(w), now() + ConfluenceConfig.timeCooldownMin * 1200L);
            d.markDirty();
        }
        ValierMagic.LOG.info(
            "Valier Magic: {} in dim {}: time {} -> {} (+{} ticks), by {}",
            dawn ? "Dawncall" : "Duskcall",
            w.provider.dimensionId,
            t,
            to,
            to - t,
            who);
        return to;
    }

    // ------------------------------------------------------------------ the op switch

    /** {@code /vmagic rites weather|time on|off|default|status}: the answer lines. */
    public static List<String> command(String[] args) {
        List<String> out = new ArrayList<>();
        SkyRites d = get();
        if (d == null) {
            out.add("No world loaded.");
            return out;
        }
        if (args.length >= 2 && ("weather".equals(args[0]) || "time".equals(args[0]))) {
            int v = switch (args[1]) {
                case "on" -> 1;
                case "off" -> 0;
                case "default" -> -1;
                default -> -2;
            };
            if (v == -2) {
                out.add("Usage: /vmagic rites weather|time on|off|default|status");
                return out;
            }
            if ("weather".equals(args[0])) d.weatherOverride = v;
            else d.timeOverride = v;
            d.markDirty();
        }
        out.add(
            "Weather rites: " + (weatherOn() ? "on" : "off")
                + (d.weatherOverride < 0 ? " (config)" : " (set by an op)")
                + ", cooldown "
                + ConfluenceConfig.weatherCooldownMin
                + " min per dimension");
        out.add(
            "Time rites: " + (timeOn() ? "on" : "off")
                + (d.timeOverride < 0 ? " (config)" : " (set by an op)")
                + ", cooldown "
                + ConfluenceConfig.timeCooldownMin
                + " min per dimension");
        long n = now();
        for (Map.Entry<Integer, Long> e : d.weatherReady.entrySet())
            if (e.getValue() > n) out.add(" dim " + e.getKey() + ": weather again in " + minutes(e.getValue() - n));
        for (Map.Entry<Integer, Long> e : d.timeReady.entrySet())
            if (e.getValue() > n) out.add(" dim " + e.getKey() + ": time again in " + minutes(e.getValue() - n));
        return out;
    }

    /** Self-tests: forget every cooldown (the switches stay). */
    public static void clearCooldowns() {
        SkyRites d = get();
        if (d == null) return;
        d.weatherReady.clear();
        d.timeReady.clear();
        d.markDirty();
    }

    static String minutes(long ticks) {
        long m = (ticks + 1199) / 1200;
        return m + " min";
    }

    // ------------------------------------------------------------------ saving

    @Override
    public void readFromNBT(NBTTagCompound t) {
        weatherOverride = t.hasKey("weather") ? t.getInteger("weather") : -1;
        timeOverride = t.hasKey("time") ? t.getInteger("time") : -1;
        read(t.getTagList("weatherReady", 10), weatherReady);
        read(t.getTagList("timeReady", 10), timeReady);
    }

    private static void read(NBTTagList l, Map<Integer, Long> m) {
        m.clear();
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound c = l.getCompoundTagAt(i);
            m.put(c.getInteger("dim"), c.getLong("at"));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        t.setInteger("weather", weatherOverride);
        t.setInteger("time", timeOverride);
        t.setTag("weatherReady", write(weatherReady));
        t.setTag("timeReady", write(timeReady));
    }

    private static NBTTagList write(Map<Integer, Long> m) {
        NBTTagList l = new NBTTagList();
        for (Map.Entry<Integer, Long> e : m.entrySet()) {
            NBTTagCompound c = new NBTTagCompound();
            c.setInteger("dim", e.getKey());
            c.setLong("at", e.getValue());
            l.appendTag(c);
        }
        return l;
    }
}
