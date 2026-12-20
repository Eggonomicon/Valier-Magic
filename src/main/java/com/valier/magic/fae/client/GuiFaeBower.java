package com.valier.magic.fae.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.StatCollector;

import com.valier.magic.fae.bower.ContainerFaeBower;
import com.valier.magic.fae.bower.TileFaeBower;

/**
 * The Fairy Bower's screen. The sheet ({@code textures/gui/fairy/bower.png}, 256 x 256) holds the 176 x 166 background
 * at
 * (0, 0), the cycle arrow's fill (22 x 15) at (176, 0), the life bar's fill (6 x 52) at (176, 16), the five lamps lit
 * (10 x 10 each) at (184 + 10 i, 16), the same five stopped at (184 + 10 i, 26), and the restless mark (10 x 10) at
 * (184, 36). Positions on screen are the constants below; docs/art-specs/phase2-fae.md lists them for the artist.
 */
public final class GuiFaeBower extends GuiContainer {

    /** gui/fairy/bower.png (dark) and bower_light.png, by the uiTheme option. */
    static final com.valier.magic.client.UiTheme.Sheet BG = com.valier.magic.client.UiTheme.sheet("fairy/bower");
    /** Lamps: x, first y, step; the life bar; the arrow; the restless mark. */
    static final int LAMP_X = 6, LAMP_Y = 18, LAMP_STEP = 11, LIFE_X = 48, LIFE_Y = 17, LIFE_H = 52, ARROW_X = 66,
        ARROW_Y = 35, RESTLESS_X = 72, RESTLESS_Y = 56;
    static final int[] LAMP_BITS = { TileFaeBower.HAUNT, TileFaeBower.FANCY, TileFaeBower.HOURS, TileFaeBower.WEATHER,
        TileFaeBower.SPACE };
    static final String[] LAMP_KEYS = { "haunt", "fancy", "hours", "weather", "space" };

    private final ContainerFaeBower menu;

    public GuiFaeBower(ContainerFaeBower menu) {
        super(menu);
        this.menu = menu;
        xSize = 176;
        ySize = 166;
    }

    boolean hasSovereign() {
        return menu.maxLife > 0 && (menu.status & TileFaeBower.EMPTY) == 0;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        com.valier.magic.client.UiTheme.bind(BG);
        int x = guiLeft, y = guiTop;
        drawTexturedModalRect(x, y, 0, 0, xSize, ySize);
        if (!hasSovereign()) return;
        for (int i = 0; i < LAMP_BITS.length; i++) {
            boolean stopped = (menu.status & LAMP_BITS[i]) != 0;
            drawTexturedModalRect(x + LAMP_X, y + LAMP_Y + i * LAMP_STEP, 184 + 10 * i, stopped ? 26 : 16, 10, 10);
        }
        int h = (int) Math.round(LIFE_H * Math.min(menu.life, menu.maxLife) / (double) Math.max(1, menu.maxLife));
        if (h > 0) drawTexturedModalRect(x + LIFE_X, y + LIFE_Y + LIFE_H - h, 176, 16 + LIFE_H - h, 6, h);
        int w = (int) Math.round(22 * menu.progress());
        if (w > 0) drawTexturedModalRect(x + ARROW_X, y + ARROW_Y, 176, 0, w, 15);
        if ((menu.status & TileFaeBower.RESTLESS) != 0)
            drawTexturedModalRect(x + RESTLESS_X, y + RESTLESS_Y, 184, 36, 10, 10);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal("tile.valiermagic.fairy_bower.name");
        fontRendererObj.drawString(
            title,
            (xSize - fontRendererObj.getStringWidth(title)) / 2,
            4,
            com.valier.magic.client.UiTheme.title);
        fontRendererObj.drawString(
            StatCollector.translateToLocal("container.inventory"),
            8,
            ySize - 94,
            com.valier.magic.client.UiTheme.plain);
        int mx = mouseX - guiLeft, my = mouseY - guiTop;
        List<String> tip = new ArrayList<>();
        if (hasSovereign()) {
            for (int i = 0; i < LAMP_BITS.length; i++) {
                int ly = LAMP_Y + i * LAMP_STEP;
                if (mx >= LAMP_X && mx < LAMP_X + 10 && my >= ly && my < ly + 10) {
                    boolean stopped = (menu.status & LAMP_BITS[i]) != 0;
                    tip.add(
                        StatCollector.translateToLocal(
                            "valiermagic.fairy.lamp." + LAMP_KEYS[i] + (stopped ? ".stopped" : ".ok")));
                }
            }
            if (mx >= LIFE_X && mx < LIFE_X + 6 && my >= LIFE_Y && my < LIFE_Y + LIFE_H)
                tip.add(StatCollector.translateToLocalFormatted("valiermagic.fairy.tip.life", menu.life, menu.maxLife));
            if (mx >= ARROW_X && mx < ARROW_X + 22 && my >= ARROW_Y && my < ARROW_Y + 15) tip.add(
                StatCollector.translateToLocalFormatted("valiermagic.fairy.gui.next", Math.max(0, menu.left / 20)));
            if ((menu.status & TileFaeBower.RESTLESS) != 0 && mx >= RESTLESS_X
                && mx < RESTLESS_X + 10
                && my >= RESTLESS_Y
                && my < RESTLESS_Y + 10) tip.add(StatCollector.translateToLocal("valiermagic.fairy.lamp.restless"));
        }
        if (!tip.isEmpty()) drawHoveringText(tip, mx, my, fontRendererObj);
    }
}
