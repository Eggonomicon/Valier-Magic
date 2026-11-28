package com.valier.magic.embers.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.valier.magic.embers.codex.CodexPages;

/**
 * The Ancient Codex: a contents page of Embers' groups and entries (Embers' codex_index art), and entry pages with the
 * Embers text plus any Valier note (codex_normal art). Click an entry to open it; click the page or press Esc to go
 * back.
 */
public class GuiCodex extends GuiScreen {

    private static final ResourceLocation INDEX = new ResourceLocation(
        "valiermagic",
        "textures/gui/embers/codex_index.png");
    private static final ResourceLocation PAGE = new ResourceLocation(
        "valiermagic",
        "textures/gui/embers/codex_normal.png");
    private String open; // entry id, or null for the contents
    private int scroll, indexScroll;
    private final List<int[]> hits = new ArrayList<>(); // x0, y0, x1, y1, category, entry

    public GuiCodex() {}

    /** Opened on one entry (the dev client's screenshots). */
    public GuiCodex(String entry) {
        open = entry;
    }

    @Override
    public void initGui() {
        sound("item.codex.open");
    }

    @Override
    public void onGuiClosed() {
        sound("item.codex.close");
    }

    private void sound(String name) {
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("valiermagic", "embers." + name), 1f));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        int x = width / 2 - 96, y = height / 2 - 128;
        GL11.glColor4f(1, 1, 1, 1);
        mc.renderEngine.bindTexture(open == null ? INDEX : PAGE);
        drawTexturedModalRect(x, y, 0, 0, 192, 256);
        hits.clear();
        if (open == null) {
            int ly = y + 24;
            centered(StatCollector.translateToLocal("item.valiermagic.codex.name"), x + 96, ly, 0xFFC860);
            // rows: {category, entry} (entry 0 = the category's heading, -1 = a gap), 19 shown, scrolled by the wheel
            List<int[]> rows = new ArrayList<>();
            for (int c = 0; c < CodexPages.CATEGORIES.length; c++) {
                if (c > 0) rows.add(new int[] { c, -1 });
                for (int i = 0; i < CodexPages.CATEGORIES[c].length; i++) rows.add(new int[] { c, i });
            }
            int per = 19;
            indexScroll = Math.max(0, Math.min(indexScroll, Math.max(0, rows.size() - per)));
            ly = y + 40;
            for (int r = indexScroll; r < rows.size() && r < indexScroll + per; r++, ly += 10) {
                int c = rows.get(r)[0], i = rows.get(r)[1];
                if (i < 0) continue;
                String[] cat = CodexPages.CATEGORIES[c];
                if (i == 0) {
                    fontRendererObj.drawString(
                        StatCollector.translateToLocal("valiermagic.embers.codex.category." + cat[0]),
                        x + 24,
                        ly,
                        0xE09040);
                    continue;
                }
                boolean over = mx >= x + 32 && mx < x + 170 && my >= ly && my < ly + 10;
                fontRendererObj.drawString(title(cat[i]), x + 32, ly, over ? 0xFFFFFF : 0xC8B090);
                hits.add(new int[] { x + 32, ly, x + 170, ly + 10, c, i });
            }
            if (rows.size() > per) centered(
                (indexScroll + 1) + "-" + Math.min(rows.size(), indexScroll + per) + " / " + rows.size() + "  (scroll)",
                x + 96,
                y + 236,
                0x806040);
        } else {
            centered(title(open), x + 96, y + 20, 0xFFC860);
            List<String> lines = new ArrayList<>();
            String desc = StatCollector.translateToLocal("valiermagic.embers.codex.page." + open + ".desc");
            for (String para : desc.split("\\\\n|\n")) {
                @SuppressWarnings("unchecked")
                List<String> w = fontRendererObj.listFormattedStringToWidth(para, 152);
                lines.addAll(w);
                lines.add("");
            }
            String key = "valiermagic.embers.codex.note." + open;
            if (StatCollector.canTranslate(key)) {
                @SuppressWarnings("unchecked")
                List<String> w = fontRendererObj
                    .listFormattedStringToWidth("§6Valier: §r" + StatCollector.translateToLocal(key), 152);
                lines.addAll(w);
            }
            int per = 19;
            scroll = Math.max(0, Math.min(scroll, Math.max(0, lines.size() - per)));
            for (int i = 0; i < per && scroll + i < lines.size(); i++)
                fontRendererObj.drawString(lines.get(scroll + i), x + 20, y + 40 + i * 10, 0x3A2A1A);
            if (lines.size() > per) centered(
                (scroll + 1) + "-" + Math.min(lines.size(), scroll + per) + " / " + lines.size() + "  (scroll)",
                x + 96,
                y + 236,
                0x806040);
        }
        super.drawScreen(mx, my, pt);
    }

    private void centered(String s, int cx, int y, int color) {
        fontRendererObj.drawStringWithShadow(s, cx - fontRendererObj.getStringWidth(s) / 2, y, color);
    }

    private static String title(String id) {
        String k = "valiermagic.embers.codex.page." + id;
        return StatCollector.canTranslate(k) ? StatCollector.translateToLocal(k) : id;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        super.mouseClicked(mx, my, button);
        if (open != null) {
            open = null;
            scroll = 0;
            sound("item.codex.page.switch");
            return;
        }
        for (int[] h : hits) {
            if (mx >= h[0] && mx < h[2] && my >= h[1] && my < h[3]) {
                open = CodexPages.CATEGORIES[h[4]][h[5]];
                scroll = 0;
                sound("item.codex.page.switch");
                return;
            }
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int d = org.lwjgl.input.Mouse.getEventDWheel();
        if (d != 0 && open != null) scroll += d > 0 ? -3 : 3;
        else if (d != 0) indexScroll += d > 0 ? -3 : 3;
    }
}
