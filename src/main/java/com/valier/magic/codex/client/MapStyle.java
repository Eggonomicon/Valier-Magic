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

    /** The brass frame (widgets 0,0 48 x 48, 16-pixel corners) around (x, y, w, h); the middle stays empty. */
    static void frame(int x, int y, int w, int h) {
        int c = 16;
        quad(x, y, c, c, 0, 0, c, c);
        quad(x + w - c, y, c, c, 32, 0, c, c);
        quad(x, y + h - c, c, c, 0, 32, c, c);
        quad(x + w - c, y + h - c, c, c, 32, 32, c, c);
        quad(x + c, y, w - 2 * c, c, 16, 0, 16, c);
        quad(x + c, y + h - c, w - 2 * c, c, 16, 32, 16, c);
        quad(x, y + c, c, h - 2 * c, 0, 16, c, 16);
        quad(x + w - c, y + c, c, h - 2 * c, 32, 16, c, 16);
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
