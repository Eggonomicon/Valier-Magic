package com.valier.magic.codex.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;

import cpw.mods.fml.common.Loader;

/**
 * A research's pages as a two-page book spread. Text wraps and runs over as many pages as it needs; a recipe takes a
 * whole spread (drawn by NEI's own handler for the item); a multiblock is shown layer by layer. Arrows (or the arrow
 * keys) turn pages, the back arrow (or Backspace/Escape) returns to the map.
 */
public class GuiResearchPage extends GuiScreen {

    static final int W = 256, H = 180, PAGE_W = 104, PAGE_H = 150, LINE = 10;
    static final int TEXT = 0x2A2018, NOTE = 0x8A5A10, TITLE = 0x3A2A60;

    /** One page of the spread (or a whole spread, for recipes). */
    static final class Leaf {

        final Page page;
        final List<String> lines = new ArrayList<>();
        boolean title, spread;
        int layer;

        Leaf(Page page) {
            this.page = page;
        }
    }

    final Research research;
    final GuiScreen parent;
    final List<Leaf> leaves = new ArrayList<>();
    int spread, wantSpread, bx, by;
    NeiRecipeView recipe;
    boolean recipeLooked;
    ItemStack hoveredStack;

    public GuiResearchPage(Research research, GuiScreen parent) {
        this.research = research;
        this.parent = parent;
    }

    @Override
    public void initGui() {
        bx = (width - W) / 2;
        by = (height - H) / 2;
        if (leaves.isEmpty()) {
            layout();
            spread = Math.max(0, Math.min(spreads() - 1, wantSpread));
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    /** Splits the pages into leaves: the title on the first, text wrapped to the page, recipes on a whole spread. */
    void layout() {
        boolean first = true;
        for (Page p : research.pages()) {
            switch (p.kind) {
                case TEXT:
                case NOTE:
                case ITEM: {
                    String text = p.key == null ? ""
                        : StatCollector.translateToLocal(p.key)
                            .replace("\\n", "\n");
                    if (p.kind == Page.Kind.NOTE) text = EnumChatFormatting.BOLD + StatCollector
                        .translateToLocal("valiermagic.codex.note") + EnumChatFormatting.RESET + " " + text;
                    List<String> lines = new ArrayList<>();
                    for (String para : text.split("\n")) {
                        lines.addAll(fontRendererObj.listFormattedStringToWidth(para, PAGE_W));
                        lines.add("");
                    }
                    if (!lines.isEmpty()) lines.remove(lines.size() - 1);
                    Leaf leaf = new Leaf(p);
                    leaf.title = first;
                    int room = rows(leaf);
                    for (String l : lines) {
                        if (leaf.lines.size() >= room) {
                            leaves.add(leaf);
                            leaf = new Leaf(Page.text(null));
                            if (p.kind == Page.Kind.NOTE) leaf = new Leaf(p);
                            room = rows(leaf);
                        }
                        leaf.lines.add(l);
                    }
                    leaves.add(leaf);
                    first = false;
                    break;
                }
                case RECIPE: {
                    if (leaves.size() % 2 == 1) leaves.add(new Leaf(Page.text(null))); // a spread starts on the left
                    Leaf leaf = new Leaf(p);
                    leaf.spread = true;
                    leaves.add(leaf);
                    leaves.add(new Leaf(p)); // its right half
                    first = false;
                    break;
                }
                default: {
                    Leaf leaf = new Leaf(p);
                    leaf.title = first;
                    leaves.add(leaf);
                    first = false;
                }
            }
        }
        if (leaves.isEmpty()) {
            Leaf l = new Leaf(Page.text(null));
            l.title = true;
            leaves.add(l);
        }
    }

    /** Text rows a leaf has room for. */
    static int rows(Leaf l) {
        int h = PAGE_H - (l.title ? 2 * LINE + 4 : 0);
        if (l.page.kind == Page.Kind.ITEM && l.page.stack != null) h -= 40;
        return h / LINE;
    }

    /** Turns to spread {@code s} (0 = the first), once the pages are laid out. */
    public void showSpread(int s) {
        if (leaves.isEmpty()) wantSpread = s;
        else spread = Math.max(0, Math.min(spreads() - 1, s));
    }

    int spreads() {
        return (leaves.size() + 1) / 2;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        drawDefaultBackground();
        hoveredStack = null;
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
        mc.getTextureManager()
            .bindTexture(MapStyle.BOOK);
        drawTexturedModalRect(bx, by, 0, 0, W, H);
        int left = 2 * spread;
        Leaf a = left < leaves.size() ? leaves.get(left) : null;
        Leaf b = left + 1 < leaves.size() ? leaves.get(left + 1) : null;
        if (a != null && a.spread) drawRecipe(a, mouseX, mouseY);
        else {
            if (a != null) drawLeaf(a, bx + 14, by + 14, mouseX, mouseY);
            if (b != null) drawLeaf(b, bx + 138, by + 14, mouseX, mouseY);
        }
        // Arrows and the page count.
        mc.getTextureManager()
            .bindTexture(MapStyle.BOOK);
        GL11.glColor4f(1, 1, 1, 1);
        if (spread > 0) drawTexturedModalRect(
            bx + 14,
            by + H - 14,
            18,
            over(mouseX, mouseY, bx + 14, by + H - 14, 18, 10) ? 196 : 184,
            18,
            10);
        if (spread < spreads() - 1) drawTexturedModalRect(
            bx + W - 32,
            by + H - 14,
            0,
            over(mouseX, mouseY, bx + W - 32, by + H - 14, 18, 10) ? 196 : 184,
            18,
            10);
        drawTexturedModalRect(bx + 2, by - 18, over(mouseX, mouseY, bx + 2, by - 18, 16, 16) ? 52 : 36, 184, 16, 16);
        String count = (spread + 1) + " / " + spreads();
        fontRendererObj
            .drawString(count, bx + W / 2 - fontRendererObj.getStringWidth(count) / 2, by + H - 13, 0x7A6040);
        if (hoveredStack != null) renderToolTip(hoveredStack, mouseX, mouseY);
        super.drawScreen(mouseX, mouseY, partial);
    }

    static boolean over(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    void drawLeaf(Leaf l, int x, int y, int mouseX, int mouseY) {
        int ty = y;
        if (l.title) {
            String t = StatCollector.translateToLocal(research.titleKey);
            fontRendererObj.drawString(t, x + PAGE_W / 2 - fontRendererObj.getStringWidth(t) / 2, ty, TITLE);
            drawRect(x + 8, ty + 11, x + PAGE_W - 8, ty + 12, 0x60806040);
            ty += 2 * LINE + 4;
        }
        Page p = l.page;
        switch (p.kind) {
            case ITEM:
                if (p.stack != null && l.lines.size() <= rows(l) && leaves.indexOf(l) == firstLeafOf(p)) {
                    GL11.glPushMatrix();
                    GL11.glTranslatef(x + PAGE_W / 2 - 16, ty + 2, 0);
                    GL11.glScalef(2, 2, 1);
                    item(p.stack, 0, 0);
                    GL11.glPopMatrix();
                    if (over(mouseX, mouseY, x + PAGE_W / 2 - 16, ty + 2, 32, 32)) hoveredStack = p.stack;
                    ty += 40;
                }
                text(l, x, ty);
                break;
            case TEXT:
                text(l, x, ty);
                break;
            case NOTE:
                for (int i = 0; i < l.lines.size(); i++)
                    fontRendererObj.drawString(l.lines.get(i), x, ty + i * LINE, NOTE);
                break;
            case MULTIBLOCK:
                drawMultiblock(l, x, ty, mouseX, mouseY);
                break;
            case IMAGE:
                GL11.glColor4f(1, 1, 1, 1);
                mc.getTextureManager()
                    .bindTexture(new ResourceLocation(p.texture));
                int w = Math.min(PAGE_W, p.width), h = p.height * w / Math.max(1, p.width);
                MapStyle.quad(x + (PAGE_W - w) / 2, ty, w, h, 0, 0, 256, 256);
                if (p.key != null) caption(p.key, x, ty + h + 4);
                break;
            default:
        }
    }

    int firstLeafOf(Page p) {
        for (int i = 0; i < leaves.size(); i++) if (leaves.get(i).page == p) return i;
        return -1;
    }

    void text(Leaf l, int x, int y) {
        for (int i = 0; i < l.lines.size(); i++) fontRendererObj.drawString(l.lines.get(i), x, y + i * LINE, TEXT);
    }

    void caption(String key, int x, int y) {
        List<String> lines = fontRendererObj.listFormattedStringToWidth(StatCollector.translateToLocal(key), PAGE_W);
        for (int i = 0; i < lines.size(); i++) fontRendererObj.drawString(lines.get(i), x, y + i * LINE, TEXT);
    }

    void item(ItemStack s, int x, int y) {
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), s, x, y);
        itemRender.renderItemOverlayIntoGUI(fontRendererObj, mc.getTextureManager(), s, x, y);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** One layer of the multiblock as a grid of item icons, with the layer number and arrows to change it. */
    void drawMultiblock(Leaf l, int x, int y, int mouseX, int mouseY) {
        Page p = l.page;
        if (p.layers == null || p.layers.length == 0) return;
        l.layer = Math.max(0, Math.min(p.layers.length - 1, l.layer));
        String[] rows = p.layers[l.layer];
        int cols = 0;
        for (String r : rows) cols = Math.max(cols, r.length());
        int cell = Math.min(18, Math.min(PAGE_W / Math.max(1, cols), 100 / Math.max(1, rows.length)));
        int gx = x + (PAGE_W - cols * cell) / 2;
        for (int r = 0; r < rows.length; r++) for (int c = 0; c < rows[r].length(); c++) {
            ItemStack s = p.legend.get(rows[r].charAt(c));
            int ix = gx + c * cell, iy = y + r * cell;
            drawRect(ix, iy, ix + cell - 1, iy + cell - 1, 0x20403020);
            if (s == null) continue;
            GL11.glPushMatrix();
            GL11.glTranslatef(ix, iy, 0);
            GL11.glScalef(cell / 18F, cell / 18F, 1);
            item(s, 1, 1);
            GL11.glPopMatrix();
            if (over(mouseX, mouseY, ix, iy, cell, cell)) hoveredStack = s;
        }
        int ly = y + rows.length * cell + 4;
        String layer = StatCollector.translateToLocalFormatted("valiermagic.codex.layer", l.layer + 1, p.layers.length);
        fontRendererObj.drawString("<", x + 2, ly, over(mouseX, mouseY, x, ly - 2, 10, 12) ? 0x8A5A10 : TEXT);
        fontRendererObj.drawString(layer, x + PAGE_W / 2 - fontRendererObj.getStringWidth(layer) / 2, ly, TEXT);
        fontRendererObj.drawString(
            ">",
            x + PAGE_W - 8,
            ly,
            over(mouseX, mouseY, x + PAGE_W - 10, ly - 2, 10, 12) ? 0x8A5A10 : TEXT);
        if (p.key != null) caption(p.key, x, ly + LINE + 4);
    }

    void drawRecipe(Leaf l, int mouseX, int mouseY) {
        ItemStack out = l.page.stack;
        int x = bx + 14, y = by + 14;
        String name = out == null ? "?" : out.getDisplayName();
        fontRendererObj.drawString(name, bx + W / 2 - fontRendererObj.getStringWidth(name) / 2, y, TITLE);
        if (out == null) return;
        if (recipe == null && !recipeLooked && Loader.isModLoaded("NotEnoughItems")) {
            recipeLooked = true; // asked once per spread
            recipe = NeiRecipeView.of(out);
        }
        boolean drawn = recipe != null && recipe.draw(this, bx + (W - 166) / 2, y + 18, mouseX, mouseY);
        if (!drawn) {
            GL11.glPushMatrix();
            GL11.glTranslatef(bx + W / 2 - 16, y + 30, 0);
            GL11.glScalef(2, 2, 1);
            item(out, 0, 0);
            GL11.glPopMatrix();
        }
        String hint = StatCollector.translateToLocal("valiermagic.codex.recipe_hint");
        fontRendererObj.drawString(hint, bx + W / 2 - fontRendererObj.getStringWidth(hint) / 2, by + H - 28, 0x7A6040);
        if (!drawn && over(mouseX, mouseY, bx + W / 2 - 16, y + 30, 32, 32)) hoveredStack = out;
        if (recipe != null && recipe.hovered != null) hoveredStack = recipe.hovered;
    }

    @Override
    public void updateScreen() {
        if (recipe != null) recipe.tick();
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        super.mouseClicked(x, y, button);
        if (button != 0) return;
        if (over(x, y, bx + 2, by - 18, 16, 16)) {
            back();
            return;
        }
        if (spread > 0 && over(x, y, bx + 14, by + H - 14, 18, 10)) turn(-1);
        else if (spread < spreads() - 1 && over(x, y, bx + W - 32, by + H - 14, 18, 10)) turn(1);
        else {
            int left = 2 * spread;
            for (int i = left; i <= left + 1 && i < leaves.size(); i++) {
                Leaf l = leaves.get(i);
                if (l.page.kind == Page.Kind.MULTIBLOCK && l.page.layers != null) {
                    int px = i == left ? bx + 14 : bx + 138;
                    if (x >= px && x < px + 12) l.layer = Math.max(0, l.layer - 1);
                    if (x >= px + PAGE_W - 12 && x < px + PAGE_W)
                        l.layer = Math.min(l.page.layers.length - 1, l.layer + 1);
                }
                if (l.spread && hoveredStack != null && Loader.isModLoaded("NotEnoughItems"))
                    NeiRecipeView.open(hoveredStack);
            }
        }
    }

    void turn(int d) {
        spread = Math.max(0, Math.min(spreads() - 1, spread + d));
        recipe = null;
        recipeLooked = false;
        mc.getSoundHandler()
            .playSound(
                net.minecraft.client.audio.PositionedSoundRecord
                    .func_147674_a(new ResourceLocation("gui.button.press"), 1.4F));
    }

    void back() {
        mc.displayGuiScreen(parent);
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_BACK) back();
        else if (key == Keyboard.KEY_LEFT) turn(-1);
        else if (key == Keyboard.KEY_RIGHT) turn(1);
    }
}
