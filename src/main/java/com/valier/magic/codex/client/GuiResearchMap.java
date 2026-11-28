package com.valier.magic.codex.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.ResearchTab;

/**
 * The research map. Tabs down the left; the map is dragged with the mouse and zoomed with the wheel. Research are
 * framed icons (round for key research) joined to what they need by constellation-style lines: gold when done,
 * starlight blue when they can be unlocked next, grey while locked (with a "?" for hidden research). Hovering shows
 * the title, the state and how to unlock it; clicking done research opens its pages.
 */
public class GuiResearchMap extends GuiScreen {

    /** Map pixels per grid cell (at zoom 1). */
    static final int CELL = 32;
    /** Where each tab was left (scroll x, y, zoom), for this session. */
    static final Map<String, float[]> VIEW = new HashMap<>();

    ResearchTab tab;
    List<Research> research = new ArrayList<>();
    float scrollX, scrollY, zoom = 1F;
    int fx, fy, fw, fh, mx0, my0, mx1, my1;
    boolean dragging;
    int lastX, lastY;
    Research hovered;
    ResearchTab hoveredTab;
    int minX, minY, maxX, maxY;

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
        fw = Math.min(width - 56, 400);
        fh = Math.min(height - 34, 250);
        fx = (width - fw) / 2 + 14;
        fy = (height - fh) / 2 + 8;
        mx0 = fx + 7;
        my0 = fy + 7;
        mx1 = fx + fw - 7;
        my1 = fy + fh - 7;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        if (tab != null) VIEW.put(tab.id, new float[] { scrollX, scrollY, zoom });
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

        hovered = null;
        hoveredTab = null;
        java.util.Set<String> done = ClientResearch.done;

        // The map, clipped to the frame.
        ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int sf = res.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(mx0 * sf, mc.displayHeight - my1 * sf, (mx1 - mx0) * sf, (my1 - my0) * sf);
        drawBackground();
        drawLinks(done, now);
        drawNodes(done, now, mouseX, mouseY);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        // Frame, title, progress.
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
        mc.getTextureManager()
            .bindTexture(MapStyle.WIDGETS);
        MapStyle.frame(fx, fy, fw, fh);
        String title = StatCollector.translateToLocal(tab.titleKey);
        drawCenteredString(fontRendererObj, title, fx + fw / 2, fy - 10, MapStyle.accent(tab.school));
        int n = 0;
        for (Research r : research) if (done.contains(r.id)) n++;
        String count = n + " / " + research.size();
        fontRendererObj
            .drawStringWithShadow(count, mx1 - fontRendererObj.getStringWidth(count) - 3, my1 - 11, 0xC8B890);
        drawTabs(mouseX, mouseY);

        if (hovered != null) drawHoveringText(tooltip(hovered, done), mouseX, mouseY, fontRendererObj);
        else if (hoveredTab != null) {
            List<String> tip = new ArrayList<>();
            tip.add(StatCollector.translateToLocal(hoveredTab.titleKey));
            drawHoveringText(tip, mouseX, mouseY, fontRendererObj);
        }
        super.drawScreen(mouseX, mouseY, partial);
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

    void drawLinks(java.util.Set<String> done, long now) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        for (Research r : research) {
            Codex.State s = Codex.state(done, r);
            for (String id : r.requires()) {
                Research p = Codex.get(id);
                if (p == null) continue;
                float x1 = sx(r.col * CELL), y1 = sy(r.row * CELL);
                if (p.tab != r.tab) { // from another tab: a short stub up and to the left
                    line(
                        x1 - 18 * zoom,
                        y1 - 18 * zoom,
                        x1,
                        y1,
                        MapStyle.colour(s),
                        s == Codex.State.LOCKED ? 0.35F : 0.8F);
                    continue;
                }
                float x0 = sx(p.col * CELL), y0 = sy(p.row * CELL);
                int c = s == Codex.State.DONE ? MapStyle.DONE
                    : done.contains(p.id) ? MapStyle.AVAILABLE : MapStyle.LOCKED;
                line(x0, y0, x1, y1, c, s == Codex.State.LOCKED ? 0.35F : 0.85F);
                if (s == Codex.State.DONE || s == Codex.State.AVAILABLE && done.contains(p.id)) {
                    // A spark running from the requirement to the research.
                    float t = ((now + (r.id.hashCode() & 1023)) % 2400) / 2400F;
                    float px = x0 + (x1 - x0) * t, py = y0 + (y1 - y0) * t;
                    GL11.glPointSize(Math.max(2F, 3F * zoom));
                    MapStyle.glColour(0xFFFFFF, 0.8F * (float) Math.sin(t * Math.PI));
                    GL11.glBegin(GL11.GL_POINTS);
                    GL11.glVertex2f(px, py);
                    GL11.glEnd();
                }
            }
        }
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }

    void line(float x0, float y0, float x1, float y1, int rgb, float alpha) {
        GL11.glLineWidth(Math.max(2F, 5F * zoom));
        MapStyle.glColour(rgb, alpha * 0.22F);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(x0, y0);
        GL11.glVertex2f(x1, y1);
        GL11.glEnd();
        GL11.glLineWidth(Math.max(1F, 1.6F * zoom));
        MapStyle.glColour(rgb, alpha);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(x0, y0);
        GL11.glVertex2f(x1, y1);
        GL11.glEnd();
    }

    void drawNodes(java.util.Set<String> done, long now, int mouseX, int mouseY) {
        float pulse = 0.55F + 0.45F * (float) Math.sin(now / 320.0);
        for (Research r : research) {
            Codex.State s = Codex.state(done, r);
            float cx = sx(r.col * CELL), cy = sy(r.row * CELL);
            if (cx < mx0 - 20 || cx > mx1 + 20 || cy < my0 - 20 || cy > my1 + 20) continue;
            GL11.glPushMatrix();
            GL11.glTranslatef(cx, cy, 0);
            GL11.glScalef(zoom, zoom, 1);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            mc.getTextureManager()
                .bindTexture(MapStyle.WIDGETS);
            if (s != Codex.State.LOCKED) { // glow: gold when done, a pulse of starlight when it can be unlocked
                MapStyle.glColour(MapStyle.colour(s), s == Codex.State.DONE ? 0.45F : 0.75F * pulse);
                MapStyle.quad(-20, -20, 40, 40, 100, 0, 32, 32);
            }
            float shade = s == Codex.State.LOCKED ? 0.45F : 1F;
            GL11.glColor4f(shade, shade, shade, 1F);
            MapStyle.quad(-13, -13, 26, 26, r.round ? 74 : 48, 0, 26, 26);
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
                if (s == Codex.State.LOCKED) {
                    GL11.glDisable(GL11.GL_DEPTH_TEST);
                    Gui.drawRect(-9, -9, 9, 9, 0xA0101018);
                    GL11.glEnable(GL11.GL_DEPTH_TEST);
                }
            }
            GL11.glPopMatrix();
            if (inMap(mouseX, mouseY) && Math.abs(mouseX - cx) <= 13 * zoom && Math.abs(mouseY - cy) <= 13 * zoom)
                hovered = r;
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    void drawTabs(int mouseX, int mouseY) {
        List<ResearchTab> tabs = Codex.tabs();
        for (int i = 0; i < tabs.size(); i++) {
            ResearchTab t = tabs.get(i);
            boolean chosen = t == tab;
            int x = fx - (chosen ? 27 : 23), y = fy + 10 + i * 27;
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL11.GL_BLEND);
            mc.getTextureManager()
                .bindTexture(MapStyle.WIDGETS);
            MapStyle.quad(x, y, 28, 24, chosen ? 28 : 0, 48, 28, 24);
            Gui.drawRect(x + 2, y + 2, x + 4, y + 22, 0xFF000000 | MapStyle.accent(t.school));
            if (t.icon != null) {
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                RenderHelper.enableGUIStandardItemLighting();
                itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), t.icon, x + 7, y + 4);
                RenderHelper.disableStandardItemLighting();
                GL11.glDisable(GL11.GL_LIGHTING);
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
    protected void mouseClicked(int x, int y, int button) {
        super.mouseClicked(x, y, button);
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
