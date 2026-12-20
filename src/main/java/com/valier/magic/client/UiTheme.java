package com.valier.magic.client;

import java.io.File;
import java.io.IOException;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import org.lwjgl.opengl.GL11;

import com.valier.magic.ValierMagic;

import cpw.mods.fml.client.event.ConfigChangedEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Our menus' two looks (the user, 4 Dec 2026; direction 33): <b>light</b>, the standard Minecraft panel (light grey,
 * white and dark bevels, mid-grey slot wells), the default; and <b>dark</b>, the slate-and-brass look Codex drew. One
 * setting, {@code uiTheme = light|dark}, in {@code config/valier-ui.cfg}, which every Valier mod reads and shows in its
 * config screen (Mods, Config); switching it in any of them switches every menu of ours, since each mod looks at the
 * file's date when a screen opens.
 *
 * <p>
 * A menu keeps its sheets as {@link Sheet}s (made once, in a static field) and calls {@link #bind}. A sheet
 * {@code <name>} is {@code textures/gui/<name>_light.png} in the light look and {@code textures/gui/<name>_dark.png}
 * in the dark one; the dark sheets drawn before the themes stay at {@code textures/gui/<name>.png} (where their art
 * batches install them) and count as dark, and a sheet with no light version yet draws dark. Text and code-drawn
 * colours are the fields below, set when the theme changes. NEI handlers draw their recipe backgrounds with
 * {@link #neiCard}, {@link #neiWell} and {@link #neiArrow} (the sheet {@code nei_parts}). Nothing here allocates or
 * touches a file while a menu draws: each sheet looks its files up once. The fae menus (being reworked on their own
 * branch) adopt it the same way: {@code UiTheme.sheet("fae/bower")} and {@code UiTheme.bind}.
 */
public final class UiTheme {

    private UiTheme() {}

    /** A menu sheet in both looks. */
    public static final class Sheet {

        final ResourceLocation base, darkSheet, lightSheet;
        /** What exists, looked up once each (0: not yet, 1: yes, 2: no). */
        private byte darkState, lightState;

        Sheet(String domain, String name) {
            base = new ResourceLocation(domain, "textures/gui/" + name + ".png");
            darkSheet = new ResourceLocation(domain, "textures/gui/" + name + "_dark.png");
            lightSheet = new ResourceLocation(domain, "textures/gui/" + name + "_light.png");
        }

        private ResourceLocation dark() {
            if (darkState == 0) darkState = exists(darkSheet) ? (byte) 1 : (byte) 2;
            return darkState == 1 ? darkSheet : base;
        }

        /** The sheet to draw now. */
        public ResourceLocation now() {
            if (UiTheme.dark) return dark();
            if (lightState == 0) lightState = exists(lightSheet) ? (byte) 1 : (byte) 2;
            return lightState == 1 ? lightSheet : dark();
        }
    }

    /**
     * Makes a sheet once: {@code name} is its path under {@code textures/gui/}, without "_light", "_dark" or ".png".
     */
    public static Sheet sheet(String name) {
        return new Sheet(ValierMagic.MODID, name);
    }

    /** Binds the sheet in the current look, colour reset to white: the one call a menu makes. */
    public static void bind(Sheet s) {
        GL11.glColor4f(1f, 1f, 1f, 1f);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(s.now());
    }

    // --- the colours (read per frame, set when the theme changes) --------------------------------------------------

    static boolean dark;

    /** Titles; body text; plain labels; numbers; faint text; notes; Ley Energy text; shortfalls; warnings; heat. */
    public static int title, text, plain, value, dim, note, le, bad, warn, heat;
    /** Gold highlight text (a hovered plate); fluid names; a kept or warded mark. */
    public static int accent, fluid, mark;
    /**
     * Code-drawn overlays: a covered well, a greyed trade or arrow, the chosen tab's frame, a chosen label's ground.
     */
    public static int cover, veil, dimArrow, select, chosen;
    /** Code-drawn panels and wells (ARGB): fill, top-left and bottom-right bevels; a well's fill and edges. */
    public static int panel, panelHi, panelSh, well, wellDark, wellLight;
    /**
     * The Codex's header strip and its rule, its search field's fill and edge, a HUD toast's ground (ARGB); and whether
     * text on our panels has a shadow (on the dark look only, as the game's light menus draw it flat).
     */
    public static int band, bandLine, field, fieldEdge, toast;
    public static boolean shadow;

    public static boolean dark() {
        return dark;
    }

    static void apply(boolean d) {
        dark = d;
        title = d ? 0xE2C27C : 0x404040;
        text = d ? 0xB8B0C8 : 0x404040;
        plain = d ? 0xC8C8D0 : 0x404040;
        value = d ? 0xD8D8E0 : 0x303030;
        dim = d ? 0x7A7E88 : 0x707070;
        note = d ? 0x8E8678 : 0x6A6050;
        le = d ? 0xA898E0 : 0x4A3C9A;
        bad = d ? 0xFF8080 : 0xA02828;
        warn = d ? 0xD07060 : 0xA04030;
        heat = d ? 0xE2862C : 0xA0520A;
        accent = d ? 0xE2C27C : 0x7A5410;
        fluid = d ? 0x8AA8E0 : 0x2A4A8A;
        mark = d ? 0xC890E0 : 0x7A3A9A;
        cover = d ? 0xC0101014 : 0xB0C6C6C6;
        veil = d ? 0xA0101014 : 0xA0C6C6C6;
        dimArrow = d ? 0x90101014 : 0x90C6C6C6;
        select = d ? 0xFFC49A52 : 0xFF8A6A2A;
        chosen = d ? 0x40C49A52 : 0x408A6A2A;
        panel = d ? 0xFF30343E : 0xFFC6C6C6;
        panelHi = d ? 0xFF626878 : 0xFFFFFFFF;
        panelSh = d ? 0xFF23262E : 0xFF555555;
        well = d ? 0xFF1C1E24 : 0xFF8B8B8B;
        wellDark = d ? 0xFF14151D : 0xFF373737;
        wellLight = d ? 0xFF4E5462 : 0xFFFFFFFF;
        band = d ? 0xE0140C08 : 0xF0C6C6C6;
        bandLine = d ? 0xFF8A6430 : 0xFF555555;
        field = d ? 0xFF0C0806 : 0xFF000000;
        fieldEdge = d ? 0xFF8A6430 : 0xFFA0A0A0;
        toast = d ? 0xE0101420 : 0xF0C6C6C6;
        shadow = d;
    }

    /** A school's or art's accent colour as text on our panels: as given on the dark look, darkened on the light. */
    public static int ink(int rgb) {
        if (dark) return rgb;
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        return (r * 9 / 20) << 16 | (g * 9 / 20) << 8 | (b * 9 / 20);
    }

    /** A rune type's colour as text: brightened on the dark panel, darkened on the light one. */
    public static int runeInk(int rgb) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        if (dark) return 0xFF000000 | Math.min(255, r + 70) << 16 | Math.min(255, g + 70) << 8 | Math.min(255, b + 70);
        return 0xFF000000 | (r * 11 / 20) << 16 | (g * 11 / 20) << 8 | (b * 11 / 20);
    }

    static {
        apply(false);
    }

    // --- NEI recipe pages ------------------------------------------------------------------------------------------

    /**
     * The NEI parts sheet ({@code gui/nei_parts_light.png}, {@code _dark}): a slot well 18x18 at 0,0, a big well 26x26
     * at 18,0, the empty arrow 24x17 at 0,26 and the full one at 24,26 (filled left to right).
     */
    public static final Sheet NEI = sheet("nei_parts");

    /**
     * The ground behind one recipe ({@code w} x {@code h} from 0,0): nothing in the light look (NEI's own window is
     * the light panel), a slate card in the dark look.
     */
    public static void neiCard(int w, int h) {
        if (!dark) return;
        Gui.drawRect(0, 0, w, h, panel);
        Gui.drawRect(0, 0, w, 1, panelHi);
        Gui.drawRect(0, 0, 1, h, panelHi);
        Gui.drawRect(0, h - 1, w, h, panelSh);
        Gui.drawRect(w - 1, 0, w, h, panelSh);
    }

    /** A slot well round a stack at (x, y) (the well is drawn from x - 1, y - 1). */
    public static void neiWell(int x, int y) {
        bind(NEI);
        quad(x - 1, y - 1, 0, 0, 18, 18);
    }

    /** A big output well round a stack at (x, y) (from x - 5, y - 5). */
    public static void neiBigWell(int x, int y) {
        bind(NEI);
        quad(x - 5, y - 5, 18, 0, 26, 26);
    }

    /** The arrow at (x, y), {@code full} of its 24 pixels filled. */
    public static void neiArrow(int x, int y, int full) {
        bind(NEI);
        quad(x, y, 0, 26, 24, 17);
        if (full > 0) quad(x, y, 24, 26, Math.min(24, full), 17);
    }

    /** Part (u, v, w, h) of a 256 x 256 sheet at (x, y), as Gui.drawTexturedModalRect (z 0). */
    public static void quad(int x, int y, int u, int v, int w, int h) {
        float f = 1 / 256f;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + h, 0, u * f, (v + h) * f);
        t.addVertexWithUV(x + w, y + h, 0, (u + w) * f, (v + h) * f);
        t.addVertexWithUV(x + w, y, 0, (u + w) * f, v * f);
        t.addVertexWithUV(x, y, 0, u * f, v * f);
        t.draw();
    }

    // --- the setting ----------------------------------------------------------------------------------------------

    /** The file every Valier mod shares, its category and key. */
    public static final String FILE = "valier-ui.cfg", CATEGORY = "ui", KEY = "uiTheme";

    static Configuration cfg;
    private static File file;
    private static long seen;

    /** Client pre-init: reads the setting and watches for changes from our config screen or another mod's. */
    public static void load() {
        file = new File(
            Loader.instance()
                .getConfigDir(),
            FILE);
        cfg = new Configuration(file);
        read();
        Object h = new UiTheme.Events();
        MinecraftForge.EVENT_BUS.register(h);
        FMLCommonHandler.instance()
            .bus()
            .register(h);
    }

    static Property property() {
        Property p = cfg.get(
            CATEGORY,
            KEY,
            "light",
            "The look of every Valier menu: light (standard Minecraft) or dark (slate and brass). One setting for all "
                + "Valier mods.",
            new String[] { "light", "dark" });
        p.setLanguageKey("valier.config.uiTheme");
        return p;
    }

    /** Reads the file again (another mod may have changed it). */
    static void read() {
        cfg.load();
        apply(
            "dark".equalsIgnoreCase(
                property().getString()
                    .trim()));
        if (cfg.hasChanged()) cfg.save();
        seen = file.lastModified();
    }

    /** The file changed since we read it: read it again. One look at its date, when a screen opens. */
    public static void refresh() {
        if (file != null && file.lastModified() != seen) read();
    }

    public static final class Events {

        @SubscribeEvent
        public void onGuiOpen(GuiOpenEvent e) {
            if (e.gui != null) refresh();
        }

        @SubscribeEvent
        public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent e) {
            if (!ValierMagic.MODID.equals(e.modID)) return;
            cfg.save();
            read();
        }
    }

    static boolean exists(ResourceLocation r) {
        try {
            IResource res = Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(r);
            res.getInputStream()
                .close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
