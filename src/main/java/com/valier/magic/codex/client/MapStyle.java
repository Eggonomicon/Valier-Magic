package com.valier.magic.codex.client;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.ResearchTab;
import com.valier.magic.codex.School;
import com.valier.magic.codex.Unlock;

/** The codex's shared look: textures, the schools' colours, and small drawing helpers. */
final class MapStyle {

    static final ResourceLocation WIDGETS = tex("widgets"), BOOK = tex("book"), BG_SORCERY = tex("map_sorcery"),
        BG_EMBERS = tex("map_embers"), BG_SHARED = tex("map_shared");
    /** Link and frame colours by state. */
    static final int DONE = 0xFFD27A, AVAILABLE = 0x8FC0FF, LOCKED = 0x5A5A6E;

    private MapStyle() {}

    private static ResourceLocation tex(String name) {
        return new ResourceLocation("valiermagic", "textures/gui/codex/" + name + ".png");
    }

    /** The school's colour: ember orange, starlight blue, brass for shared tabs. */
    static int accent(School s) {
        return s == School.EMBERS ? 0xF0A040 : s == School.SORCERY ? 0x8FB8FF : 0xE0C070;
    }

    static ResourceLocation background(ResearchTab t) {
        if (t.background != null) return new ResourceLocation(t.background);
        return t.school == School.EMBERS ? BG_EMBERS : t.school == School.SORCERY ? BG_SORCERY : BG_SHARED;
    }

    static int colour(Codex.State s) {
        return s == Codex.State.DONE ? DONE : s == Codex.State.AVAILABLE ? AVAILABLE : LOCKED;
    }

    static void glColour(int rgb, float alpha) {
        GL11.glColor4f(((rgb >> 16) & 255) / 255F, ((rgb >> 8) & 255) / 255F, (rgb & 255) / 255F, alpha);
    }

    /** Draws texture part (u, v, uw, vh) of a 256 x 256 texture stretched over (x, y, w, h). */
    static void quad(double x, double y, double w, double h, double u, double v, double uw, double vh) {
        double f = 1 / 256.0;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + h, 0, u * f, (v + vh) * f);
        t.addVertexWithUV(x + w, y + h, 0, (u + uw) * f, (v + vh) * f);
        t.addVertexWithUV(x + w, y, 0, (u + uw) * f, v * f);
        t.addVertexWithUV(x, y, 0, u * f, v * f);
        t.draw();
    }

    /**
     * The brass and copper frame (widgets 0,0 48 x 48, 16-pixel corners) around (x, y, w, h), its edges tiled so they
     * keep their grain at any size; the middle stays empty.
     */
    static void frame(int x, int y, int w, int h) {
        int c = 16;
        quad(x, y, c, c, 0, 0, c, c);
        quad(x + w - c, y, c, c, 32, 0, c, c);
        quad(x, y + h - c, c, c, 0, 32, c, c);
        quad(x + w - c, y + h - c, c, c, 32, 32, c, c);
        for (int i = x + c; i < x + w - c; i += c) {
            int n = Math.min(c, x + w - c - i);
            quad(i, y, n, c, 16, 0, n, c);
            quad(i, y + h - c, n, c, 16, 32, n, c);
        }
        for (int j = y + c; j < y + h - c; j += c) {
            int n = Math.min(c, y + h - c - j);
            quad(x, j, c, n, 0, 16, c, n);
            quad(x + w - c, j, c, n, 32, 16, c, n);
        }
    }

    /**
     * Ember-lit runes carved along the frame's copper channel (7 pixels in from its outer edge): a glyph every 24
     * pixels, each glowing in its own slow pulse. Bind {@link #WIDGETS} first.
     */
    static void runes(int x, int y, int w, int h, long now) {
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        int k = 0;
        for (int i = x + 24; i < x + w - 28; i += 24, k++) {
            rune(i, y + 3, k, now);
            rune(i, y + h - 11, k + 3, now);
        }
        for (int j = y + 24; j < y + h - 28; j += 24, k++) {
            rune(x + 3, j, k + 5, now);
            rune(x + w - 11, j, k + 7, now);
        }
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void rune(int x, int y, int k, long now) {
        float glow = 0.45F + 0.4F * (float) Math.sin(now / 900.0 + k * 1.7);
        glColour(EMBER_GLOW, glow);
        int g = (k * 5 + 3) & 7;
        quad(x, y, 8, 8, g * 8, 96, 8, 8);
    }

    static final int EMBER_GLOW = 0xFF9A3C;

    /** Point t (0..1) of the quadratic curve p0 -> p1 bowed through control point c: {x, y}. */
    static float[] curve(float x0, float y0, float cx, float cy, float x1, float y1, float t) {
        float u = 1 - t;
        return new float[] { u * u * x0 + 2 * u * t * cx + t * t * x1, u * u * y0 + 2 * u * t * cy + t * t * y1 };
    }

    /** What to do to unlock {@code r}, one line per unlock (shown while it is available). */
    static java.util.List<String> hints(Research r) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (Unlock u : r.unlocks()) {
            String h = hint(u);
            if (h != null && !out.contains(h)) out.add(h);
        }
        return out;
    }

    static String hint(Unlock u) {
        if (u.hintKey != null) return StatCollector.translateToLocal(u.hintKey);
        switch (u.kind) {
            case CRAFTED:
                return StatCollector.translateToLocalFormatted("valiermagic.codex.hint.craft", name(u));
            case PICKED_UP:
                return StatCollector.translateToLocalFormatted("valiermagic.codex.hint.find", name(u));
            case SEEN:
                return StatCollector.translateToLocalFormatted("valiermagic.codex.hint.have", name(u));
            case GT_TIER:
                return StatCollector.translateToLocalFormatted(
                    "valiermagic.codex.hint.tier",
                    Unlock.TIERS[Math.max(0, Math.min(Unlock.TIERS.length - 1, u.tier))]);
            case EVENT: {
                String k = "valiermagic.codex.hint." + u.key;
                return StatCollector.canTranslate(k) ? StatCollector.translateToLocal(k)
                    : StatCollector.translateToLocal("valiermagic.codex.hint.discover");
            }
            default:
                return null;
        }
    }

    private static String name(Unlock u) {
        if (u.stack != null) return u.stack.getDisplayName();
        java.util.List<net.minecraft.item.ItemStack> ores = net.minecraftforge.oredict.OreDictionary.getOres(u.ore);
        if (ores.isEmpty()) return u.ore;
        net.minecraft.item.ItemStack s = ores.get(0)
            .copy();
        if (s.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
        return s.getDisplayName();
    }
}
