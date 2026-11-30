package com.valier.magic.sorcery.sky;

import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * How much starlight falls at a place, from 0 to about 1 (more in space). The parts, multiplied:
 * <ul>
 * <li>night: none by day, rising through dusk to full at night (the same curve as vanilla daylight, inverted);</li>
 * <li>moon: full moon 1.0, new moon 0.65;</li>
 * <li>weather: rain takes 60% off, a thunderstorm another 20%;</li>
 * <li>height: 0.3 low down, 1.0 from y 168 up;</li>
 * <li>spot: 0.35 to 1.0 from the sky spread ({@link SkyNoise}), so some places are better than others;</li>
 * <li>the dimension's factor ({@link SkyDims#factor}), and nothing at all without open sky above.</li>
 * </ul>
 * Works the same on both sides; clients use the sky seed sent by the server.
 */
public final class Starlight {

    private Starlight() {}

    /** 0 by day .. 1 at night, from the sun's angle. */
    public static double night(float celestialAngle) {
        double sun = MathHelper.cos(celestialAngle * (float) Math.PI * 2F) * 2.0 + 0.5;
        if (sun < 0) sun = 0;
        if (sun > 1) sun = 1;
        return 1.0 - sun;
    }

    public static double moon(int phase) {
        return 0.65 + 0.35 * (1 + Math.cos((phase & 7) * Math.PI / 4)) / 2;
    }

    public static double weather(float rain, float thunder) {
        double w = 1.0 - 0.6 * rain - 0.2 * thunder;
        return w < 0 ? 0 : w;
    }

    public static double height(int y) {
        double h = 0.4 + (y - 48) / 200.0;
        return h < 0.3 ? 0.3 : h > 1.0 ? 1.0 : h;
    }

    public static double spot(double spread) {
        return 0.35 + 0.65 * spread;
    }

    /** Per world: the last sky value and what it was worked out from (times, rain, thunder). */
    private static final java.util.Map<World, double[]> SKY = new java.util.WeakHashMap<>();

    /**
     * The sky part alone: night x moon x weather x dimension (0 where the dimension has no starlight). Worked out once
     * per world per tick (and again if the time or weather is changed within the tick), however many tables ask.
     */
    public static double sky(World world) {
        long time = world.getWorldTime(), total = world.getTotalWorldTime();
        float rain = world.getRainStrength(1F), thunder = world.getWeightedThunderStrength(1F);
        double[] c = SKY.get(world);
        if (c != null && c[0] == time && c[1] == total && c[2] == rain && c[3] == thunder) return c[4];
        double v = 0;
        if (SkyDims.isStarlit(world.provider)) {
            int phase = SkyDims.isRealm(world.provider) ? 0 : world.provider.getMoonPhase(time); // the realm: full
            v = night(world.getCelestialAngle(1F)) * moon(phase)
                * weather(rain, thunder)
                * SkyDims.factor(world.provider);
        }
        SKY.put(world, new double[] { time, total, rain, thunder, v });
        return v;
    }

    /**
     * A full night's starlight at the place without the night part (open sky, weather, dimension, height, spot), for an
     * Ember-charged lens gathering by day. 0 where the dimension has none or the sky is covered.
     */
    public static double dayAt(World world, long skySeed, int x, int y, int z) {
        if (!SkyDims.isStarlit(world.provider) || !world.canBlockSeeTheSky(x, y + 1, z)) return 0;
        return weather(world.getRainStrength(1F), world.getWeightedThunderStrength(1F)) * SkyDims.factor(world.provider)
            * height(y)
            * spot(SkyNoise.spread(skySeed, x, z));
    }

    /** Starlight reaching the block above (x, y, z), e.g. the top of a crafting table there. */
    public static double at(World world, long skySeed, int x, int y, int z) {
        if (!world.canBlockSeeTheSky(x, y + 1, z)) return 0;
        double s = sky(world);
        if (s <= 0) return 0;
        return s * height(y) * spot(SkyNoise.spread(skySeed, x, z));
    }
}
