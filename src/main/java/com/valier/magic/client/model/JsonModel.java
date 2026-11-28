package com.valier.magic.client.model;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.util.IIcon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A 1.12-style JSON block model made of cuboid elements ({@code from}/{@code to}, per-face {@code uv} and
 * {@code texture}), read from {@code assets/<domain>/models/block/<name>.json}. Texture values must already be 1.7.10
 * block-atlas names ({@code domain:path} under {@code textures/blocks/}); a school's asset copy script rewrites them.
 * Element rotations aren't supported (the Embers models have none). Icons are filled in by {@link JsonModels} when the
 * block atlas is stitched.
 */
public final class JsonModel {

    public static final String[] FACES = { "down", "up", "north", "south", "west", "east" };

    public static final class Face {

        public final float u0, v0, u1, v1;
        public final String texture; // variable name without '#'

        Face(float u0, float v0, float u1, float v1, String texture) {
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
            this.texture = texture;
        }
    }

    public static final class Element {

        public final float x0, y0, z0, x1, y1, z1; // 0..1
        public final Face[] faces = new Face[6]; // by FACES index, null = no face
        public final boolean shade;

        Element(float[] from, float[] to, boolean shade) {
            x0 = from[0] / 16f;
            y0 = from[1] / 16f;
            z0 = from[2] / 16f;
            x1 = to[0] / 16f;
            y1 = to[1] / 16f;
            z1 = to[2] / 16f;
            this.shade = shade;
        }
    }

    public final String domain, name;
    public final Map<String, String> textures = new HashMap<>();
    public final List<Element> elements = new ArrayList<>();
    final Map<String, IIcon> icons = new HashMap<>();

    JsonModel(String domain, String name) {
        this.domain = domain;
        this.name = name;
    }

    /** The icon for a texture variable ({@code "0"}, {@code "particle"}...), or null before the atlas is stitched. */
    public IIcon icon(String var) {
        IIcon i = icons.get(var);
        if (i == null && var.startsWith("#")) i = icons.get(var.substring(1));
        return i;
    }

    static JsonModel load(String domain, String name) {
        String path = "/assets/" + domain + "/models/block/" + name + ".json";
        try (InputStream in = JsonModel.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalArgumentException("No model " + path);
            JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8))
                .getAsJsonObject();
            JsonModel m = new JsonModel(domain, name);
            if (root.has("textures")) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("textures")
                    .entrySet())
                    m.textures.put(
                        e.getKey(),
                        e.getValue()
                            .getAsString());
            }
            if (root.has("elements")) {
                for (JsonElement el : root.getAsJsonArray("elements")) {
                    JsonObject o = el.getAsJsonObject();
                    Element e = new Element(
                        floats(o.getAsJsonArray("from")),
                        floats(o.getAsJsonArray("to")),
                        !o.has("shade") || o.get("shade")
                            .getAsBoolean());
                    JsonObject faces = o.getAsJsonObject("faces");
                    for (int f = 0; f < 6; f++) {
                        if (faces == null || !faces.has(FACES[f])) continue;
                        JsonObject fo = faces.getAsJsonObject(FACES[f]);
                        float[] uv = fo.has("uv") ? floats(fo.getAsJsonArray("uv")) : defaultUv(e, f);
                        String tex = fo.get("texture")
                            .getAsString();
                        if (tex.startsWith("#")) tex = tex.substring(1);
                        e.faces[f] = new Face(uv[0], uv[1], uv[2], uv[3], tex);
                    }
                    m.elements.add(e);
                }
            }
            return m;
        } catch (Exception ex) {
            throw new RuntimeException("Could not read model " + path, ex);
        }
    }

    private static float[] floats(JsonArray a) {
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i)
            .getAsFloat();
        return f;
    }

    /** 1.12's default face UVs, from the element's bounds (in 0..16). */
    private static float[] defaultUv(Element e, int face) {
        float fx = e.x0 * 16, fy = e.y0 * 16, fz = e.z0 * 16, tx = e.x1 * 16, ty = e.y1 * 16, tz = e.z1 * 16;
        return switch (face) {
            case 0 -> new float[] { fx, 16 - tz, tx, 16 - fz };
            case 1 -> new float[] { fx, fz, tx, tz };
            case 2 -> new float[] { 16 - tx, 16 - ty, 16 - fx, 16 - fy };
            case 3 -> new float[] { fx, 16 - ty, tx, 16 - fy };
            case 4 -> new float[] { fz, 16 - ty, tz, 16 - fy };
            default -> new float[] { 16 - tz, 16 - ty, 16 - fz, 16 - fy };
        };
    }
}
