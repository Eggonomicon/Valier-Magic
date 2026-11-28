package com.valier.magic.sorcery.client;

import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.valier.magic.sorcery.codex.Knowledge;
import com.valier.magic.sorcery.codex.Knowledge.Tier;

/**
 * The Astral Tome: chapters on the left (closed ones show as "???"), the open chapter's pages on the right, and a
 * credits page. Page texts are lang keys {@code valiersorcery.tome.<chapter>.<n>}, n from 1 until a key is missing.
 */
public final class GuiAstralTome extends GuiScreen {

    private static final ResourceLocation BG = new ResourceLocation(
        "valiermagic",
        "textures/gui/sorcery/astral_tome.png");
    private static final int W = 256, H = 192;
    /** Selected chapter: a tier ordinal, or -1 for the credits. */
    private int chapter = 0, page = 1;
    private GuiButton prev, next;

    @Override
    public void initGui() {
        buttonList.clear();
        int x = (width - W) / 2, y = (height - H) / 2;
        prev = new GuiButton(1, x + 140, y + H - 26, 20, 20, "<");
        next = new GuiButton(2, x + W - 34, y + H - 26, 20, 20, ">");
        buttonList.add(prev);
        buttonList.add(next);
        for (Tier t : Tier.values())
            buttonList.add(new GuiButton(10 + t.ordinal(), x + 14, y + 28 + t.ordinal() * 22, 100, 20, label(t)));
        buttonList.add(
            new GuiButton(
                9,
                x + 14,
                y + 28 + Tier.values().length * 22 + 8,
                100,
                20,
                StatCollector.translateToLocal("valiersorcery.tome.credits")));
        if (Knowledge.clientTier < 0) chapter = -2; // nothing learned yet (the server opens Discovery on first use)
        refresh();
    }

    private static String label(Tier t) {
        return Knowledge.clientTier >= t.ordinal() ? StatCollector.translateToLocal(t.unlocalizedName()) : "???";
    }

    private String key(int p) {
        if (chapter == -1) return "valiersorcery.tome.credits." + p;
        if (chapter < 0) return "valiersorcery.tome.closed." + p;
        return "valiersorcery.tome." + Tier.values()[chapter].name()
            .toLowerCase() + "." + p;
    }

    private void refresh() {
        prev.enabled = page > 1;
        next.enabled = StatCollector.canTranslate(key(page + 1));
        for (Object o : buttonList) {
            GuiButton b = (GuiButton) o;
            if (b.id >= 10) {
                b.enabled = Knowledge.clientTier >= b.id - 10;
                b.displayString = label(Tier.values()[b.id - 10]);
            }
        }
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 1 && page > 1) page--;
        else if (b.id == 2) page++;
        else if (b.id == 9) {
            chapter = -1;
            page = 1;
        } else if (b.id >= 10) {
            chapter = b.id - 10;
            page = 1;
        }
        refresh();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        GL11.glColor4f(1F, 1F, 1F, 1F);
        mc.getTextureManager()
            .bindTexture(BG);
        int x = (width - W) / 2, y = (height - H) / 2;
        drawTexturedModalRect(x, y, 0, 0, W, H);
        fontRendererObj.drawString(
            StatCollector.translateToLocal("item.valiersorcery.astral_tome.name"),
            x + 16,
            y + 12,
            0x2A2A5A);
        String title = chapter == -1 ? StatCollector.translateToLocal("valiersorcery.tome.credits")
            : chapter < 0 ? "" : StatCollector.translateToLocal(Tier.values()[chapter].unlocalizedName());
        fontRendererObj.drawString(title, x + 136, y + 12, 0x2A2A5A);
        String text = StatCollector.canTranslate(key(page)) ? StatCollector.translateToLocal(key(page)) : "";
        @SuppressWarnings("unchecked")
        List<String> lines = fontRendererObj.listFormattedStringToWidth(text.replace("\\n", "\n"), 104);
        int ly = y + 28;
        for (String l : lines) {
            if (ly > y + H - 36) break;
            fontRendererObj.drawString(l, x + 136, ly, 0x30303A);
            ly += 10;
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
