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
        boolean powered = menu.bower.powered();
        // The Arcane Bower's shard slot: the Sprite slot's frame drawn again.
        if (menu.own > TileFaeBower.FUEL) drawTexturedModalRect(
            x + ContainerFaeBower.FUEL_X - 1,
            y + ContainerFaeBower.FUEL_Y - 1,
            ContainerFaeBower.MATE_X - 1,
            ContainerFaeBower.MATE_Y - 1,
            18,
            18);
        drawTarget(x, y, mouseX, mouseY);
        com.valier.magic.client.UiTheme.bind(BG); // the icon bound the item sheet
        if (!hasSovereign()) return;
        for (int i = 0; i < LAMP_BITS.length; i++) {
            if (powered && i < 4) {
                // Powered: the first lamp is the fuel's (its own picture, at 234 on the sheet); the needs' are dark.
                if (i == 0) drawTexturedModalRect(
                    x + LAMP_X,
                    y + LAMP_Y,
                    234,
                    (menu.status & TileFaeBower.NOFUEL) != 0 ? 26 : 16,
                    10,
                    10);
                continue;
            }
            boolean stopped = (menu.status & LAMP_BITS[i]) != 0;
            drawTexturedModalRect(x + LAMP_X, y + LAMP_Y + i * LAMP_STEP, 184 + 10 * i, stopped ? 26 : 16, 10, 10);
        }
        int h = (int) Math.round(LIFE_H * Math.min(menu.life, menu.maxLife) / (double) Math.max(1, menu.maxLife));
        if (h > 0) drawTexturedModalRect(x + LIFE_X, y + LIFE_Y + LIFE_H - h, 176, 16 + LIFE_H - h, 6, h);
        int w = (int) Math.round(22 * menu.progress());
        if (w > 0) drawTexturedModalRect(x + ARROW_X, y + ARROW_Y, 176, 0, w, 15);
        if ((menu.status & TileFaeBower.RESTLESS) != 0)
            drawTexturedModalRect(x + restlessX(), y + RESTLESS_Y, 184, 36, 10, 10);
    }

    private java.util.List<net.minecraft.item.ItemStack> icons;
    private long iconsAt = -1;
    private List<String> shownTarget;
    private int shownIndex;

    private List<String> shownTarget() {
        icons();
        if (shownTarget == null || shownIndex != menu.target) {
            shownTarget = menu.bower.targetLines(menu.target);
            shownIndex = menu.target;
        }
        return shownTarget;
    }

    /** The target choices' icons, worked out at most once a tick (bee fairies build a stack for each). */
    java.util.List<net.minecraft.item.ItemStack> icons() {
        long now = mc.theWorld == null ? 0 : mc.theWorld.getTotalWorldTime();
        if (icons == null || now != iconsAt) {
            icons = menu.bower.targetIcons();
            shownTarget = null;
            iconsAt = now;
        }
        return icons;
    }

    /** The restless mark moves left of the shard slot in the Arcane Bower. */
    int restlessX() {
        return menu.own > TileFaeBower.FUEL ? 57 : RESTLESS_X;
    }

    /** The target button: the chosen species' icon above the arrow, with a bar under it (green: it will happen now). */
    void drawTarget(int x, int y, int mouseX, int mouseY) {
        java.util.List<net.minecraft.item.ItemStack> icons = icons();
        if (icons.isEmpty()) return;
        int tx = x + ContainerFaeBower.TARGET_X, ty = y + ContainerFaeBower.TARGET_Y;
        boolean hover = mouseX >= tx && mouseX < tx + 16 && mouseY >= ty && mouseY < ty + 16;
        drawRect(tx - 1, ty - 1, tx + 17, ty + 17, hover ? 0x60FFFFFF : 0x30000000);
        int i = Math.floorMod(menu.target, icons.size());
        boolean keep = i == icons.size() - 1;
        drawRect(tx, ty + 16, tx + 16, ty + 17, keep ? 0xFF8B8B8B : menu.metNow != 0 ? 0xFF55CC55 : 0xFFCC5555);
        net.minecraft.item.ItemStack icon = icons.get(i);
        if (icon == null) return;
        org.lwjgl.opengl.GL11.glPushMatrix();
        net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
        itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), icon, tx, ty);
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        org.lwjgl.opengl.GL11.glPopMatrix();
        org.lwjgl.opengl.GL11.glColor4f(1f, 1f, 1f, 1f);
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_LIGHTING);
    }

    boolean overTarget(int mx, int my) {
        return mx >= ContainerFaeBower.TARGET_X && mx < ContainerFaeBower.TARGET_X + 16
            && my >= ContainerFaeBower.TARGET_Y
            && my < ContainerFaeBower.TARGET_Y + 16
            && !icons().isEmpty();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (icons().size() > 1 && overTarget(mouseX - guiLeft, mouseY - guiTop) && (button == 0 || button == 1)) {
            int id = button == 0 ? ContainerFaeBower.BUTTON_NEXT : ContainerFaeBower.BUTTON_BACK;
            mc.playerController.sendEnchantPacket(inventorySlots.windowId, id);
            mc.getSoundHandler()
                .playSound(
                    net.minecraft.client.audio.PositionedSoundRecord
                        .func_147674_a(new net.minecraft.util.ResourceLocation("gui.button.press"), 1.0F));
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector
            .translateToLocal("tile.valiermagic." + TileFaeBower.KINDS[menu.bower.kind()] + ".name");
        fontRendererObj.drawString(
            title,
            (xSize - fontRendererObj.getStringWidth(title)) / 2,
            4,
            com.valier.magic.client.UiTheme.title);
        String hint;
        if ((menu.status & TileFaeBower.SPACE) != 0) hint = "clear";
        else if (menu.bower.mixedParents()) hint = "mixed";
        else if (!hasSovereign()) hint = "pair";
        else if ((menu.status & TileFaeBower.NOFUEL) != 0) hint = "feed" + menu.bower.kind();
        else hint = "running";
        String line = StatCollector.translateToLocal("valiermagic.fairy.home." + hint);
        if ("running".equals(hint)) {
            List<String> child = shownTarget();
            if (!child.isEmpty()) line = child.get(0);
        }
        fontRendererObj.drawString(fontRendererObj.trimStringToWidth(line, 159), 8, 74,
            com.valier.magic.client.UiTheme.plain);
        int mx = mouseX - guiLeft, my = mouseY - guiTop;
        List<String> tip = new ArrayList<>();
        if (overTarget(mx, my)) {
            tip.addAll(shownTarget());
            int n = icons().size();
            int i = Math.floorMod(menu.target, Math.max(1, n));
            tip.add(StatCollector.translateToLocal(n == 1 ? "valiermagic.fairy.target.only" : "valiermagic.fairy.target.now"));
            if (n > 1) tip.add(StatCollector.translateToLocalFormatted("valiermagic.fairy.target.click", i + 1, n));
        }
        if (hasSovereign()) {
            boolean powered = menu.bower.powered();
            for (int i = 0; i < LAMP_BITS.length; i++) {
                int ly = LAMP_Y + i * LAMP_STEP;
                if (mx >= LAMP_X && mx < LAMP_X + 10 && my >= ly && my < ly + 10) {
                    if (powered && i == 0) tip.addAll(fuelLines());
                    else if (powered && i < 4)
                        tip.add(StatCollector.translateToLocal("valiermagic.fairy.lamp.powered"));
                    else {
                        boolean stopped = (menu.status & LAMP_BITS[i]) != 0;
                        tip.add(
                            StatCollector.translateToLocal(
                                "valiermagic.fairy.lamp." + LAMP_KEYS[i] + (stopped ? ".stopped" : ".ok")));
                    }
                }
            }
            if (mx >= LIFE_X && mx < LIFE_X + 6 && my >= LIFE_Y && my < LIFE_Y + LIFE_H)
                tip.add(StatCollector.translateToLocalFormatted("valiermagic.fairy.tip.life", menu.life, menu.maxLife));
            if (mx >= ARROW_X && mx < ARROW_X + 22 && my >= ARROW_Y && my < ARROW_Y + 15) tip.add(
                StatCollector.translateToLocalFormatted("valiermagic.fairy.gui.next", Math.max(0, menu.left / 20)));
            if ((menu.status & TileFaeBower.RESTLESS) != 0 && mx >= restlessX()
                && mx < restlessX() + 10
                && my >= RESTLESS_Y
                && my < RESTLESS_Y + 10) tip.add(StatCollector.translateToLocal("valiermagic.fairy.lamp.restless"));
        }
        if (menu.own > TileFaeBower.FUEL && mx >= ContainerFaeBower.FUEL_X
            && mx < ContainerFaeBower.FUEL_X + 16 && my >= ContainerFaeBower.FUEL_Y
            && my < ContainerFaeBower.FUEL_Y + 16 && menu.bower.getStackInSlot(TileFaeBower.FUEL) == null)
            tip.addAll(fuelLines());
        if (!tip.isEmpty()) drawHoveringText(tip, mx, my, fontRendererObj);
    }

    /** The fuel lamp's lines: the Electric Bower's charge, or the Arcane Bower's shard and essentia. */
    List<String> fuelLines() {
        List<String> out = new ArrayList<>();
        boolean stopped = (menu.status & TileFaeBower.NOFUEL) != 0;
        if (menu.bower.kind() != TileFaeBower.ELECTRIC)
            out.add(StatCollector.translateToLocal("valiermagic.fairy.home.options"));
        if (menu.bower.kind() == TileFaeBower.PLAIN) {
            out.add(StatCollector.translateToLocal("valiermagic.fairy.home.items"));
            out.add(StatCollector.translateToLocalFormatted("valiermagic.fairy.home.reserve", menu.fuel,
                TileFaeBower.SHARD_WORK));
        } else if (menu.bower.kind() == TileFaeBower.ELECTRIC) {
            out.add(StatCollector.translateToLocal("valiermagic.fairy.lamp.power." + (stopped ? "stopped" : "ok")));
            out.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.fairy.tip.power",
                    String.format("%.2f", menu.fuel / 100.0),
                    com.valier.magic.fae.FaeConfig.electricEUt,
                    com.valier.magic.fae.FaeConfig.electricVoltage));
        } else {
            out.add(StatCollector.translateToLocal("valiermagic.fairy.lamp.fuel." + (stopped ? "stopped" : "ok")));
            out.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.fairy.tip.shard",
                    menu.fuel,
                    com.valier.magic.fae.FaeConfig.arcaneShardCycles,
                    com.valier.magic.fae.FaeConfig.arcaneEssentia));
        }
        return out;
    }
}
