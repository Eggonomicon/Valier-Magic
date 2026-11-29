package com.valier.magic.sorcery.confluence.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraftforge.client.IRenderHandler;

/**
 * Client side of Clearsky: the zones of the player's dimension, and the weather renderer that leaves them dry. The
 * renderer is set on the dimension only while there are zones there and no other mod has set one; otherwise vanilla
 * draws the weather as always.
 */
public final class ClientClearsky {

    private ClientClearsky() {}

    static int dim = Integer.MIN_VALUE;
    static int[] zones = new int[0];
    private static final ClearskyWeatherRenderer RENDERER = new ClearskyWeatherRenderer();

    /** From the network thread: applied on the client thread. */
    public static void set(int d, int[] z) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> apply(d, z));
    }

    static void apply(int d, int[] z) {
        dim = d;
        zones = z == null ? new int[0] : z;
        World w = Minecraft.getMinecraft().theWorld;
        if (w == null) return;
        IRenderHandler cur = w.provider.getWeatherRenderer();
        boolean here = w.provider.dimensionId == dim && zones.length > 0;
        if (here && cur == null) w.provider.setWeatherRenderer(RENDERER);
        else if (!here && cur == RENDERER) w.provider.setWeatherRenderer(null);
    }

    /** True if block column (x, z) is inside a Clearsky zone of the dimension the player is in. */
    public static boolean covers(World w, int x, int z) {
        if (w.provider.dimensionId != dim) return false;
        int[] zs = zones;
        for (int i = 0; i + 2 < zs.length; i += 3) {
            double dx = x + 0.5 - (zs[i] + 0.5), dz = z + 0.5 - (zs[i + 1] + 0.5);
            if (dx * dx + dz * dz <= (double) zs[i + 2] * zs[i + 2]) return true;
        }
        return false;
    }
}
