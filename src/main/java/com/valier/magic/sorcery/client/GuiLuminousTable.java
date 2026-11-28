package com.valier.magic.sorcery.client;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.altar.ContainerLuminousTable;

/** The Luminous Crafting Table's menu: grid, output, a starlight gauge, the craft's progress and the sky right now. */
public final class GuiLuminousTable extends GuiContainer {

    private static final ResourceLocation BG = new ResourceLocation(
        "valiermagic",
        "textures/gui/sorcery/luminous_table.png");
    private final ContainerLuminousTable menu;

    public GuiLuminousTable(ContainerLuminousTable menu) {
        super(menu);
        this.menu = menu;
        xSize = 176;
        ySize = 166;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1F, 1F, 1F, 1F);
        mc.getTextureManager()
            .bindTexture(BG);
        int x = guiLeft, y = guiTop;
        drawTexturedModalRect(x, y, 0, 0, xSize, ySize);
        // Starlight gauge: 8 x 52 at (10, 17), filled from the bottom (fill art at 176, 0).
        int h = (int) Math
            .round(52.0 * Math.min(menu.starlight, SorceryConfig.tableBuffer) / SorceryConfig.tableBuffer);
        if (h > 0) drawTexturedModalRect(x + 10, y + 17 + 52 - h, 176, 52 - h, 8, h);
        // Progress arrow: 22 x 15 at (92, 35), filling left to right (art at 176, 52).
        if (menu.ticks > 0) {
            int w = menu.progress * 22 / menu.ticks;
            if (w > 0) drawTexturedModalRect(x + 92, y + 35, 176, 52, w, 15);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj
            .drawString(StatCollector.translateToLocal("tile.valiersorcery.luminous_table.name"), 30, 5, 0x404060);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, ySize - 94, 0x404060);
        String sky = StatCollector.translateToLocalFormatted("valiersorcery.table.sky", Math.round(menu.gather / 10.0));
        fontRendererObj.drawString(sky, 92, 58, menu.gather > 0 ? 0x3050A0 : 0x806060);
        int mx = mouseX - guiLeft, my = mouseY - guiTop;
        if (mx >= 10 && mx < 18 && my >= 17 && my < 69) {
            java.util.List<String> tip = new java.util.ArrayList<>();
            tip.add(
                StatCollector.translateToLocalFormatted(
                    "valiersorcery.table.starlight",
                    menu.starlight,
                    SorceryConfig.tableBuffer));
            drawHoveringText(tip, mx, my, fontRendererObj);
        }
    }
}
