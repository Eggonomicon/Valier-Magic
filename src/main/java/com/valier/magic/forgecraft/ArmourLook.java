package com.valier.magic.forgecraft;

import java.awt.image.BufferedImage;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.valier.magic.embers.forged.ForgedMaterials;

/**
 * The look of forged armour (1.7.1), shared by the game's renderer and the self-test.
 * <ul>
 * <li><b>Layers:</b> a cut's model is drawn in five passes, one per layer: metal (the plate), cloth, trim, detail and
 * glow. The first three are grey art tinted per piece; detail and glow are full colour.</li>
 * <li><b>Dyes:</b> three colours in the piece's forge tag, each absent until dyed: the plate ({@code Base}), the trim
 * ({@code Trim}) and the cloth ({@code Cloth}). Undyed, the plate takes the plating's metal, the trim the fittings'
 * metal and the cloth the lining's colour, as before. Dyes are mixed in a crafting grid ({@link RecipeForgeDye}) and
 * washed out in a cauldron. A dye only changes a tint: the pass count stays five.</li>
 * <li><b>Draws:</b> each pass draws only the boxes that have pixels on its layer ({@link #drawn}), worked out once from
 * the sheets.</li>
 * </ul>
 */
public final class ArmourLook {

    private ArmourLook() {}

    public static final int METAL = 0, CLOTH = 1, TRIM = 2, DETAIL = 3, GLOW = 4, LAYERS = 5;
    public static final String[] LAYER_NAMES = { "metal", "cloth", "trim", "detail", "glow" };

    /** The dye channels and their keys in the forge tag. */
    public static final int DYE_BASE = 0, DYE_TRIM = 1, DYE_CLOTH = 2, DYES = 3;
    public static final String[] DYE_KEYS = { "Base", "Trim", ForgedGear.CLOTH };
    public static final String[] DYE_NAMES = { "base", "trim", "cloth" };

    // ---- dyes

    /** A channel's dye (0xRRGGBB), or -1 if it is undyed. */
    public static int dye(ItemStack s, int channel) {
        NBTTagCompound t = ForgedGear.tag(s);
        return t != null && t.hasKey(DYE_KEYS[channel], 99) ? t.getInteger(DYE_KEYS[channel]) & 0xFFFFFF : -1;
    }

    /** Dyes a channel (or, with -1, washes it back to its undyed colour). */
    public static void setDye(ItemStack s, int channel, int colour) {
        NBTTagCompound t = ForgedGear.tag(s);
        if (t == null) return;
        if (colour < 0) t.removeTag(DYE_KEYS[channel]);
        else t.setInteger(DYE_KEYS[channel], colour & 0xFFFFFF);
    }

    public static boolean isDyed(ItemStack s) {
        for (int c = 0; c < DYES; c++) if (dye(s, c) >= 0) return true;
        return false;
    }

    /** Washes every dye out (a cauldron); true if there was one. */
    public static boolean wash(ItemStack s) {
        boolean any = isDyed(s);
        for (int c = 0; c < DYES; c++) setDye(s, c, -1);
        return any;
    }

    /** The ore names of the 16 dyes, in vanilla's dye order (black ... white). */
    static final String[] DYE_ORES = { "dyeBlack", "dyeRed", "dyeGreen", "dyeBrown", "dyeBlue", "dyePurple", "dyeCyan",
        "dyeLightGray", "dyeGray", "dyePink", "dyeLime", "dyeYellow", "dyeLightBlue", "dyeMagenta", "dyeOrange",
        "dyeWhite" };

    /** A dye's colour (vanilla's dye colours), or -1 if the stack isn't a dye. */
    public static int dyeColour(ItemStack s) {
        if (s == null || s.getItem() == null) return -1;
        int[] ids;
        try {
            ids = net.minecraftforge.oredict.OreDictionary.getOreIDs(s);
        } catch (RuntimeException e) {
            return -1;
        }
        for (int id : ids) {
            String n = net.minecraftforge.oredict.OreDictionary.getOreName(id);
            for (int i = 0; i < DYE_ORES.length; i++)
                if (DYE_ORES[i].equals(n)) return net.minecraft.item.ItemDye.field_150922_c[i];
        }
        return -1;
    }

    /**
     * Mixes dyes into a channel's colour as vanilla mixes them into leather: the average of the old colour (if dyed)
     * and the dyes, brought back up to their average brightness.
     */
    public static int mix(int old, int[] dyes, int n) {
        int r = 0, g = 0, b = 0, bright = 0, count = 0;
        for (int i = -1; i < n; i++) {
            int c = i < 0 ? old : dyes[i];
            if (c < 0) continue;
            int cr = c >> 16 & 255, cg = c >> 8 & 255, cb = c & 255;
            r += cr;
            g += cg;
            b += cb;
            bright += Math.max(cr, Math.max(cg, cb));
            count++;
        }
        if (count == 0) return old;
        r /= count;
        g /= count;
        b /= count;
        int max = Math.max(r, Math.max(g, b));
        if (max == 0) return 0;
        float k = (float) bright / count / max;
        return (int) (r * k) << 16 | (int) (g * k) << 8 | (int) (b * k);
    }

    /**
     * A dye as a tint: a coloured dye is brought up to full brightness so it reads on dark plate (red dye gives a deep
     * crimson plate, not a black one); black and grey dyes stay dark.
     */
    public static int lift(int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, m = Math.max(r, Math.max(g, b));
        if (m <= 0x60) return c;
        return r * 255 / m << 16 | g * 255 / m << 8 | b * 255 / m;
    }

    // ---- tints

    /**
     * The five layers' tints for a piece into {@code out} (metal, cloth, trim, detail, glow; allocates nothing): a dye
     * if the channel has one, else the piece's own colours. A broken piece looks dull.
     */
    public static void tints(ItemStack s, int[] out) {
        PieceStats st = ForgedGear.stats(s);
        int metal = st == null ? 0xC0C0C0 : ForgedMaterials.renderColour(st.face);
        int trim = st == null || st.second == null ? metal : ForgedMaterials.renderColour(st.second);
        int base = dye(s, DYE_BASE), tr = dye(s, DYE_TRIM);
        out[METAL] = base >= 0 ? lift(base) : metal;
        out[CLOTH] = ForgedGear.clothColour(s);
        out[TRIM] = tr >= 0 ? lift(tr) : trim;
        out[DETAIL] = 0xFFFFFF;
        out[GLOW] = 0xFFFFFF;
        if (ForgedGear.isBroken(s)) for (int i = 0; i < 3; i++) out[i] = (out[i] >> 1) & 0x7F7F7F;
    }

    // ---- which boxes each layer draws

    /**
     * For one slot of a cut's model (its boxes in file order): [layer][box] true where the box's faces have an opaque
     * pixel on that layer's sheet. A missing sheet (null) draws nothing. Worked out once per model, never per frame.
     */
    public static boolean[][] drawn(JsonObject model, int slot, BufferedImage[] sheets) {
        JsonArray tex = model.getAsJsonArray("texture");
        int tw = tex.get(0)
            .getAsInt(),
            th = tex.get(1)
                .getAsInt();
        int n = 0;
        for (JsonElement e : model.getAsJsonArray("parts")) if (e.getAsJsonObject()
            .get("slot")
            .getAsInt() == slot) n++;
        boolean[][] out = new boolean[LAYERS][n];
        int i = 0;
        for (JsonElement e : model.getAsJsonArray("parts")) {
            JsonObject p = e.getAsJsonObject();
            if (p.get("slot")
                .getAsInt() != slot) continue;
            JsonArray b = p.getAsJsonArray("box"), uv = p.getAsJsonArray("uv");
            int w = (int) b.get(3)
                .getAsFloat(),
                h = (int) b.get(4)
                    .getAsFloat(),
                d = (int) b.get(5)
                    .getAsFloat();
            int u = uv.get(0)
                .getAsInt(),
                v = uv.get(1)
                    .getAsInt();
            // the faces: a band of the four sides under the top and bottom
            int[][] rects = { { u, v + d, 2 * d + 2 * w, h }, { u + d, v, 2 * w, d } };
            for (int l = 0; l < LAYERS; l++) {
                BufferedImage im = sheets[l];
                if (im == null) continue;
                float sx = (float) im.getWidth() / tw, sy = (float) im.getHeight() / th;
                boolean any = false;
                for (int[] r : rects) {
                    int x0 = (int) (r[0] * sx), y0 = (int) (r[1] * sy), x1 = (int) ((r[0] + r[2]) * sx),
                        y1 = (int) ((r[1] + r[3]) * sy);
                    for (int y = y0; y < y1 && y < im.getHeight() && !any; y++)
                        for (int x = x0; x < x1 && x < im.getWidth(); x++) if ((im.getRGB(x, y) >>> 24) != 0) {
                            any = true;
                            break;
                        }
                    if (any) break;
                }
                out[l][i] = any;
            }
            i++;
        }
        return out;
    }

    /** How many box draws a slot takes per frame (every pass, only the boxes with pixels on its layer). */
    public static int draws(boolean[][] drawn) {
        int n = 0;
        for (boolean[] l : drawn) for (boolean b : l) if (b) n++;
        return n;
    }

    /** How many passes a slot takes: one per layer that draws any box. */
    public static int passes(boolean[][] drawn) {
        int n = 0;
        for (boolean[] l : drawn) {
            boolean any = false;
            for (boolean b : l) any |= b;
            if (any) n++;
        }
        return n;
    }
}
