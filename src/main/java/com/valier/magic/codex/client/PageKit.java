package com.valier.magic.codex.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

/**
 * The book's look for custom pages ({@link CodexPages}): the same title, halo, flourishes, grid lines and colours as
 * the codex's own recipe pages, and items and fluids that show their tooltip when hovered (and open NEI when an item
 * is clicked). Coordinates are screen pixels; a page is {@link GuiResearchPage#PAGE_W} x
 * {@link GuiResearchPage#PAGE_H}.
 */
public final class PageKit {

    /** Ink colours on parchment: body text, a Valier note, titles, faint hints; the arts' colours; grid lines. */
    public static final int TEXT = GuiResearchPage.TEXT, NOTE = GuiResearchPage.NOTE, TITLE = GuiResearchPage.TITLE,
        FAINT = GuiResearchPage.FAINT, EMBER = 0xA4481A, STARLIGHT = 0x2C4AA8, BRASS = 0x80601A, GRID = 0x70604020;

    final GuiResearchPage gui;
    final int mouseX, mouseY;

    PageKit(GuiResearchPage gui, int mouseX, int mouseY) {
        this.gui = gui;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
    }

    public FontRenderer font() {
        return Minecraft.getMinecraft().fontRenderer;
    }

    public boolean over(int x, int y, int w, int h) {
        return GuiResearchPage.over(mouseX, mouseY, x, y, w, h);
    }

    /** A centred title with a small flourish under it; returns the y below it. */
    public int title(String text, int x, int y, int width) {
        FontRenderer f = font();
        if (f.getStringWidth(text) > width) text = f.trimStringToWidth(text, width);
        f.drawString(text, x + width / 2 - f.getStringWidth(text) / 2, y, TITLE);
        gui.flourish(x + width / 2, y + 10, true);
        return y + 20;
    }

    /** The result in its turning halo, centred on (cx, cy). */
    public void halo(ItemStack stack, int cx, int cy) {
        gui.halo(stack, cx, cy, mouseX, mouseY);
    }

    public void item(ItemStack stack, int x, int y) {
        item(stack, x, y, 1F);
    }

    /** An item icon (16 x 16 times {@code scale}); hovering shows its tooltip, clicking opens NEI. */
    public void item(ItemStack stack, int x, int y, float scale) {
        if (stack == null) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glScalef(scale, scale, 1);
        gui.item(stack, 0, 0);
        GL11.glPopMatrix();
        if (over(x, y, (int) (16 * scale) + 1, (int) (16 * scale) + 1)) {
            gui.hoveredStack = stack;
            gui.hoveredRecipeStack = true;
        }
    }

    /** A fluid as a 16 x 16 tile of its texture and colour; hovering shows its name and amount. */
    public void fluid(FluidStack fluid, int x, int y) {
        if (fluid == null || fluid.getFluid() == null) return;
        IIcon icon = fluid.getFluid()
            .getIcon(fluid);
        if (icon == null) icon = fluid.getFluid()
            .getStillIcon();
        if (icon != null) {
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
            int c = fluid.getFluid()
                .getColor(fluid);
            GL11.glColor4f(((c >> 16) & 255) / 255F, ((c >> 8) & 255) / 255F, (c & 255) / 255F, 1F);
            gui.drawTexturedModelRectFromIcon(x, y, icon, 16, 16);
            GL11.glColor4f(1, 1, 1, 1);
        }
        if (over(x, y, 16, 16)) {
            List<String> tip = new ArrayList<>();
            tip.add(fluid.getLocalizedName());
            tip.add(EnumChatFormatting.GRAY + String.format("%,d mB", fluid.amount));
            gui.hoveredLines = tip;
        }
    }

    /** Text wrapped to {@code width}; returns its height. */
    public int text(String text, int x, int y, int width, int colour) {
        List<String> lines = font().listFormattedStringToWidth(text, width);
        for (int i = 0; i < lines.size(); i++) font().drawString(lines.get(i), x, y + i * GuiResearchPage.LINE, colour);
        return lines.size() * GuiResearchPage.LINE;
    }

    /** A centred line in the note colour (costs, limits). */
    public void note(String text, int cx, int y) {
        font().drawString(text, cx - font().getStringWidth(text) / 2, y, NOTE);
    }

    public void flourish(int cx, int y, boolean small) {
        gui.flourish(cx, y, small);
    }

    /** A crafting grid's inner lines: {@code cols} x {@code rows} cells of {@code cell} pixels from (x, y). */
    public void grid(int x, int y, int cols, int rows, int cell) {
        for (int c = 1; c < cols; c++) Gui.drawRect(x + c * cell - 1, y - 2, x + c * cell, y + rows * cell + 1, GRID);
        for (int r = 1; r < rows; r++) Gui.drawRect(x - 2, y + r * cell - 1, x + cols * cell + 1, y + r * cell, GRID);
    }

    /** The book's brass arrow pointing right, 18 x 10, at (x, y). */
    public void arrow(int x, int y) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(MapStyle.BOOK);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
        gui.drawTexturedModalRect(x, y, 0, 184, 18, 10);
    }

    /** A tooltip for any area of the page while it is hovered. */
    public void hover(int x, int y, int w, int h, List<String> lines) {
        if (over(x, y, w, h)) gui.hoveredLines = lines;
    }
}
