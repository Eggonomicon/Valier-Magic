package com.valier.magic.codex.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.ResearchTab;

/**
 * The research map, drawn in Valier's blend of the two arts: a brass and copper frame with ember-lit runes around the
 * tab's night sky. A header inside the frame shows how much of the tab is learned and a Search box; the tabs run down
 * both sides (the first half on the left, the rest on the right). The map is dragged with the mouse and zoomed with the
 * wheel. Research sit in brass rings, or in a larger crystal-cut frame for the key ones, joined to what they need by
 * curved constellation lines: gold and lit when done, starlight blue when they can be learned next, dim while locked
 * (a "?" for hidden research). Search dims everything that doesn't match and marks the tabs that have matches.
 * Hovering shows the title, the state and how to unlock it; clicking known research opens its pages.
 */
public class GuiResearchMap extends GuiScreen {

    /** Map pixels per grid cell (at zoom 1). */
    static final int CELL = 32;
    /** Header height inside the frame. */
    static final int HEADER = 14;
    /** Where each tab was left (scroll x, y, zoom), for this session; and the last search. */
    static final Map<String, float[]> VIEW = new HashMap<>();
    static String lastQuery = "";

    ResearchTab tab;
    List<Research> research = new ArrayList<>();
    float scrollX, scrollY, zoom = 1F;
    int fx, fy, fw, fh, mx0, my0, mx1, my1, hy0;
    boolean dragging;
    int lastX, lastY;
    Research hovered;
    ResearchTab hoveredTab;
    int minX, minY, maxX, maxY;
    GuiTextField search;

    public GuiResearchMap(String tabId) {
        List<ResearchTab> tabs = Codex.tabs();
        String want = tabId != null ? tabId : ClientResearch.lastTab;
        ResearchTab first = null;
        for (ResearchTab t : tabs) if (t.id.equals(want)) first = t;
        if (first == null && !tabs.isEmpty()) first = tabs.get(0);
        if (first != null) select(first); // (tab is still null here, so no view is saved over the stored one)
    }

    /** Opens tab {@code tabId} centred on grid cell (col, row) at {@code zoom} next time (dev shots, links). */
    public static void centerOn(String tabId, int col, int row, float zoom) {
        VIEW.put(tabId, new float[] { col * CELL, row * CELL, zoom });
    }

    /** Opens the next map with this search typed in (dev shots, links from elsewhere). */
    public static void presetSearch(String query) {
        lastQuery = query == null ? "" : query;
    }

    void select(ResearchTab t) {
        if (tab != null) VIEW.put(tab.id, new float[] { scrollX, scrollY, zoom });
        tab = t;
        ClientResearch.lastTab = t.id;
        research = Codex.inTab(t.id);
        minX = minY = Integer.MAX_VALUE;
        maxX = maxY = Integer.MIN_VALUE;
        for (Research r : research) {
            minX = Math.min(minX, r.col * CELL);
            maxX = Math.max(maxX, r.col * CELL);
            minY = Math.min(minY, r.row * CELL);
            maxY = Math.max(maxY, r.row * CELL);
        }
        if (research.isEmpty()) minX = minY = maxX = maxY = 0;
        float[] v = VIEW.get(t.id);
        if (v != null) {
            scrollX = v[0];
            scrollY = v[1];
            zoom = v[2];
        } else {
            scrollX = (minX + maxX) / 2F;
            scrollY = (minY + maxY) / 2F;
            zoom = 1F;
        }
    }

    @Override
    public void initGui() {
        fw = Math.min(width - 72, 420);
        fh = Math.min(height - 24, 260);
        fx = (width - fw) / 2;
        fy = (height - fh) / 2;
        hy0 = fy + 11;
        mx0 = fx + 11;
        my0 = hy0 + HEADER;
        mx1 = fx + fw - 11;
        my1 = fy + fh - 11;
        Keyboard.enableRepeatEvents(true);
        int sw = Math.min(110, (mx1 - mx0) / 3);
        search = new GuiTextField(fontRendererObj, mx1 - sw - 2, hy0 + 3, sw, 9);
        search.setEnableBackgroundDrawing(false);
        search.setMaxStringLength(32);
        search.setTextColor(0xF0E0C0);
        search.setText(lastQuery);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        if (tab != null) VIEW.put(tab.id, new float[] { scrollX, scrollY, zoom });
        if (search != null) lastQuery = search.getText();
        Keyboard.enableRepeatEvents(false);
    }

    boolean inMap(int x, int y) {
        return x >= mx0 && x < mx1 && y >= my0 && y < my1;
    }

    /** Screen position of map point (x, y). */
    float sx(float x) {
        return (mx0 + mx1) / 2F + (x - scrollX) * zoom;
    }

    float sy(float y) {
        return (my0 + my1) / 2F + (y - scrollY) * zoom;
    }

    String query() {
        return search == null ? ""
            : search.getText()
                .trim()
                .toLowerCase(Locale.ROOT);
    }

    /** Whether research {@code r} matches the search (everything does while it is empty). */
    boolean matches(Research r, String q) {
        if (q.isEmpty()) return true;
        if (r.hidden && Codex.state(ClientResearch.done, r) == Codex.State.LOCKED) return false;
        if (StatCollector.translateToLocal(r.titleKey)
            .toLowerCase(Locale.ROOT)
            .contains(q)) return true;
        try {
            return r.icon != null && r.icon.getDisplayName()
                .toLowerCase(Locale.ROOT)
                .contains(q);
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        drawDefaultBackground();
        if (tab == null) {
            drawCenteredString(
                fontRendererObj,
                StatCollector.translateToLocal("valiermagic.codex.empty"),
                width / 2,
                height / 2,
                0xFFFFFF);
            return;
        }
        if (dragging) {
            if (Mouse.isButtonDown(0)) {
                scrollX -= (mouseX - lastX) / zoom;
                scrollY -= (mouseY - lastY) / zoom;
            } else dragging = false;
        }
        lastX = mouseX;
        lastY = mouseY;
        int margin = 3 * CELL;
        scrollX = Math.max(minX - margin, Math.min(maxX + margin, scrollX));
        scrollY = Math.max(minY - margin, Math.min(maxY + margin, scrollY));
        long now = Minecraft.getSystemTime();
        String q = query();

        hovered = null;
        hoveredTab = null;
        java.util.Set<String> done = ClientResearch.done;

        // The map, clipped to the frame.
        ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int sf = res.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(mx0 * sf, mc.displayHeight - my1 * sf, (mx1 - mx0) * sf, (my1 - my0) * sf);
        drawBackground();
        drawLinks(done, now, q);
        drawNodes(done, now, mouseX, mouseY, q);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        drawTabs(mouseX, mouseY, q);
        // Frame with its ember runes.
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
        mc.getTextureManager()
            .bindTexture(MapStyle.WIDGETS);
        MapStyle.frame(fx, fy, fw, fh);
        MapStyle.runes(fx, fy, fw, fh, now);
        drawHeader(done, q);

        if (hovered != null) drawHoveringText(tooltip(hovered, done), mouseX, mouseY, fontRendererObj);
        else if (hoveredTab != null) {
            List<String> tip = new ArrayList<>();
            tip.add(StatCollector.translateToLocal(hoveredTab.titleKey));
            if (!q.isEmpty()) {
                int n = 0;
                for (Research r : Codex.inTab(hoveredTab.id)) if (matches(r, q)) n++;
                tip.add(
                    EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted("valiermagic.codex.matches", n));
            }
            drawHoveringText(tip, mouseX, mouseY, fontRendererObj);
        }
        super.drawScreen(mouseX, mouseY, partial);
    }

    /** The header strip: learned out of total on the left, the tab's title in the middle, Search on the right. */
    void drawHeader(java.util.Set<String> done, String q) {
        Gui.drawRect(mx0, hy0, mx1, my0, 0xE0140C08);
        Gui.drawRect(mx0, my0 - 1, mx1, my0, 0xFF8A6430);
        int n = 0;
        for (Research r : research) if (done.contains(r.id)) n++;
        String count = StatCollector.translateToLocalFormatted("valiermagic.codex.learned", n, research.size());
        fontRendererObj.drawStringWithShadow(count, mx0 + 4, hy0 + 3, 0xE8D8A8);
        String title = StatCollector.translateToLocal(tab.titleKey);
        int tw = fontRendererObj.getStringWidth(title);
        int sx0 = search.xPosition - 4;
        int room0 = mx0 + 8 + fontRendererObj.getStringWidth(count), mid = (mx0 + mx1) / 2;
        if (mid - tw / 2 > room0 && mid + tw / 2 < sx0)
            fontRendererObj.drawStringWithShadow(title, mid - tw / 2, hy0 + 3, MapStyle.accent(tab.school));
        // the Search box: a dark inlay with a brass edge
        Gui.drawRect(sx0, hy0 + 1, mx1 - 1, my0 - 2, 0xFF8A6430);
        Gui.drawRect(sx0 + 1, hy0 + 2, mx1 - 2, my0 - 3, 0xFF0C0806);
        if (search.getText()
            .isEmpty() && !search.isFocused())
            fontRendererObj.drawString(
                StatCollector.translateToLocal("valiermagic.codex.search"),
                search.xPosition,
                search.yPosition,
                0x806850);
        search.drawTextBox();
    }

    /** The tab's background, tiled, moving at half the map's speed. */
    void drawBackground() {
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager()
            .bindTexture(MapStyle.background(tab));
        double u = (scrollX * 0.5) * zoom, v = (scrollY * 0.5) * zoom;
        MapStyle.quad(mx0, my0, mx1 - mx0, my1 - my0, u, v, (mx1 - mx0), (my1 - my0));
        // A soft dark edge inside the frame.
        drawGradientRect(mx0, my0, mx1, my0 + 12, 0x90000000, 0x00000000);
        drawGradientRect(mx0, my1 - 12, mx1, my1, 0x00000000, 0x90000000);
    }

    void drawLinks(java.util.Set<String> done, long now, String q) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        for (Research r : research) {
            Codex.State s = Codex.state(done, r);
            boolean rMatch = matches(r, q);
            for (String id : r.requires()) {
                Research p = Codex.get(id);
                if (p == null) continue;
                float x1 = sx(r.col * CELL), y1 = sy(r.row * CELL);
                float dim = rMatch ? 1F : 0.25F;
                if (p.tab != r.tab) { // from another tab: a short curl in from the upper left
                    curve(
                        x1 - 22 * zoom,
                        y1 - 14 * zoom,
                        x1 - 6 * zoom,
                        y1 - 20 * zoom,
                        x1,
                        y1,
                        MapStyle.colour(s),
                        (s == Codex.State.LOCKED ? 0.3F : 0.8F) * dim);
                    continue;
                }
                float x0 = sx(p.col * CELL), y0 = sy(p.row * CELL);
                if (!matches(p, q)) dim = 0.25F;
                int c = s == Codex.State.DONE ? MapStyle.DONE
                    : done.contains(p.id) ? MapStyle.AVAILABLE : MapStyle.LOCKED;
                // A gentle bow, to one side or the other, so lines that share a node don't lie on top of each other.
                float dx = x1 - x0, dy = y1 - y0;
                float bow = (((r.id.hashCode() ^ p.id.hashCode()) & 1) == 0 ? 0.16F : -0.16F);
                float cx = (x0 + x1) / 2 - dy * bow, cy = (y0 + y1) / 2 + dx * bow;
                boolean lit = s == Codex.State.DONE || s == Codex.State.AVAILABLE && done.contains(p.id);
                curve(x0, y0, cx, cy, x1, y1, c, (s == Codex.State.LOCKED ? 0.3F : 0.85F) * dim);
                if (lit && dim == 1F) { // a spark running along the line, from the requirement to the research
                    float t = ((now + (r.id.hashCode() & 1023)) % 2400) / 2400F;
                    float[] pt = MapStyle.curve(x0, y0, cx, cy, x1, y1, t);
                    GL11.glPointSize(Math.max(2F, 3F * zoom));
                    MapStyle.glColour(0xFFFFFF, 0.85F * (float) Math.sin(t * Math.PI));
                    GL11.glBegin(GL11.GL_POINTS);
                    GL11.glVertex2f(pt[0], pt[1]);
                    GL11.glEnd();
                }
            }
        }
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** A glowing curve: a wide soft pass, then a thin bright one. */
    void curve(float x0, float y0, float cx, float cy, float x1, float y1, int rgb, float alpha) {
        int steps = 14;
        for (int pass = 0; pass < 2; pass++) {
            GL11.glLineWidth(pass == 0 ? Math.max(2F, 5F * zoom) : Math.max(1F, 1.6F * zoom));
            MapStyle.glColour(rgb, pass == 0 ? alpha * 0.22F : alpha);
            GL11.glBegin(GL11.GL_LINE_STRIP);
            for (int i = 0; i <= steps; i++) {
                float[] pt = MapStyle.curve(x0, y0, cx, cy, x1, y1, i / (float) steps);
                GL11.glVertex2f(pt[0], pt[1]);
            }
            GL11.glEnd();
        }
    }

    void drawNodes(java.util.Set<String> done, long now, int mouseX, int mouseY, String q) {
        float pulse = 0.55F + 0.45F * (float) Math.sin(now / 320.0);
        for (Research r : research) {
            Codex.State s = Codex.state(done, r);
            float cx = sx(r.col * CELL), cy = sy(r.row * CELL);
            if (cx < mx0 - 24 || cx > mx1 + 24 || cy < my0 - 24 || cy > my1 + 24) continue;
            boolean match = matches(r, q);
            int half = r.round ? 18 : 13;
            GL11.glPushMatrix();
            GL11.glTranslatef(cx, cy, 0);
            GL11.glScalef(zoom, zoom, 1);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            mc.getTextureManager()
                .bindTexture(MapStyle.WIDGETS);
            if (s != Codex.State.LOCKED && match) { // glow: gold when done, a pulse of starlight when learnable
                MapStyle.glColour(MapStyle.colour(s), s == Codex.State.DONE ? 0.45F : 0.75F * pulse);
                int g = half + 7;
                MapStyle.quad(-g, -g, 2 * g, 2 * g, 100, 0, 32, 32);
            }
            if (!q.isEmpty() && match) { // a search hit: a bright ring
                MapStyle.glColour(0xFFFFFF, 0.5F + 0.3F * pulse);
                MapStyle.quad(-half - 5, -half - 5, 2 * half + 10, 2 * half + 10, 100, 0, 32, 32);
            }
            float shade = s == Codex.State.LOCKED ? 0.45F : 1F;
            float alpha = match ? 1F : 0.3F;
            GL11.glColor4f(shade, shade, shade, alpha);
            if (r.round) MapStyle.quad(-18, -18, 36, 36, 176, 0, 36, 36); // key research: the crystal-cut frame
            else MapStyle.quad(-13, -13, 26, 26, 48, 0, 26, 26); // the brass ring
            GL11.glColor4f(1, 1, 1, 1);
            if (s == Codex.State.LOCKED && r.hidden) {
                drawCenteredString(fontRendererObj, "?", 0, -4, 0x808090);
            } else if (r.icon != null) {
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                RenderHelper.enableGUIStandardItemLighting();
                itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), r.icon, -8, -8);
                RenderHelper.disableStandardItemLighting();
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glDisable(GL12.GL_RESCALE_NORMAL);
                if (s == Codex.State.LOCKED || !match) {
                    GL11.glDisable(GL11.GL_DEPTH_TEST);
                    GL11.glEnable(GL11.GL_BLEND);
                    Gui.drawRect(-9, -9, 9, 9, match ? 0xA0101018 : 0xC0101018);
                    GL11.glEnable(GL11.GL_DEPTH_TEST);
                }
            }
            GL11.glPopMatrix();
            if (inMap(mouseX, mouseY) && Math.abs(mouseX - cx) <= half * zoom && Math.abs(mouseY - cy) <= half * zoom)
                hovered = r;
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** The tabs: the first half down the left side, the rest down the right. */
    void drawTabs(int mouseX, int mouseY, String q) {
        List<ResearchTab> tabs = Codex.tabs();
        int leftCount = (tabs.size() + 1) / 2;
        for (int i = 0; i < tabs.size(); i++) {
            ResearchTab t = tabs.get(i);
            boolean chosen = t == tab, right = i >= leftCount;
            int row = right ? i - leftCount : i;
            int x = right ? fx + fw - (chosen ? 2 : 6) : fx - (chosen ? 26 : 22), y = fy + 18 + row * 28;
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL11.GL_BLEND);
            mc.getTextureManager()
                .bindTexture(MapStyle.WIDGETS);
            MapStyle.quad(x, y, 28, 24, (right ? 56 : 0) + (chosen ? 28 : 0), 48, 28, 24);
            int stripe = right ? x + 24 : x + 2;
            Gui.drawRect(stripe, y + 2, stripe + 2, y + 22, 0xFF000000 | MapStyle.accent(t.school));
            if (t.icon != null) {
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                RenderHelper.enableGUIStandardItemLighting();
                itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), t.icon, x + 6, y + 4);
                RenderHelper.disableStandardItemLighting();
                GL11.glDisable(GL11.GL_LIGHTING);
            }
            if (!q.isEmpty() && t != tab) { // a dot on tabs that have matches
                boolean any = false;
                for (Research r : Codex.inTab(t.id)) if (matches(r, q)) {
                    any = true;
                    break;
                }
                if (any) {
                    GL11.glDisable(GL11.GL_DEPTH_TEST);
                    int dx = right ? x + 20 : x + 4;
                    Gui.drawRect(dx, y + 3, dx + 4, y + 7, 0xFFFFE080);
                    GL11.glEnable(GL11.GL_DEPTH_TEST);
                }
            }
            if (mouseX >= x && mouseX < x + 28 && mouseY >= y && mouseY < y + 24) hoveredTab = t;
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    List<String> tooltip(Research r, java.util.Set<String> done) {
        List<String> tip = new ArrayList<>();
        Codex.State s = Codex.state(done, r);
        boolean secret = s == Codex.State.LOCKED && r.hidden;
        String title = secret ? "???" : StatCollector.translateToLocal(r.titleKey);
        tip.add(
            (s == Codex.State.DONE ? EnumChatFormatting.GOLD
                : s == Codex.State.AVAILABLE ? EnumChatFormatting.AQUA : EnumChatFormatting.GRAY) + title);
        if (s == Codex.State.DONE)
            tip.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("valiermagic.codex.open"));
        else if (s == Codex.State.AVAILABLE) {
            for (String h : MapStyle.hints(r)) tip.add(EnumChatFormatting.GRAY + h);
        } else {
            List<String> missing = new ArrayList<>();
            for (String id : r.requires()) {
                Research p = Codex.get(id);
                if (p == null || done.contains(id)) continue;
                boolean pSecret = p.hidden && Codex.state(done, p) == Codex.State.LOCKED;
                String name = pSecret ? "???" : StatCollector.translateToLocal(p.titleKey);
                if (p.tab != r.tab) name += " (" + StatCollector.translateToLocal(p.tab.titleKey) + ")";
                missing.add(name);
            }
            tip.add(
                EnumChatFormatting.DARK_GRAY
                    + StatCollector.translateToLocalFormatted("valiermagic.codex.needs", String.join(", ", missing)));
        }
        return tip;
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == Keyboard.KEY_ESCAPE) {
            if (!search.getText()
                .isEmpty()) {
                search.setText("");
                search.setFocused(false);
            } else mc.displayGuiScreen(null);
            return;
        }
        if (search.textboxKeyTyped(c, key)) return;
        if (!search.isFocused() && c >= ' ' && c != 127) { // typing anywhere starts a search
            search.setFocused(true);
            search.textboxKeyTyped(c, key);
            return;
        }
        super.keyTyped(c, key);
    }

    @Override
    public void updateScreen() {
        if (search != null) search.updateCursorCounter();
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        super.mouseClicked(x, y, button);
        search.mouseClicked(x, y, button);
        if (button == 1 && x >= search.xPosition - 4 && x < mx1 && y >= hy0 && y < my0) { // right-click clears it
            search.setText("");
            return;
        }
        if (button != 0) return;
        if (hoveredTab != null && hoveredTab != tab) {
            select(hoveredTab);
            mc.getSoundHandler()
                .playSound(
                    net.minecraft.client.audio.PositionedSoundRecord
                        .func_147674_a(new net.minecraft.util.ResourceLocation("gui.button.press"), 1.0F));
            return;
        }
        if (hovered != null && Codex.state(ClientResearch.done, hovered) == Codex.State.DONE) {
            mc.displayGuiScreen(new GuiResearchPage(hovered, this));
            return;
        }
        if (inMap(x, y)) {
            dragging = true;
            lastX = x;
            lastY = y;
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) zoom = Math.max(0.5F, Math.min(1.5F, zoom + (wheel > 0 ? 0.1F : -0.1F)));
    }

    /** Draws a coloured rectangle in map space; used by the dev shots to mark things. */
    static void rect(double x0, double y0, double x1, double y1, int argb) {
        Tessellator t = Tessellator.instance;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        MapStyle.glColour(argb & 0xFFFFFF, ((argb >>> 24) & 255) / 255F);
        t.startDrawingQuads();
        t.addVertex(x0, y1, 0);
        t.addVertex(x1, y1, 0);
        t.addVertex(x1, y0, 0);
        t.addVertex(x0, y0, 0);
        t.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }
}
