package com.valier.magic.embers.world;

import java.util.Random;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.net.EmbersNet;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Ember density, 0..1, by x and z: Embers' EmberGenUtil/NoiseGenUtil (MIT), unchanged. Seeded value noise in several
 * octaves; the "stable" part stays put and the rest slowly drifts (each overworld tick a 1-in-400 chance to shift x,
 * the
 * same for z), so good Bore spots move over days. The drift offsets are saved with the overworld
 * ({@code data/valiermagic_ember_density.dat}) and sent to players for the Atmospheric Gauge.
 */
public final class EmberDensity {

    private EmberDensity() {}

    public static int offX, offZ;
    private static final Random DRIFT = new Random();
    public static final Events EVENTS = new Events();

    public static float get(World w, int x, int z) {
        if (EmbersConfig.testDensity >= 0) return EmbersConfig.testDensity;
        return density(w.getSeed(), x, z);
    }

    public static float density(long seed, int x, int z) {
        float v = 10;
        int ox = x + (int) (offX * v), oz = z + (int) (offZ * v);
        return (stability(seed, x, z) + (float) Math.pow(
            (80f * octave(seed, ox, oz, 112) + 20f * octave(seed, ox, oz, 68)
                + 6f * octave(seed, ox, oz, 34)
                + 4f * octave(seed, ox, oz, 21)
                + 2f * octave(seed, ox, oz, 11)
                + 1f * octave(seed, ox, oz, 4)) / 93f,
            1.6f)) * 0.5f;
    }

    public static float stability(long seed, int x, int z) {
        return 1f - (float) Math.pow(
            (32f * octave(seed, x, z, 120) + 16f * octave(seed, x, z, 76)
                + 6f * octave(seed, x, z, 45)
                + 3f * octave(seed, x, z, 21)
                + 1f * octave(seed, x, z, 5)) / 58f,
            3f);
    }

    // ---- NoiseGenUtil
    private static final Random NOISE = new Random();

    private static synchronized float noise(long seed, int x, int y) {
        NOISE.setSeed(
            hash(
                new int[] { (int) seed, (int) (seed << 32), (int) Math.signum(y) * 512 + 512,
                    (int) Math.signum(x) * 512 + 512, x, y },
                6));
        return NOISE.nextFloat();
    }

    private static int hash(int[] is, int count) {
        int h = 80238287;
        for (int i = 0; i < count; i++) h = (h << 4) ^ (h >> 28) ^ (is[i] * 5449 % 130651);
        return h % 75327403;
    }

    private static float fastCos(float x) {
        if (x < -3.14159265) x += 6.28318531;
        else if (x > 3.14159265) x -= 6.28318531;
        x += 1.57079632;
        if (x > 3.14159265) x -= 6.28318531;
        return x < 0 ? (float) (1.27323954 * x + 0.405284735 * x * x) : (float) (1.27323954 * x - 0.405284735 * x * x);
    }

    private static float interpolate(float s, float e, float t) {
        float t2 = (1f - fastCos(t * 3.14159265358979323f)) / 2f;
        return s * (1f - t2) + e * t2;
    }

    private static float bilinear(float ul, float ur, float dr, float dl, float t1, float t2) {
        return interpolate(interpolate(ul, ur, t1), interpolate(dl, dr, t1), t2);
    }

    static float octave(long seed, int x, int y, int d) {
        int bx = (int) Math.floor((float) x / (float) d) * d, by = (int) Math.floor((float) y / (float) d) * d;
        return bilinear(
            noise(seed, bx, by),
            noise(seed, bx + d, by),
            noise(seed, bx + d, by + d),
            noise(seed, bx, by + d),
            Math.abs((float) (x - Math.floor((float) x / (float) d) * d) / (float) d),
            Math.abs((float) (y - Math.floor((float) y / (float) d) * d) / (float) d));
    }

    // ---- saved drift
    public static class Data extends WorldSavedData {

        public static final String NAME = "valiermagic_ember_density";

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            offX = tag.getInteger("OffX");
            offZ = tag.getInteger("OffZ");
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            tag.setInteger("OffX", offX);
            tag.setInteger("OffZ", offZ);
        }
    }

    private static Data data(World overworld) {
        Data d = (Data) overworld.mapStorage.loadData(Data.class, Data.NAME);
        if (d == null) {
            d = new Data(Data.NAME);
            overworld.mapStorage.setData(Data.NAME, d);
        }
        return d;
    }

    /** Public for FML's event bus. */
    public static final class Events {

        private Data loaded;

        @SubscribeEvent
        public void onTick(TickEvent.ServerTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            World ow = DimensionManager.getWorld(0);
            if (ow == null) return;
            if (loaded == null) loaded = data(ow);
            boolean changed = false;
            if (DRIFT.nextInt(400) == 0) {
                offX++;
                changed = true;
            }
            if (DRIFT.nextInt(400) == 0) {
                offZ++;
                changed = true;
            }
            if (changed) {
                loaded.markDirty();
                EmbersNet.sendDensity(null);
            }
        }

        @SubscribeEvent
        public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
            if (e.player instanceof EntityPlayerMP mp) EmbersNet.sendDensity(mp);
        }
    }

    /** Server stopped: the next world loads its own offsets. */
    public static void reset() {
        offX = offZ = 0;
        EVENTS.loaded = null;
    }
}
