package com.valier.magic.fae.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.magic.client.UiTheme;
import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.bower.ContainerFaeBower;
import com.valier.magic.fae.bower.TileFaeBower;

/**
 * The Fairy Bower's screen, read from left to right: the parents, the offspring they are to have (a large portrait with an
 * arrow each side), what came of it; under them its magic, the time to the next brood and the Sovereign's life, each a
 * bar with its name; then one line that says what it does or what it waits for.
 * <p>
 * The sheets ({@code textures/gui/fairy/bower_light.png}, {@code _dark}) are drawn by tools/gen_bower_menu.py, which lists
 * their parts.
 */
public final class GuiFaeBower extends GuiContainer {

    static final UiTheme.Sheet BG = UiTheme.sheet("fairy/bower");
    /** The portrait; the arrows beside it; the three bars; the status line. */
    static final int ART_X = 89, ART_Y = 33, PREV_X = 71, NEXT_X = 129, ARROW_Y = 42, BAR_X = 35, BAR_Y = 109, BAR_STEP = 58, BAR_W = 54,
        LINE_Y = 125;
    private static final int MAGIC = 0, BROOD = 1, LIFE = 2;

    private final ContainerFaeBower menu;
    private List<ItemStack> icons;
    private long iconsAt = -1;
    private List<String> shownTarget;
    private int shownIndex;

    public GuiFaeBower(ContainerFaeBower menu) {
        super(menu);
        this.menu = menu;
        xSize = 216;
        ySize = 221;
    }

    private static String say(String key, Object... args) {
        return StatCollector.translateToLocalFormatted("valiermagic.fairy." + key, args);
    }

    private boolean is(int bit) {
        return (menu.status & bit) != 0;
    }

    private boolean electric() {
        return menu.bower.kind() == TileFaeBower.ELECTRIC;
    }

    boolean hasSovereign() {
        return menu.maxLife > 0 && !is(TileFaeBower.EMPTY);
    }

    // ---- what it says -------------------------------------------------------------------------------------------------

    private List<String> shownTarget() {
        icons();
        if (shownTarget == null || shownIndex != menu.target) {
            shownTarget = menu.bower.targetLines(menu.target);
            shownIndex = menu.target;
        }
        return shownTarget;
    }

    /** The choices' icons, worked out at most once a tick (bee fairies build a stack for each). */
    List<ItemStack> icons() {
        long now = mc.theWorld == null ? 0 : mc.theWorld.getTotalWorldTime();
        if (icons == null || now != iconsAt) {
            icons = menu.bower.targetIcons();
            shownTarget = null;
            iconsAt = now;
        }
        return icons;
    }

    /** What it does, or the one thing it waits for. */
    private String hint() {
        if (is(TileFaeBower.SPACE)) return "clear";
        if (menu.bower.mixedParents()) return "mixed";
        if (!hasSovereign()) return "pair";
        return is(TileFaeBower.NOFUEL) ? "feed" + menu.bower.kind() : "running";
    }

    /** Cycles of magic in it, as its bar and number show them. */
    private double cycles() {
        return electric() ? menu.fuel / 100.0 : menu.fuel;
    }

    private double full(int bar) {
        switch (bar) {
            case MAGIC:
                return Math.min(1, cycles() / (electric() ? 1 : TileFaeBower.ESSENCE_WORK));
            case BROOD:
                return hasSovereign() ? menu.progress() : 0;
            default:
                return hasSovereign() ? Math.min(1, menu.life / (double) Math.max(1, menu.maxLife)) : 0;
        }
    }

    private String label(int bar) {
        switch (bar) {
            case MAGIC:
                return electric() ? say("bar.power", (int) Math.min(100, cycles() * 100)) : say("bar.magic", menu.fuel);
            case BROOD:
                return hasSovereign() && !is(TileFaeBower.STOPS) ? say("bar.next", Math.max(0, (menu.left + 19) / 20)) : say("bar.brood");
            default:
                return hasSovereign() ? say("bar.life", menu.life, menu.maxLife) : say("bar.lives");
        }
    }

    // ---- drawing ------------------------------------------------------------------------------------------------------

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        UiTheme.bind(BG);
        int x = guiLeft, y = guiTop, mx = mouseX - x, my = mouseY - y;
        drawTexturedModalRect(x, y, 0, 0, xSize, ySize);
        drawTexturedModalRect(x + ContainerFaeBower.FUEL_X - 1, y + ContainerFaeBower.FUEL_Y - 1, electric() ? 234 : 216, 0, 18, 18);
        if (menu.bower.getStackInSlot(TileFaeBower.QUEEN) == null) drawTexturedModalRect(x + ContainerFaeBower.QUEEN_X, y + ContainerFaeBower.QUEEN_Y, 216, 18, 16, 16);
        if (menu.bower.getStackInSlot(TileFaeBower.MATE) == null) drawTexturedModalRect(x + ContainerFaeBower.MATE_X, y + ContainerFaeBower.MATE_Y, 232, 18, 16, 16);
        if (!electric() && menu.bower.getStackInSlot(TileFaeBower.FUEL) == null)
            drawTexturedModalRect(x + ContainerFaeBower.FUEL_X, y + ContainerFaeBower.FUEL_Y, 216, 34, 16, 16);
        for (int i = 0; i < 3; i++) {
            int w = (int) Math.round(BAR_W * Math.max(0, full(i)));
            if (w > 0) drawTexturedModalRect(x + BAR_X + i * BAR_STEP, y + BAR_Y, BAR_W * (i == MAGIC && electric() ? 3 : i), 224, w, 7);
        }
        String hint = hint();
        drawTexturedModalRect(x + 12, y + LINE_Y + 4, "running".equals(hint) ? 236 : "pair".equals(hint) ? 242 : 248, 50, 5, 5);
        if (hasSovereign() && is(TileFaeBower.RESTLESS)) drawTexturedModalRect(x + 196, y + LINE_Y + 1, 236, 60, 10, 10);
        List<ItemStack> all = icons();
        if (all.isEmpty()) return;
        if (all.size() > 1) {
            drawTexturedModalRect(x + PREV_X, y + ARROW_Y, over(PREV_X, ARROW_Y, 10, 15, mx, my) ? 226 : 216, 50, 10, 15);
            drawTexturedModalRect(x + NEXT_X, y + ARROW_Y, over(NEXT_X, ARROW_Y, 10, 15, mx, my) ? 226 : 216, 65, 10, 15);
        }
        ItemStack icon = all.get(Math.floorMod(menu.target, all.size()));
        if (icon == null) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(x + ART_X, y + ART_Y, 0);
        GL11.glScalef(2, 2, 1);
        RenderHelper.enableGUIStandardItemLighting();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), icon, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glDisable(GL11.GL_LIGHTING);
    }

    private static boolean over(int x, int y, int w, int h, int mx, int my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Text about {@code middle}, no wider than {@code width}. */
    private void centred(String s, int middle, int y, int width, int colour) {
        String t = fontRendererObj.getStringWidth(s) <= width ? s : fontRendererObj.trimStringToWidth(s, width - 6) + "...";
        fontRendererObj.drawString(t, middle - fontRendererObj.getStringWidth(t) / 2, y, colour, UiTheme.shadow);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        centred(StatCollector.translateToLocal("tile.valiermagic." + TileFaeBower.KINDS[menu.bower.kind()] + ".name"), xSize / 2, 4, 200, UiTheme.title);
        centred(say("card.parents"), 35, 20, 52, UiTheme.title);
        centred(say("card.offspring"), 105, 20, 76, UiTheme.title);
        centred(say("card.output"), 178, 20, 58, UiTheme.title);
        int n = icons().size(), at = Math.floorMod(menu.target, Math.max(1, n));
        List<String> child = shownTarget();
        if (n > 0 && !child.isEmpty()) {
            centred(child.get(0), 105, 69, 76, UiTheme.text);
            centred(n > 1 ? say("target.of", at + 1, n) : say("target.one"), 105, 80, 76, UiTheme.dim);
        } else centred(say("target.none"), 105, 69, 76, UiTheme.dim);
        for (int i = 0; i < 3; i++) centred(label(i), BAR_X + i * BAR_STEP + BAR_W / 2, 98, BAR_W + 2, UiTheme.text);
        String hint = hint();
        fontRendererObj.drawString(fontRendererObj.trimStringToWidth(say("home." + hint), 174), 21, LINE_Y + 3,
            "running".equals(hint) || "pair".equals(hint) ? UiTheme.text : UiTheme.warn, UiTheme.shadow);

        int mx = mouseX - guiLeft, my = mouseY - guiTop;
        List<String> tip = new ArrayList<>();
        if (n > 0 && over(PREV_X, 31, NEXT_X + 10 - PREV_X, 58, mx, my)) {
            tip.addAll(child);
            tip.add(say(n == 1 ? "target.only" : "target.now"));
            if (n > 1) tip.add(say("target.click", at + 1, n));
        } else if (over(ContainerFaeBower.QUEEN_X, ContainerFaeBower.QUEEN_Y, 16, 16, mx, my) && menu.bower.getStackInSlot(TileFaeBower.QUEEN) == null) tip.add(say("home.heir"));
        else if (over(ContainerFaeBower.MATE_X, ContainerFaeBower.MATE_Y, 16, 16, mx, my) && menu.bower.getStackInSlot(TileFaeBower.MATE) == null) tip.add(say("home.sprite"));
        else if (over(BAR_X, 97, BAR_W, 20, mx, my) || over(ContainerFaeBower.FUEL_X, ContainerFaeBower.FUEL_Y, 16, 16, mx, my)
            && (electric() || menu.bower.getStackInSlot(TileFaeBower.FUEL) == null)) tip.addAll(fuelLines());
        else if (hasSovereign() && over(BAR_X + BAR_STEP, 97, BAR_W, 20, mx, my)) tip.add(is(TileFaeBower.STOPS) ? say("home." + hint) : say("gui.next", Math.max(0, menu.left / 20)));
        else if (hasSovereign() && over(BAR_X + 2 * BAR_STEP, 97, BAR_W, 20, mx, my)) {
            tip.add(say("tip.life", menu.life, menu.maxLife));
            tip.add(say("tip.life_end"));
        } else if (hasSovereign() && is(TileFaeBower.RESTLESS) && over(196, LINE_Y + 1, 10, 10, mx, my)) tip.add(say("lamp.restless"));
        if (!tip.isEmpty()) drawHoveringText(tip, mx, my, fontRendererObj);
    }

    /** What its magic is and how much there is: EU, or shards, essence, Ember and essentia. */
    List<String> fuelLines() {
        List<String> out = new ArrayList<>();
        boolean stopped = is(TileFaeBower.NOFUEL);
        if (electric()) {
            out.add(say("lamp.power." + (stopped ? "stopped" : "ok")));
            out.add(say("tip.power", String.format("%.2f", cycles()), FaeConfig.electricEUt, FaeConfig.electricVoltage));
            return out;
        }
        out.add(say("home.items"));
        out.add(say("home.options"));
        if (menu.bower.kind() == TileFaeBower.PLAIN) out.add(say("home.reserve", menu.fuel, TileFaeBower.SHARD_WORK));
        else {
            out.add(say("lamp.fuel." + (stopped ? "stopped" : "ok")));
            out.add(say("tip.shard", menu.fuel, FaeConfig.arcaneShardCycles, FaeConfig.arcaneEssentia));
        }
        return out;
    }

    // ---- choosing -----------------------------------------------------------------------------------------------------

    /** The arrows go back and on; so do a right and a left click on the portrait. */
    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        int mx = mouseX - guiLeft, my = mouseY - guiTop;
        if ((button == 0 || button == 1) && icons().size() > 1 && over(PREV_X, 31, NEXT_X + 10 - PREV_X, 36, mx, my)) {
            boolean back = mx < ART_X - 2 || button == 1 && mx < ART_X + 34;
            mc.playerController.sendEnchantPacket(inventorySlots.windowId, back ? ContainerFaeBower.BUTTON_BACK : ContainerFaeBower.BUTTON_NEXT);
            mc.getSoundHandler()
                .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }
}
