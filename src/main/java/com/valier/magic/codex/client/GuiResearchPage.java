package com.valier.magic.codex.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.School;

import cpw.mods.fml.common.Loader;

/**
 * A research's pages as an open book: parchment pages with brass corners, page-turn arrows in the bottom corners.
 * <ul>
 * <li><b>Text</b> wraps and runs over as many pages as it needs. A paragraph {@code ## Heading} is a bold underlined
 * heading, {@code ---} a divider flourish. The entry's title sits between two flourishes on its first page.</li>
 * <li><b>Links:</b> another research's title named in the text is a link (once per entry), and so is
 * {@code [[research.id]]} or {@code [[research.id|words]]}; known research opens on a click (Backspace comes back
 * here),
 * unknown research says it isn't learned yet. Links take the colour of their art: starlight blue, ember, brass.</li>
 * <li><b>Recipes</b> take one page: the recipe type as its title, the result in a turning halo, the ingredients below
 * on the page's grid lines, and a note from the school (a starlight cost, say). Any recipe NEI knows is drawn this
 * way (crafting, the altars, Embers' machines, GregTech's); clicking an item opens NEI.</li>
 * <li><b>Multiblocks</b> layer by layer; <b>images</b> with a caption.</li>
 * </ul>
 * Arrows (or the arrow keys) turn pages; the back arrow (or Backspace/Escape) returns to the map or the entry before.
 */
public class GuiResearchPage extends GuiScreen {

    static final int W = 256, H = 180, PAGE_W = 104, PAGE_H = 150, LINE = 10;
    static final int TEXT = 0x2A2018, NOTE = 0x8A5A10, TITLE = 0x3A2A60, FAINT = 0x7A6040;

    /** A word on a line: its text (with any style codes it carries), its width and the research it links to. */
    static final class Word {

        final String text;
        final Research link;
        final int width;
        /** Set straight after the word before, with no space (punctuation after a link). */
        final boolean glue;

        Word(String text, Research link, int width, boolean glue) {
            this.text = text;
            this.link = link;
            this.width = width;
            this.glue = glue;
        }
    }

    /** A laid-out line: plain words, a heading, a divider or a blank. */
    static final class Line {

        static final int TEXT = 0, HEADING = 1, DIVIDER = 2, BLANK = 3;
        final int kind;
        final List<Word> words = new ArrayList<>();
        String heading;

        Line(int kind) {
            this.kind = kind;
        }
    }

    /** One page of the spread. */
    static final class Leaf {

        final Page page;
        final List<Line> lines = new ArrayList<>();
        boolean title;
        int layer;
        NeiRecipeView view;
        boolean looked;

        Leaf(Page page) {
            this.page = page;
        }
    }

    /** A link's place on screen this frame. */
    static final class Box {

        final int x, y, w;
        final Research link;

        Box(int x, int y, int w, Research link) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.link = link;
        }
    }

    final Research research;
    final GuiScreen parent;
    final List<Leaf> leaves = new ArrayList<>();
    final List<Box> boxes = new ArrayList<>();
    final Set<String> linked = new HashSet<>();
    int spread, wantSpread, bx, by;
    ItemStack hoveredStack;
    Research hoveredLink;
    boolean hoveredRecipeStack;
    /** A custom page's tooltip for the hovered area (fluids, costs). */
    List<String> hoveredLines;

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

    // ---- layout

    /**
     * Splits the pages into leaves: the title on the first, text wrapped to the page, a recipe on a page of its own.
     */
    void layout() {
        boolean first = true;
        linked.add(research.id);
        for (Page p : research.pages()) {
            switch (p.kind) {
                case TEXT:
                case NOTE:
                case ITEM: {
                    String text = p.key == null ? ""
                        : StatCollector.translateToLocal(p.key)
                            .replace("\\n", "\n");
                    String style = "";
                    if (p.kind == Page.Kind.NOTE) text = EnumChatFormatting.BOLD + StatCollector
                        .translateToLocal("valiermagic.codex.note") + EnumChatFormatting.RESET + " " + text;
                    List<Line> lines = new ArrayList<>();
                    for (String para : text.split("\n")) {
                        String t = para.trim();
                        if (t.equals("---")) lines.add(new Line(Line.DIVIDER));
                        else if (t.startsWith("## ")) {
                            for (String h : fontRendererObj.listFormattedStringToWidth(
                                EnumChatFormatting.BOLD.toString() + EnumChatFormatting.UNDERLINE + t.substring(3),
                                PAGE_W)) {
                                Line l = new Line(Line.HEADING);
                                l.heading = h;
                                lines.add(l);
                            }
                        } else lines.addAll(wrap(Links.segments(para, linked), style));
                        lines.add(new Line(Line.BLANK));
                    }
                    if (!lines.isEmpty()) lines.remove(lines.size() - 1);
                    Leaf leaf = new Leaf(p);
                    leaf.title = first;
                    int room = rows(leaf);
                    for (Line l : lines) {
                        if (leaf.lines.size() >= room) {
                            leaves.add(leaf);
                            leaf = new Leaf(p.kind == Page.Kind.NOTE ? p : Page.text(null));
                            room = rows(leaf);
                            if (l.kind == Line.BLANK) continue; // no blank line at the top of a page
                        }
                        leaf.lines.add(l);
                    }
                    leaves.add(leaf);
                    first = false;
                    break;
                }
                default: {
                    Leaf leaf = new Leaf(p);
                    leaf.title = first && p.kind != Page.Kind.RECIPE;
                    if (first && p.kind == Page.Kind.RECIPE) { // a title page first, so the entry is named
                        Leaf t = new Leaf(Page.text(null));
                        t.title = true;
                        leaves.add(t);
                    }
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

    /** Wraps segments (text with its link) into lines of words, carrying style codes from word to word. */
    List<Line> wrap(List<Links.Segment> segs, String style) {
        List<Line> out = new ArrayList<>();
        Line line = new Line(Line.TEXT);
        int x = 0, space = fontRendererObj.getStringWidth(" ");
        boolean spaceBefore = true; // whether the text before this point ended in a space
        for (Links.Segment seg : segs) {
            String[] words = seg.text.split(" ", -1);
            for (int i = 0; i < words.length; i++) {
                String w = words[i];
                if (w.isEmpty()) {
                    spaceBefore = true;
                    continue;
                }
                boolean glue = i == 0 && !spaceBefore && x > 0;
                String styled = style + w;
                int ww = fontRendererObj.getStringWidth(styled);
                if (x > 0 && x + (glue ? 0 : space) + ww > PAGE_W) {
                    out.add(line);
                    line = new Line(Line.TEXT);
                    x = 0;
                    glue = false;
                }
                line.words.add(new Word(styled, seg.link, ww, glue));
                x += (x > 0 && !glue ? space : 0) + ww;
                style = formatAtEnd(styled);
                spaceBefore = i < words.length - 1;
            }
        }
        if (!line.words.isEmpty() || out.isEmpty()) out.add(line);
        return out;
    }

    /** The style codes still in force at the end of {@code s} (a colour or reset clears the formats before it). */
    static String formatAtEnd(String s) {
        String colour = "";
        StringBuilder fmt = new StringBuilder();
        for (int i = 0; i + 1 < s.length(); i++) {
            if (s.charAt(i) != '§') continue;
            char c = Character.toLowerCase(s.charAt(i + 1));
            if ("0123456789abcdef".indexOf(c) >= 0) {
                colour = "§" + c;
                fmt.setLength(0);
            } else if (c == 'r') {
                colour = "";
                fmt.setLength(0);
            } else if ("klmno".indexOf(c) >= 0) fmt.append('§')
                .append(c);
            i++;
        }
        return colour + fmt;
    }

    /** Text rows a leaf has room for. */
    static int rows(Leaf l) {
        int h = PAGE_H - (l.title ? 2 * LINE + 8 : 0);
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

    // ---- drawing

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        drawDefaultBackground();
        hoveredStack = null;
        hoveredLink = null;
        hoveredRecipeStack = false;
        hoveredLines = null;
        boxes.clear();
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
        mc.getTextureManager()
            .bindTexture(MapStyle.BOOK);
        drawTexturedModalRect(bx, by, 0, 0, W, H);
        int left = 2 * spread;
        if (left < leaves.size()) drawLeaf(leaves.get(left), bx + 14, by + 14, mouseX, mouseY);
        if (left + 1 < leaves.size()) drawLeaf(leaves.get(left + 1), bx + 138, by + 14, mouseX, mouseY);
        // Arrows in the bottom corners, the back arrow above the book, the page count.
        mc.getTextureManager()
            .bindTexture(MapStyle.BOOK);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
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
        fontRendererObj.drawString(count, bx + W / 2 - fontRendererObj.getStringWidth(count) / 2, by + H - 13, FAINT);
        if (hoveredStack != null) renderToolTip(hoveredStack, mouseX, mouseY);
        else if (hoveredLink != null) drawHoveringText(linkTip(hoveredLink), mouseX, mouseY, fontRendererObj);
        else if (hoveredLines != null) drawHoveringText(hoveredLines, mouseX, mouseY, fontRendererObj);
        super.drawScreen(mouseX, mouseY, partial);
    }

    List<String> linkTip(Research r) {
        List<String> tip = new ArrayList<>();
        Codex.State s = Codex.state(ClientResearch.done, r);
        boolean secret = s == Codex.State.LOCKED && r.hidden;
        tip.add(
            (s == Codex.State.DONE ? EnumChatFormatting.GOLD : EnumChatFormatting.GRAY)
                + (secret ? "???" : StatCollector.translateToLocal(r.titleKey)));
        tip.add(
            EnumChatFormatting.DARK_GRAY + StatCollector
                .translateToLocal(s == Codex.State.DONE ? "valiermagic.codex.open" : "valiermagic.codex.not_learned"));
        return tip;
    }

    static boolean over(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** The art's link colour, dark enough to read on parchment. */
    static int linkColour(Research r) {
        School s = r.tab == null ? null : r.tab.school;
        return s == School.SORCERY ? 0x2C4AA8 : s == School.EMBERS ? 0xA4481A : 0x80601A;
    }

    void flourish(int cx, int y, boolean small) {
        mc.getTextureManager()
            .bindTexture(MapStyle.BOOK);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
        if (small) drawTexturedModalRect(cx - 16, y, 124, 194, 32, 8);
        else drawTexturedModalRect(cx - 48, y, 124, 184, 96, 8);
    }

    void drawLeaf(Leaf l, int x, int y, int mouseX, int mouseY) {
        int ty = y;
        if (l.title) { // the title between two flourishes, each line clear of the text
            flourish(x + PAGE_W / 2, ty - 6, false);
            String t = StatCollector.translateToLocal(research.titleKey);
            int tw = fontRendererObj.getStringWidth(t);
            if (tw > PAGE_W) {
                GL11.glPushMatrix();
                float k = PAGE_W / (float) tw;
                GL11.glTranslatef(x + PAGE_W / 2F, ty + 7, 0);
                GL11.glScalef(k, k, 1);
                fontRendererObj.drawString(t, -tw / 2, -4, TITLE);
                GL11.glPopMatrix();
            } else fontRendererObj.drawString(t, x + PAGE_W / 2 - tw / 2, ty + 3, TITLE);
            flourish(x + PAGE_W / 2, ty + 12, false);
            ty += 2 * LINE + 8;
        }
        Page p = l.page;
        switch (p.kind) {
            case ITEM:
                if (p.stack != null && leaves.indexOf(l) == firstLeafOf(p)) {
                    GL11.glPushMatrix();
                    GL11.glTranslatef(x + PAGE_W / 2 - 16, ty + 2, 0);
                    GL11.glScalef(2, 2, 1);
                    item(p.stack, 0, 0);
                    GL11.glPopMatrix();
                    if (over(mouseX, mouseY, x + PAGE_W / 2 - 16, ty + 2, 32, 32)) hoveredStack = p.stack;
                    ty += 40;
                }
                text(l, x, ty, TEXT, mouseX, mouseY);
                break;
            case TEXT:
                text(l, x, ty, TEXT, mouseX, mouseY);
                break;
            case NOTE:
                text(l, x, ty, NOTE, mouseX, mouseY);
                break;
            case RECIPE:
                drawRecipe(l, x, ty, mouseX, mouseY);
                break;
            case MULTIBLOCK:
                drawMultiblock(l, x, ty, mouseX, mouseY);
                break;
            case CUSTOM: {
                CodexPages.PageRenderer r = CodexPages.get(p.type);
                if (r == null) {
                    caption("valiermagic.codex.recipe_none", x, ty);
                    break;
                }
                try {
                    r.draw(new PageKit(this, mouseX, mouseY), p, x, ty, PAGE_W, PAGE_H - (ty - y));
                } catch (Throwable t) {
                    caption("valiermagic.codex.recipe_none", x, ty);
                }
                GL11.glColor4f(1, 1, 1, 1);
                break;
            }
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

    /** Draws a leaf's lines: words in the page colour, links in their art's colour (underlined when hovered). */
    void text(Leaf l, int x, int y, int colour, int mouseX, int mouseY) {
        int space = fontRendererObj.getStringWidth(" ");
        for (int i = 0; i < l.lines.size(); i++) {
            Line line = l.lines.get(i);
            int ly = y + i * LINE;
            switch (line.kind) {
                case Line.HEADING:
                    fontRendererObj.drawString(
                        line.heading,
                        x + PAGE_W / 2 - fontRendererObj.getStringWidth(line.heading) / 2,
                        ly,
                        TITLE);
                    break;
                case Line.DIVIDER:
                    flourish(x + PAGE_W / 2, ly + 1, true);
                    break;
                case Line.TEXT: {
                    int wx = x;
                    boolean firstWord = true;
                    for (Word w : line.words) {
                        if (!firstWord && !w.glue) wx += space;
                        firstWord = false;
                        if (w.link != null) {
                            boolean hot = over(mouseX, mouseY, wx, ly - 1, w.width, LINE);
                            fontRendererObj.drawString(
                                EnumChatFormatting.getTextWithoutFormattingCodes(w.text),
                                wx,
                                ly,
                                linkColour(w.link));
                            if (hot) {
                                drawRect(wx, ly + 8, wx + w.width, ly + 9, 0xFF000000 | linkColour(w.link));
                                hoveredLink = w.link;
                            }
                            boxes.add(new Box(wx, ly, w.width, w.link));
                        } else fontRendererObj.drawString(w.text, wx, ly, colour);
                        wx += w.width;
                    }
                    break;
                }
                default:
            }
        }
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
        fontRendererObj.drawString("<", x + 2, ly, over(mouseX, mouseY, x, ly - 2, 10, 12) ? NOTE : TEXT);
        fontRendererObj.drawString(layer, x + PAGE_W / 2 - fontRendererObj.getStringWidth(layer) / 2, ly, TEXT);
        fontRendererObj
            .drawString(">", x + PAGE_W - 8, ly, over(mouseX, mouseY, x + PAGE_W - 10, ly - 2, 10, 12) ? NOTE : TEXT);
        if (p.key != null) caption(p.key, x, ly + LINE + 4);
    }

    /**
     * A recipe on one page: the recipe type as its title with a small flourish, the result in a turning halo, the
     * ingredients below (on the page's grid lines when they sit in a crafting grid), the school's note, and the hint.
     */
    void drawRecipe(Leaf l, int x, int y, int mouseX, int mouseY) {
        ItemStack out = l.page.stack;
        if (out == null) return;
        if (l.view == null && !l.looked && Loader.isModLoaded("NotEnoughItems")) {
            l.looked = true; // asked once
            l.view = NeiRecipeView.of(out, l.page.type);
        }
        String type = l.view != null ? l.view.name() : null;
        if (type == null || type.isEmpty()) type = StatCollector.translateToLocal("valiermagic.codex.recipe");
        if (fontRendererObj.getStringWidth(type) > PAGE_W) type = fontRendererObj.trimStringToWidth(type, PAGE_W);
        fontRendererObj.drawString(type, x + PAGE_W / 2 - fontRendererObj.getStringWidth(type) / 2, y, TITLE);
        flourish(x + PAGE_W / 2, y + 10, true);
        halo(out, x + PAGE_W / 2, y + 38, mouseX, mouseY);
        int gy = y + 66;
        boolean drawn = l.view != null && drawIngredients(l.view, x, gy, mouseX, mouseY);
        if (!drawn) {
            String none = StatCollector.translateToLocal("valiermagic.codex.recipe_none");
            caption(none, x, gy);
        }
        String note = Codex.recipeNote(out);
        int ny = y + PAGE_H - 30;
        if (note != null) {
            List<String> lines = fontRendererObj.listFormattedStringToWidth(note, PAGE_W);
            for (int i = 0; i < lines.size() && i < 2; i++) fontRendererObj.drawString(
                lines.get(i),
                x + PAGE_W / 2 - fontRendererObj.getStringWidth(lines.get(i)) / 2,
                ny + i * LINE,
                NOTE);
        }
        if (Loader.isModLoaded("NotEnoughItems")) {
            String hint = StatCollector.translateToLocal("valiermagic.codex.recipe_hint");
            GL11.glPushMatrix();
            GL11.glTranslatef(x + PAGE_W / 2F, y + PAGE_H - 9, 0);
            GL11.glScalef(0.75F, 0.75F, 1);
            fontRendererObj.drawString(hint, -fontRendererObj.getStringWidth(hint) / 2, 0, FAINT);
            GL11.glPopMatrix();
        }
    }

    /** An item in the book's turning halo, centred on (hx, hy); hovering it shows its tooltip. */
    void halo(ItemStack out, int hx, int hy, int mouseX, int mouseY) {
        mc.getTextureManager()
            .bindTexture(MapStyle.BOOK);
        GL11.glPushMatrix();
        GL11.glTranslatef(hx, hy, 0);
        GL11.glRotatef((mc.theWorld == null ? 0 : mc.theWorld.getTotalWorldTime() % 720) * 0.5F, 0, 0, 1);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 0.9F);
        MapStyle.quad(-21, -21, 42, 42, 72, 184, 48, 48);
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
        if (out == null) return;
        item(out, hx - 8, hy - 8);
        if (over(mouseX, mouseY, hx - 8, hy - 8, 16, 16)) {
            hoveredStack = out;
            hoveredRecipeStack = true;
        }
    }

    /** The recipe's ingredients, fitted to the page; false if there are none to show. */
    boolean drawIngredients(NeiRecipeView v, int x, int y, int mouseX, int mouseY) {
        List<NeiRecipeView.Slot> in = v.inputs();
        if (in == null || in.isEmpty()) return false;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (NeiRecipeView.Slot ps : in) {
            minX = Math.min(minX, ps.x);
            minY = Math.min(minY, ps.y);
            maxX = Math.max(maxX, ps.x + 18);
            maxY = Math.max(maxY, ps.y + 18);
        }
        int bw = maxX - minX, bh = maxY - minY;
        float k = Math.min(1F, Math.min(PAGE_W / (float) bw, 64F / bh));
        float gx = x + (PAGE_W - bw * k) / 2F, gy = y;
        boolean grid = bw <= 54 && bh <= 54;
        for (NeiRecipeView.Slot ps : in) grid &= (ps.x - minX) % 18 == 0 && (ps.y - minY) % 18 == 0;
        if (grid) { // the crafting grid's inner lines, drawn on the page
            int cols = Math.max(1, bw / 18), rows = Math.max(1, bh / 18);
            if (cols == 1 && rows == 1) cols = rows = 1;
            for (int c = 1; c < Math.max(cols, 3) && cols > 1; c++) drawRect(
                (int) (gx + c * 18 * k) - 1,
                (int) gy - 2,
                (int) (gx + c * 18 * k),
                (int) (gy + bh * k) + 1,
                0x70604020);
            for (int r = 1; r < Math.max(rows, 3) && rows > 1; r++) drawRect(
                (int) gx - 2,
                (int) (gy + r * 18 * k) - 1,
                (int) (gx + bw * k) + 1,
                (int) (gy + r * 18 * k),
                0x70604020);
        }
        for (NeiRecipeView.Slot ps : in) {
            float ix = gx + (ps.x - minX) * k, iy = gy + (ps.y - minY) * k;
            if (!grid) drawRect((int) ix - 1, (int) iy - 1, (int) (ix + 17 * k), (int) (iy + 17 * k), 0x24503818);
            GL11.glPushMatrix();
            GL11.glTranslatef(ix, iy, 0);
            GL11.glScalef(k, k, 1);
            item(ps.item, 0, 0);
            GL11.glPopMatrix();
            if (over(mouseX, mouseY, (int) ix, (int) iy, (int) (16 * k) + 1, (int) (16 * k) + 1)) {
                hoveredStack = ps.item;
                hoveredRecipeStack = true;
            }
        }
        return true;
    }

    @Override
    public void updateScreen() {
        int left = 2 * spread;
        for (int i = left; i <= left + 1 && i < leaves.size(); i++)
            if (leaves.get(i).view != null) leaves.get(i).view.tick();
    }

    // ---- input

    @Override
    protected void mouseClicked(int x, int y, int button) {
        super.mouseClicked(x, y, button);
        if (button != 0) return;
        if (over(x, y, bx + 2, by - 18, 16, 16)) {
            back();
            return;
        }
        if (spread > 0 && over(x, y, bx + 14, by + H - 14, 18, 10)) {
            turn(-1);
            return;
        }
        if (spread < spreads() - 1 && over(x, y, bx + W - 32, by + H - 14, 18, 10)) {
            turn(1);
            return;
        }
        if (hoveredLink != null) {
            if (Codex.state(ClientResearch.done, hoveredLink) == Codex.State.DONE) {
                mc.displayGuiScreen(new GuiResearchPage(hoveredLink, this));
                sound(1.2F);
            } else sound(0.6F);
            return;
        }
        if (hoveredRecipeStack && hoveredStack != null && Loader.isModLoaded("NotEnoughItems")) {
            NeiRecipeView.open(hoveredStack);
            return;
        }
        int left = 2 * spread;
        for (int i = left; i <= left + 1 && i < leaves.size(); i++) {
            Leaf l = leaves.get(i);
            if (l.page.kind == Page.Kind.MULTIBLOCK && l.page.layers != null) {
                int px = i == left ? bx + 14 : bx + 138;
                if (x >= px && x < px + 12) l.layer = Math.max(0, l.layer - 1);
                if (x >= px + PAGE_W - 12 && x < px + PAGE_W) l.layer = Math.min(l.page.layers.length - 1, l.layer + 1);
            }
        }
    }

    void sound(float pitch) {
        mc.getSoundHandler()
            .playSound(
                net.minecraft.client.audio.PositionedSoundRecord
                    .func_147674_a(new ResourceLocation("gui.button.press"), pitch));
    }

    void turn(int d) {
        int was = spread;
        spread = Math.max(0, Math.min(spreads() - 1, spread + d));
        if (spread != was) sound(1.4F);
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
