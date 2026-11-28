package com.valier.magic.client.model;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Loads {@link JsonModel}s, registers their textures on the block atlas, and draws them with the Tessellator. Rotations
 * follow 1.12 blockstates: {@code x} degrees about the X axis first, then {@code y} about the Y axis, both in steps of
 * 90, about the block's centre. Lighting is one brightness for the whole model with Minecraft's face shading (top 1.0,
 * bottom 0.5, north/south 0.8, east/west 0.6). Client only.
 */
public final class JsonModels {

    private JsonModels() {}

    private static final Map<String, JsonModel> MODELS = new LinkedHashMap<>();
    private static boolean listening;

    /** Loads (once) {@code assets/<domain>/models/block/<name>.json}. Call in preInit or init, client side. */
    public static synchronized JsonModel get(String domain, String name) {
        if (!listening) {
            listening = true;
            MinecraftForge.EVENT_BUS.register(new Stitcher());
        }
        return MODELS.computeIfAbsent(domain + ":" + name, k -> JsonModel.load(domain, name));
    }

    /** Public for FML's event bus. */
    public static final class Stitcher {

        @SubscribeEvent
        public void onStitch(TextureStitchEvent.Pre e) {
            TextureMap map = e.map;
            if (map.getTextureType() != 0) return;
            for (JsonModel m : MODELS.values()) {
                m.icons.clear();
                for (Map.Entry<String, String> t : m.textures.entrySet())
                    m.icons.put(t.getKey(), map.registerIcon(t.getValue()));
            }
        }
    }

    private static final float[] SHADE = { 0.5f, 1.0f, 0.8f, 0.8f, 0.6f, 0.6f };
    // normals of FACES (down, up, north, south, west, east)
    private static final int[][] NORMALS = { { 0, -1, 0 }, { 0, 1, 0 }, { 0, 0, -1 }, { 0, 0, 1 }, { -1, 0, 0 },
        { 1, 0, 0 } };

    /**
     * Adds the model's quads to the Tessellator (which must be drawing quads), placed at (x, y, z), rotated by rotX
     * then
     * rotY degrees (multiples of 90). {@code brightness} &lt; 0 leaves the Tessellator's brightness alone (inventory
     * and
     * TESR with lighting already set up).
     */
    public static void render(Tessellator t, JsonModel m, double x, double y, double z, int rotX, int rotY,
        int brightness, float r, float g, float b) {
        render(t, m, x, y, z, rotX, rotY, brightness, r, g, b, false);
    }

    /** As above; {@code normals} sets a normal per face (inventory and TESR rendering with GL lighting). */
    public static void render(Tessellator t, JsonModel m, double x, double y, double z, int rotX, int rotY,
        int brightness, float r, float g, float b, boolean normals) {
        int qx = Math.floorMod(rotX / 90, 4), qy = Math.floorMod(rotY / 90, 4);
        if (brightness >= 0) t.setBrightness(brightness);
        double[] p = new double[3];
        for (JsonModel.Element e : m.elements) {
            for (int f = 0; f < 6; f++) {
                JsonModel.Face face = e.faces[f];
                if (face == null) continue;
                IIcon icon = m.icon(face.texture);
                if (icon == null) continue;
                int[] n = NORMALS[f].clone();
                rotate(n, qx, qy);
                int nf = faceOf(n);
                float s = e.shade && !normals ? SHADE[nf] : 1f;
                t.setColorOpaque_F(r * s, g * s, b * s);
                if (normals) t.setNormal(n[0], n[1], n[2]);
                double[][] v = corners(e, f);
                float[] us = { face.u0, face.u0, face.u1, face.u1 }, vs = { face.v0, face.v1, face.v1, face.v0 };
                for (int i = 0; i < 4; i++) {
                    p[0] = v[i][0] - 0.5;
                    p[1] = v[i][1] - 0.5;
                    p[2] = v[i][2] - 0.5;
                    rotate(p, qx, qy);
                    t.addVertexWithUV(
                        x + p[0] + 0.5,
                        y + p[1] + 0.5,
                        z + p[2] + 0.5,
                        icon.getInterpolatedU(us[i]),
                        icon.getInterpolatedV(vs[i]));
                }
            }
        }
    }

    /** The four corners of an element face in 1.12's vertex order (so 1.12 UVs land the same way). */
    private static double[][] corners(JsonModel.Element e, int f) {
        double W = e.x0, E = e.x1, D = e.y0, U = e.y1, N = e.z0, S = e.z1;
        return switch (f) {
            case 0 -> new double[][] { { W, D, S }, { W, D, N }, { E, D, N }, { E, D, S } };
            case 1 -> new double[][] { { W, U, N }, { W, U, S }, { E, U, S }, { E, U, N } };
            case 2 -> new double[][] { { E, U, N }, { E, D, N }, { W, D, N }, { W, U, N } };
            case 3 -> new double[][] { { W, U, S }, { W, D, S }, { E, D, S }, { E, U, S } };
            case 4 -> new double[][] { { W, U, N }, { W, D, N }, { W, D, S }, { W, U, S } };
            default -> new double[][] { { E, U, S }, { E, D, S }, { E, D, N }, { E, U, N } };
        };
    }

    /** Rotates by qx quarter turns of -90 degrees about X, then qy of -90 about Y (1.12 ModelRotation). */
    private static void rotate(double[] p, int qx, int qy) {
        for (int i = 0; i < qx; i++) { // y' = z, z' = -y
            double y = p[1], z = p[2];
            p[1] = z;
            p[2] = -y;
        }
        for (int i = 0; i < qy; i++) { // x' = -z, z' = x
            double x = p[0], z = p[2];
            p[0] = -z;
            p[2] = x;
        }
    }

    private static void rotate(int[] p, int qx, int qy) {
        for (int i = 0; i < qx; i++) {
            int y = p[1], z = p[2];
            p[1] = z;
            p[2] = -y;
        }
        for (int i = 0; i < qy; i++) {
            int x = p[0], z = p[2];
            p[0] = -z;
            p[2] = x;
        }
    }

    private static int faceOf(int[] n) {
        if (n[1] < 0) return 0;
        if (n[1] > 0) return 1;
        if (n[2] < 0) return 2;
        if (n[2] > 0) return 3;
        if (n[0] < 0) return 4;
        return 5;
    }
}
