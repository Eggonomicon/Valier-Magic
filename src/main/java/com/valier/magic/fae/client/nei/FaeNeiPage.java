package com.valier.magic.fae.client.nei;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.valier.magic.client.UiTheme;
import com.valier.magic.fae.FaeConfig;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.TemplateRecipeHandler;

/**
 * The fairies' NEI pages (the NEI and UI sweep, 3.3): Fairy Mutations, Fairy Species and the Fairy Bower. Each
 * page's rows (stacks, places, text) are built once at its first lookup and kept ({@link Kept}); a lookup filters the
 * kept rows by species, read through the genome. The look is the menu theme's: a card, wells and arrows from
 * {@link UiTheme}, text in its colours, pictures drawn by code; no GUI sheet is bound. The Bower is the catalyst of all
 * three
 * (registered in the NEI config).
 */
public abstract class FaeNeiPage extends TemplateRecipeHandler {

    /** A stack's part in its row: an ingredient, the result, or shown beside them. */
    static final int IN = 0, OUT = 1, OTHER = 2;
    /** Its ground: a slot well, a big well, none. */
    static final int WELL = 0, BIG = 1, BARE = 2;

    /** A row: its stacks and their places (made once), its text (laid out once), the stack whose age it shows. */
    static class Row {

        final List<ItemStack> stacks = new ArrayList<>();
        /** Per stack: x, y, part, ground. */
        final List<int[]> at = new ArrayList<>();
        ItemStack age;
        FaeText text;

        Row slot(ItemStack s, int x, int y, int part, int ground) {
            if (s != null) {
                stacks.add(s);
                at.add(new int[] { x, y, part, ground });
            }
            return this;
        }
    }

    /** One row as NEI holds it for a lookup (the stacks positioned; the row itself is shared and never changes). */
    final class Cached extends CachedRecipe {

        final Row row;
        final List<PositionedStack> in = new ArrayList<>(), other = new ArrayList<>();
        PositionedStack out;

        Cached(Row row) {
            this.row = row;
            for (int i = 0; i < row.stacks.size(); i++) {
                int[] a = row.at.get(i);
                // a copy: NEI may change the stack it shows, the kept row's never changes
                PositionedStack p = new PositionedStack(
                    row.stacks.get(i)
                        .copy(),
                    a[0],
                    a[1]);
                if (a[2] == OUT && out == null) out = p;
                else if (a[2] == IN) in.add(p);
                else other.add(p);
            }
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return in;
        }

        @Override
        public PositionedStack getResult() {
            return out;
        }

        @Override
        public List<PositionedStack> getOtherStacks() {
            return other;
        }
    }

    /**
     * A page's rows, built once and kept; built again only when what their text shows changes (the language, the
     * font, the config's factors).
     */
    static final class Kept {

        private volatile List<Row> rows;
        private volatile String stamp;

        List<Row> get(Supplier<List<Row>> build) {
            String k = stamp();
            List<Row> r = rows;
            if (r != null && k.equals(stamp)) return r;
            synchronized (this) {
                if (rows == null || !k.equals(stamp)) {
                    rows = Collections.unmodifiableList(build.get());
                    stamp = k;
                }
                return rows;
            }
        }

        static String stamp() {
            String lang = "";
            try {
                lang = Minecraft.getMinecraft()
                    .getLanguageManager()
                    .getCurrentLanguage()
                    .getLanguageCode();
            } catch (RuntimeException e) {
                // not set yet: the first lookup after it is will build again
            }
            boolean unicode = GuiDraw.fontRenderer != null && GuiDraw.fontRenderer.getUnicodeFlag();
            return lang + "|"
                + unicode
                + "|"
                + FaeConfig.dustFactor
                + "|"
                + FaeConfig.mutationFactor
                + "|"
                + FaeConfig.cycleTicks;
        }
    }

    // ---- the page
    /** The page's id: its handler id and overlay id, the catalog's key. */
    abstract String id();

    abstract String titleKey();

    /** The page's height when the catalog has no row for it. */
    abstract int defaultHeight();

    abstract int perPage();

    private int height = -1;

    /** The page's height, from the page catalog (so the text gets the lines a taller page gives it). */
    int height() {
        if (height < 0) height = catalogHeight(id(), defaultHeight());
        return height;
    }

    static int catalogHeight(String id, int fallback) {
        return fallback;
    }

    /** Where clicking opens every row (and what a catalyst's lookup goes through). */
    abstract Rectangle transferRect();

    /** The kept rows. */
    abstract List<Row> rows();

    /** The page's own picture under the stacks (the wells are drawn already). */
    void background(Row r) {}

    /** The page's own words over the stacks (the row's text and age are drawn after). */
    void extras(Row r) {}

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal(titleKey());
    }

    @Override
    public String getOverlayIdentifier() {
        return id();
    }

    @Override
    public String getHandlerId() {
        return id();
    }

    @Override
    public String getGuiTexture() {
        return "valiermagic:textures/gui/nei_parts_light.png"; // never bound: the page draws its own ground
    }

    @Override
    public int recipiesPerPage() {
        return perPage();
    }

    @Override
    public void loadTransferRects() {
        transferRects.add(new RecipeTransferRect(transferRect(), id()));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (id().equals(outputId)) addAll();
        else super.loadCraftingRecipes(outputId, results);
    }

    void addAll() {
        for (Row r : rows()) arecipes.add(new Cached(r));
    }

    void add(Row r) {
        if (r != null) arecipes.add(new Cached(r));
    }

    /** The kept row at {@code i} (a species' index on the per-species pages), or null. */
    Row row(int i) {
        List<Row> rs = rows();
        return i >= 0 && i < rs.size() ? rs.get(i) : null;
    }

    @Override
    public void drawBackground(int recipe) {
        GL11.glColor4f(1f, 1f, 1f, 1f);
        UiTheme.neiCard(166, height()); // the menu theme: a slate card in the dark look, nothing in the light
        Row r = ((Cached) arecipes.get(recipe)).row;
        for (int[] a : r.at) {
            if (a[3] == WELL) UiTheme.neiWell(a[0], a[1]);
            else if (a[3] == BIG) UiTheme.neiBigWell(a[0], a[1]);
        }
        background(r);
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    @Override
    public void drawExtras(int recipe) {
        Row r = ((Cached) arecipes.get(recipe)).row;
        extras(r);
        if (r.text != null) r.text.draw();
    }

    /** Text cut for room shows whole as a tooltip over it. */
    @Override
    public List<String> handleTooltip(GuiRecipe<?> gui, List<String> tip, int recipe) {
        tip = super.handleTooltip(gui, tip, recipe);
        if (!tip.isEmpty() || recipe < 0 || recipe >= arecipes.size()) return tip;
        FaeText t = ((Cached) arecipes.get(recipe)).row.text;
        if (t == null || !t.clipped) return tip;
        Point p = gui.getRecipeMousePosition(recipe);
        if (p != null && t.contains(p.x, p.y)) tip.addAll(t.tip);
        return tip;
    }

    // ---- lang
    static String tr(String key) {
        return StatCollector.translateToLocal(key);
    }

    static String trf(String key, Object... args) {
        return StatCollector.translateToLocalFormatted(key, args);
    }

    /** "in a Meadow biome" to "In a Meadow biome". */
    static String capital(String s) {
        return s == null || s.isEmpty() ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static String join(List<String> parts, String sep) {
        StringBuilder b = new StringBuilder();
        for (String p : parts) {
            if (b.length() > 0) b.append(sep);
            b.append(p);
        }
        return b.toString();
    }
}
